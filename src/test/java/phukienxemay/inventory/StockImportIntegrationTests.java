package phukienxemay.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import phukienxemay.catalog.AccessoryCatalog;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StockImportIntegrationTests {

	@Autowired MockMvc mvc;
	@Autowired AccessoryCatalog accessories;
	@Autowired UniqueInventory<UniqueInventoryItem> inventory;
	@Autowired StockImportRepository imports;

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void importingPositiveQuantityAddsStockAndPersistsReceipt() throws Exception {

		var accessory = accessories.findByCodeIgnoreCase("GLOVE-001").orElseThrow();
		var before = inventory.findByProduct(accessory).orElseThrow().getQuantity();
		var receiptCount = imports.count();

		mvc.perform(post("/stock/import").with(csrf())
				.param("accessoryCode", accessory.getCode())
				.param("quantity", "4"))
				.andExpect(status().is3xxRedirection());

		assertThat(inventory.findByProduct(accessory).orElseThrow().getQuantity())
				.isEqualTo(before.add(Quantity.of(4)));
		assertThat(imports.count()).isEqualTo(receiptCount + 1);
		assertThat(imports.findAllByOrderByImportedAtDesc())
				.anySatisfy(receipt -> {
					assertThat(receipt.getAccessory().getCode()).isEqualTo(accessory.getCode());
					assertThat(receipt.getQuantity()).isEqualTo(4);
					assertThat(receipt.getImportedBy()).isEqualTo("manager");
				});
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void rejectsZeroAndNegativeImportQuantitiesWithoutChangingStock() throws Exception {

		var accessory = accessories.findByCodeIgnoreCase("HELMET-001").orElseThrow();
		var before = inventory.findByProduct(accessory).orElseThrow().getQuantity();
		var receiptCount = imports.count();

		for (var quantity : new String[] { "0", "-2" }) {
			mvc.perform(post("/stock/import").with(csrf())
					.param("accessoryCode", accessory.getCode())
					.param("quantity", quantity))
					.andExpect(status().isOk())
					.andExpect(model().attributeHasFieldErrors("stockImportForm", "quantity"));
		}

		assertThat(inventory.findByProduct(accessory).orElseThrow().getQuantity()).isEqualTo(before);
		assertThat(imports.count()).isEqualTo(receiptCount);
	}

	@Test
	@WithMockUser(username = "sales", roles = "SALES_STAFF")
	void salesStaffCanViewStockButCannotImport() throws Exception {

		mvc.perform(get("/stock")).andExpect(status().isOk()).andExpect(model().attributeExists("stock", "imports"));
		mvc.perform(post("/stock/import").with(csrf())
				.param("accessoryCode", "HELMET-001")
				.param("quantity", "1"))
				.andExpect(status().isForbidden());
	}
}
