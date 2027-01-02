package phukienxemay;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class InternalLayoutAndLoginIntegrationTests {

	@Autowired
	private MockMvc mvc;

	@Test
	void rootSendsAnonymousUsersToLogin() throws Exception {
		mvc.perform(get("/"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
	}

	@Test
	void rootSelectsTheExistingHomeRouteForEachRole() throws Exception {
		mvc.perform(get("/").with(user("manager").roles(StaffRoles.MANAGER)))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/products"));
		mvc.perform(get("/").with(user("sales").roles(StaffRoles.SALES_STAFF)))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/cart"));
	}

	@Test
	void loginPageUsesTheLocalBannerAndGenericFailureMessage() throws Exception {
		mvc.perform(get("/login?error"))
				.andExpect(status().isOk())
				.andExpect(view().name("login"))
				.andExpect(content().string(containsString("/images/pexels-labskiii-14090886.jpg")))
				.andExpect(content().string(containsString("data-password-toggle")))
				.andExpect(content().string(containsString("Tên đăng nhập hoặc mật khẩu không đúng")))
				.andExpect(content().string(not(containsString("showcase.js"))))
				.andExpect(content().string(not(containsString("Đăng ký"))));
	}

	@Test
	void invalidCredentialsRedirectToTheGenericLoginError() throws Exception {
		mvc.perform(post("/login").with(csrf()).param("username", "invalid-user").param("password", "invalid-password"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login?error"));
	}

	@Test
	void managementLayoutShowsOnlyTheCurrentRoleMenu() throws Exception {
		mvc.perform(get("/products").with(user("manager").roles(StaffRoles.MANAGER)))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("data-sidebar-toggle")))
				.andExpect(content().string(containsString("Tổng quan")))
				.andExpect(content().string(not(containsString("Đơn hàng của tôi"))))
				.andExpect(content().string(not(containsString("Doanh thu"))))
				.andExpect(content().string(not(containsString("Bán chạy"))))
				.andExpect(content().string(not(containsString("data-active-prefix=\"/warranty\""))));

		mvc.perform(get("/cart").with(user("sales").roles(StaffRoles.SALES_STAFF)))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Bán hàng")))
				.andExpect(content().string(containsString("Đơn hàng của tôi")))
				.andExpect(content().string(not(containsString("Doanh thu"))))
				.andExpect(content().string(not(containsString("Bán chạy"))))
				.andExpect(content().string(not(containsString("data-active-prefix=\"/warranty\""))));
	}

	@Test
	void loginBannerIsServedAsAnOptimizedJpeg() throws Exception {
		mvc.perform(get("/images/pexels-labskiii-14090886.jpg"))
				.andExpect(status().isOk())
				.andExpect(content().contentType("image/jpeg"));
	}
}
