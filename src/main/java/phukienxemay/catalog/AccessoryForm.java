package phukienxemay.catalog;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Set;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.validation.Errors;

public class AccessoryForm {

	@NotBlank
	private String code;

	@NotBlank
	private String name;

	@NotBlank
	private String brand;

	@NotNull
	private AccessoryType accessoryType;

	@NotNull
	@DecimalMin(value = "0.00", inclusive = false)
	private BigDecimal price;

	@Min(0)
	private int warrantyMonths;

	private Set<Long> vehicleTypeIds = new LinkedHashSet<>();
	private boolean shared;
	private boolean active = true;

	@Min(0)
	private int stockWarningThreshold;

	public void validate(Errors errors) {
		if (!shared && (vehicleTypeIds == null || vehicleTypeIds.isEmpty())) {
			errors.rejectValue("vehicleTypeIds", "accessory.vehicleTypes.required");
		}
	}

	public String getCode() {
		return code;
	}

	public void setCode(String code) {
		this.code = code;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getBrand() {
		return brand;
	}

	public void setBrand(String brand) {
		this.brand = brand;
	}

	public AccessoryType getAccessoryType() {
		return accessoryType;
	}

	public void setAccessoryType(AccessoryType accessoryType) {
		this.accessoryType = accessoryType;
	}

	public BigDecimal getPrice() {
		return price;
	}

	public void setPrice(BigDecimal price) {
		this.price = price;
	}

	public int getWarrantyMonths() {
		return warrantyMonths;
	}

	public void setWarrantyMonths(int warrantyMonths) {
		this.warrantyMonths = warrantyMonths;
	}

	public Set<Long> getVehicleTypeIds() {
		return vehicleTypeIds;
	}

	public void setVehicleTypeIds(Set<Long> vehicleTypeIds) {
		this.vehicleTypeIds = vehicleTypeIds == null ? new LinkedHashSet<>() : new LinkedHashSet<>(vehicleTypeIds);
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
		this.stockWarningThreshold = stockWarningThreshold;
	}
}
