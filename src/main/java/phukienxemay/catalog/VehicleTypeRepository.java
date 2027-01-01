package phukienxemay.catalog;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

interface VehicleTypeRepository extends JpaRepository<VehicleType, Long> {

	Optional<VehicleType> findByCode(String code);
}
