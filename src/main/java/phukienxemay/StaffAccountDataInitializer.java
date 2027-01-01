package phukienxemay;

import org.salespointframework.core.DataInitializer;
import org.salespointframework.useraccount.Password.UnencryptedPassword;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccountManagement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

@Component
@Order(10)
class StaffAccountDataInitializer implements DataInitializer {

	private static final Logger LOG = LoggerFactory.getLogger(StaffAccountDataInitializer.class);

	private final UserAccountManagement userAccountManagement;

	StaffAccountDataInitializer(UserAccountManagement userAccountManagement) {

		Assert.notNull(userAccountManagement, "UserAccountManagement must not be null!");
		this.userAccountManagement = userAccountManagement;
	}

	@Override
	public void initialize() {

		if (userAccountManagement.findAll().iterator().hasNext()) {
			return;
		}

		create("manager", "manager123", StaffRoles.MANAGER);
		create("sales", "sales123", StaffRoles.SALES_STAFF);
	}

	private void create(String username, String password, String role) {

		LOG.info("Creating default {} account '{}'", role, username);
		userAccountManagement.create(username, UnencryptedPassword.of(password), Role.of(role));
	}
}
