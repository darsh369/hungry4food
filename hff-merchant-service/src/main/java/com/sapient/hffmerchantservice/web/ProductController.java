package com.sapient.hffmerchantservice.web;

import com.sapient.hffmerchantservice.dto.MenuResponse;
import com.sapient.hffmerchantservice.dto.PageResponse;
import com.sapient.hffmerchantservice.dto.ProductRequest;
import com.sapient.hffmerchantservice.dto.ProductResponse;
import com.sapient.hffmerchantservice.service.ProductService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/merchant/products")
@Validated
public class ProductController {

    private static final String MERCHANT = "MERCHANT";

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    /** Public: restaurants in a city with dishes matching q, e.g. ?city=Bengaluru&q=biryani&veg=true */
    @GetMapping("/search")
    public PageResponse<MenuResponse> search(@RequestParam String city,
                                             @RequestParam String q,
                                             @RequestParam(defaultValue = "false") boolean veg,
                                             @RequestParam(defaultValue = "0") @Min(0) int page,
                                             @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {
        return service.searchFood(city, q, veg, page, size);
    }

    @GetMapping("/me")
    public List<ProductResponse> mine(@RequestHeader(value = "X-User-Id", required = false) String userId,
                                      @RequestHeader(value = "X-User-Role", required = false) String role) {
        return service.listMine(Caller.requireRole(userId, role, MERCHANT).userId());
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@RequestHeader(value = "X-User-Id", required = false) String userId,
                                  @RequestHeader(value = "X-User-Role", required = false) String role,
                                  @Valid @RequestPart("data") ProductRequest data,
                                  @RequestPart(value = "image", required = false) MultipartFile image) {
        return service.create(Caller.requireRole(userId, role, MERCHANT).userId(), data, image);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProductResponse update(@RequestHeader(value = "X-User-Id", required = false) String userId,
                                  @RequestHeader(value = "X-User-Role", required = false) String role,
                                  @PathVariable String id,
                                  @Valid @RequestPart("data") ProductRequest data,
                                  @RequestPart(value = "image", required = false) MultipartFile image) {
        return service.update(Caller.requireRole(userId, role, MERCHANT).userId(), id, data, image);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestHeader(value = "X-User-Id", required = false) String userId,
                       @RequestHeader(value = "X-User-Role", required = false) String role,
                       @PathVariable String id) {
        service.delete(Caller.requireRole(userId, role, MERCHANT).userId(), id);
    }
}
