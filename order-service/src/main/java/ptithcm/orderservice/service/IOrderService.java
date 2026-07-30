package ptithcm.orderservice.service;

import ptithcm.orderservice.dto.request.ProductOrderRequestDto;
import ptithcm.orderservice.dto.response.OrderResponse;

public interface IOrderService {
    OrderResponse createOrder(ProductOrderRequestDto dto);
}
