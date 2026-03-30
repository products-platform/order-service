package com.web.order.controls;

import com.product.dtos.User;
import com.product.dtos.order.CreateOrderRequest;
import com.product.dtos.order.OrderResponse;
import com.product.util.JsonUtil;
import com.web.order.services.MyService;
import com.web.order.services.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
@Tag(name = "Order APIs", description = "Operations related to Order management")
public class OrderRestController {

    private static final Logger logger = LoggerFactory.getLogger(OrderRestController.class);

    private final OrderService orderService;
    private final MyService myService;

    private static int counter = 0;

    @Operation(
            summary = "Create a new order",
            description = "Creates a new order based on the provided order request."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Order successfully created",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = OrderResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @PostMapping
    public ResponseEntity<OrderResponse> createNewOrder(
            @Validated @RequestBody CreateOrderRequest request) {
        logger.info("Received request to create new order: {}", request);

        OrderResponse response = orderService.createNewOrder(request);

        logger.info("Order created successfully with id: {}", response.orderId());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
            summary = "Test retry endpoint",
            description = "Simulates failures for first 2 attempts to test retry mechanisms."
    )
    @GetMapping("/test-retry")
    public ResponseEntity<String> testRetry() {

        counter++;

        logger.warn("testRetry attempt number: {}", counter);

        if (counter < 3) {
            logger.error("Simulated failure for retry testing");
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Temporary failure");
        }

        logger.info("Retry test succeeded on attempt {}", counter);

        return ResponseEntity.ok("Success on attempt " + counter);
    }

    @Operation(
            summary = "Slow response endpoint",
            description = "Simulates slow response to test timeout handling."
    )
    @GetMapping("/slow")
    public ResponseEntity<String> slowResponse() throws InterruptedException {

        logger.warn("Slow endpoint triggered, simulating delay");

        TimeUnit.SECONDS.sleep(6);

        logger.info("Slow response returned successfully");

        return ResponseEntity.ok("Response after delay");
    }

    @Operation(
            summary = "Common test endpoint",
            description = "Demonstrates JSON serialization and deserialization."
    )
    @GetMapping("/common")
    public String helloWorld() {

        logger.info("Executing JSON utility test");

        User userDto = new User("Haridu", 18);

        String jsonData = JsonUtil.toJson(userDto);
        logger.debug("Serialized JSON: {}", jsonData);

        userDto = JsonUtil.fromJson(jsonData, User.class);
        logger.debug("Deserialized object: {}", userDto);

        String prettyJson = JsonUtil.toPrettyJson(userDto);
        logger.debug("Pretty JSON: {}", prettyJson);

        logger.info("JSON utility execution completed");

        return "Hello World";
    }
}
