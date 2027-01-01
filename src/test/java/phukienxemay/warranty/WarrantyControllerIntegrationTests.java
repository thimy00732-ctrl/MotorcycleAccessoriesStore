package phukienxemay.warranty;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class WarrantyControllerIntegrationTests {

	@Autowired MockMvc mvc;

	@Test
	@WithMockUser(roles = "SALES_STAFF")
	void bothStaffRolesCanOpenWarrantyLookup() throws Exception {
		mvc.perform(get("/warranty")).andExpect(status().isOk()).andExpect(view().name("warranty"));
	}

	@Test
	@WithMockUser(roles = "SALES_STAFF")
	void requiresCodeOrName() throws Exception {
		mvc.perform(post("/warranty/search").with(csrf()).param("keyword", ""))
				.andExpect(status().isOk())
				.andExpect(model().attributeHasFieldErrors("warrantySearchForm", "keyword"));
	}

	@Test
	@WithMockUser(roles = "MANAGER")
	void showsCatalogProductWithoutInventingSaleDates() throws Exception {
		mvc.perform(post("/warranty/search").with(csrf()).param("keyword", "HELMET-001"))
				.andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("HELMET-001")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Chưa có dữ liệu bán hàng")));
	}

	@Test
	@WithMockUser(roles = "SALES_STAFF")
	void reportsNoMatchingProduct() throws Exception {
		mvc.perform(post("/warranty/search").with(csrf()).param("keyword", "NOT-FOUND-WARRANTY"))
				.andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Không tìm thấy sản phẩm phù hợp.")));
	}

	@Test
	@WithMockUser(roles = "CUSTOMER")
	void deniesRolesOutsideStaff() throws Exception {
		mvc.perform(get("/warranty")).andExpect(status().isForbidden());
	}
}
