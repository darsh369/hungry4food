package com.sapient.hffmerchantservice.repo;

import com.sapient.hffmerchantservice.model.Product;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ProductRepository extends MongoRepository<Product, String> {
    List<Product> findByRestaurantIdAndDeletedFalseOrderByCategoryAscNameAsc(String restaurantId);

    List<Product> findByRestaurantIdAndDeletedFalseAndAvailableTrueOrderByCategoryAscNameAsc(String restaurantId);
}
