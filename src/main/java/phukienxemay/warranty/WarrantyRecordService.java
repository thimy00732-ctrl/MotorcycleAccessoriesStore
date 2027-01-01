package phukienxemay.warranty;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import phukienxemay.catalog.Accessory;
import phukienxemay.catalog.AccessoryService;

@Service
@Transactional(readOnly = true)
public class WarrantyRecordService {

	private final AccessoryService accessories;
	private final WarrantyRecordRepository records;

	WarrantyRecordService(AccessoryService accessories, WarrantyRecordRepository records) {
		this.accessories = accessories;
		this.records = records;
	}

	public List<WarrantyLookupResult> search(String keyword) {

		Assert.hasText(keyword, "Warranty search keyword must not be blank");
		var query = keyword.trim();
		var matchingAccessories = accessories.search(query, null).toList();
		var matchingRecords = new LinkedHashMap<Long, WarrantyRecord>();
		var results = new ArrayList<WarrantyLookupResult>();

		for (var record : records.findByProductCodeContainingIgnoreCaseOrProductNameContainingIgnoreCase(query, query)) {
			matchingRecords.put(record.getId(), record);
		}

		for (Accessory accessory : matchingAccessories) {
			var productRecords = records.findAllByProductId(accessory.getId().toString());
			if (productRecords.isEmpty()) {
				results.add(WarrantyLookupResult.withoutSale(accessory));
			} else {
				productRecords.forEach(record -> matchingRecords.put(record.getId(), record));
			}
		}

		matchingRecords.values().stream().map(WarrantyLookupResult::from).forEach(results::add);
		results.sort(Comparator.comparing(WarrantyLookupResult::getProductCode, String.CASE_INSENSITIVE_ORDER)
				.thenComparing(WarrantyLookupResult::getWarrantyStartDate,
						Comparator.nullsLast(Comparator.reverseOrder())));
		return List.copyOf(results);
	}
}
