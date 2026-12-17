package com.ecommerce.project.service;

import com.ecommerce.project.payload.ProductDTO;
import com.ecommerce.project.payload.ProductResponse;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface ProductService {


    ProductDTO addProduct(ProductDTO productDTO, Long categoryId);

    ProductDTO addProductBySeller(ProductDTO productDTO, Long categoryId);

    ProductDTO updateProductSeller(Long productId, ProductDTO productDTO);
    ProductDTO updateProductImageSeller(Long productId, MultipartFile image) throws IOException;


    ProductResponse getAllProducts(Integer pageNumber, Integer pageSize, String sortBy, String by, String keyword, String category);
    ProductResponse searchByCategory( Long categoryId,Integer pageNumber, Integer pageSize, String sortBy, String sortOrder);
    ProductResponse searchProductBykeyword(String keyword, Integer pageNumber, Integer pageSize, String sortBy, String sortOrder);

    ProductDTO updateProduct(Long productId, ProductDTO productDTO);

    ProductDTO deleteProduct(Long productId);

    ProductDTO deleteProductSeller(Long productId);

    ProductDTO updateProductImage(Long productId, MultipartFile image) throws IOException;

    ProductResponse getAllProductsForAdmin(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder);

    ProductResponse getAllProductsForSeller(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder);
}
