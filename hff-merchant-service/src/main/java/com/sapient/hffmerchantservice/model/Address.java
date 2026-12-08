package com.sapient.hffmerchantservice.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Address {
    private String street;
    /** Display form, e.g. "Bengaluru". */
    private String city;
    private String state;
    private String pinCode;
}
