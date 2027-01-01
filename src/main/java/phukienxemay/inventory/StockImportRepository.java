package phukienxemay.inventory;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface StockImportRepository extends JpaRepository<StockImport, Long> {

	List<StockImport> findAllByOrderByImportedAtDesc();

	List<StockImport> findAllByOrderByImportedAtDescIdDesc();

	List<StockImport> findAllByImportCodeOrderByIdAsc(String importCode);

	List<StockImport> findAllByImportCodeIsNull();
}
