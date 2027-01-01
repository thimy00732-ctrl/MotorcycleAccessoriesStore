package phukienxemay.inventory;

import java.util.HashSet;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.OrderEvents.OrderCompleted;
import org.salespointframework.order.OrderLine;
import org.salespointframework.quantity.Quantity;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import phukienxemay.catalog.Accessory;
import phukienxemay.catalog.AccessoryCatalog;

@Component
class LowStockListener {

	private static final Logger LOG = LoggerFactory.getLogger(LowStockListener.class);

	private final AccessoryCatalog accessories;
	private final UniqueInventory<UniqueInventoryItem> inventory;

	LowStockListener(AccessoryCatalog accessories, UniqueInventory<UniqueInventoryItem> inventory) {
		this.accessories = accessories;
		this.inventory = inventory;
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	@Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
	void on(OrderCompleted event) {

		Set<ProductIdentifier> checkedProducts = new HashSet<>();
		for (OrderLine line : event.getOrder().getOrderLines()) {
			var productId = line.getProductIdentifier();
			if (!checkedProducts.add(productId)) {
				continue;
			}

			var accessory = accessories.findById(productId).orElse(null);
			if (accessory == null) {
				LOG.warn("Không thể kiểm tra tồn kho thấp: không tìm thấy phụ kiện cho sản phẩm {}", productId);
				continue;
			}

			var stock = inventory.findByProductIdentifier(productId).orElse(null);
			if (stock == null) {
				LOG.warn("Không thể kiểm tra tồn kho thấp: phụ kiện {} chưa có bản ghi tồn kho", accessory.getCode());
				continue;
			}

			var threshold = Quantity.of(accessory.getStockWarningThreshold());
			if (!stock.getQuantity().isGreaterThan(threshold)) {
				LOG.warn("Sắp hết hàng: mã={}, tên={}, tồn={}, ngưỡng={}", accessory.getCode(), accessory.getName(),
						stock.getQuantity(), threshold);
			}
		}
	}
}
