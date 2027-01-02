
package phukienxemay.catalog;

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

import phukienxemay.AbstractIntegrationTests;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProductControllerIntegrationTests extends AbstractIntegrationTests {

	@Autowired MockMvc mvc;
	@Autowired AccessoryCatalog catalog;
	@Autowired AccessoryService accessories;
	@Autowired VehicleTypeRepository vehicleTypes;
	@Autowired UniqueInventory<UniqueInventoryItem> inventory;

	@Test
	@WithMockUser(username = "sales", roles = "SALES_STAFF")
	void salesStaffCanViewSearchAndFilterProducts() throws Exception {

		var scooterId = vehicleTypes.findByCode("SCOOTER").orElseThrow().getId();
		mvc.perform(get("/products").param("keyword", "helmet").param("vehicleTypeId", scooterId.toString()))
				.andExpect(status().isOk())
				.andExpect(view().name("products/list"))
				.andExpect(model().attributeExists("accessories", "vehicleTypes"));

		assertThat(accessories.search("helmet", scooterId).stream().map(Accessory::getCode).toList())
				.containsExactly("HELMET-001");
		assertThat(accessories.search("lock", scooterId)).isEmpty();
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void managerCanCreateEditAndStopSellingAnAccessory() throws Exception {

		var scooterId = vehicleTypes.findByCode("SCOOTER").orElseThrow().getId();
		mvc.perform(post("/products").with(csrf())
				.param("code", "new-helmet")
				.param("name", "Mũ thử nghiệm")
				.param("brand", "Thương hiệu thử")
				.param("accessoryType", "HELMET")
				.param("price", "425000")
				.param("warrantyMonths", "6")
				.param("vehicleTypeIds", scooterId.toString())
				.param("stockWarningThreshold", "3"))
				.andExpect(status().is3xxRedirection());

		var created = catalog.findByCodeIgnoreCase("NEW-HELMET").orElseThrow();
		assertThat(created.getPrice().getCurrency().getCurrencyCode()).isEqualTo("VND");
		assertThat(inventory.findByProduct(created).orElseThrow().getQuantity()).isEqualTo(Quantity.of(0));

		mvc.perform(post("/products/{code}", created.getCode()).with(csrf())
				.param("code", created.getCode())
				.param("name", "Mũ đã cập nhật")
				.param("brand", "Thương hiệu mới")
				.param("accessoryType", "HELMET")
				.param("price", "475000")
				.param("warrantyMonths", "12")
				.param("vehicleTypeIds", scooterId.toString())
				.param("stockWarningThreshold", "4")
				.param("active", "true"))
				.andExpect(status().is3xxRedirection());
		assertThat(catalog.findByCodeIgnoreCase(created.getCode()).orElseThrow().getName()).isEqualTo("Mũ đã cập nhật");

		mvc.perform(post("/products/{code}/stop-selling", created.getCode()).with(csrf()))
				.andExpect(status().is3xxRedirection());
		assertThat(catalog.findByCodeIgnoreCase(created.getCode()).orElseThrow().isActive()).isFalse();

		var productList = mvc.perform(get("/products"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		var stopSellingForm = productList.indexOf("action=\"/products/NEW-HELMET/stop-selling\"");
		assertThat(stopSellingForm).isGreaterThanOrEqualTo(0);
		var stopSellingFormEnd = productList.indexOf("</form>", stopSellingForm);
		assertThat(stopSellingFormEnd).isGreaterThan(stopSellingForm);
		assertThat(productList.substring(stopSellingForm, stopSellingFormEnd))
				.contains("disabled=\"disabled\"", "Ngừng bán");
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void rejectsDuplicateCodesNonPositivePricesAndNegativeWarranty() throws Exception {

		var scooterId = vehicleTypes.findByCode("SCOOTER").orElseThrow().getId().toString();
		mvc.perform(post("/products").with(csrf())
				.param("code", "helmet-001")
				.param("name", "Mã bị trùng")
				.param("brand", "Thử")
				.param("accessoryType", "HELMET")
				.param("price", "250000")
				.param("warrantyMonths", "0")
				.param("vehicleTypeIds", scooterId)
				.param("stockWarningThreshold", "0"))
				.andExpect(status().isOk())
				.andExpect(model().attributeHasFieldErrors("accessoryForm", "code"));

		mvc.perform(post("/products").with(csrf())
				.param("code", "invalid-helmet")
				.param("name", "Giá không hợp lệ")
				.param("brand", "Thử")
				.param("accessoryType", "HELMET")
				.param("price", "0")
				.param("warrantyMonths", "-1")
				.param("vehicleTypeIds", scooterId)
				.param("stockWarningThreshold", "0"))
				.andExpect(status().isOk())
				.andExpect(model().attributeHasFieldErrors("accessoryForm", "price", "warrantyMonths"));
	}

	@Test
	@WithMockUser(username = "sales", roles = "SALES_STAFF")
	void salesStaffCannotCreateOrChangeProducts() throws Exception {

		mvc.perform(get("/products/new")).andExpect(status().isForbidden());
		mvc.perform(post("/products").with(csrf())).andExpect(status().isForbidden());
		mvc.perform(post("/products/{code}/stop-selling", "HELMET-001").with(csrf()))
				.andExpect(status().isForbidden());
	}
}
