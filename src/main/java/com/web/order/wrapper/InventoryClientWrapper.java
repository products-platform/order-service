package com.web.order.wrapper;

import com.product.dtos.InventoryRequest;
import com.web.order.client.InventoryClient;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryClientWrapper {

    private final InventoryClient inventoryClient;

    @CircuitBreaker(name = "inventoryService", fallbackMethod = "reserveStockInventoryFailure")
    public void reserveStock(List<InventoryRequest> inventoryRequests) {
        inventoryClient.reserveStock(inventoryRequests);
    }

    public void reserveStockInventoryFailure(List<InventoryRequest> inventoryRequests, Throwable ex) {
        log.error("Customer service is DOWN. Circuit breaker triggered.", ex);
        throw new RuntimeException("Product service unavailable. Try later.");
    }

    public void releaseStock(List<InventoryRequest> inventoryRequests) {
        inventoryClient.releaseStock(inventoryRequests);
    }
}
