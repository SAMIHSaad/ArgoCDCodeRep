package com.devops.orderservice.service;

import com.devops.orderservice.dto.ProductDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Optional;

@Component
public class ProductClient {

    private static final Logger log = LoggerFactory.getLogger(ProductClient.class);
    private final RestClient restClient;

    public ProductClient(@Value("${services.product-service.url:http://localhost:8081}") String productServiceUrl) {
        log.info("Configuring ProductClient with target base URL: {}", productServiceUrl);
        this.restClient = RestClient.builder()
                .baseUrl(productServiceUrl)
                .build();
    }

    public Optional<ProductDto> getProductById(Long productId) {
        try {
            ProductDto product = restClient.get()
                    .uri("/api/v1/products/{id}", productId)
                    .retrieve()
                    .body(ProductDto.class);
            return Optional.ofNullable(product);
        } catch (Exception ex) {
            log.warn("Failed to reach product-service at configured URL: {}", ex.getMessage());
            return Optional.empty();
        }
    }
}
