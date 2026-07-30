package ptithcm.inventoryservice.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class GetProductRequest {
    @NotNull(message = "Không được để trống id sản phẩm")
    private Long productId;
}