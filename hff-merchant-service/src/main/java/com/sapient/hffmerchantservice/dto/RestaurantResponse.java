package com.sapient.hffmerchantservice.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sapient.hffmerchantservice.model.Restaurant;

import java.time.LocalTime;

public record RestaurantResponse(
        String id,
        String ownerId,
        String name,
        String description,
        String email,
        String phoneNumber,
        String gstNo,
        String category,
        AddressDto address,
        @JsonFormat(pattern = "HH:mm") LocalTime opensAt,
        @JsonFormat(pattern = "HH:mm") LocalTime closesAt,
        boolean open,
        String imageUrl) {

    public static RestaurantResponse from(Restaurant r, LocalTime now) {
        AddressDto address = r.getAddress() == null ? null : new AddressDto(
                r.getAddress().getStreet(), r.getAddress().getCity(),
                r.getAddress().getState(), r.getAddress().getPinCode());
        return new RestaurantResponse(r.getId(), r.getOwnerId(), r.getName(), r.getDescription(), r.getEmail(),
                r.getPhoneNumber(), r.getGstNo(), r.getCategory(), address, r.getOpensAt(), r.getClosesAt(),
                r.isOpenAt(now), r.getImageUrl());
    }
}
