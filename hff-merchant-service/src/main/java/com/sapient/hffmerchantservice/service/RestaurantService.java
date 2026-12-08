package com.sapient.hffmerchantservice.service;

import com.sapient.hffmerchantservice.dto.MenuResponse;
import com.sapient.hffmerchantservice.dto.PageResponse;
import com.sapient.hffmerchantservice.dto.ProductResponse;
import com.sapient.hffmerchantservice.dto.RestaurantRequest;
import com.sapient.hffmerchantservice.dto.RestaurantResponse;
import com.sapient.hffmerchantservice.model.Address;
import com.sapient.hffmerchantservice.model.Restaurant;
import com.sapient.hffmerchantservice.repo.ProductRepository;
import com.sapient.hffmerchantservice.repo.RestaurantRepository;
import com.sapient.hffmerchantservice.storage.ImageStorage;
import com.sapient.hffmerchantservice.web.ApiException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;

@Service
public class RestaurantService {

    private final RestaurantRepository restaurants;
    private final ProductRepository products;
    private final MongoTemplate mongo;
    private final ImageStorage storage;
    private final Clock clock;

    public RestaurantService(RestaurantRepository restaurants, ProductRepository products, MongoTemplate mongo,
                             ImageStorage storage, Clock clock) {
        this.restaurants = restaurants;
        this.products = products;
        this.mongo = mongo;
        this.storage = storage;
        this.clock = clock;
    }

    public RestaurantResponse create(String ownerId, RestaurantRequest req, MultipartFile image) {
        if (restaurants.existsByOwnerId(ownerId)) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_EXISTS", "You have already registered a restaurant");
        }
        Restaurant r = new Restaurant();
        r.setOwnerId(ownerId);
        r.setCreatedAt(Instant.now(clock));
        apply(r, req, image);
        try {
            return toResponse(restaurants.save(r));
        } catch (DuplicateKeyException e) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_EXISTS", "You have already registered a restaurant");
        }
    }

    public RestaurantResponse updateMine(String ownerId, RestaurantRequest req, MultipartFile image) {
        Restaurant r = findByOwner(ownerId);
        apply(r, req, image);
        return toResponse(restaurants.save(r));
    }

    public RestaurantResponse getMine(String ownerId) {
        return toResponse(findByOwner(ownerId));
    }

    public RestaurantResponse get(String id) {
        return toResponse(findById(id));
    }

    public MenuResponse menu(String restaurantId) {
        Restaurant r = findById(restaurantId);
        List<ProductResponse> items = products
                .findByRestaurantIdAndDeletedFalseAndAvailableTrueOrderByCategoryAscNameAsc(restaurantId)
                .stream().map(ProductResponse::from).toList();
        return new MenuResponse(toResponse(r), items);
    }

    /** Restaurants in a city, optionally filtered by a name fragment. */
    public PageResponse<RestaurantResponse> search(String city, String q, int page, int size) {
        Query query = new Query();
        if (StringUtils.hasText(city)) {
            query.addCriteria(Criteria.where("cityKey").is(Text.cityKey(city)));
        }
        if (StringUtils.hasText(q)) {
            query.addCriteria(Criteria.where("name").regex(Text.escapeRegex(q), "i"));
        }
        long total = mongo.count(query, Restaurant.class);
        query.with(Sort.by("name")).skip((long) page * size).limit(size);
        List<RestaurantResponse> content = mongo.find(query, Restaurant.class).stream().map(this::toResponse).toList();
        return PageResponse.of(content, page, size, total);
    }

    public List<RestaurantResponse> findAll(Collection<String> ids) {
        return restaurants.findAllById(ids).stream().map(this::toResponse).toList();
    }

    public List<String> cities() {
        return mongo.findDistinct(new Query(), "address.city", Restaurant.class, String.class)
                .stream().sorted().toList();
    }

    Restaurant findByOwner(String ownerId) {
        return restaurants.findByOwnerId(ownerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NO_RESTAURANT",
                        "You have not registered a restaurant yet"));
    }

    private Restaurant findById(String id) {
        return restaurants.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Restaurant not found"));
    }

    RestaurantResponse toResponse(Restaurant r) {
        return RestaurantResponse.from(r, LocalTime.now(clock));
    }

    private void apply(Restaurant r, RestaurantRequest req, MultipartFile image) {
        r.setName(req.name().trim());
        r.setDescription(req.description().trim());
        r.setEmail(req.email().trim().toLowerCase());
        r.setPhoneNumber(req.phoneNumber());
        r.setGstNo(req.gstNo());
        r.setCategory(req.category().trim());
        r.setAddress(new Address(req.address().street().trim(), Text.displayCity(req.address().city()),
                req.address().state().trim(), req.address().pinCode()));
        r.setCityKey(Text.cityKey(req.address().city()));
        r.setOpensAt(req.opensAt());
        r.setClosesAt(req.closesAt());
        if (image != null && !image.isEmpty()) {
            r.setImageUrl(storage.store(image));
        }
        r.setUpdatedAt(Instant.now(clock));
    }
}
