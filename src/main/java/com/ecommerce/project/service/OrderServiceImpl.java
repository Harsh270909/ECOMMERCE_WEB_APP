package com.ecommerce.project.service;

import com.ecommerce.project.expceptions.APIException;
import com.ecommerce.project.expceptions.ResourceNotFoundException;
import com.ecommerce.project.model.*;
import com.ecommerce.project.payload.OrderDTO;
import com.ecommerce.project.payload.OrderItemDTO;
import com.ecommerce.project.payload.OrderResponse;
import com.ecommerce.project.repositories.*;
import com.ecommerce.project.util.AuthUtil.AuthUtil;
import com.ecommerce.project.util.razorpay.PriceUtil;
import jakarta.transaction.Transactional;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class OrderServiceImpl implements OrderService {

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
    @Autowired
    private AuthUtil authUtil;


    @Transactional
    public OrderDTO placeOrder(String emailId, Long addressId,
                               String paymentMethod, String pgName,
                               String pgPaymentId, String pgStatus,
                               String pgResponseMessage) {

        // Getting User Cart
        Cart cart = cartRepository.findCartByEmail(emailId);
        if (cart == null) {
            throw new ResourceNotFoundException("Cart", "email", emailId);
        }

        // Empty check pehle, kuch save hone se pehle
        List<CartItem> cartItemList = cart.getCartItemList();
        if (cartItemList.isEmpty()) {
            throw new APIException("Cart is Empty");
        }

        Address address = addressRepository.findById(addressId)
                .orElseThrow(() -> new ResourceNotFoundException("Address", "addressId", addressId));

        // Address isi user ka hona chahiye
        if (address.getUser() == null || !emailId.equals(address.getUser().getEmail())) {
            throw new APIException("Address does not belong to this user");
        }

        // Stock check
        for (CartItem item : cartItemList) {
            Product p = item.getProduct();
            if (p.getQuantity() < item.getQuantity()) {
                throw new APIException("Not enough stock for " + p.getProductName());
            }
        }

        // Create a new Order with payment info
        Order order = new Order();
        order.setEmail(emailId);
        order.setOrderDate(LocalDate.now());
        // stored cart.totalprice ki jagah current prices se total
        order.setTotalAmount(PriceUtil.cartAmountInPaise(cart) / 100.0);
        order.setOrderStatus("Accepted !");
        order.setAddress(address);

        Payment payment = new Payment(paymentMethod, pgPaymentId, pgStatus, pgResponseMessage, pgName);
        payment.setOrder(order);
        payment = paymentRepository.save(payment);
        order.setPayment(payment);

        Order savedOrder = orderRepository.save(order);

        // get items from the cart into the order items
        List<OrderItem> orderItemsList = new ArrayList<>();
        for (CartItem cartItem : cartItemList) {
            OrderItem orderItem = new OrderItem();
            orderItem.setProduct(cartItem.getProduct());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setDiscount(cartItem.getDiscount());
            orderItem.setOrderedProductPrice(cartItem.getProductPrice());
            orderItem.setOrder(savedOrder);
            orderItemsList.add(orderItem);
        }
        orderItemsList = orderItemRepository.saveAll(orderItemsList);

        // update product stock + clear the cart
        cart.getCartItemList().forEach(item -> {
            int quantity = item.getQuantity();
            Product product = item.getProduct();
            product.setQuantity(product.getQuantity() - quantity);
            productRepository.save(product);

            cartService.deleteProductFromCart(cart.getCartId(), item.getProduct().getProductId());
        });

        // old data / discount ki wajah se total drift na ho
        cart.setTotalprice(0.0);

        // send back the order summary
        OrderDTO orderDTO = modelMapper.map(order, OrderDTO.class);
        orderItemsList.forEach(item -> orderDTO.getOrderItems()
                .add(modelMapper.map(item, OrderItemDTO.class)));
        orderDTO.setAddressId(addressId);
        return orderDTO;
    }

    @Override
    public OrderResponse getAllOrders(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {

        Sort sortByAndOrder=sortOrder.equalsIgnoreCase("asc") ?
                Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageDetails= PageRequest.of(pageNumber,pageSize,sortByAndOrder);
        Page<Order> pages= orderRepository.findAll(pageDetails);

        List<Order> orders=pages.getContent();

        List<OrderDTO> orderDTOS=orders.stream().map(order -> modelMapper.map(order,OrderDTO.class)).collect(Collectors.toList());

        OrderResponse orderResponse=new OrderResponse();
        orderResponse.setContent(orderDTOS);
        orderResponse.setPageNumber(pages.getNumber());
        orderResponse.setPageSize(pages.getSize());
        orderResponse.setTotalPages(pages.getTotalPages());
        orderResponse.setTotalElements(pages.getTotalElements());
        orderResponse.setLastPage(pages.isLast());

        return orderResponse;
    }

    @Override
    public OrderDTO updateOrderStatus(Long orderId, String status) {
        Order savedOrderInDb=orderRepository.findById(orderId).orElseThrow(()->new ResourceNotFoundException("Order","orderId",orderId));
        savedOrderInDb.setOrderStatus(status);
        orderRepository.save(savedOrderInDb);
        OrderDTO orderDTO=modelMapper.map(savedOrderInDb,OrderDTO.class);
        return orderDTO;
    }

    @Override
    public OrderResponse getAllSelllerOrders(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {
        Sort sortByAndOrder=sortOrder.equalsIgnoreCase("asc") ?
                Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageDetails= PageRequest.of(pageNumber,pageSize,sortByAndOrder);

        User seller=authUtil.loggedInUser();

        Page<Order> pages= orderRepository.findAll(pageDetails);

        List<Order> orders=pages.getContent().stream()
                .filter(order -> order.getOrderItems().stream()
                        .anyMatch(orderItem -> {
                            var product=orderItem.getProduct();
                            if(product==null || product.getUser()==null){
                                 return false;
                             }
                            return product.getUser().getUserId()
                                    .equals(seller.getUserId());
                        }))
                                    .toList();

        List<OrderDTO> orderDTOS=orders.stream().map(order -> modelMapper.map(order,OrderDTO.class)).collect(Collectors.toList());

        OrderResponse orderResponse=new OrderResponse();
        orderResponse.setContent(orderDTOS);
        orderResponse.setPageNumber(pages.getNumber());
        orderResponse.setPageSize(pages.getSize());
        orderResponse.setTotalPages(pages.getTotalPages());
        orderResponse.setTotalElements(pages.getTotalElements());
        orderResponse.setLastPage(pages.isLast());

        return orderResponse;
    }
}