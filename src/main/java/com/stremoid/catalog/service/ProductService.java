package com.streamoid.catalog.service;

import com.streamoid.catalog.dto.UploadResult;
import com.streamoid.catalog.model.Product;
import com.streamoid.catalog.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ProductService {

    @Autowired
    private ProductRepository productRepository;

    private static final String CSV_DELIMITER = ",";

    /**
     * Handles CSV file upload, parsing, validation, and storage.
     * @param file The uploaded MultipartFile.
     * @return UploadResult containing counts of stored and failed rows.
     */
    public UploadResult processCsvUpload(MultipartFile file) {
        List<Product> validProducts = new ArrayList<>();
        List<String> failedRows = new ArrayList<>();
        int storedCount = 0;

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null) {
                return new UploadResult(0, List.of("File is empty"));
            }

            // Map CSV headers to indices
            List<String> headers = Arrays.asList(headerLine.toLowerCase().split(CSV_DELIMITER));
            int skuIndex = headers.indexOf("sku");
            int nameIndex = headers.indexOf("name");
            int brandIndex = headers.indexOf("brand");
            int colorIndex = headers.indexOf("color");
            int sizeIndex = headers.indexOf("size");
            int mrpIndex = headers.indexOf("mrp");
            int priceIndex = headers.indexOf("price");
            int quantityIndex = headers.indexOf("quantity");

            String line;
            int rowNumber = 1; // Start after header

            while ((line = reader.readLine()) != null) {
                rowNumber++;
                // Split line, respecting the number of expected headers to avoid index issues on sparse data
                String[] fields = line.split(CSV_DELIMITER, headers.size());

                Optional<Product> product = validateAndParseRow(rowNumber, fields, skuIndex, nameIndex, brandIndex, colorIndex, sizeIndex, mrpIndex, priceIndex, quantityIndex);

                if (product.isPresent()) {
                    validProducts.add(product.get());
                } else {
                    failedRows.add(String.format("Row %d failed validation: %s", rowNumber, line));
                }
            }

            // Batch save valid products
            if (!validProducts.isEmpty()) {
                // Using saveAll performs better than saving one by one
                productRepository.saveAll(validProducts);
                storedCount = validProducts.size();
            }

        } catch (Exception e) {
            System.err.println("Error processing CSV upload: " + e.getMessage());
            e.printStackTrace();
            return new UploadResult(0, List.of("Processing error: " + e.getMessage()));
        }

        // Limit the number of failed rows returned in the response for cleaner output
        List<String> limitedFailedRows = failedRows.stream().limit(10).collect(Collectors.toList());
        if (failedRows.size() > 10) {
            limitedFailedRows.add(String.format("... and %d more rows failed validation.", failedRows.size() - 10));
        }

        return new UploadResult(storedCount, limitedFailedRows);
    }

    /**
     * Validates and parses a single row into a Product object, enforcing business rules.
     * @return Optional<Product> if validation passes, empty otherwise.
     */
    private Optional<Product> validateAndParseRow(int rowNumber, String[] fields,
                                                  int skuIndex, int nameIndex, int brandIndex,
                                                  int colorIndex, int sizeIndex, int mrpIndex,
                                                  int priceIndex, int quantityIndex) {

        // Helper to check if a field is present and non-empty
        java.util.function.Predicate<Integer> isRequiredFieldValid = index ->
                index >= 0 && fields.length > index && !fields[index].trim().isEmpty();

        // 1. Required field check (sku, name, brand, mrp, price)
        if (!isRequiredFieldValid.test(skuIndex) || !isRequiredFieldValid.test(nameIndex) ||
                !isRequiredFieldValid.test(brandIndex) || !isRequiredFieldValid.test(mrpIndex) ||
                !isRequiredFieldValid.test(priceIndex)) {
            return Optional.empty();
        }

        Product product = new Product();
        product.setSku(fields[skuIndex].trim());
        product.setName(fields[nameIndex].trim());
        product.setBrand(fields[brandIndex].trim());

        // Set optional fields
        product.setColor(colorIndex >= 0 && fields.length > colorIndex ? fields[colorIndex].trim() : "");
        product.setSize(sizeIndex >= 0 && fields.length > sizeIndex ? fields[sizeIndex].trim() : "");

        try {
            // 2. Numeric parsing with error handling
            double mrp = Double.parseDouble(fields[mrpIndex].trim());
            double price = Double.parseDouble(fields[priceIndex].trim());

            // Quantity defaults to 0 if empty/missing
            int quantity = isRequiredFieldValid.test(quantityIndex) ? Integer.parseInt(fields[quantityIndex].trim()) : 0;

            // 3. Business Validation Rules:
            if (price > mrp) {
                return Optional.empty(); // price must be <= mrp
            }
            if (quantity < 0) {
                return Optional.empty(); // quantity must be >= 0
            }

            product.setMrp(mrp);
            product.setPrice(price);
            product.setQuantity(quantity);

        } catch (NumberFormatException e) {
            // This catches errors if mrp, price, or quantity are not valid numbers
            return Optional.empty();
        }

        return Optional.of(product);
    }

    /**
     * Retrieves a paginated list of all products.
     */
    public Page<Product> listProducts(int page, int limit) {
        // Ensure limit is reasonable
        int pageSize = Math.min(limit, 100);
        Pageable pageable = PageRequest.of(page, pageSize);
        return productRepository.findAll(pageable);
    }

    /**
     * Searches and filters products based on provided criteria.
     */
    public List<Product> searchProducts(String brand, String color, Optional<Double> minPrice, Optional<Double> maxPrice) {
        double minP = minPrice.orElse(0.0);
        double maxP = maxPrice.orElse(Double.MAX_VALUE);

        // Conditional querying based on presence of parameters
        if (brand != null && color != null) {
            return productRepository.findByBrandIgnoreCaseAndColorIgnoreCaseAndPriceBetween(brand, color, minP, maxP);
        } else if (brand != null) {
            return productRepository.findByBrandIgnoreCaseAndPriceBetween(brand, minP, maxP);
        } else if (color != null) {
            return productRepository.findByColorIgnoreCaseAndPriceBetween(color, minP, maxP);
        } else {
            // Only price range or no filter
            return productRepository.findByPriceBetween(minP, maxP);
        }
    }
}