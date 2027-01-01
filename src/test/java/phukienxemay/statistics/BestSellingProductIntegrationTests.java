package phukienxemay.statistics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.salespointframework.order.Order;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.order.OrderStatus;
import org.salespointframework.payment.Cash;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import phukienxemay.catalog.Accessory;
import phukienxemay.catalog.AccessoryForm;
import phukienxemay.catalog.AccessoryService;
import phukienxemay.catalog.AccessoryType;

@SpringBootTest
@AutoConfigureMockMvc
class BestSellingProductIntegrationTests {

	@Autowired BestSellingProductService statistics;
	@Autowired AccessoryService accessories;
	@Autowired OrderManagement<Order> orders;
	@Autowired UserAccountManagement userAccounts;
	@Autowired MockMvc mvc;

	@Test
	void aggregatesCompletedOrderLinesAndSharesRankForTies() {

		var helmet = createAccessory("BEST-SELLER-HELMET");
		var gloves = createAccessory("BEST-SELLER-GLOVES");
		createOrder(OrderStatus.COMPLETED, helmet, 2, gloves, 1);
		createOrder(OrderStatus.COMPLETED, helmet, 3, gloves, 4);
		createOrder(OrderStatus.OPEN, helmet, 50, gloves, 50);

		var results = statistics.findBestSelling();

		assertThat(results).extracting(BestSellingProduct::getProductCode)
				.containsExactly("BEST-SELLER-GLOVES", "BEST-SELLER-HELMET");
		assertThat(results).extracting(BestSellingProduct::getQuantitySold)
				.containsExactly(new BigDecimal("5"), new BigDecimal("5"));
		assertThat(results).extracting(BestSellingProduct::getRank).containsExactly(1, 1);
	}

	@Test
	@WithMockUser(roles = "MANAGER")
	void managerCanOpenBestSellingReport() throws Exception {
		mvc.perform(get("/statistics/best-selling")).andExpect(status().isOk())
				.andExpect(view().name("statistics/best-selling"));
	}

	@Test
	@WithMockUser(roles = "SALES_STAFF")
	void salesStaffCannotOpenBestSellingReport() throws Exception {
		mvc.perform(get("/statistics/best-selling")).andExpect(status().isForbidden());
	}

	private Accessory createAccessory(String code) {
		var form = new AccessoryForm();
		form.setCode(code);
		form.setName("Phụ kiện " + code);
		form.setBrand("Thử nghiệm");
		form.setAccessoryType(AccessoryType.OTHER);
		form.setPrice(new BigDecimal("100000"));
		form.setWarrantyMonths(12);
		form.setShared(true);
		return accessories.create(form);
	}

	private void createOrder(OrderStatus orderStatus, Accessory first, int firstQuantity, Accessory second,
			int secondQuantity) {
		var user = userAccounts.findByUsername("manager").orElseThrow();
		var order = new Order(user.getId(), Cash.CASH);
		order.addOrderLine(first, Quantity.of(firstQuantity));
		order.addOrderLine(second, Quantity.of(secondQuantity));
		ReflectionTestUtils.setField(order, "orderStatus", orderStatus);
		orders.save(order);
	}
}
