package ptithcm.orderservice.client;

import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import ptithcm.orderservice.dto.event.DecreaseStockRequestDto;

@FeignClient(name = "inventory-service",  path = "/api/inventory")
public interface InventoryClient {
    @GetMapping("/{id}")
    public String getProduct(@PathVariable("id") Long productId);

    @GetMapping()
    public String decreaseStock(@RequestBody @Valid DecreaseStockRequestDto dto);
}