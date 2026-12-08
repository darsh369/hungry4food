package com.sapient.hffmerchantservice.web;

import com.sapient.hffmerchantservice.dto.MenuResponse;
import com.sapient.hffmerchantservice.dto.PageResponse;
import com.sapient.hffmerchantservice.dto.RestaurantRequest;
import com.sapient.hffmerchantservice.dto.RestaurantResponse;
import com.sapient.hffmerchantservice.service.RestaurantService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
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
@RequestMapping("/api/v1/merchant/restaurants")
@Validated
public class RestaurantController {

    private static final String MERCHANT = "MERCHANT";

    private final RestaurantService service;

    public RestaurantController(RestaurantService service) {
        this.service = service;
    }

    // ---------- public ----------

    @GetMapping
    public PageResponse<RestaurantResponse> search(@RequestParam(required = false) String city,
                                                   @RequestParam(required = false) String q,
                                                   @RequestParam(defaultValue = "0") @Min(0) int page,
                                                   @RequestParam(defaultValue = "12") @Min(1) @Max(50) int size) {
        return service.search(city, q, page, size);
    }

    @GetMapping("/cities")
    public List<String> cities() {
        return service.cities();
    }

    /** Used by the search service to enrich trending results. */
    @GetMapping("/batch")
    public List<RestaurantResponse> batch(@RequestParam @Size(max = 50) List<String> ids) {
        return service.findAll(ids);
    }

    @GetMapping("/{id}")
    public RestaurantResponse get(@PathVariable String id) {
        return service.get(id);
    }

    @GetMapping("/{id}/menu")
    public MenuResponse menu(@PathVariable String id) {
        return service.menu(id);
    }

    // ---------- merchant only ----------

    @GetMapping("/me")
    public RestaurantResponse mine(@RequestHeader(value = "X-User-Id", required = false) String userId,
                                   @RequestHeader(value = "X-User-Role", required = false) String role) {
        Caller caller = Caller.requireRole(userId, role, MERCHANT);
        return service.getMine(caller.userId());
    }

    /** multipart/form-data: "data" = JSON (application/json part), optional "image" = file. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public RestaurantResponse create(@RequestHeader(value = "X-User-Id", required = false) String userId,
                                     @RequestHeader(value = "X-User-Role", required = false) String role,
                                     @Valid @RequestPart("data") RestaurantRequest data,
                                     @RequestPart(value = "image", required = false) MultipartFile image) {
        Caller caller = Caller.requireRole(userId, role, MERCHANT);
        return service.create(caller.userId(), data, image);
    }

    @PutMapping(value = "/me", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public RestaurantResponse update(@RequestHeader(value = "X-User-Id", required = false) String userId,
                                     @RequestHeader(value = "X-User-Role", required = false) String role,
                                     @Valid @RequestPart("data") RestaurantRequest data,
                                     @RequestPart(value = "image", required = false) MultipartFile image) {
        Caller caller = Caller.requireRole(userId, role, MERCHANT);
        return service.updateMine(caller.userId(), data, image);
    }
}
