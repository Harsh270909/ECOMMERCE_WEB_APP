package com.ecommerce.project.service;

import com.ecommerce.project.payload.RazorpayOrderResponse;
import com.ecommerce.project.payload.RazorpayVerifyRequest;

public interface RazorpayService {

    RazorpayOrderResponse createOrder(String email);

    void verifyPayment(String email, RazorpayVerifyRequest request);
}