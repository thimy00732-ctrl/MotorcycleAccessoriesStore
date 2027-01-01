package phukienxemay.inventory;

import java.util.List;

import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.springframework.data.util.Streamable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import phukienxemay.catalog.Accessory;
import phukienxemay.catalog.AccessoryCatalog;

@Service
@Transactional
public class InventoryService {

	private final UniqueInventory<UniqueInventoryItem> inventory;
	private final StockImportRepository imports;
	private final AccessoryCatalog accessories;
	private final BusinessTime businessTime;

	InventoryService(UniqueInventory<UniqueInventoryItem> inventory, StockImportRepository imports,
			AccessoryCatalog accessories, BusinessTime businessTime) {
		this.inventory = inventory;
		this.imports = imports;
		this.accessories = accessories;
		this.businessTime = businessTime;
	}

	@Transactional(readOnly = true)
	public Streamable<UniqueInventoryItem> findStock() {
		return inventory.findAll();
	}

	@Transactional(readOnly = true)
	public List<StockImport> findImports() {
		return imports.findAllByOrderByImportedAtDesc();
	}

	@Transactional(readOnly = true)
	public Streamable<Accessory> findAccessories() {
		return accessories.findAll();
	}

	public StockImport importStock(String accessoryCode, int quantity, String importedBy) {

		Assert.isTrue(quantity > 0, "Import quantity must be greater than zero");
		Assert.hasText(importedBy, "Importer must not be blank");

		var accessory = accessories.findByCodeIgnoreCase(accessoryCode.trim())
				.orElseThrow(() -> new UnknownAccessoryCodeException(accessoryCode));
		var inventoryItem = inventory.findByProduct(accessory)
				.orElseGet(() -> inventory.save(new UniqueInventoryItem(accessory, Quantity.of(0))));

		inventory.save(inventoryItem.increaseQuantity(Quantity.of(quantity)));
		return imports.save(new StockImport(accessory, quantity, businessTime.getTime(), importedBy));
	}

}
