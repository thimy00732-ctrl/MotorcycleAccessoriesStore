package phukienxemay.catalog;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.salespointframework.catalog.Product;
import org.springframework.util.Assert;

import javax.money.MonetaryAmount;

@Entity
public class Accessory extends Product {

	@Column(nullable = false, unique = true, length = 48)
	@NotBlank
	private String code;

	@Column(nullable = false, length = 100)
	@NotBlank
	private String brand;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 32)
	@NotNull
	private AccessoryType accessoryType;

	@Column(nullable = false)
	@Min(0)
	private int warrantyMonths;

	@ManyToMany(fetch = FetchType.EAGER)
	@JoinTable(name = "ACCESSORY_VEHICLE_TYPE",
			joinColumns = @JoinColumn(name = "accessory_id"),
			inverseJoinColumns = @JoinColumn(name = "vehicle_type_id"))
	private Set<VehicleType> vehicleTypes = new LinkedHashSet<>();

	@Column(nullable = false)
	private boolean shared;

	@Column(nullable = false)
	private boolean active;

	@Column(nullable = false)
	@Min(0)
	private int stockWarningThreshold;

	@SuppressWarnings("unused")
	private Accessory() {}

	public Accessory(String code, String name, MonetaryAmount price, String brand, AccessoryType accessoryType,
			int warrantyMonths, Set<VehicleType> vehicleTypes, boolean shared, boolean active,
			int stockWarningThreshold) {

		super(name, requirePositivePrice(price));
		setCode(code);
		setBrand(brand);
		setAccessoryType(accessoryType);
		setWarrantyMonths(warrantyMonths);
		setShared(shared);
		setVehicleTypes(vehicleTypes);
		setActive(active);
		setStockWarningThreshold(stockWarningThreshold);
	}

	public void update(String code, String name, MonetaryAmount price, String brand, AccessoryType accessoryType,
			int warrantyMonths, Set<VehicleType> vehicleTypes, boolean shared, boolean active,
			int stockWarningThreshold) {

		setCode(code);
		setName(name);
		setPrice(price);
		setBrand(brand);
		setAccessoryType(accessoryType);
		setWarrantyMonths(warrantyMonths);
		setShared(shared);
		setVehicleTypes(vehicleTypes);
		setActive(active);
		setStockWarningThreshold(stockWarningThreshold);
	}

	public String getCode() {
		return code;
	}

	public void setCode(String code) {
		Assert.hasText(code, "Accessory code must not be blank");
		this.code = code.trim().toUpperCase(java.util.Locale.ROOT);
	}

	@Override
	public Accessory setPrice(MonetaryAmount price) {
		Assert.notNull(price, "Price must not be null");
		Assert.isTrue(price.isPositive(), "Price must be greater than zero");
		super.setPrice(price);
		return this;
	}

	public String getBrand() {
		return brand;
	}

	public void setBrand(String brand) {
		Assert.hasText(brand, "Brand must not be blank");
		this.brand = brand.trim();
	}

	public AccessoryType getAccessoryType() {
		return accessoryType;
	}

	public void setAccessoryType(AccessoryType accessoryType) {
		Assert.notNull(accessoryType, "Accessory type must not be null");
		this.accessoryType = accessoryType;
	}

	public int getWarrantyMonths() {
		return warrantyMonths;
	}

	public void setWarrantyMonths(int warrantyMonths) {
		Assert.isTrue(warrantyMonths >= 0, "Warranty must not be negative");
		this.warrantyMonths = warrantyMonths;
	}

	public Set<VehicleType> getVehicleTypes() {
		return Collections.unmodifiableSet(vehicleTypes);
	}

	public void setVehicleTypes(Set<VehicleType> vehicleTypes) {
		Assert.notNull(vehicleTypes, "Vehicle types must not be null");
		Assert.isTrue(shared || !vehicleTypes.isEmpty(), "Select vehicle types or mark the accessory as shared");
		this.vehicleTypes = new LinkedHashSet<>(vehicleTypes);
	}

	public boolean isShared() {
		return shared;
	}

	public void setShared(boolean shared) {
		this.shared = shared;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

	public int getStockWarningThreshold() {
		return stockWarningThreshold;
	}

	public void setStockWarningThreshold(int stockWarningThreshold) {
		Assert.isTrue(stockWarningThreshold >= 0, "Stock warning threshold must not be negative");
		this.stockWarningThreshold = stockWarningThreshold;
	}

	public void stopSelling() {
		this.active = false;
	}

	private static MonetaryAmount requirePositivePrice(MonetaryAmount price) {

		Assert.notNull(price, "Price must not be null");
		Assert.isTrue(price.isPositive(), "Price must be greater than zero");
		return price;
	}
}
