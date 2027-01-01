package phukienxemay.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import jakarta.persistence.EntityManager;
import phukienxemay.catalog.AccessoryCatalog;

@SpringBootTest
class StockImportRollbackIntegrationTests {

	@Autowired InventoryService inventoryService;
	@Autowired UniqueInventory<UniqueInventoryItem> inventory;
	@Autowired AccessoryCatalog accessories;
	@Autowired EntityManager entityManager;
	@Autowired StockImportRepository stockImports;
	@MockitoSpyBean StockImportRepository imports;

	@Test
	void importPersistenceFailureRollsBackStockIncreaseAndSlip() {
		var accessory = accessories.findByCodeIgnoreCase("HELMET-001").orElseThrow();
		var quantityBefore = inventory.findByProduct(accessory).orElseThrow().getQuantity();
		var importCountBefore = stockImports.count();
		doThrow(new IllegalStateException("forced receipt persistence failure"))
				.when(imports).saveAll(any(Iterable.class));

		assertThatThrownBy(() -> inventoryService.importStock(
				List.of(new StockImportItem(accessory.getCode(), 3)), "manager"))
				.isInstanceOf(IllegalStateException.class)
				.hasMessage("forced receipt persistence failure");

		entityManager.clear();
		assertThat(inventory.findByProduct(accessory).orElseThrow().getQuantity()).isEqualTo(quantityBefore);
		assertThat(stockImports.count()).isEqualTo(importCountBefore);
	}
}
