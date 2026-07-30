package ptithcm.inventoryservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import ptithcm.inventoryservice.dto.request.DecreaseStockRequestDto;
import ptithcm.inventoryservice.entity.Product;
import ptithcm.inventoryservice.service.IInventoryService;
import ptithcm.inventoryservice.service.impl.InventoryServiceImpl;
import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {
    private final IInventoryService inventoryService;
    private final ObjectMapper objectMapper;
    @GetMapping("/test")
    public String test(){
        return "Hello from Inventory";
    }


    @GetMapping("/{id}")
    public String  getProduct(
            @PathVariable("id") Long productId){
        Product product = inventoryService.getProductById(productId);
        String res = objectMapper.writeValueAsString(product);

        return res;
    }

    @PostMapping()
    public String decreaseStock(
            @RequestBody @Valid DecreaseStockRequestDto dto){
        Boolean check = inventoryService.decreaseStock(dto);
        String res = objectMapper.writeValueAsString(check);
        return res;
    }
}
