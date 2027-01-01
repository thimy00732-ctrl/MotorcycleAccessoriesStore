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

		if (userAccountManagement.findByUsername("boss").isPresent()) {
			return;
		}

		LOG.info("Creating default manager account.");
		userAccountManagement.create("boss", UnencryptedPassword.of("123"), Role.of("BOSS"));
	}
}
