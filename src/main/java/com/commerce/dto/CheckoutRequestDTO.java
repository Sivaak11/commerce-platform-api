package com.commerce.dto;

import lombok.Data;

@Data
public class CheckoutRequestDTO {
    private String addressId;
    private String shippingName;
    private String shippingEmail;
    private String shippingPhone;
    private String shippingAddressLine1;
    private String shippingAddressLine2;
    private String shippingCity;
    private String shippingState;
    private String shippingPostalCode;
    private String shippingCountry;
    private String paymentMethod;
}
