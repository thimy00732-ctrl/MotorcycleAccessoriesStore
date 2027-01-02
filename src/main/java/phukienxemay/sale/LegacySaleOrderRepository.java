package phukienxemay.sale;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LegacySaleOrderRepository extends JpaRepository<LegacySaleOrder, Long> {

	List<LegacySaleOrder> findAllByOrderBySoldAtDesc();

	List<LegacySaleOrder> findAllBySoldByOrderBySoldAtDesc(String soldBy);

	Optional<LegacySaleOrder> findByIdAndSoldBy(Long id, String soldBy);
}
