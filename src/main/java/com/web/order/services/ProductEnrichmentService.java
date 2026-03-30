package com.web.order.services;

import com.product.dtos.order.ProductRequestItem;
import com.product.dtos.product.ProductResponseDTO;
import com.web.order.wrapper.ProductClientWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductEnrichmentService {

    private final ProductClientWrapper productClientWrapper;

    public List<ProductResponseDTO> getProductsByProductAndVariant(List<ProductRequestItem> productRequests) {
        return productClientWrapper.getProductsByProductAndVariant(productRequests);
    }
}
