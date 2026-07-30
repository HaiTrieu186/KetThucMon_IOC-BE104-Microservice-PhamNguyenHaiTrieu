package ptithcm.inventoryservice.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ptithcm.inventoryservice.dto.request.DecreaseStockRequestDto;
import ptithcm.inventoryservice.entity.Product;
import ptithcm.inventoryservice.repository.IInventoryRepository;
import ptithcm.inventoryservice.service.IInventoryService;

@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements IInventoryService {
    private final IInventoryRepository inventoryRepository;


    @Override
    public Boolean decreaseStock(DecreaseStockRequestDto dto) {
        Product p = inventoryRepository.getProductById(dto.getProductId()).orElse(null);

        if (p == null)
            return null;

        if (p.getQuantity()>=dto.getQuantity()){
            Integer newQuantity= p.getQuantity()- dto.getQuantity();

            p.setQuantity(newQuantity);
            inventoryRepository.save(p);
            return true;
        }

        return false;

    }

    @Override
    public Product getProductById(Long productId) {
        Product p = inventoryRepository.getProductById(productId).orElse(null);
        return p;
    }
}
