package com.ecommerce.project.service;

import com.ecommerce.project.payload.OrderDTO;
import com.ecommerce.project.payload.OrderResponse;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;


public interface OrderService {

    @Transactional
    OrderDTO placeOrder(String emailId, Long addressId,
                        String paymentMethod, String pgName
            , String pgPaymentId, String pgStatus,
                        String pgResponseMessage
    );

    OrderResponse getAllOrders(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder);

    OrderDTO updateOrderStatus( Long orderId, String status);

    OrderResponse getAllSelllerOrders(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder);
}
