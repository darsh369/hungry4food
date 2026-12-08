package com.sapient.hfforderservice.client;

import com.sapient.hfforderservice.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

/** Calls hff-merchant-service through Eureka (lb:// name, never a hard-coded host). */
@Component
public class MerchantClient {

    private static final String MENU_URL = "http://hff-merchant-service/api/v1/merchant/restaurants/{id}/menu";

    private final RestTemplate restTemplate;

    public MerchantClient(RestTemplate loadBalancedRestTemplate) {
        this.restTemplate = loadBalancedRestTemplate;
    }

    public MerchantMenu menu(String restaurantId) {
        try {
            MerchantMenu menu = restTemplate.getForObject(MENU_URL, MerchantMenu.class, restaurantId);
            if (menu == null || menu.restaurant() == null) {
                throw notFound();
            }
            return menu;
        } catch (HttpClientErrorException.NotFound e) {
            throw notFound();
        } catch (RestClientException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "MERCHANT_UNAVAILABLE",
                    "Could not reach the restaurant service. Please try again.");
        }
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "RESTAURANT_NOT_FOUND", "Restaurant not found");
    }
}
