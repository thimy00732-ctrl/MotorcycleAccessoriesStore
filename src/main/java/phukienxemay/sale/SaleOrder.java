package phukienxemay.sale;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import org.salespointframework.order.Order;
import org.salespointframework.useraccount.UserAccount.UserAccountIdentifier;
import org.springframework.util.Assert;

@Entity
@DiscriminatorValue("SALE")
public class SaleOrder extends Order {

	@Column(name = "seller_username", length = 100)
	private String soldBy;

	@Column(name = "sale_time")
	private LocalDateTime soldAt;

	protected SaleOrder() {}

	public SaleOrder(UserAccountIdentifier seller, String soldBy, LocalDateTime soldAt) {
		super(seller);
		Assert.hasText(soldBy, "Seller username must not be blank");
		Assert.notNull(soldAt, "Sold at must not be null");
		this.soldBy = soldBy;
		this.soldAt = soldAt;
	}

	public String getSoldBy() {
		return soldBy;
	}

	public LocalDateTime getSoldAt() {
		return soldAt;
	}

	public String getSalespointOrderId() {
		return getId() == null ? null : getId().toString();
	}
}
