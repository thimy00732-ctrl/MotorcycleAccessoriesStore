package phukienxemay.warranty;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface WarrantyRecordRepository extends JpaRepository<WarrantyRecord, Long> {

	boolean existsByOrderIdAndProductId(String orderId, String productId);

	List<WarrantyRecord> findAllByProductId(String productId);

	List<WarrantyRecord> findByProductCodeContainingIgnoreCaseOrProductNameContainingIgnoreCase(String productCode,
			String productName);
}
