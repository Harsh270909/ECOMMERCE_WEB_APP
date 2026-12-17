package com.ecommerce.project.controller;

import com.ecommerce.project.payload.OrderDTO;
import com.ecommerce.project.payload.RazorpayOrderResponse;
import com.ecommerce.project.payload.RazorpayVerifyRequest;
import com.ecommerce.project.service.OrderService;
import com.ecommerce.project.service.RazorpayService;
import com.ecommerce.project.util.AuthUtil.AuthUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class RazorpayController {

    @Autowired
    private RazorpayService razorpayService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private AuthUtil authUtil;

    // Step 1: checkout se pehle Razorpay order banao (amount cart se aata hai)
    @PostMapping("/order/razorpay/create")
    public ResponseEntity<RazorpayOrderResponse> createRazorpayOrder() {
        String email = authUtil.loggedInEmail();
        return new ResponseEntity<>(razorpayService.createOrder(email), HttpStatus.CREATED);
    }

    // Step 2: payment ke baad verify karo aur tabhi order place karo
    @PostMapping("/order/users/payments/razorpay")
    public ResponseEntity<OrderDTO> placeRazorpayOrder(@Valid @RequestBody RazorpayVerifyRequest request) {
        String email = authUtil.loggedInEmail();

        razorpayService.verifyPayment(email, request);

        OrderDTO orderDTO = orderService.placeOrder(
                email,
                request.getAddressId(),
                "RAZORPAY",
                "Razorpay",
                request.getRazorpayPaymentId(),
                "SUCCESS",
                "Payment verified via signature");

        return new ResponseEntity<>(orderDTO, HttpStatus.CREATED);
    }
}