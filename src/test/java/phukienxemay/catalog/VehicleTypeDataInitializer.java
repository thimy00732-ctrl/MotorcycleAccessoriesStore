package phukienxemay.catalog;

import java.util.List;

import org.salespointframework.core.DataInitializer;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(20)
class VehicleTypeDataInitializer implements DataInitializer {

	private final VehicleTypeRepository vehicleTypes;

	VehicleTypeDataInitializer(VehicleTypeRepository vehicleTypes) {
		this.vehicleTypes = vehicleTypes;
	}

	@Override
	@Transactional
	public void initialize() {
		List.of(
				new VehicleType("SCOOTER", "Xe tay ga"),
				new VehicleType("UNDERBONE", "Xe số"),
				new VehicleType("MANUAL_CLUTCH", "Xe côn tay"),
				new VehicleType("ELECTRIC", "Xe máy điện"))
				.forEach(type -> vehicleTypes.findByCode(type.getCode()).orElseGet(() -> vehicleTypes.save(type)));
	}
}
