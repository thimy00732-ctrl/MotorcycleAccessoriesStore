package phukienxemay.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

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
class StockAdjustmentIntegrationTests {

	@Autowired MockMvc mvc;
	@Autowired AccessoryCatalog accessories;
	@Autowired UniqueInventory<UniqueInventoryItem> inventory;

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void managerCanSetCountedStockToLowerHigherAndZeroQuantities() throws Exception {

		var accessory = accessories.findByCodeIgnoreCase("HELMET-001").orElseThrow();
		var inventoryItem = inventory.findByProduct(accessory).orElseThrow();

		mvc.perform(get("/stock/{code}/adjust", accessory.getCode()))
				.andExpect(status().isOk())
				.andExpect(view().name("stock-adjustment"))
				.andExpect(model().attributeExists("accessory", "stockAdjustmentForm"));

		mvc.perform(post("/stock/{code}/adjust", accessory.getCode()).with(csrf())
				.param("quantity", "2"))
				.andExpect(status().is3xxRedirection());
		assertThat(inventory.findByProduct(accessory).orElseThrow().getQuantity()).isEqualTo(Quantity.of(2));

		mvc.perform(post("/stock/{code}/adjust", accessory.getCode()).with(csrf())
				.param("quantity", "5"))
				.andExpect(status().is3xxRedirection());
		assertThat(inventory.findByProduct(accessory).orElseThrow().getQuantity()).isEqualTo(Quantity.of(5));

		mvc.perform(post("/stock/{code}/adjust", accessory.getCode()).with(csrf())
				.param("quantity", "0"))
				.andExpect(status().is3xxRedirection());
		assertThat(inventory.findByProduct(accessory).orElseThrow().getQuantity()).isEqualTo(Quantity.NONE);
		assertThat(inventoryItem.getQuantity()).isEqualTo(Quantity.NONE);
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void rejectsMissingNonIntegerAndNegativeQuantitiesWithoutChangingStock() throws Exception {

		var accessory = accessories.findByCodeIgnoreCase("HELMET-001").orElseThrow();
		var before = inventory.findByProduct(accessory).orElseThrow().getQuantity();

		for (var quantity : new String[] { "", "not-a-number", "-1" }) {
			mvc.perform(post("/stock/{code}/adjust", accessory.getCode()).with(csrf())
					.param("quantity", quantity))
					.andExpect(status().isOk())
					.andExpect(view().name("stock-adjustment"))
					.andExpect(model().attributeHasFieldErrors("stockAdjustmentForm", "quantity"));
			assertThat(inventory.findByProduct(accessory).orElseThrow().getQuantity()).isEqualTo(before);
		}
	}

	@Test
	@WithMockUser(username = "sales", roles = "SALES_STAFF")
	void salesStaffCannotViewOrAdjustStockCount() throws Exception {

		mvc.perform(get("/stock/{code}/adjust", "HELMET-001")).andExpect(status().isForbidden());
		mvc.perform(post("/stock/{code}/adjust", "HELMET-001").with(csrf()).param("quantity", "1"))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void unknownAccessoryReturnsNotFound() throws Exception {

		mvc.perform(get("/stock/{code}/adjust", "UNKNOWN-CODE")).andExpect(status().isNotFound());
	}
}
