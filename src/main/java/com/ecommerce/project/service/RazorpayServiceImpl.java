package com.ecommerce.project.service;

import com.ecommerce.project.expceptions.APIException;
import com.ecommerce.project.model.Cart;
import com.ecommerce.project.model.CartItem;
import com.ecommerce.project.model.Product;
import com.ecommerce.project.payload.RazorpayOrderResponse;
import com.ecommerce.project.payload.RazorpayVerifyRequest;
import com.ecommerce.project.repositories.CartRepository;
import com.ecommerce.project.repositories.PaymentRepository;
import com.ecommerce.project.util.razorpay.PriceUtil;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RazorpayServiceImpl implements RazorpayService {

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Value("${razorpay.key.id}")
    private String keyId;

    @Value("${razorpay.key.secret}")
    private String keySecret;

    @Override
    @Transactional(readOnly = true)
    public RazorpayOrderResponse createOrder(String email) {
        Cart cart = cartRepository.findCartByEmail(email);
        if (cart == null || cart.getCartItemList().isEmpty()) {
            throw new APIException("Cart is empty");
        }

        for (CartItem item : cart.getCartItemList()) {
            Product p = item.getProduct();
            if (p.getQuantity() < item.getQuantity()) {
                throw new APIException("Not enough stock for " + p.getProductName());
            }
        }

        long amountInPaise = PriceUtil.cartAmountInPaise(cart);
        if (amountInPaise < 100) {
            throw new APIException("Order amount must be at least 1 INR");
        }

        try {
            RazorpayClient client = new RazorpayClient(keyId, keySecret);

            JSONObject options = new JSONObject();
            options.put("amount", amountInPaise);
            options.put("currency", "INR");
            options.put("receipt", "cart_" + cart.getCartId());
            options.put("notes", new JSONObject().put("email", email));

            com.razorpay.Order rzpOrder = client.orders.create(options);
            String rzpOrderId = rzpOrder.get("id");

            return new RazorpayOrderResponse(rzpOrderId, amountInPaise, "INR", keyId);
        } catch (RazorpayException e) {
            throw new APIException("Razorpay order creation failed: " + e.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public void verifyPayment(String email, RazorpayVerifyRequest request) {

        // 1. Same payment dobara use na ho
        if (paymentRepository.existsByPgPaymentId(request.getRazorpayPaymentId())) {
            throw new APIException("This payment has already been used");
        }

        try {
            // 2. Signature check
            JSONObject attrs = new JSONObject();
            attrs.put("razorpay_order_id", request.getRazorpayOrderId());
            attrs.put("razorpay_payment_id", request.getRazorpayPaymentId());
            attrs.put("razorpay_signature", request.getRazorpaySignature());

            if (!Utils.verifyPaymentSignature(attrs, keySecret)) {
                throw new APIException("Invalid payment signature");
            }

            // 3. Ye Razorpay order isi user ka hai
            RazorpayClient client = new RazorpayClient(keyId, keySecret);
            com.razorpay.Order rzpOrder = client.orders.fetch(request.getRazorpayOrderId());

            JSONObject notes = rzpOrder.get("notes");
            if (notes == null || !email.equals(notes.optString("email"))) {
                throw new APIException("Payment does not belong to this user");
            }

            // 4. Payment ke baad cart badla to nahi
            Cart cart = cartRepository.findCartByEmail(email);
            if (cart == null || cart.getCartItemList().isEmpty()) {
                throw new APIException("Cart is empty");
            }
            long expected = PriceUtil.cartAmountInPaise(cart);
            Number paid = rzpOrder.get("amount");
            if (paid.longValue() != expected) {
                throw new APIException("Cart changed after payment");
            }
        } catch (RazorpayException e) {
            throw new APIException("Payment verification failed: " + e.getMessage());
        }
    }
}