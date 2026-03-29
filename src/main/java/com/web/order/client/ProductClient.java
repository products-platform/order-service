package com.web.order.client;

import com.product.dtos.ProductResponse;
import com.product.dtos.order.ProductRequestItem;
import com.product.dtos.product.ProductResponseDTO;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

import java.util.List;
import java.util.Set;

@HttpExchange("/products")//http://product-service//products/3
public interface ProductClient {

    @PostMapping("/batch")
    List<ProductResponseDTO> getProducts(@RequestBody List<ProductRequestItem> items);

    @GetExchange("/{id}")
    ProductResponse getProduct(@PathVariable Long id);

    @PostExchange("/bulk")
    List<ProductResponse> getProducts(
            @RequestBody Set<Long> ids);
}
