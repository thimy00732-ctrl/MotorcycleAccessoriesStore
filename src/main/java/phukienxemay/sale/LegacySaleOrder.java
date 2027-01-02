package phukienxemay.sale;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import org.springframework.util.Assert;

@Entity
@Table(name = "SALE_ORDER")
public class LegacySaleOrder {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "salespoint_order_id", nullable = false, unique = true, length = 64)
	private String salespointOrderId;

	@Column(name = "sold_by", nullable = false, length = 100)
	private String soldBy;

	@Column(name = "sold_at", nullable = false)
	private LocalDateTime soldAt;

	@Column(nullable = false, precision = 19, scale = 2)
	private BigDecimal total;

	@Column(name = "payment_method", nullable = false, length = 32)
	@Enumerated(EnumType.STRING)
	private PaymentMethodType paymentMethod;

	@Transient
	private SaleOrderStatus status = SaleOrderStatus.COMPLETED;

	@OneToMany(mappedBy = "saleOrder", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
	private List<SaleOrderLine> lines = new ArrayList<>();

	protected LegacySaleOrder() {}

	public LegacySaleOrder(String salespointOrderId, String soldBy, LocalDateTime soldAt, BigDecimal total,
			PaymentMethodType paymentMethod) {
		Assert.hasText(salespointOrderId, "Salespoint order id must not be blank");
		Assert.hasText(soldBy, "Seller username must not be blank");
		Assert.notNull(soldAt, "Sold at must not be null");
		Assert.notNull(total, "Total must not be null");
		Assert.notNull(paymentMethod, "Payment method must not be null");

		this.salespointOrderId = salespointOrderId;
		this.soldBy = soldBy;
		this.soldAt = soldAt;
		this.total = total;
		this.paymentMethod = paymentMethod;
		this.status = SaleOrderStatus.COMPLETED;
	}

	void addLine(SaleOrderLine line) {
		lines.add(line);
	}

	public Long getId() { return id; }
	public String getSalespointOrderId() { return salespointOrderId; }
	public String getSoldBy() { return soldBy; }
	public LocalDateTime getSoldAt() { return soldAt; }
	public BigDecimal getTotal() { return total; }
	public PaymentMethodType getPaymentMethod() { return paymentMethod; }
	public SaleOrderStatus getStatus() { return status; }
	public List<SaleOrderLine> getLines() { return Collections.unmodifiableList(lines); }
}
