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
				.param("lines[0].accessoryCode", accessory.getCode())
				.param("lines[0].quantity", "4")
				.param("lines[1].accessoryCode", "HELMET-001")
				.param("lines[1].quantity", "2"))
				.andExpect(status().is3xxRedirection());

		assertThat(inventory.findByProduct(accessory).orElseThrow().getQuantity())
				.isEqualTo(before.add(Quantity.of(4)));
		assertThat(imports.count()).isEqualTo(receiptCount + 2);
		assertThat(imports.findAllByOrderByImportedAtDesc())
				.anySatisfy(receipt -> {
					assertThat(receipt.getAccessory().getCode()).isEqualTo(accessory.getCode());
					assertThat(receipt.getQuantity()).isEqualTo(4);
					assertThat(receipt.getImportedBy()).isEqualTo("manager");
					assertThat(receipt.getImportCode()).startsWith("PN-");
					assertThat(receipt.getStockAfterImport()).isEqualByComparingTo(before.add(Quantity.of(4)).getAmount());
				});
		var latestSlip = imports.findAllByOrderByImportedAtDesc().getFirst();
		assertThat(imports.findAllByImportCodeOrderByIdAsc(latestSlip.getImportCode())).hasSize(2);
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void rejectsZeroAndNegativeImportQuantitiesWithoutChangingStock() throws Exception {

		var accessory = accessories.findByCodeIgnoreCase("HELMET-001").orElseThrow();
		var before = inventory.findByProduct(accessory).orElseThrow().getQuantity();
		var receiptCount = imports.count();

		for (var quantity : new String[] { "0", "-2" }) {
			mvc.perform(post("/stock/import").with(csrf())
					.param("lines[0].accessoryCode", accessory.getCode())
					.param("lines[0].quantity", quantity))
					.andExpect(status().isOk())
					.andExpect(model().attributeHasFieldErrors("stockImportForm", "lines[0].quantity"));
		}

		assertThat(inventory.findByProduct(accessory).orElseThrow().getQuantity()).isEqualTo(before);
		assertThat(imports.count()).isEqualTo(receiptCount);
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void rejectsEmptySlipAndUnknownProductWithoutChangingStock() throws Exception {
		var accessory = accessories.findByCodeIgnoreCase("HELMET-001").orElseThrow();
		var before = inventory.findByProduct(accessory).orElseThrow().getQuantity();
		var receiptCount = imports.count();

		mvc.perform(post("/stock/import").with(csrf()))
				.andExpect(status().isOk())
				.andExpect(model().attributeHasFieldErrors("stockImportForm", "lines"));
		mvc.perform(post("/stock/import").with(csrf())
				.param("lines[0].accessoryCode", "NOT-A-PRODUCT")
				.param("lines[0].quantity", "2"))
				.andExpect(status().isOk())
				.andExpect(model().attributeHasFieldErrors("stockImportForm", "lines[0].accessoryCode"));

		assertThat(inventory.findByProduct(accessory).orElseThrow().getQuantity()).isEqualTo(before);
		assertThat(imports.count()).isEqualTo(receiptCount);
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void managerCanViewSlipHistoryAndMissingSlipReturnsNotFound() throws Exception {
		imports.deleteAll();
		mvc.perform(get("/stock/imports"))
				.andExpect(status().isOk())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
						.string(org.hamcrest.Matchers.containsString("Chưa có phiếu nhập")));
		var accessory = accessories.findByCodeIgnoreCase("HELMET-001").orElseThrow();
		mvc.perform(post("/stock/import").with(csrf())
				.param("lines[0].accessoryCode", accessory.getCode())
				.param("lines[0].quantity", "1"))
				.andExpect(status().is3xxRedirection());
		mvc.perform(post("/stock/import").with(csrf())
				.param("lines[0].accessoryCode", "GLOVE-001")
				.param("lines[0].quantity", "1"))
				.andExpect(status().is3xxRedirection());
		var importCode = imports.findAllByOrderByImportedAtDescIdDesc().getFirst().getImportCode();

		var history = mvc.perform(get("/stock/imports"))
				.andExpect(status().isOk())
				.andExpect(model().attributeExists("slips"))
				.andReturn();
		var slips = (java.util.List<StockImportSlip>) history.getModelAndView().getModel().get("slips");
		assertThat(slips).hasSize(2);
		assertThat(slips.getFirst().getImportCode()).isEqualTo(importCode);
		mvc.perform(get("/stock/imports/{code}", importCode))
				.andExpect(status().isOk())
				.andExpect(model().attributeExists("slip"));
		mvc.perform(get("/stock/imports/{code}", "UNKNOWN-SLIP"))
				.andExpect(status().isNotFound())
				.andExpect(model().attributeExists("importError"));
	}

	@Test
	@WithMockUser(username = "sales", roles = "SALES_STAFF")
	void salesStaffCanViewStockButCannotImport() throws Exception {

		mvc.perform(get("/stock")).andExpect(status().isOk()).andExpect(model().attributeExists("stock", "imports"));
		mvc.perform(post("/stock/import").with(csrf())
				.param("lines[0].accessoryCode", "HELMET-001")
				.param("lines[0].quantity", "1"))
				.andExpect(status().isForbidden());
		mvc.perform(get("/stock/imports")).andExpect(status().isForbidden());
		mvc.perform(get("/stock/imports/{code}", "any-code")).andExpect(status().isForbidden());
	}
}
