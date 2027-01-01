package phukienxemay.catalog;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import javax.money.Monetary;

import org.javamoney.moneta.Money;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.springframework.data.util.Streamable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

@Service
@Transactional
public class AccessoryService {

	private static final String CURRENCY = "VND";

	private final AccessoryCatalog accessories;
	private final VehicleTypeRepository vehicleTypes;
	private final UniqueInventory<UniqueInventoryItem> inventory;

	AccessoryService(AccessoryCatalog accessories, VehicleTypeRepository vehicleTypes,
			UniqueInventory<UniqueInventoryItem> inventory) {

		Assert.notNull(accessories, "AccessoryCatalog must not be null");
		Assert.notNull(vehicleTypes, "VehicleTypeRepository must not be null");
		Assert.notNull(inventory, "UniqueInventory must not be null");
		this.accessories = accessories;
		this.vehicleTypes = vehicleTypes;
		this.inventory = inventory;
	}

	@Transactional(readOnly = true)
	public Streamable<Accessory> search(String keyword, Long vehicleTypeId) {

		var normalizedKeyword = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);

		return accessories.findAll().filter(accessory -> {
			var matchesKeyword = normalizedKeyword.isEmpty()
					|| accessory.getCode().toLowerCase(Locale.ROOT).contains(normalizedKeyword)
					|| accessory.getName().toLowerCase(Locale.ROOT).contains(normalizedKeyword);
			var matchesVehicleType = vehicleTypeId == null || accessory.isShared()
					|| accessory.getVehicleTypes().stream().anyMatch(type -> type.getId().equals(vehicleTypeId));
			return matchesKeyword && matchesVehicleType;
		});
	}

	@Transactional(readOnly = true)
	public Streamable<VehicleType> findVehicleTypes() {
		return Streamable.of(vehicleTypes.findAll());
	}

	@Transactional(readOnly = true)
	public Accessory findByCode(String code) {
		return accessories.findByCodeIgnoreCase(normalizeCode(code)).orElseThrow();
	}

	@Transactional(readOnly = true)
	public java.util.Optional<Accessory> findOptionalByCode(String code) {
		return accessories.findByCodeIgnoreCase(normalizeCode(code));
	}

	public Accessory create(AccessoryForm form) {

		var code = normalizeCode(form.getCode());
		ensureCodeAvailable(code, null);
		var accessory = new Accessory(code, form.getName(), toPrice(form), form.getBrand(), form.getAccessoryType(),
				form.getWarrantyMonths(), resolveVehicleTypes(form), form.isShared(), form.isActive(),
				form.getStockWarningThreshold());

		accessories.save(accessory);
		inventory.save(new UniqueInventoryItem(accessory, Quantity.of(0)));
		return accessory;
	}

	public Accessory update(String currentCode, AccessoryForm form) {

		var accessory = findByCode(currentCode);
		var code = normalizeCode(form.getCode());
		ensureCodeAvailable(code, accessory);
		accessory.update(code, form.getName(), toPrice(form), form.getBrand(), form.getAccessoryType(),
				form.getWarrantyMonths(), resolveVehicleTypes(form), form.isShared(), form.isActive(),
				form.getStockWarningThreshold());
		return accessories.save(accessory);
	}

	public Accessory stopSelling(String code) {

		var accessory = findByCode(code);
		accessory.stopSelling();
		return accessories.save(accessory);
	}

	public AccessoryForm toForm(Accessory accessory) {

		var form = new AccessoryForm();
		form.setCode(accessory.getCode());
		form.setName(accessory.getName());
		form.setBrand(accessory.getBrand());
		form.setAccessoryType(accessory.getAccessoryType());
		form.setPrice(accessory.getPrice().getNumber().numberValueExact(java.math.BigDecimal.class));
		form.setWarrantyMonths(accessory.getWarrantyMonths());
		form.setVehicleTypeIds(accessory.getVehicleTypes().stream().map(VehicleType::getId).collect(Collectors.toSet()));
		form.setShared(accessory.isShared());
		form.setActive(accessory.isActive());
		form.setStockWarningThreshold(accessory.getStockWarningThreshold());
		return form;
	}

	private void ensureCodeAvailable(String code, Accessory current) {

		accessories.findByCodeIgnoreCase(code).filter(existing -> current == null || !existing.equals(current))
				.ifPresent(existing -> {
					throw new DuplicateAccessoryCodeException(code);
				});
	}

	private Set<VehicleType> resolveVehicleTypes(AccessoryForm form) {

		if (form.isShared()) {
			return Set.of();
		}

		var selected = vehicleTypes.findAllById(form.getVehicleTypeIds());
		if (selected.size() != form.getVehicleTypeIds().size()) {
			throw new InvalidVehicleTypeSelectionException();
		}
		return Set.copyOf(selected);
	}

	private Money toPrice(AccessoryForm form) {
		return Money.of(form.getPrice(), Monetary.getCurrency(CURRENCY));
	}

	private String normalizeCode(String code) {
		Assert.hasText(code, "Accessory code must not be blank");
		return code.trim().toUpperCase(Locale.ROOT);
	}
}
