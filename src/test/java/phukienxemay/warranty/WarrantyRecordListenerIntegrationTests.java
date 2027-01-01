package phukienxemay.warranty;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Order;
import org.salespointframework.order.OrderEvents.OrderCompleted;
import org.salespointframework.order.OrderStatus;
import org.salespointframework.payment.Cash;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import phukienxemay.catalog.AccessoryForm;
import phukienxemay.catalog.AccessoryService;
import phukienxemay.catalog.AccessoryType;
import phukienxemay.inventory.InventoryService;

@SpringBootTest
class WarrantyRecordListenerIntegrationTests {

	@Autowired AccessoryService accessories;
	@Autowired InventoryService inventoryService;
	@Autowired UniqueInventory<UniqueInventoryItem> inventory;
	@Autowired UserAccountManagement userAccounts;
	@Autowired ApplicationEventPublisher events;
	@Autowired PlatformTransactionManager transactionManager;
	@Autowired BusinessTime businessTime;
	@Autowired WarrantyRecordRepository records;
	@Autowired JdbcTemplate jdbc;

	@Test
	void jpaCreatesWarrantySnapshotTableWithExpectedColumns() {
		var columns = jdbc.queryForList(
				"SELECT COLUMN_NAME FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'PUBLIC' AND TABLE_NAME = 'WARRANTY_RECORD'",
				String.class);
		assertThat(columns).containsExactlyInAnyOrder("ID", "ORDER_ID", "PRODUCT_ID", "PRODUCT_CODE", "PRODUCT_NAME",
				"WARRANTY_MONTHS", "WARRANTY_START_DATE", "WARRANTY_EXPIRATION_DATE");
	}

	@Test
	void snapshotsWarrantyForCompletedOrderEvent() {

		var form = new AccessoryForm();
		form.setCode("WARRANTY-SNAPSHOT-TEST");
		form.setName("Phụ kiện kiểm tra bảo hành");
		form.setBrand("Thử nghiệm");
		form.setAccessoryType(AccessoryType.OTHER);
		form.setPrice(new BigDecimal("100000"));
		form.setWarrantyMonths(18);
		form.setShared(true);
		var accessory = accessories.create(form);
		inventoryService.importStock(accessory.getCode(), 3, "manager");

		var order = new Order(userAccounts.findByUsername("manager").orElseThrow().getId(), Cash.CASH);
		order.addOrderLine(accessory, Quantity.of(1));
		var expectedStartDate = businessTime.getTime().toLocalDate();
		ReflectionTestUtils.setField(order, "orderStatus", OrderStatus.COMPLETED);
		new TransactionTemplate(transactionManager)
				.executeWithoutResult(status -> events.publishEvent(OrderCompleted.of(order)));

		var record = records.findByProductCodeContainingIgnoreCaseOrProductNameContainingIgnoreCase(
				"WARRANTY-SNAPSHOT-TEST", "WARRANTY-SNAPSHOT-TEST").getFirst();
		assertThat(record.getProductCode()).isEqualTo("WARRANTY-SNAPSHOT-TEST");
		assertThat(record.getProductName()).isEqualTo("Phụ kiện kiểm tra bảo hành");
		assertThat(record.getWarrantyMonths()).isEqualTo(18);
		assertThat(record.getWarrantyStartDate()).isEqualTo(expectedStartDate);
		assertThat(record.getWarrantyExpirationDate()).isEqualTo(expectedStartDate.plusMonths(18));
		assertThat(inventory.findByProduct(accessory).orElseThrow().getQuantity()).isEqualTo(Quantity.of(2));
	}
}
