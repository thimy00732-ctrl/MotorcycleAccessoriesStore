package phukienxemay.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Order;
import org.salespointframework.order.OrderEvents.OrderCompleted;
import org.salespointframework.payment.Cash;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.useraccount.UserAccountManagement;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.context.ApplicationEventPublisher;

import phukienxemay.catalog.AccessoryForm;
import phukienxemay.catalog.AccessoryService;
import phukienxemay.catalog.AccessoryType;

@SpringBootTest
@AutoConfigureMockMvc
class LowStockListenerIntegrationTests {

	@Autowired AccessoryService accessories;
	@Autowired InventoryService inventoryService;
	@Autowired UniqueInventory<UniqueInventoryItem> inventory;
	@Autowired UserAccountManagement userAccounts;
	@Autowired ApplicationEventPublisher events;
	@Autowired PlatformTransactionManager transactionManager;
	@Autowired MockMvc mvc;

	@Test
	void logsLowStockAfterSalespointConsumesCompletedOrderInventory() {

		var form = new AccessoryForm();
		form.setCode("LOW-STOCK-TEST");
		form.setName("Phụ kiện kiểm tra cảnh báo");
		form.setBrand("Thử nghiệm");
		form.setAccessoryType(AccessoryType.OTHER);
		form.setPrice(new BigDecimal("100000"));
		form.setWarrantyMonths(0);
		form.setShared(true);
		form.setStockWarningThreshold(2);
		var accessory = accessories.create(form);
		inventoryService.importStock(accessory.getCode(), 3, "manager");

		var order = new Order(userAccounts.findByUsername("manager").orElseThrow().getId(), Cash.CASH);
		order.addOrderLine(accessory, Quantity.of(2));

		Logger logger = (Logger) LoggerFactory.getLogger(LowStockListener.class);
		ListAppender<ch.qos.logback.classic.spi.ILoggingEvent> appender = new ListAppender<>();
		appender.start();
		logger.addAppender(appender);

		try {
			new TransactionTemplate(transactionManager)
					.executeWithoutResult(status -> events.publishEvent(OrderCompleted.of(order)));

			assertThat(inventory.findByProduct(accessory).orElseThrow().getQuantity()).isEqualTo(Quantity.of(1));
			assertThat(appender.list).anySatisfy(entry -> {
				assertThat(entry.getLevel()).isEqualTo(Level.WARN);
				assertThat(entry.getFormattedMessage()).contains("LOW-STOCK-TEST");
			});
		} finally {
			logger.detachAppender(appender);
			appender.stop();
		}
	}

	@Test
	@WithMockUser(username = "sales", roles = "SALES_STAFF")
	void stockOverviewDisplaysLowStockWarningForStaff() throws Exception {
		var form = new AccessoryForm();
		form.setCode("LOW-STOCK-VISIBLE-TEST");
		form.setName("Phụ kiện cảnh báo hiển thị");
		form.setBrand("Thử nghiệm");
		form.setAccessoryType(AccessoryType.OTHER);
		form.setPrice(new BigDecimal("100000"));
		form.setWarrantyMonths(0);
		form.setShared(true);
		form.setStockWarningThreshold(2);
		var accessory = accessories.create(form);
		inventoryService.importStock(accessory.getCode(), 3, "manager");
		inventoryService.adjustStock(accessory.getCode(), 2);

		mvc.perform(get("/stock"))
				.andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Cảnh báo sắp hết hàng")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("LOW-STOCK-VISIBLE-TEST")));
	}
}
