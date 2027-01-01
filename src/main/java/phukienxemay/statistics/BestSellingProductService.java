package phukienxemay.statistics;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.order.Order;
import org.salespointframework.order.OrderLine;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.order.OrderStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import phukienxemay.catalog.Accessory;
import phukienxemay.catalog.AccessoryCatalog;

@Service
@Transactional(readOnly = true)
public class BestSellingProductService {

	private final OrderManagement<Order> orders;
	private final AccessoryCatalog accessories;

	BestSellingProductService(OrderManagement<Order> orders, AccessoryCatalog accessories) {
		this.orders = orders;
		this.accessories = accessories;
	}

	public List<BestSellingProduct> findBestSelling() {

		Map<ProductIdentifier, SalesTotal> totalsByProduct = new HashMap<>();
		orders.findBy(OrderStatus.COMPLETED).forEach(order -> order.getOrderLines().forEach(line -> {
			var total = totalsByProduct.computeIfAbsent(line.getProductIdentifier(), ignored -> new SalesTotal(line));
			total.add(line);
		}));

		var products = new ArrayList<ProductSales>();
		totalsByProduct.forEach((productId, total) -> {
			Accessory accessory = accessories.findById(productId).orElse(null);
			var code = accessory == null ? productId.toString() : accessory.getCode();
			var name = accessory == null ? total.productName : accessory.getName();
			products.add(new ProductSales(code, name, total.quantitySold));
		});
		products.sort(Comparator.comparing(ProductSales::quantitySold, Comparator.reverseOrder())
				.thenComparing(ProductSales::productCode, String.CASE_INSENSITIVE_ORDER));

		var results = new ArrayList<BestSellingProduct>(products.size());
		int rank = 0;
		BigDecimal previousQuantity = null;
		for (int index = 0; index < products.size(); index++) {
			var product = products.get(index);
			if (previousQuantity == null || product.quantitySold.compareTo(previousQuantity) != 0) {
				rank = index + 1;
				previousQuantity = product.quantitySold;
			}
			results.add(new BestSellingProduct(product.productCode, product.productName, product.quantitySold, rank));
		}
		return List.copyOf(results);
	}

	private record ProductSales(String productCode, String productName, BigDecimal quantitySold) {}

	private static class SalesTotal {
		private final String productName;
		private BigDecimal quantitySold = BigDecimal.ZERO;

		private SalesTotal(OrderLine firstLine) {
			this.productName = firstLine.getProductName();
		}

		private void add(OrderLine line) {
			quantitySold = quantitySold.add(line.getQuantity().getAmount());
		}
	}
}
