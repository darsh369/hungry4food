package com.sapient.hffmerchantservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AddressDto(
        @NotBlank @Size(max = 150) String street,
        @NotBlank @Size(max = 50) String city,
        @NotBlank @Size(max = 50) String state,
        @NotBlank @Pattern(regexp = "^\\d{6}$", message = "must be a 6-digit PIN code") String pinCode) {
}
