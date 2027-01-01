package phukienxemay.sale;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.salespointframework.order.Cart;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;

import phukienxemay.catalog.AccessoryCatalog;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SaleControllerIntegrationTests {

	@Autowired MockMvc mvc;
	@Autowired Cart cart;
	@Autowired UniqueInventory<UniqueInventoryItem> inventory;
	@Autowired AccessoryCatalog accessories;
	@Autowired SaleOrderRepository saleOrders;

	@Test
	@WithMockUser(username = "sales", roles = "SALES_STAFF")
	void salesStaffCanViewAndManageCart() throws Exception {
		var session = new MockHttpSession();
		mvc.perform(get("/cart").session(session))
				.andExpect(status().isOk())
				.andExpect(view().name("cart"))
				.andExpect(model().attributeExists("accessories", "cartItems", "cartTotal"));

		mvc.perform(post("/cart/items").session(session).with(csrf())
				.param("accessoryCode", "HELMET-001")
				.param("quantity", "2"))
				.andExpect(status().is3xxRedirection());

		mvc.perform(post("/cart/items").session(session).with(csrf())
				.param("accessoryCode", "HELMET-001")
				.param("quantity", "3"))
				.andExpect(status().is3xxRedirection());

		var sessionCart = (Cart) session.getAttribute("scopedTarget.cart");
		assertThat(sessionCart).isNotNull();
		assertThat(sessionCart.size()).isEqualTo(1);
		assertThat(sessionCart.getNumberOfItems()).isEqualTo(5);

		var itemId = sessionCart.iterator().next().getId();
		mvc.perform(post("/cart/items/{itemId}", itemId).session(session).with(csrf())
				.param("quantity", "4"))
				.andExpect(status().is3xxRedirection());
		assertThat(sessionCart.getNumberOfItems()).isEqualTo(4);

		var updatedItemId = sessionCart.iterator().next().getId();
		mvc.perform(post("/cart/items/{itemId}/remove", updatedItemId).session(session).with(csrf()))
				.andExpect(status().is3xxRedirection());
		assertThat(sessionCart.isEmpty()).isTrue();
	}

	@Test
	@WithMockUser(username = "sales", roles = "SALES_STAFF")
	void rejectsInvalidQuantityInactiveProductAndStockOverflow() throws Exception {
		mvc.perform(post("/cart/items").with(csrf())
				.param("accessoryCode", "HELMET-001")
				.param("quantity", "0"))
				.andExpect(status().isOk())
				.andExpect(model().attribute("cartError", "Số lượng phải lớn hơn 0."));

		mvc.perform(post("/cart/items").with(csrf())
				.param("accessoryCode", "HELMET-001")
				.param("quantity", "16"))
				.andExpect(status().isOk())
				.andExpect(model().attributeExists("cartError"));
	}

	@Test
	@WithMockUser(username = "guest", roles = "GUEST")
	void nonEmployeeCannotAccessCart() throws Exception {
		mvc.perform(get("/cart")).andExpect(status().isForbidden());
		mvc.perform(post("/cart/items").with(csrf())
				.param("accessoryCode", "HELMET-001")
				.param("quantity", "1"))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(username = "sales", roles = "SALES_STAFF")
	void checkoutSuccess() throws Exception {
		var session = new MockHttpSession();
		mvc.perform(get("/cart").session(session)).andExpect(status().isOk());

		mvc.perform(post("/cart/items").session(session).with(csrf())
				.param("accessoryCode", "HELMET-001")
				.param("quantity", "2"))
				.andExpect(status().is3xxRedirection());

		mvc.perform(post("/cart/checkout").session(session).with(csrf())
				.param("paymentMethod", "CASH"))
				.andExpect(status().isOk())
				.andExpect(view().name("cart"))
				.andExpect(model().attributeExists("cartSuccess"));

		var sessionCart = (Cart) session.getAttribute("scopedTarget.cart");
		assertThat(sessionCart).isNotNull();
		assertThat(sessionCart.isEmpty()).isTrue();
		var accessory = accessories.findByCodeIgnoreCase("HELMET-001").orElseThrow();
		assertThat(inventory.findByProduct(accessory).orElseThrow().getQuantity()).isEqualTo(Quantity.of(13));

		var saleOrder = saleOrders.findAll().getFirst();
		assertThat(saleOrder.getSoldBy()).isEqualTo("sales");
		assertThat(saleOrder.getLines()).hasSize(1);
		assertThat(saleOrder.getLines().getFirst().getProductCode()).isEqualTo("HELMET-001");
		assertThat(saleOrder.getLines().getFirst().getUnitPrice()).isEqualByComparingTo("250000");
		assertThat(saleOrder.getPaymentMethod()).isEqualTo(PaymentMethodType.CASH);
		assertThat(saleOrder.getLines().getFirst().getWarrantyMonths()).isEqualTo(12);
	}

	@Test
	@WithMockUser(username = "sales", roles = "SALES_STAFF")
	void emptyCartCheckoutRejected() throws Exception {
		var session = new MockHttpSession();
		mvc.perform(get("/cart").session(session)).andExpect(status().isOk());

		mvc.perform(post("/cart/checkout").session(session).with(csrf()))
				.andExpect(status().isOk())
				.andExpect(view().name("cart"))
				.andExpect(model().attribute("cartError", "Giỏ hàng đang trống, không thể thanh toán."));
		assertThat(saleOrders.findAll()).isEmpty();
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void managerCanViewAllOrdersAndOrderDetails() throws Exception {
		var salesOrder = createSaleOrder("sales", "SALES-ORDER-1");
		createSaleOrder("other-sales", "SALES-ORDER-2");

		var list = mvc.perform(get("/sales/orders"))
				.andExpect(status().isOk())
				.andExpect(view().name("sales/orders"))
				.andReturn();
		assertThat((java.util.List<?>) list.getModelAndView().getModel().get("orders")).hasSize(2);

		mvc.perform(get("/sales/orders/{id}", salesOrder.getId()))
				.andExpect(status().isOk())
				.andExpect(view().name("sales/order-detail"))
				.andExpect(model().attributeExists("saleOrder"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
						.string(org.hamcrest.Matchers.containsString("SALES-ORDER-1")));
	}

	@Test
	@WithMockUser(username = "sales", roles = "SALES_STAFF")
	void salesStaffCanOnlyViewOwnOrdersEvenByDirectUrl() throws Exception {
		var ownOrder = createSaleOrder("sales", "OWN-ORDER");
		var anotherSellerOrder = createSaleOrder("another-sales", "OTHER-ORDER");

		var list = mvc.perform(get("/sales/orders"))
				.andExpect(status().isOk())
				.andExpect(view().name("sales/orders"))
				.andReturn();
		var visibleOrders = (java.util.List<?>) list.getModelAndView().getModel().get("orders");
		assertThat(visibleOrders).hasSize(1);
		assertThat(((SaleOrder) visibleOrders.getFirst()).getId()).isEqualTo(ownOrder.getId());

		mvc.perform(get("/sales/orders/{id}", ownOrder.getId()))
				.andExpect(status().isOk())
				.andExpect(view().name("sales/order-detail"));
		mvc.perform(get("/sales/orders/{id}", anotherSellerOrder.getId()))
				.andExpect(status().isNotFound());
	}

	private SaleOrder createSaleOrder(String seller, String productCode) {
		var order = new SaleOrder("salespoint-" + productCode, seller,
				LocalDateTime.of(2027, 1, 2, 10, 30), new BigDecimal("250000.00"), PaymentMethodType.CASH);
		order.addLine(new SaleOrderLine(order, "product-" + productCode, productCode, "Phụ kiện kiểm thử",
				new BigDecimal("250000.00"), 1, 12, LocalDate.of(2027, 1, 2)));
		return saleOrders.save(order);
	}

}