package com.commerce.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class AddressRequestDTO {

    @Size(max = 60)
    private String label;

    @NotBlank(message = "Full name is required")
    @Size(max = 160)
    private String fullName;

    @NotBlank(message = "Phone number is required")
    @Size(max = 40)
    private String phone;

    @NotBlank(message = "Address line 1 is required")
    @Size(max = 255)
    private String addressLine1;

    @Size(max = 255)
    private String addressLine2;

    @NotBlank(message = "City is required")
    @Size(max = 100)
    private String city;

    @NotBlank(message = "State is required")
    @Size(max = 100)
    private String state;

    @NotBlank(message = "Postal code is required")
    @Size(max = 20)
    private String postalCode;

    @Size(max = 80)
    private String country;

    @JsonProperty("isDefault")
    @JsonAlias({"default", "isDefault"})
    private boolean defaultAddress;
}
