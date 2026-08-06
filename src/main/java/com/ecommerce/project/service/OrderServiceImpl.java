package com.ecommerce.project.service;

import com.ecommerce.project.expceptions.APIException;
import com.ecommerce.project.expceptions.ResourceNotFoundException;
import com.ecommerce.project.model.*;
import com.ecommerce.project.payload.OrderDTO;
import com.ecommerce.project.payload.OrderItemDTO;
import com.ecommerce.project.repositories.*;
import jakarta.transaction.Transactional;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class OrderServiceImpl implements OrderService{

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CartService cartService;

    @Autowired
    private ModelMapper modelMapper;


    @Transactional
    public OrderDTO placeOrder(String emailId, Long addressId,
                               String paymentMethod, String pgName
            , String pgPaymentId, String pgStatus,
                               String pgResponseMessage
    )
    {
        // Getting User Cart
          Cart cart=cartRepository.findCartByEmail(emailId);
          if(cart==null)
          {
              throw new ResourceNotFoundException("Cart","email",emailId);
          }

        Address address=addressRepository.findById(addressId)
                .orElseThrow(()->new ResourceNotFoundException("Address","addressId",addressId));

        // Create a new Order with payment info

        Order order=new Order();
        order.setEmail(emailId);
        order.setOrderDate(LocalDate.now());
        order.setTotalAmount(cart.getTotalprice());
        order.setOrderStatus("Order Accepted !");
        order.setAddress(address);

        Payment payment=new Payment(paymentMethod,pgPaymentId,pgStatus,pgResponseMessage,pgName);
        payment.setOrder(order);
        payment=paymentRepository.save(payment);
        order.setPayment(payment);

        Order savedOrder=orderRepository.save(order);


        // get items from the cart into the order items
        List<CartItem> cartItemList=cart.getCartItemList();
        if(cartItemList.isEmpty())
        {
            throw new APIException("Cart is Empty");
        }
        List<OrderItem> orderItemsList=new ArrayList<>();
        for(CartItem cartItem: cartItemList)
        {
            OrderItem orderItem=new OrderItem();
            orderItem.setProduct(cartItem.getProduct());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setDiscount(cartItem.getDiscount());
            orderItem.setOrderedProductPrice(cartItem.getProductPrice());
            orderItem.setOrder(savedOrder);
            orderItemsList.add(orderItem);
        }
        orderItemsList=orderItemRepository.saveAll(orderItemsList);


        // update product stock

        cart.getCartItemList().forEach(
                item->
                {
                    int quantity=item.getQuantity();
                    Product product =item.getProduct();
                    product.setQuantity(product.getQuantity()-quantity);
                    productRepository.save(product);


                    // clear the cart (We delete the item from the cart)
                    cartService.deleteProductFromCart(cart.getCartId(),item.getProduct().getProductId());

                }
        );

        // send back the order summary
         OrderDTO orderDTO=modelMapper.map(order,OrderDTO.class);
         orderItemsList.forEach(item->orderDTO.getOrderItems()
                         .add (modelMapper.map(item, OrderItemDTO.class)

                         ));
         orderDTO.setAddressId(addressId);
        return orderDTO;
    }
}
