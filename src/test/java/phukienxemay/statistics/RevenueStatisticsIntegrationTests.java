package phukienxemay.statistics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.salespointframework.order.Order;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.order.OrderStatus;
import org.salespointframework.payment.Cash;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import phukienxemay.sale.PaymentMethodType;
import phukienxemay.sale.SaleOrder;
import phukienxemay.sale.SaleOrderRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RevenueStatisticsIntegrationTests {

	@Autowired RevenueStatisticsService statistics;
	@Autowired OrderManagement<Order> orders;
	@Autowired UserAccountManagement userAccounts;
	@Autowired SaleOrderRepository saleOrders;
	@Autowired MockMvc mvc;

	@Test
	void dailyRevenueSumsOnlyCompletedOrdersAndExcludesOpenPaidAndCanceled() throws Exception {
		createSale(OrderStatus.COMPLETED, LocalDateTime.of(2035, 4, 10, 8, 0), "100000");
		createSale(OrderStatus.COMPLETED, LocalDateTime.of(2035, 4, 10, 17, 30), "250000");
		createSale(OrderStatus.COMPLETED, LocalDateTime.of(2035, 4, 11, 9, 0), "50000");
		createSale(OrderStatus.OPEN, LocalDateTime.of(2035, 4, 10, 10, 0), "900000");
		createSale(OrderStatus.PAID, LocalDateTime.of(2035, 4, 10, 11, 0), "800000");
		createSale(OrderStatus.CANCELED, LocalDateTime.of(2035, 4, 10, 12, 0), "700000");

		var revenue = statistics.findRevenue(RevenuePeriod.DAY);

		assertThat(revenue).containsExactly(
				new RevenueEntry("11/04/2035", new BigDecimal("50000")),
				new RevenueEntry("10/04/2035", new BigDecimal("350000")));
	}

	@Test
	void monthlyRevenueGroupsCompletedOrdersByMonth() throws Exception {
		createSale(OrderStatus.COMPLETED, LocalDateTime.of(2035, 4, 1, 0, 0), "100000");
		createSale(OrderStatus.COMPLETED, LocalDateTime.of(2035, 4, 30, 23, 59), "250000");
		createSale(OrderStatus.COMPLETED, LocalDateTime.of(2035, 5, 1, 0, 0), "50000");
		createSale(OrderStatus.CANCELED, LocalDateTime.of(2035, 4, 15, 12, 0), "700000");

		var revenue = statistics.findRevenue(RevenuePeriod.MONTH);

		assertThat(revenue).containsExactly(
				new RevenueEntry("05/2035", new BigDecimal("50000")),
				new RevenueEntry("04/2035", new BigDecimal("350000")));
	}

	@Test
	@WithMockUser(roles = "MANAGER")
	void managerCanOpenRevenueReport() throws Exception {
		mvc.perform(get("/statistics/revenue").param("period", "MONTH"))
				.andExpect(status().isOk())
				.andExpect(view().name("statistics/revenue"));
	}

	@Test
	@WithMockUser(roles = "SALES_STAFF")
	void salesStaffCannotOpenRevenueReport() throws Exception {
		mvc.perform(get("/statistics/revenue")).andExpect(status().isForbidden());
	}

	private SaleOrder createSale(OrderStatus status, LocalDateTime soldAt, String total) throws Exception {
		var manager = userAccounts.findByUsername("manager").orElseThrow();
		var order = new Order(manager.getId(), Cash.CASH);
		ReflectionTestUtils.setField(order, "orderStatus", status);
		order = orders.save(order);

		var constructor = SaleOrder.class.getDeclaredConstructor(String.class, String.class, LocalDateTime.class,
				BigDecimal.class, PaymentMethodType.class);
		constructor.setAccessible(true);
		var saleOrder = constructor.newInstance(order.getId().toString(), "manager", soldAt,
				new BigDecimal(total), PaymentMethodType.CASH);
		return saleOrders.save(saleOrder);
	}
}
