package phukienxemay.inventory;

import org.salespointframework.core.DataInitializer;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(39)
class LegacyStockImportDataInitializer implements DataInitializer {

	private final StockImportRepository imports;

	LegacyStockImportDataInitializer(StockImportRepository imports) {
		this.imports = imports;
	}

	@Override
	@Transactional
	public void initialize() {
		var legacyImports = imports.findAllByImportCodeIsNull();
		legacyImports.forEach(importLine -> importLine.assignImportCode(StockImport.newImportCode()));
		imports.saveAll(legacyImports);
	}
}
