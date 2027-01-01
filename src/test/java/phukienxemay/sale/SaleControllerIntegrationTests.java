package phukienxemay.sale;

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

}