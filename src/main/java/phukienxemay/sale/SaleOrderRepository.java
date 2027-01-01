package phukienxemay.sale;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SaleOrderRepository extends JpaRepository<SaleOrder, Long> {

	Optional<SaleOrder> findBySalespointOrderId(String salespointOrderId);
}
