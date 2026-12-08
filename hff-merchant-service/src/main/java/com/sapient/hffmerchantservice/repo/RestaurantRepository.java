package com.sapient.hffmerchantservice.repo;

import com.sapient.hffmerchantservice.model.Restaurant;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface RestaurantRepository extends MongoRepository<Restaurant, String> {
    Optional<Restaurant> findByOwnerId(String ownerId);

    boolean existsByOwnerId(String ownerId);

    List<Restaurant> findByCityKeyOrderByNameAsc(String cityKey);
}
