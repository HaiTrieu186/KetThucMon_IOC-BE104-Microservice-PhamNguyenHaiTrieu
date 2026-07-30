package ptithcm.orderservice.dto.response;

import lombok.*;

import java.math.BigDecimal;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class OrderResponse {
    private Long id;
    private String productName;
    private Integer quantity;
    private String status;
    private BigDecimal totalPrice;
}
