package ptithcm.orderservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.function.EntityResponse;
import ptithcm.orderservice.dto.request.ProductOrderRequestDto;
import ptithcm.orderservice.dto.response.ApiResponse;
import ptithcm.orderservice.dto.response.OrderResponse;
import ptithcm.orderservice.service.IOrderService;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {
    private final IOrderService orderService;

    @GetMapping("/test")
    public String test(){
        return "Hello from Order";
    }

    @PostMapping
    public ResponseEntity<?> createOrder(
            @Valid @RequestBody ProductOrderRequestDto dto
            ){
        OrderResponse orderResponse = orderService.createOrder(dto);

        ApiResponse<OrderResponse> apiResponse = ApiResponse.<OrderResponse>builder()
                .data(orderResponse)
                .message("Tạo mới đơn hàng thành công")
                .success(true)
                .build();

        return ResponseEntity.ok(apiResponse);
    }

}
