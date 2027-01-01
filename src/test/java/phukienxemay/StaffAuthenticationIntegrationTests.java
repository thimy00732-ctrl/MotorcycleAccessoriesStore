package phukienxemay;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class StaffAuthenticationIntegrationTests {

	@Autowired MockMvc mvc;
	@Autowired UserAccountManagement userAccounts;
	@Autowired PasswordEncoder passwordEncoder;

	@Test
	void seedsManagerAndSalesStaffWithEncodedPasswordsAndAllowsLogin() throws Exception {

		assertAccountCanLogin("manager", "manager123", StaffRoles.MANAGER);
		assertAccountCanLogin("sales", "sales123", StaffRoles.SALES_STAFF);
	}

	private void assertAccountCanLogin(String username, String rawPassword, String role) throws Exception {

		var account = userAccounts.findByUsername(username).orElseThrow();
		var encodedPassword = account.getPassword().toString();

		assertThat(account.getRoles()).contains(Role.of(role));
		assertThat(encodedPassword).isNotEqualTo(rawPassword);
		assertThat(passwordEncoder.matches(rawPassword, encodedPassword)).isTrue();

		mvc.perform(post("/login").with(csrf())
				.param("username", username)
				.param("password", rawPassword))
				.andExpect(status().is3xxRedirection())
				.andExpect(authenticated().withUsername(username));
	}
}
