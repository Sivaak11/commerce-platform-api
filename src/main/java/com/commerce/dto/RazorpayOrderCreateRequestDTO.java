package com.commerce.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class RazorpayOrderCreateRequestDTO {

    @NotBlank(message = "Order ID is required")
    private String orderId;
}
