package com.ecommerce.project.payload;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class RazorpayOrderResponse {
    private String razorpayOrderId;
    private Long amount;
    private String currency;
    private String keyId;
}