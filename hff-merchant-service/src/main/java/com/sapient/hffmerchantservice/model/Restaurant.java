package com.sapient.hffmerchantservice.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalTime;

@Document(collection = "restaurants")
@Getter
@Setter
@NoArgsConstructor
public class Restaurant {

    @Id
    private String id;

    /** auth-service user id of the merchant. One restaurant per merchant account. */
    @Indexed(unique = true)
    private String ownerId;

    private String name;
    private String description;
    private String email;
    private String phoneNumber;
    private String gstNo;
    private String category;
    private Address address;

    /** Lower-case city, used for exact, index-backed city lookups. */
    @Indexed
    private String cityKey;

    private LocalTime opensAt;
    private LocalTime closesAt;
    private String imageUrl;

    private Instant createdAt;
    private Instant updatedAt;

    /** Handles restaurants that close after midnight (e.g. 18:00 - 02:00). */
    public boolean isOpenAt(LocalTime time) {
        if (opensAt == null || closesAt == null) {
            return true;
        }
        if (opensAt.equals(closesAt)) {
            return true;
        }
        if (opensAt.isBefore(closesAt)) {
            return !time.isBefore(opensAt) && time.isBefore(closesAt);
        }
        return !time.isBefore(opensAt) || time.isBefore(closesAt);
    }
}
