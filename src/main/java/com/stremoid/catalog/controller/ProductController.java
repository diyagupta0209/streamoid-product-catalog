package com.streamoid.catalog.controller;

import com.streamoid.catalog.dto.UploadResult;
import com.streamoid.catalog.model.Product;
import com.streamoid.catalog.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

/**
 * REST Controller for the Product Catalog APIs.
 */
@RestController
public class ProductController {

    @Autowired
    private ProductService productService;

    // --- 1. CSV Upload & Storage ---
    // API: POST /upload
    @PostMapping("/upload")
    public ResponseEntity<UploadResult> uploadCsv(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return new ResponseEntity<>(new UploadResult(0, List.of("Please select a file to upload.")), HttpStatus.BAD_REQUEST);
        }
        // Basic MIME type check
        if (!file.getContentType().equalsIgnoreCase("text/csv") && !file.getOriginalFilename().toLowerCase().endsWith(".csv")) {
            return new ResponseEntity<>(new UploadResult(0, List.of("Invalid file type. Only CSV is allowed.")), HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        }

        UploadResult result = productService.processCsvUpload(file);
        return ResponseEntity.ok(result);
    }

    // --- 2. List Products (Paginated) ---
    // API: GET /products
    @GetMapping("/products")
    public ResponseEntity<List<Product>> listProducts(
            @RequestParam(defaultValue = "0") int page, // Default page is 0
            @RequestParam(defaultValue = "10") int limit) { // Default limit is 10

        Page<Product> productPage = productService.listProducts(page, limit);
        return ResponseEntity.ok(productPage.getContent());
    }

    // --- 3. Search Products (Filtered) ---
    // API: GET /products/search
    @GetMapping("/products/search")
    public ResponseEntity<List<Product>> searchProducts(
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) String color,
            @RequestParam(required = false) Optional<Double> minPrice,
            @RequestParam(required = false) Optional<Double> maxPrice) {

        List<Product> products = productService.searchProducts(brand, color, minPrice, maxPrice);
        return ResponseEntity.ok(products);
    }
}