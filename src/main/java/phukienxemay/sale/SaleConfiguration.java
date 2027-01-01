package phukienxemay.sale;

import org.salespointframework.order.Cart;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.annotation.SessionScope;

@Configuration
class SaleConfiguration {

	@Bean
	@SessionScope
	Cart cart() {
		return new Cart();
	}
}
