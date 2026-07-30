package ptithcm.orderservice.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ptithcm.orderservice.client.InventoryClient;
import ptithcm.orderservice.dto.event.DecreaseStockRequestDto;
import ptithcm.orderservice.dto.event.ProductResponse;
import ptithcm.orderservice.dto.request.ProductOrderRequestDto;
import ptithcm.orderservice.dto.response.OrderResponse;
import ptithcm.orderservice.entity.Order;
import ptithcm.orderservice.exception.BadRequestException;
import ptithcm.orderservice.exception.ResourceNotFoundException;
import ptithcm.orderservice.repository.IOrderRepository;
import ptithcm.orderservice.service.IOrderService;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements IOrderService {
    private final IOrderRepository orderRepository;
    private final InventoryClient inventoryClient;
    private final ObjectMapper objectMapper;

    @Override
    public OrderResponse createOrder(ProductOrderRequestDto dto) {
        String eventResponse= inventoryClient.getProduct(dto.getProductId());

        ProductResponse productResponse = objectMapper.readValue(eventResponse, ProductResponse.class);

        if (productResponse == null)
            throw new ResourceNotFoundException("Không tìm thấy sản phẩm với ID: " + dto.getProductId());

        Boolean decreaseStockResponse = objectMapper.readValue(
                inventoryClient.decreaseStock(new DecreaseStockRequestDto(productResponse.getId(), dto.getQuantity())),
                Boolean.class);

        if (decreaseStockResponse == false)
            throw new  BadRequestException("Số lượng tồn kho không đủ để thực hiện");

        BigDecimal total = productResponse.getPrice().multiply(BigDecimal.valueOf(dto.getQuantity()));

        Order order = new Order();
        order.setProductId(productResponse.getId());
        order.setStatus("COMPLETED");
        order.setQuantity(dto.getQuantity());
        order.setTotalPrice(total);

        order = orderRepository.save(order);

        return OrderResponse.builder()
                .id(order.getId())
                .productName(productResponse.getProductName())
                .quantity(order.getQuantity())
                .status(order.getStatus())
                .totalPrice(total)
                .build();
    }
}
