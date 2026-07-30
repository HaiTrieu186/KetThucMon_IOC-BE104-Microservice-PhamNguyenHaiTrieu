package ptithcm.inventoryservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ptithcm.inventoryservice.entity.Product;

import java.util.Optional;

@Repository
public interface IInventoryRepository extends JpaRepository<Product, Long> {
    Optional<Product> getProductById(Long id);
}
