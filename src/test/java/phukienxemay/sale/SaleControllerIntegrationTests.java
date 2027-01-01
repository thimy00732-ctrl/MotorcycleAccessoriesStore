package phukienxemay.sale;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import javax.money.MonetaryAmount;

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
		assertThat(cartTotal(session)).isEqualByComparingTo("1250000");

		var itemId = sessionCart.iterator().next().getId();
		mvc.perform(post("/cart/items/{itemId}", itemId).session(session).with(csrf())
				.param("quantity", "4"))
				.andExpect(status().is3xxRedirection());
		assertThat(sessionCart.getNumberOfItems()).isEqualTo(4);
		assertThat(cartTotal(session)).isEqualByComparingTo("1000000");

		var updatedItemId = sessionCart.iterator().next().getId();
		mvc.perform(post("/cart/items/{itemId}/remove", updatedItemId).session(session).with(csrf()))
				.andExpect(status().is3xxRedirection());
		assertThat(sessionCart.isEmpty()).isTrue();
	}

	@Test
	@WithMockUser(username = "sales", roles = "SALES_STAFF")
	void rejectsInvalidQuantityInactiveProductAndStockOverflow() throws Exception {
		var session = new MockHttpSession();
		mvc.perform(get("/cart").session(session)).andExpect(status().isOk());
		var accessory = accessories.findByCodeIgnoreCase("HELMET-001").orElseThrow();
		var stockBefore = inventory.findByProduct(accessory).orElseThrow().getQuantity();

		mvc.perform(post("/cart/items").session(session).with(csrf())
				.param("accessoryCode", "HELMET-001")
				.param("quantity", "0"))
				.andExpect(status().isOk())
				.andExpect(model().attribute("cartError", "Số lượng phải lớn hơn 0."));

		mvc.perform(post("/cart/items").session(session).with(csrf())
				.param("accessoryCode", "HELMET-001")
				.param("quantity", "-1"))
				.andExpect(status().isOk())
				.andExpect(model().attribute("cartError", "Số lượng phải lớn hơn 0."));

		mvc.perform(post("/cart/items").session(session).with(csrf())
				.param("accessoryCode", "HELMET-001")
				.param("quantity", "16"))
				.andExpect(status().isOk())
				.andExpect(model().attribute("cartError",
						"Số lượng phụ kiện HELMET-001 vượt quá tồn kho hiện có (15)."));

		assertThat(((Cart) session.getAttribute("scopedTarget.cart")).isEmpty()).isTrue();
		assertThat(inventory.findByProduct(accessory).orElseThrow().getQuantity()).isEqualTo(stockBefore);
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
		var accessory = accessories.findByCodeIgnoreCase("HELMET-001").orElseThrow();
		var stockBeforeCheckout = inventory.findByProduct(accessory).orElseThrow().getQuantity();
		var ordersBeforeCheckout = saleOrders.count();

		mvc.perform(post("/cart/checkout").session(session).with(csrf())
				.param("paymentMethod", "CASH"))
				.andExpect(status().isOk())
				.andExpect(view().name("cart"))
				.andExpect(model().attributeExists("cartSuccess"));

		var sessionCart = (Cart) session.getAttribute("scopedTarget.cart");
		assertThat(sessionCart).isNotNull();
		assertThat(sessionCart.isEmpty()).isTrue();
		assertThat(stockBeforeCheckout).isEqualTo(Quantity.of(15));
		assertThat(inventory.findByProduct(accessory).orElseThrow().getQuantity()).isEqualTo(Quantity.of(13));
		assertThat(saleOrders.count()).isEqualTo(ordersBeforeCheckout + 1);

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
	@WithMockUser(username = "sales", roles = "SALES_STAFF")
	void failedCheckoutDueToChangedStockKeepsCartAndDoesNotChangeStockOrSaveSale() throws Exception {
		var session = new MockHttpSession();
		mvc.perform(get("/cart").session(session)).andExpect(status().isOk());
		mvc.perform(post("/cart/items").session(session).with(csrf())
				.param("accessoryCode", "HELMET-001")
				.param("quantity", "2"))
				.andExpect(status().is3xxRedirection());

		var accessory = accessories.findByCodeIgnoreCase("HELMET-001").orElseThrow();
		var stockItem = inventory.findByProduct(accessory).orElseThrow();
		inventory.save(stockItem.decreaseQuantity(Quantity.of(14)));
		var stockAtCheckout = inventory.findByProduct(accessory).orElseThrow().getQuantity();
		var saleCountBeforeCheckout = saleOrders.count();
		var sessionCart = (Cart) session.getAttribute("scopedTarget.cart");

		mvc.perform(post("/cart/checkout").session(session).with(csrf()).param("paymentMethod", "CASH"))
				.andExpect(status().isOk())
				.andExpect(model().attribute("cartError",
						"Số lượng phụ kiện HELMET-001 vượt quá tồn kho hiện có (1)."));

		assertThat(inventory.findByProduct(accessory).orElseThrow().getQuantity()).isEqualTo(stockAtCheckout);
		assertThat(saleOrders.count()).isEqualTo(saleCountBeforeCheckout);
		assertThat(sessionCart.isEmpty()).isFalse();
		assertThat(sessionCart.getNumberOfItems()).isEqualTo(2);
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

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void dateFilterIncludesBothDaysAndRejectsReversedRange() throws Exception {
		createSaleOrder("sales", "DATE-START", LocalDate.of(2027, 1, 10).atStartOfDay());
		createSaleOrder("sales", "DATE-END", LocalDate.of(2027, 1, 11).atTime(LocalTime.MAX));
		createSaleOrder("sales", "DATE-BEFORE", LocalDate.of(2027, 1, 9).atTime(LocalTime.MAX));
		createSaleOrder("sales", "DATE-AFTER", LocalDate.of(2027, 1, 12).atStartOfDay());

		var filtered = mvc.perform(get("/sales/orders")
				.param("fromDate", "2027-01-10")
				.param("toDate", "2027-01-11"))
				.andExpect(status().isOk())
				.andExpect(view().name("sales/orders"))
				.andReturn();
		var visibleOrders = (java.util.List<?>) filtered.getModelAndView().getModel().get("orders");
		assertThat(visibleOrders).hasSize(2);
		assertThat(visibleOrders).extracting(order -> ((SaleOrder) order).getSalespointOrderId())
				.containsExactly("salespoint-DATE-END", "salespoint-DATE-START");

		mvc.perform(get("/sales/orders").param("fromDate", "2027-01-12").param("toDate", "2027-01-11"))
				.andExpect(status().isOk())
				.andExpect(model().attribute("orderFilterError", "Ngày bắt đầu không được sau ngày kết thúc."))
				.andExpect(model().attribute("orders", java.util.List.of()));
	}

	@Test
	@WithMockUser(username = "sales", roles = "SALES_STAFF")
	void dateFilterDoesNotExposeOtherSellersOrders() throws Exception {
		createSaleOrder("sales", "OWN-DATE-MATCH", LocalDate.of(2027, 1, 10).atTime(12, 0));
		createSaleOrder("sales", "OWN-DATE-OUT", LocalDate.of(2027, 1, 12).atTime(12, 0));
		createSaleOrder("another-sales", "OTHER-DATE-MATCH", LocalDate.of(2027, 1, 10).atTime(12, 0));

		var filtered = mvc.perform(get("/sales/orders")
				.param("fromDate", "2027-01-10")
				.param("toDate", "2027-01-10"))
				.andExpect(status().isOk())
				.andReturn();
		var visibleOrders = (java.util.List<?>) filtered.getModelAndView().getModel().get("orders");
		assertThat(visibleOrders).hasSize(1);
		assertThat(((SaleOrder) visibleOrders.getFirst()).getSalespointOrderId()).isEqualTo("salespoint-OWN-DATE-MATCH");
	}

	private SaleOrder createSaleOrder(String seller, String productCode) {
		return createSaleOrder(seller, productCode, LocalDateTime.of(2027, 1, 2, 10, 30));
	}

	private SaleOrder createSaleOrder(String seller, String productCode, LocalDateTime soldAt) {
		var order = new SaleOrder("salespoint-" + productCode, seller,
				soldAt, new BigDecimal("250000.00"), PaymentMethodType.CASH);
		order.addLine(new SaleOrderLine(order, "product-" + productCode, productCode, "Phụ kiện kiểm thử",
				new BigDecimal("250000.00"), 1, 12, LocalDate.of(2027, 1, 2)));
		return saleOrders.save(order);
	}

	private BigDecimal cartTotal(MockHttpSession session) throws Exception {
		var result = mvc.perform(get("/cart").session(session))
				.andExpect(status().isOk())
				.andReturn();
		var total = (MonetaryAmount) result.getModelAndView().getModel().get("cartTotal");
		assertThat(total.getCurrency().getCurrencyCode()).isEqualTo("VND");
		return total.getNumber().numberValue(BigDecimal.class);
	}

}