package phukienxemay.statistics;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.salespointframework.order.Order;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.order.OrderStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import phukienxemay.sale.SaleOrderRepository;

@Service
@Transactional(readOnly = true)
public class RevenueStatisticsService {

	private final OrderManagement<Order> orders;
	private final SaleOrderRepository saleOrders;

	RevenueStatisticsService(OrderManagement<Order> orders, SaleOrderRepository saleOrders) {
		this.orders = orders;
		this.saleOrders = saleOrders;
	}

	public List<RevenueEntry> findRevenue(RevenuePeriod period) {
		var completedSalespointOrderIds = new HashSet<String>();
		orders.findBy(OrderStatus.COMPLETED).forEach(order -> completedSalespointOrderIds.add(order.getId().toString()));

		Map<String, BigDecimal> revenueByPeriod = new TreeMap<>(java.util.Comparator.reverseOrder());
		for (var saleOrder : saleOrders.findAllByOrderBySoldAtDesc()) {
			if (!completedSalespointOrderIds.contains(saleOrder.getSalespointOrderId())) {
				continue;
			}
			var key = period.key(saleOrder.getSoldAt());
			revenueByPeriod.merge(key, saleOrder.getTotal(), BigDecimal::add);
		}

		var result = new ArrayList<RevenueEntry>(revenueByPeriod.size());
		for (var entry : revenueByPeriod.entrySet()) {
			result.add(new RevenueEntry(period.display(entry.getKey()), entry.getValue()));
		}
		return List.copyOf(result);
	}
}
