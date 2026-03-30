package com.web.order.client;

import com.product.dtos.InventoryRequest;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

import java.util.List;

@HttpExchange("/inventory")
public interface InventoryClient {

    @PostExchange("reserve")
    String reserveStock(@RequestBody List<InventoryRequest> inventoryRequests);

    @PostExchange("release")
    String releaseStock(@RequestBody List<InventoryRequest> inventoryRequests);

    //@PostExchange("/reserve")
    //ReserveResponse reserveStock(@RequestBody ReserveRequest reserveRequest);
}
