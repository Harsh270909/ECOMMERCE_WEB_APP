package com.ecommerce.project.service;

import com.ecommerce.project.payload.AnalyticsResponse;
import com.ecommerce.project.repositories.OrderRepository;
import com.ecommerce.project.repositories.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;


@Service
public class AnalyticsServiceImpl implements AnalyticsService{


    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Override
    public AnalyticsResponse getAnalyticsData() {
        AnalyticsResponse response=new AnalyticsResponse();

        long productCount=productRepository.count();
        long totalOrder=orderRepository.count();
        Double totalRevenue=orderRepository.getTotalRevenue();

        response.setProductCount(String.valueOf(productCount));
        response.setTotalRevenue(String.valueOf(totalRevenue !=null ? totalRevenue:0));
        response.setTotalOrders(String.valueOf(totalOrder));

        return response;
    }
}
