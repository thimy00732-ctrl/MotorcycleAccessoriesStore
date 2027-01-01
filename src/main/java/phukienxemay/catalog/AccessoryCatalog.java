package phukienxemay.catalog;

import java.util.Optional;

import org.salespointframework.catalog.Catalog;

public interface AccessoryCatalog extends Catalog<Accessory> {

	Optional<Accessory> findByCodeIgnoreCase(String code);
}
