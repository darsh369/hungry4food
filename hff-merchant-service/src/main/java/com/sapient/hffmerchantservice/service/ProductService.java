package com.sapient.hffmerchantservice.service;

import com.sapient.hffmerchantservice.dto.MenuResponse;
import com.sapient.hffmerchantservice.dto.PageResponse;
import com.sapient.hffmerchantservice.dto.ProductRequest;
import com.sapient.hffmerchantservice.dto.ProductResponse;
import com.sapient.hffmerchantservice.model.Product;
import com.sapient.hffmerchantservice.model.Restaurant;
import com.sapient.hffmerchantservice.repo.ProductRepository;
import com.sapient.hffmerchantservice.repo.RestaurantRepository;
import com.sapient.hffmerchantservice.storage.ImageStorage;
import com.sapient.hffmerchantservice.web.ApiException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProductService {

    private final ProductRepository products;
    private final RestaurantRepository restaurants;
    private final RestaurantService restaurantService;
    private final MongoTemplate mongo;
    private final ImageStorage storage;
    private final Clock clock;

    public ProductService(ProductRepository products, RestaurantRepository restaurants,
                          RestaurantService restaurantService, MongoTemplate mongo, ImageStorage storage, Clock clock) {
        this.products = products;
        this.restaurants = restaurants;
        this.restaurantService = restaurantService;
        this.mongo = mongo;
        this.storage = storage;
        this.clock = clock;
    }

    public List<ProductResponse> listMine(String ownerId) {
        Restaurant r = restaurantService.findByOwner(ownerId);
        return products.findByRestaurantIdAndDeletedFalseOrderByCategoryAscNameAsc(r.getId())
                .stream().map(ProductResponse::from).toList();
    }

    public ProductResponse create(String ownerId, ProductRequest req, MultipartFile image) {
        Restaurant r = restaurantService.findByOwner(ownerId);
        Product p = new Product();
        p.setRestaurantId(r.getId());
        p.setCreatedAt(Instant.now(clock));
        apply(p, req, image);
        return ProductResponse.from(products.save(p));
    }

    public ProductResponse update(String ownerId, String productId, ProductRequest req, MultipartFile image) {
        Product p = findOwned(ownerId, productId);
        apply(p, req, image);
        return ProductResponse.from(products.save(p));
    }

    public void delete(String ownerId, String productId) {
        Product p = findOwned(ownerId, productId);
        p.setDeleted(true);
        p.setAvailable(false);
        p.setUpdatedAt(Instant.now(clock));
        products.save(p);
    }

    /**
     * "Biryani in Bengaluru": restaurants in the city that have a matching dish, each with its matching dishes.
     * Paged by restaurant. Two queries in total, whatever the number of restaurants.
     */
    public PageResponse<MenuResponse> searchFood(String city, String q, boolean vegOnly, int page, int size) {
        if (!StringUtils.hasText(city) || !StringUtils.hasText(q)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "city and q are required");
        }
        List<Restaurant> inCity = restaurants.findByCityKeyOrderByNameAsc(Text.cityKey(city));
        if (inCity.isEmpty()) {
            return PageResponse.of(List.of(), page, size, 0);
        }
        Map<String, Restaurant> byId = new LinkedHashMap<>();
        inCity.forEach(r -> byId.put(r.getId(), r));

        String pattern = Text.escapeRegex(q);
        Criteria criteria = Criteria.where("restaurantId").in(byId.keySet())
                .and("deleted").is(false)
                .and("available").is(true)
                .orOperator(Criteria.where("name").regex(pattern, "i"), Criteria.where("category").regex(pattern, "i"));
        if (vegOnly) {
            criteria.and("veg").is(true);
        }
        Map<String, List<ProductResponse>> grouped = new LinkedHashMap<>();
        for (Product p : mongo.find(new Query(criteria), Product.class)) {
            grouped.computeIfAbsent(p.getRestaurantId(), k -> new ArrayList<>()).add(ProductResponse.from(p));
        }

        List<MenuResponse> all = byId.values().stream()
                .filter(r -> grouped.containsKey(r.getId()))
                .map(r -> new MenuResponse(restaurantService.toResponse(r), grouped.get(r.getId())))
                .toList();
        int from = Math.min(page * size, all.size());
        int to = Math.min(from + size, all.size());
        return PageResponse.of(all.subList(from, to), page, size, all.size());
    }

    /** Returns 404 (not 403) for other merchants' products, so ids cannot be probed. */
    private Product findOwned(String ownerId, String productId) {
        Restaurant r = restaurantService.findByOwner(ownerId);
        return products.findById(productId)
                .filter(p -> !p.isDeleted() && r.getId().equals(p.getRestaurantId()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Product not found"));
    }

    private void apply(Product p, ProductRequest req, MultipartFile image) {
        p.setName(req.name().trim());
        p.setDescription(req.description() == null ? "" : req.description().trim());
        p.setPrice(req.price());
        p.setVeg(req.veg());
        p.setCategory(req.category().trim());
        p.setAvailable(req.available() == null || req.available());
        if (image != null && !image.isEmpty()) {
            p.setImageUrl(storage.store(image));
        }
        p.setUpdatedAt(Instant.now(clock));
    }
}
