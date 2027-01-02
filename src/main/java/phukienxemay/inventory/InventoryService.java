package phukienxemay.inventory;

import java.math.BigDecimal;
import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashMap;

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
	public List<UniqueInventoryItem> findLowStock() {
		return inventory.findAll().filter(item -> item.getProduct() instanceof Accessory accessory
				&& item.getQuantity().getAmount()
						.compareTo(BigDecimal.valueOf(accessory.getStockWarningThreshold())) <= 0)
				.toList();
	}

	@Transactional(readOnly = true)
	public Accessory findAccessoryByCode(String code) {
		Assert.hasText(code, "Accessory code must not be blank");
		return accessories.findByCodeIgnoreCase(code.trim())
				.orElseThrow(() -> new UnknownAccessoryCodeException(code));
	}

	@Transactional(readOnly = true)
	public int findStockQuantity(Accessory accessory) {
		return inventory.findByProduct(accessory)
				.map(item -> item.getQuantity().getAmount().intValueExact())
				.orElse(0);
	}

	public void adjustStock(String accessoryCode, int newQuantity) {

		Assert.isTrue(newQuantity >= 0, "Stock quantity must not be negative");
		var accessory = findAccessoryByCode(accessoryCode);
		var item = inventory.findByProduct(accessory)
				.orElseGet(() -> new UniqueInventoryItem(accessory, Quantity.of(0)));
		var targetQuantity = Quantity.of(newQuantity);
		var currentQuantity = item.getQuantity();

		if (targetQuantity.isGreaterThan(currentQuantity)) {
			item.increaseQuantity(targetQuantity.subtract(currentQuantity));
		} else if (currentQuantity.isGreaterThan(targetQuantity)) {
			item.decreaseQuantity(currentQuantity.subtract(targetQuantity));
		}

		inventory.save(item);
	}

	@Transactional(readOnly = true)
	public List<StockImport> findImports() {
		return imports.findAllByOrderByImportedAtDesc();
	}

	@Transactional(readOnly = true)
	public List<StockImportSlip> findImportSlips() {
		var slips = new LinkedHashMap<String, List<StockImport>>();
		for (var line : imports.findAllByOrderByImportedAtDescIdDesc()) {
			slips.computeIfAbsent(line.getImportCode(), ignored -> new ArrayList<>()).add(line);
		}
		return slips.entrySet().stream().map(entry -> {
			var firstLine = entry.getValue().getFirst();
			return new StockImportSlip(entry.getKey(), firstLine.getImportedAt(), firstLine.getImportedBy(), entry.getValue());
		}).toList();
	}

	@Transactional(readOnly = true)
	public StockImportSlip findImportSlip(String importCode) {
		var lines = imports.findAllByImportCodeOrderByIdAsc(importCode);
		if (lines.isEmpty()) {
			throw new UnknownStockImportCodeException(importCode);
		}
		var firstLine = lines.getFirst();
		return new StockImportSlip(importCode, firstLine.getImportedAt(), firstLine.getImportedBy(), lines);
	}

	@Transactional(readOnly = true)
	public Streamable<Accessory> findAccessories() {
		return accessories.findAll();
	}

	public StockImport importStock(String accessoryCode, int quantity, String importedBy) {
		return importStock(List.of(new StockImportItem(accessoryCode, quantity)), importedBy).getFirst();
	}

	public List<StockImport> importStock(List<StockImportItem> items, String importedBy) {

		Assert.notEmpty(items, "An import slip must contain at least one item");
		Assert.hasText(importedBy, "Importer must not be blank");
		for (var item : items) {
			Assert.notNull(item, "Import line must not be null");
			Assert.hasText(item.accessoryCode(), "Accessory code must not be blank");
			Assert.notNull(item.quantity(), "Import quantity must not be null");
			Assert.isTrue(item.quantity() > 0, "Import quantity must be greater than zero");
			if (accessories.findByCodeIgnoreCase(item.accessoryCode().trim()).isEmpty()) {
				throw new UnknownAccessoryCodeException(item.accessoryCode());
			}
		}

		var importedAt = businessTime.getTime();
		var importCode = StockImport.newImportCode();
		var savedLines = new ArrayList<StockImport>();
		for (var item : items) {
			var accessory = accessories.findByCodeIgnoreCase(item.accessoryCode().trim()).orElseThrow();
			var inventoryItem = inventory.findByProduct(accessory)
					.orElseGet(() -> inventory.save(new UniqueInventoryItem(accessory, Quantity.of(0))));
			var updatedItem = inventory.save(inventoryItem.increaseQuantity(Quantity.of(item.quantity())));
			var stockAfterImport = updatedItem.getQuantity().getAmount();
			savedLines.add(new StockImport(accessory, item.quantity(), importedAt, importedBy, importCode,
					stockAfterImport));
		}
		return imports.saveAll(savedLines).stream().toList();
	}

}
