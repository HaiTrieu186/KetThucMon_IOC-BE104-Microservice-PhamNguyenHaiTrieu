package ptithcm.inventoryservice.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class DecreaseStockRequestDto {
    @NotNull(message = "Không được để trống id sản phẩm")
    private Long productId;
    @NotNull(message = "Không được để trống số lượng mua")
    @Min(value = 1, message = "Số lượng phải lớn hơn 0")
    private Integer quantity;
}