package phukienxemay.inventory;

import java.util.List;

import org.salespointframework.core.DataInitializer;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import phukienxemay.catalog.AccessoryCatalog;

@Component
@Order(40)
class InitialStockDataInitializer implements DataInitializer {

	private final InventoryService inventory;
	private final AccessoryCatalog accessories;

	InitialStockDataInitializer(InventoryService inventory, AccessoryCatalog accessories) {
		this.inventory = inventory;
		this.accessories = accessories;
	}

	@Override
	@Transactional
	public void initialize() {

		if (!inventory.findImports().isEmpty()) {
			return;
		}

		var sampleCodes = List.of("HELMET-001", "GLOVE-001", "LOCK-001", "PHONE-001");
		if (sampleCodes.stream().anyMatch(code -> accessories.findByCodeIgnoreCase(code).isEmpty())) {
			return;
		}

		add("HELMET-001", 15);
		add("GLOVE-001", 10);
		add("LOCK-001", 5);
		add("PHONE-001", 8);
	}

	private void add(String code, int quantity) {
		var accessory = accessories.findByCodeIgnoreCase(code).orElseThrow();
		inventory.importStock(accessory.getCode(), quantity, "manager");
	}
}
