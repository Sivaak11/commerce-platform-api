package com.commerce.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartDetailsDTO {
    private String result;
    private String responseMessage;
    private String ownerType;
    private String currency;
    private int cartSize;
    private int totalQuantity;
    private double numericTotal;
    private String grandTotal;
    private String displayGrandTotal;
    private String subtotal;
    private String displaySubTotal;
    private String totalShipping;
    private String totalSalestax;
    private String orderId;

    @Builder.Default
    private List<CartItemDTO> cartItems = new ArrayList<>();

    @Builder.Default
    private List<CartItemDTO> cartList = new ArrayList<>();
}
