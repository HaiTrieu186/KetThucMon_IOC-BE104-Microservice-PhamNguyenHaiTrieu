package ptithcm.inventoryservice.service;


import ptithcm.inventoryservice.dto.request.DecreaseStockRequestDto;
import ptithcm.inventoryservice.dto.request.GetProductRequest;
import ptithcm.inventoryservice.entity.Product;

public interface IInventoryService {
    Boolean decreaseStock(DecreaseStockRequestDto dto);
    Product getProductById(Long id);
}
