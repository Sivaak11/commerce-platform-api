package com.commerce.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RazorpayOrderResponseDTO {
    private String orderId;
    private String razorpayOrderId;
    private String keyId;
    private Long amountInPaisa;
    private BigDecimal amount;
    private String currency;
    private String companyName;
    private String description;
    private String customerName;
    private String customerEmail;
    private String customerPhone;
}
