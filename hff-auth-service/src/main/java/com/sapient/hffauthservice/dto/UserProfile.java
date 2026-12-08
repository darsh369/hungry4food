package com.sapient.hffauthservice.dto;

import com.sapient.hffauthservice.model.User;

public record UserProfile(String id, String email, String firstName, String lastName,
                          String phoneNumber, String role) {

    public static UserProfile from(User user) {
        return new UserProfile(user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(),
                user.getPhoneNumber(), user.getRole().name());
    }
}
