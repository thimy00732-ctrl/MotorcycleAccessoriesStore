package phukienxemay.catalog;

import java.math.BigDecimal;
import java.util.Set;

import org.salespointframework.core.DataInitializer;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(30)
class AccessoryDataInitializer implements DataInitializer {

	private final AccessoryService accessories;
	private final VehicleTypeRepository vehicleTypes;
	private final UniqueInventory<UniqueInventoryItem> inventory;

	AccessoryDataInitializer(AccessoryService accessories, VehicleTypeRepository vehicleTypes,
			UniqueInventory<UniqueInventoryItem> inventory) {
		this.accessories = accessories;
		this.vehicleTypes = vehicleTypes;
		this.inventory = inventory;
	}

	@Override
	@Transactional
	public void initialize() {

		if (accessories.search("", null).iterator().hasNext()) {
			return;
		}

		addAccessory("HELMET-001", "Mũ bảo hiểm nửa đầu", "Asia", AccessoryType.HELMET,
				new BigDecimal("250000"), 12, "SCOOTER", 15);
		addAccessory("GLOVE-001", "Găng tay chống nắng", "Givi", AccessoryType.GLOVES,
				new BigDecimal("120000"), 3, "UNDERBONE", 10);
		addAccessory("LOCK-001", "Khóa đĩa chống trộm", "Zin", AccessoryType.LOCK,
				new BigDecimal("350000"), 6, "MANUAL_CLUTCH", 5);
		addAccessory("PHONE-001", "Giá đỡ điện thoại", "Motowolf", AccessoryType.DECORATION,
				new BigDecimal("180000"), 0, null, 8);
	}

	private void addAccessory(String code, String name, String brand, AccessoryType type, BigDecimal price,
			int warrantyMonths, String vehicleCode, int initialQuantity) {

		var form = new AccessoryForm();
		form.setCode(code);
		form.setName(name);
		form.setBrand(brand);
		form.setAccessoryType(type);
		form.setPrice(price);
		form.setWarrantyMonths(warrantyMonths);
		form.setShared(vehicleCode == null);
		form.setActive(true);
		form.setStockWarningThreshold(initialQuantity > 8 ? 5 : 2);
		if (vehicleCode != null) {
			form.setVehicleTypeIds(Set.of(vehicleTypes.findByCode(vehicleCode).orElseThrow().getId()));
		}

		var accessory = accessories.create(form);
		var inventoryItem = inventory.findByProduct(accessory).orElseThrow();
		inventory.save(inventoryItem.increaseQuantity(Quantity.of(initialQuantity)));
	}
}
