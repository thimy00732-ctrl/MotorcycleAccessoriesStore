package phukienxemay.warranty;

import java.util.HashSet;
import java.util.Set;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.order.OrderEvents.OrderCompleted;
import org.salespointframework.time.BusinessTime;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.util.Assert;

import phukienxemay.catalog.Accessory;
import phukienxemay.catalog.AccessoryCatalog;

@Component
class WarrantyRecordListener {

	private final AccessoryCatalog accessories;
	private final WarrantyRecordRepository records;
	private final BusinessTime businessTime;

	WarrantyRecordListener(AccessoryCatalog accessories, WarrantyRecordRepository records, BusinessTime businessTime) {
		this.accessories = accessories;
		this.records = records;
		this.businessTime = businessTime;
	}

	@TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
	@Transactional
	void on(OrderCompleted event) {

		var order = event.getOrder();
		if (!order.isCompleted()) {
			return;
		}
		Assert.notNull(order.getId(), "Completed order must have an identifier");
		var orderId = order.getId().toString();
		var startDate = businessTime.getTime().toLocalDate();
		Set<ProductIdentifier> processedProducts = new HashSet<>();

		order.getOrderLines().forEach(line -> {
			var productId = line.getProductIdentifier();
			if (!processedProducts.add(productId)) {
				return;
			}

			var accessory = accessories.findById(productId)
					.orElseThrow(() -> new IllegalStateException("Không tìm thấy phụ kiện đã bán: " + productId));
			var productIdValue = productId.toString();
			if (!records.existsByOrderIdAndProductId(orderId, productIdValue)) {
				records.save(new WarrantyRecord(orderId, productIdValue, accessory.getCode(), accessory.getName(),
						accessory.getWarrantyMonths(), startDate));
			}
		});
	}
}
