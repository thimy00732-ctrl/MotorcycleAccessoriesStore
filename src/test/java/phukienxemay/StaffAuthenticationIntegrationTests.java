package phukienxemay;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.mock.web.MockHttpSession;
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

	@Test
	void logoutClearsAuthenticatedSession() throws Exception {

		var login = mvc.perform(post("/login").with(csrf())
				.param("username", "manager")
				.param("password", "manager123"))
				.andExpect(status().is3xxRedirection())
				.andExpect(authenticated().withUsername("manager"))
				.andReturn();

		var session = (MockHttpSession) login.getRequest().getSession(false);
		assertThat(session).isNotNull();

		mvc.perform(post("/logout").session(session).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(unauthenticated());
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
