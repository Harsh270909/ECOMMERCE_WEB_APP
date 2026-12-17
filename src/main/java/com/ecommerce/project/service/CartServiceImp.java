package com.ecommerce.project.service;

import com.ecommerce.project.expceptions.APIException;
import com.ecommerce.project.expceptions.ResourceNotFoundException;
import com.ecommerce.project.model.Cart;
import com.ecommerce.project.model.CartItem;
import com.ecommerce.project.model.Product;
import com.ecommerce.project.payload.CartDTO;
import com.ecommerce.project.payload.CartItemDTO;
import com.ecommerce.project.payload.ProductDTO;
import com.ecommerce.project.repositories.CartItemRepository;
import com.ecommerce.project.repositories.CartRepository;
import com.ecommerce.project.repositories.ProductRepository;
import com.ecommerce.project.util.AuthUtil.AuthUtil;
import jakarta.transaction.Transactional;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;


@Service
public class CartServiceImp implements CartService{

@Autowired
private CartRepository cartRepository;

@Autowired
private ProductRepository productRepository;

@Autowired
private CartItemRepository cartItemRepository;

@Autowired
private ModelMapper modelMapper;

@Autowired
private AuthUtil authUtil;





   private Cart createCart()
   {
       Cart userCart=cartRepository.findCartByEmail((authUtil.loggedInEmail()));
       if(userCart!=null) {
           return userCart;
       }
       Cart cart=new Cart();
       cart.setTotalprice(0.0);
       cart.setUser(authUtil.loggedInUser());
       Cart newCart=cartRepository.save(cart);

       return newCart;
       }



