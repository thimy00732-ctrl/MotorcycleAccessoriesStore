package phukienxemay.sale;

import java.util.Optional;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SaleOrderRepository extends JpaRepository<SaleOrder, Long> {

	Optional<SaleOrder> findBySalespointOrderId(String salespointOrderId);

	List<SaleOrder> findAllByOrderBySoldAtDesc();

	List<SaleOrder> findAllBySoldByOrderBySoldAtDesc(String soldBy);

	Optional<SaleOrder> findByIdAndSoldBy(Long id, String soldBy);
}
