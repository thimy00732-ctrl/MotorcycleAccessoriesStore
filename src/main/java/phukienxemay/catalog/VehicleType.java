package phukienxemay.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import org.springframework.util.Assert;

@Entity
@Table(name = "VEHICLE_TYPE", uniqueConstraints = {
		@UniqueConstraint(name = "uk_vehicle_type_code", columnNames = "code"),
		@UniqueConstraint(name = "uk_vehicle_type_name", columnNames = "name") })
public class VehicleType {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 32)
	private String code;

	@Column(nullable = false, length = 100)
	private String name;

	@SuppressWarnings("unused")
	private VehicleType() {}

	public VehicleType(String code, String name) {

		Assert.hasText(code, "Vehicle type code must not be blank");
		Assert.hasText(name, "Vehicle type name must not be blank");
		this.code = code.trim().toUpperCase(java.util.Locale.ROOT);
		this.name = name.trim();
	}

	public Long getId() {
		return id;
	}

	public String getCode() {
		return code;
	}

	public String getName() {
		return name;
	}

	@Override
	public String toString() {
		return name;
	}
}