    @Override
    public CartDTO addProductToCart(Long productId, Integer quantity) {

        // 1) find existing cart or create one
        Cart cart = createCart();

        // 2) Retrive Product Details
        Product product = productRepository.findById(productId).
                orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));


        // 3)Perform Validations

        // a) Validation product exist already in cart
        CartItem cartItem = cartItemRepository.findCartItemByProductIdAndCartId(cart.getCartId()
                , productId);

        if (cartItem != null) {
            throw new APIException("Product " + product.getProductName() + " already exists!");
        }
        if (product.getQuantity() == 0) {
            throw new APIException(product.getProductName() + " is not available");
        }
        if (product.getQuantity() < quantity) {
            throw new APIException("Please, make an order of the " + product.getProductName()
                    + " less than or eqaul to yhe qantity " + product.getQuantity() + " .");
        }

        // Create CartItem
        CartItem newCartItem = new CartItem();
        newCartItem.setProduct(product);
        newCartItem.setCart(cart);
        newCartItem.setQuantity(quantity);
        newCartItem.setDiscount(product.getDiscount());
        newCartItem.setProductPrice(product.getSpecialPrice());   // <-- yahi change (pehle getPrice() tha)

        // 4)save Cart Item

        cartItemRepository.save(newCartItem);
        product.setQuantity(product.getQuantity());

        cart.setTotalprice(cart.getTotalprice() + (product.getSpecialPrice() * quantity));
        cartRepository.save(cart);

        CartDTO cartDTO = modelMapper.map(cart, CartDTO.class);

        List<CartItem> cartItemList = cart.getCartItemList();

        Stream<ProductDTO> productDTOStream = cartItemList.stream().map(item ->
                {
                    ProductDTO map = modelMapper.map(item.getProduct(), ProductDTO.class);
                    map.setQuantity(item.getQuantity());
                    return map;
                }
        );

        cartDTO.setProducts(productDTOStream.toList());

        //5) Return updated cart
        return cartDTO;

    }

    @Override
    public List<CartDTO> getAllCarts() {
        List<Cart> cartlist=cartRepository.findAll();
        if(cartlist.size()==0)
        {
            throw new APIException("No Cart Exist");
        }
        List<CartDTO> cartDTOList=cartlist.stream()
                .map(cart->{
                    CartDTO cartDTO=modelMapper.map(cart,CartDTO.class);


                     List<ProductDTO> products=cart.getCartItemList().stream()
                             .map(cartItem-> {
                                ProductDTO productDTO= modelMapper.map(cartItem.getProduct(), ProductDTO.class);
                                 productDTO.setQuantity(cartItem.getQuantity()); // set the quantity from cartitem
                                 return productDTO;
                             }).toList();
                     


                     cartDTO.setProducts(products);
                     return cartDTO;
                }
                ).collect(Collectors.toList());

        return cartDTOList;
    }



    @Override
    public CartDTO getCart(String emailId, Long cartId) {
        Cart cart=cartRepository.findCartByEmailAndCartId(emailId,cartId);
        if(cart==null)
        {
            throw new ResourceNotFoundException("Cart","cartId",cartId);
        }
        CartDTO cartDTO=modelMapper.map(cart,CartDTO.class);
        cart.getCartItemList().forEach(e->e.getProduct().setQuantity(e.getQuantity()));
        List<ProductDTO> products=cart.getCartItemList().stream()
                .map(p->modelMapper.map(p.getProduct(),ProductDTO.class))
                .toList();
        cartDTO.setProducts(products);
        return cartDTO;
    }



    @Transactional
    @Override
    public CartDTO updateProductQuantityInCart(Long productId, Integer quantity)
    {
       // check cart is exist or not
        String emailId=authUtil.loggedInEmail();
        Cart userCart=cartRepository.findCartByEmail(emailId);
        Long cartId=userCart.getCartId();
        Cart cart=cartRepository.findById(cartId)
                .orElseThrow(()->new ResourceNotFoundException("Cart","cartId",cartId));

        Product product =productRepository.findById(productId)
                .orElseThrow(()->new ResourceNotFoundException("Product","productId",productId));

        if(product.getQuantity()==0)
        {
            throw new APIException(product.getProductName()+ " is not available");
        }
        if(product.getQuantity()<quantity)
        {
            throw new APIException("Please, make an order of the "+product.getProductName()
                    +" less than or eqaul to yhe qantity "+product.getQuantity()+" .");
        }
        CartItem cartItem=cartItemRepository.findCartItemByProductIdAndCartId(cartId,productId);

        if(cartItem==null)
        {
            throw new APIException("Product "+product.getProductName()+" Not available in the Cart ");
        }

        // calculate new Quantity
        int newQuantity=cartItem.getQuantity()+quantity;

        // Validation to prevent negative quantities
        if(newQuantity<0)
        {
            throw new APIException("The resulting quantity cannot be negative !!!");
        }
        if(newQuantity==0)
        {
            deleteProductFromCart(cartId,productId);

        }
        else {

            cartItem.setProductPrice(product.getSpecialPrice());
            cartItem.setQuantity(cartItem.getQuantity() + quantity);
            cartItem.setDiscount(product.getDiscount());
            cart.setTotalprice(cart.getTotalprice() + (cartItem.getProductPrice() * quantity));
            cartRepository.save(cart);
        }
        CartItem  updatedItem=cartItemRepository.save(cartItem);
        if(updatedItem.getQuantity()==0)
        {
            cartItemRepository.deleteById(updatedItem.getCartItemId());
        }
        CartDTO cartDTO=modelMapper.map(cart,CartDTO.class);
        List<CartItem> cartItemList=cart.getCartItemList();

        Stream<ProductDTO> productStream=cartItemList.stream()
                .map(item->{
                    ProductDTO productDTO=modelMapper.map(item.getProduct(),ProductDTO.class);
                    productDTO.setQuantity(item.getQuantity());
                    return productDTO;
                });
        cartDTO.setProducts(productStream.toList());
        return cartDTO;
    }



    @Transactional
    @Override
    public String deleteProductFromCart(Long cartId, Long productId) {

       Cart cart=cartRepository.findById(cartId)
               .orElseThrow(()->new ResourceNotFoundException("Cart","cartId",cartId));
       CartItem cartItem=cartItemRepository.findCartItemByProductIdAndCartId(cartId,productId);
       if(cartItem==null)
       {
           throw new ResourceNotFoundException("Product","productId",productId);
       }
       cart.setTotalprice(cart.getTotalprice()-(cartItem.getProductPrice()*cartItem.getQuantity()));
       cartItemRepository.deleteCartItemByProductIdAndCartId(cartId,productId);
        return "Product "+cartItem.getProduct().getProductName()+" removed from the cart !!!";
    }

    @Override
    public void updateProductInCarts(Long cartId, Long productId) {

        Cart cart=cartRepository.findById(cartId)
                .orElseThrow(()->new ResourceNotFoundException("Cart","cartId",cartId));

        Product product =productRepository.findById(productId)
                .orElseThrow(()->new ResourceNotFoundException("Product","productId",productId));

        CartItem cartItem=cartItemRepository.findCartItemByProductIdAndCartId(cartId,productId);
        if(cartItem==null)
        {
            throw new APIException("Product "+product.getProductName()+" not available in the cart !!!");
        }

        // total cart price when product is deleted
        // 1000-100*2=800
        double cartPrice=cart.getTotalprice()-(cartItem.getProductPrice()*cartItem.getQuantity());


        // new Product price =200
        cartItem.setProductPrice(product.getSpecialPrice());

        // add product price of n quantity
        // 800 + 2*200 = 1200
        cart.setTotalprice(cartPrice+(cartItem.getProductPrice()*cartItem.getQuantity()));

        cartItem=cartItemRepository.save(cartItem);
   }

    @Transactional
    @Override
    public String createOrUpdateCartWithItems(List<CartItemDTO> cartItems) {

        // validate pehle, DB me kuch delete karne se pehle
        if (cartItems == null || cartItems.isEmpty()) {
            throw new APIException("Cart items cannot be empty");
        }
        for (CartItemDTO cartItemDTO : cartItems) {
            if (cartItemDTO.getProductId() == null) {
                throw new APIException("Each cart item must include productId");
            }
            if (cartItemDTO.getQuantity() == null || cartItemDTO.getQuantity() <= 0) {
                throw new APIException("Quantity must be greater than 0");
            }
        }

        String emailId = authUtil.loggedInEmail();

        Cart existingCart = cartRepository.findCartByEmail(emailId);
        if (existingCart == null) {
            existingCart = new Cart();
            existingCart.setTotalprice(0.00);
            existingCart.setUser(authUtil.loggedInUser());
            existingCart = cartRepository.save(existingCart);
        } else {
            cartItemRepository.deleteAllByCartId(existingCart.getCartId());
        }

        double totalPrice = 0.00;
        for (CartItemDTO cartItemDTO : cartItems) {
            Long productId = cartItemDTO.getProductId();   // yahan change kiya
            Integer quantity = cartItemDTO.getQuantity();

            Product product = productRepository.findById(productId)
                    .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

            totalPrice += product.getSpecialPrice() * quantity;

            CartItem cartItem = new CartItem();
            cartItem.setProduct(product);
            cartItem.setCart(existingCart);
            cartItem.setQuantity(quantity);
            cartItem.setProductPrice(product.getSpecialPrice());
            cartItem.setDiscount(product.getDiscount());
            cartItemRepository.save(cartItem);
        }

        existingCart.setTotalprice(totalPrice);
        cartRepository.save(existingCart);
        return "Cart Created/updated with the new items successfully!!!";
    }
}
