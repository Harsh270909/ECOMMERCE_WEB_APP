package com.ecommerce.project.service;


import com.ecommerce.project.expceptions.APIException;
import com.ecommerce.project.expceptions.ResourceNotFoundException;
import com.ecommerce.project.model.Cart;
import com.ecommerce.project.model.Category;
import com.ecommerce.project.model.Product;
import com.ecommerce.project.model.User;
import com.ecommerce.project.payload.CartDTO;
import com.ecommerce.project.payload.ProductDTO;
import com.ecommerce.project.payload.ProductResponse;
import com.ecommerce.project.repositories.CartRepository;
import com.ecommerce.project.repositories.CategoryRepository;
import com.ecommerce.project.repositories.ProductRepository;
import com.ecommerce.project.util.AuthUtil.AuthUtil;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProductServiceImpl implements ProductService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private FileService fileService;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private CartService cartService;

    @Value("${project.image}")
    private String path;

    @Value("${image.base.url}")
    private String imageBaseUrl;


    @Autowired
    private AuthUtil authUtil;

    @Transactional
    public ProductDTO addProduct(ProductDTO productDTO, Long categoryId) {


        Category category = categoryRepository.findById(categoryId).
                orElseThrow(() -> new ResourceNotFoundException("Category", "categoryId", categoryId));

        boolean isProductNotPersent = true;
        List<Product> products = category.getProducts();

        for (int i = 0; i < products.size(); i++) {
            if (products.get(i).getProductName().equals(productDTO.getProductName())) {
                isProductNotPersent = false;
                break;
            }
        }
        if (isProductNotPersent) {

            Product product = modelMapper.map(productDTO, Product.class);
            product.setImage("default_image");
            product.setCategory(category);
            product.setUser(authUtil.loggedInUser());

            System.out.println("Price = " + product.getPrice());
            System.out.println("Discount = " + product.getDiscount());

            double specialPrice = product.getPrice()
                    - (product.getDiscount() * 0.01) * product.getPrice();

            System.out.println("Special Price = " + specialPrice);

            product.setSpecialPrice(specialPrice);

            Product savedProduct = productRepository.save(product);

            ProductDTO savedproductDTO = modelMapper.map(savedProduct, ProductDTO.class);

            return savedproductDTO;
        } else {
            throw new APIException("Product already exist !!!");
        }

    }




    @Transactional
    public ProductDTO addProductBySeller(ProductDTO productDTO, Long categoryId) {


        Category category = categoryRepository.findById(categoryId).
                orElseThrow(() -> new ResourceNotFoundException("Category", "categoryId", categoryId));

        boolean isProductNotPersent = true;
        List<Product> products = category.getProducts();

        for (int i = 0; i < products.size(); i++) {
            if (products.get(i).getProductName().equals(productDTO.getProductName())) {
                isProductNotPersent = false;
                break;
            }
        }
        if (isProductNotPersent) {

            Product product = modelMapper.map(productDTO, Product.class);
            product.setImage("default_image");
            product.setCategory(category);
            product.setUser(authUtil.loggedInUser());

            System.out.println("Price = " + product.getPrice());
            System.out.println("Discount = " + product.getDiscount());

            double specialPrice = product.getPrice()
                    - (product.getDiscount() * 0.01) * product.getPrice();

            System.out.println("Special Price = " + specialPrice);

            product.setSpecialPrice(specialPrice);

            Product savedProduct = productRepository.save(product);

            ProductDTO savedproductDTO = modelMapper.map(savedProduct, ProductDTO.class);

            return savedproductDTO;
        } else {
            throw new APIException("Product already exist !!!");
        }

    }


    @Override
    public ProductResponse getAllProducts(Integer pageNumber, Integer pageSize, String sortBy
            , String sortOrder, String keyword, String category) {

        Sort sortByAndOrder = sortOrder.equalsIgnoreCase("asc") ?
                Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageDetails = PageRequest.of(pageNumber, pageSize, sortByAndOrder);

        Specification<Product> spec = Specification.unrestricted();

        if(keyword!=null && !keyword.isEmpty())
        {
            spec=spec.and((root,query,criteriaBuilder)->
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("productName")),"%"+keyword.toLowerCase()+"%")
            );
        }
        if(category!=null && !category.isEmpty())
        {
            spec=spec.and((root,query,criteriaBuilder)->
                    criteriaBuilder.like(root.get("category").get("categoryName"),category)
            );
        }
        {

        }
        Page<Product> productPage = productRepository.findAll(spec,pageDetails);


        List<Product> products = productPage.getContent();


        List<ProductDTO> productDTOS = products.stream()
                .map(product -> {
                    ProductDTO productDTO =  modelMapper.map(product, ProductDTO.class);
                    productDTO.setImage(constructImageUrl(product.getImage()));
                    return productDTO;
                }).toList();


        ProductResponse productResponse = new ProductResponse();

        productResponse.setContent(productDTOS);

        productResponse.setPageNumber(productPage.getNumber());
        productResponse.setPageSize(productPage.getSize());
        productResponse.setTotalElements(productPage.getTotalElements());
        productResponse.setTotalPages(productPage.getTotalPages());
        productResponse.setLastPage(productPage.isLast());


        return productResponse;
    }

    // convert image into url
    private String constructImageUrl(String imageName)
    {
        return imageBaseUrl.endsWith("/")? imageName+imageName : imageBaseUrl +"/"+imageName;
    }

    @Override
    public ProductResponse searchByCategory(Long categoryId, Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "categoryId", categoryId));
        Sort sortByAndOrder = sortOrder.equalsIgnoreCase("asc") ?
                Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();

        Pageable pageDetails = PageRequest.of(pageNumber, pageSize, sortByAndOrder);
        Page<Product> productPage = productRepository.findByCategoryOrderByPriceAsc(category, pageDetails);


        List<Product> products = productPage.getContent();
        if (products.size() == 0) {
            throw new APIException(category.getCategoryName() + " category does not have products");
        }


        List<ProductDTO> productDTOS = products.stream().
                map(product -> modelMapper.map(product, ProductDTO.class)).toList();

        ProductResponse productResponse = new ProductResponse();
        productResponse.setContent(productDTOS);

        productResponse.setPageNumber(productPage.getNumber());
        productResponse.setPageSize(productPage.getSize());
        productResponse.setTotalElements(productPage.getTotalElements());
        productResponse.setTotalPages(productPage.getTotalPages());
        productResponse.setLastPage(productPage.isLast());

        return productResponse;
    }


    @Override
    public ProductResponse searchProductBykeyword(String keyword, Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {

        Sort sortByAndOrder = sortOrder.equalsIgnoreCase("asc") ?
                Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();

        Pageable pageDetails = PageRequest.of(pageNumber, pageSize, sortByAndOrder);
        Page<Product> productPage = productRepository.findByProductNameLikeIgnoreCase('%' + keyword + '%', pageDetails);


        List<Product> products = productPage.getContent();

        if (products.size() == 0) {
            throw new APIException("Product not Found with keyword : " + keyword);
        }

        List<ProductDTO> productDTOS = products.stream()
                .map(product -> modelMapper.map(product, ProductDTO.class))
                .toList();

        ProductResponse productResponse = new ProductResponse();
        productResponse.setContent(productDTOS);

        productResponse.setPageNumber(productPage.getNumber());
        productResponse.setPageSize(productPage.getSize());
        productResponse.setTotalElements(productPage.getTotalElements());
        productResponse.setTotalPages(productPage.getTotalPages());
        productResponse.setLastPage(productPage.isLast());
        return productResponse;
    }

    @Override
    public ProductDTO updateProduct(Long productId, ProductDTO productDTO) {

        // get existing product
        Product productFromDb = productRepository.findById(productId).
                orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

        // map request productDTO to product
        Product product = modelMapper.map(productDTO, Product.class);

        // update product info with the one in request body
        productFromDb.setProductName(product.getProductName());
        productFromDb.setPrice(product.getPrice());
        productFromDb.setDescription(product.getDescription());
        productFromDb.setQuantity(product.getQuantity());
        productFromDb.setDiscount(product.getDiscount());
        double newSpecialprice = product.getPrice() - (product.getPrice() * product.getDiscount() * 0.01);
        productFromDb.setSpecialPrice(newSpecialprice);

        // save product in repository
        Product savedProduct = productRepository.save(productFromDb);

        List<Cart> carts=cartRepository.findCartsByProductId(productId);

        List<CartDTO> cartDTOs=carts.stream().map(cart -> {
            CartDTO cartDTO=modelMapper.map(cart,CartDTO.class);
            List<ProductDTO> products=cart.getCartItemList().stream()
                    .map(p->modelMapper.map(p.getProduct(),ProductDTO.class))
                    .collect(Collectors.toList());

            cartDTO.setProducts(products);
            return cartDTO;
        }).toList();
        // cardto is a list of cart which need to be updated
        cartDTOs.forEach(cart->cartService.updateProductInCarts(cart.getCartId(),productId));
        // map savedproduct with productDTO
        ProductDTO savedproductDTO = modelMapper.map(savedProduct, ProductDTO.class);

        return savedproductDTO;

    }

    @Override
    public ProductDTO deleteProduct(Long productId) {

        Product product = productRepository.findById(productId).
                orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

        List<Cart> carts=cartRepository.findCartsByProductId(productId);

        carts.forEach(cart -> cartService.deleteProductFromCart(cart.getCartId(), productId));

        productRepository.delete(product);

        ProductDTO productDTO = modelMapper.map(product, ProductDTO.class);
        return productDTO;
    }

    @Override
    public ProductDTO deleteProductSeller(Long productId) {

        Product product = productRepository.findById(productId).
                orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

        List<Cart> carts=cartRepository.findCartsByProductId(productId);

        carts.forEach(cart -> cartService.deleteProductFromCart(cart.getCartId(), productId));

        productRepository.delete(product);

        ProductDTO productDTO = modelMapper.map(product, ProductDTO.class);
        return productDTO;
    }


    @Override
    public ProductDTO updateProductImage(Long productId, MultipartFile image) throws IOException {
        // get product from DB
        Product productFromDb = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));
        // Upload image to server(/image folder)
        // get the file name of uploadedimage

        String fileName = fileService.uploadImage(path, image);

        // updating the new file to the product
        productFromDb.setImage(fileName);
        // save the upadted product
        Product updatedProduct = productRepository.save(productFromDb);
        // return DTO after mapping product to DTO
        ProductDTO productDTO = modelMapper.map(updatedProduct, ProductDTO.class);

        return productDTO;
    }

    @Override
    public ProductResponse getAllProductsForAdmin(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {
        Sort sortByAndOrder = sortOrder.equalsIgnoreCase("asc") ?
                Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageDetails = PageRequest.of(pageNumber, pageSize, sortByAndOrder);
        Page<Product> productPage = productRepository.findAll(pageDetails);


        List<Product> products = productPage.getContent();


        List<ProductDTO> productDTOS = products.stream()
                .map(product -> {
                    ProductDTO productDTO =  modelMapper.map(product, ProductDTO.class);
                    productDTO.setImage(constructImageUrl(product.getImage()));
                    return productDTO;
                }).toList();


        ProductResponse productResponse = new ProductResponse();

        productResponse.setContent(productDTOS);

        productResponse.setPageNumber(productPage.getNumber());
        productResponse.setPageSize(productPage.getSize());
        productResponse.setTotalElements(productPage.getTotalElements());
        productResponse.setTotalPages(productPage.getTotalPages());
        productResponse.setLastPage(productPage.isLast());


        return productResponse;
    }

    @Override
    public ProductResponse getAllProductsForSeller(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {
        Sort sortByAndOrder = sortOrder.equalsIgnoreCase("asc") ?
                Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageDetails = PageRequest.of(pageNumber, pageSize, sortByAndOrder);

        User user=authUtil.loggedInUser();

        Page<Product> productPage = productRepository.findByUser(user,pageDetails);


        List<Product> products = productPage.getContent();


        List<ProductDTO> productDTOS = products.stream()
                .map(product -> {
                    ProductDTO productDTO =  modelMapper.map(product, ProductDTO.class);
                    productDTO.setImage(constructImageUrl(product.getImage()));
                    return productDTO;
                }).toList();


        ProductResponse productResponse = new ProductResponse();

        productResponse.setContent(productDTOS);

        productResponse.setPageNumber(productPage.getNumber());
        productResponse.setPageSize(productPage.getSize());
        productResponse.setTotalElements(productPage.getTotalElements());
        productResponse.setTotalPages(productPage.getTotalPages());
        productResponse.setLastPage(productPage.isLast());


        return productResponse;
    }

    @Override
    public ProductDTO updateProductSeller(Long productId, ProductDTO productDTO) {

        Product productFromDb = productRepository.findById(productId).
                orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

        // seller sirf apna product edit kar sake
        if (!productFromDb.getUser().getUserId().equals(authUtil.loggedInUser().getUserId())) {
            throw new APIException("You can only update your own products");
        }

        Product product = modelMapper.map(productDTO, Product.class);

        productFromDb.setProductName(product.getProductName());
        productFromDb.setPrice(product.getPrice());
        productFromDb.setDescription(product.getDescription());
        productFromDb.setQuantity(product.getQuantity());
        productFromDb.setDiscount(product.getDiscount());
        double newSpecialprice = product.getPrice() - (product.getPrice() * product.getDiscount() * 0.01);
        productFromDb.setSpecialPrice(newSpecialprice);

        Product savedProduct = productRepository.save(productFromDb);

        List<Cart> carts = cartRepository.findCartsByProductId(productId);

        List<CartDTO> cartDTOs = carts.stream().map(cart -> {
            CartDTO cartDTO = modelMapper.map(cart, CartDTO.class);
            List<ProductDTO> products = cart.getCartItemList().stream()
                    .map(p -> modelMapper.map(p.getProduct(), ProductDTO.class))
                    .collect(Collectors.toList());

            cartDTO.setProducts(products);
            return cartDTO;
        }).toList();
        cartDTOs.forEach(cart -> cartService.updateProductInCarts(cart.getCartId(), productId));

        return modelMapper.map(savedProduct, ProductDTO.class);
    }

    @Override
    public ProductDTO updateProductImageSeller(Long productId, MultipartFile image) throws IOException {
        Product productFromDb = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

        // seller sirf apne product ki image badal sake
        if (!productFromDb.getUser().getUserId().equals(authUtil.loggedInUser().getUserId())) {
            throw new APIException("You can only update your own products");
        }

        String fileName = fileService.uploadImage(path, image);
        productFromDb.setImage(fileName);
        Product updatedProduct = productRepository.save(productFromDb);

        return modelMapper.map(updatedProduct, ProductDTO.class);
    }


}
