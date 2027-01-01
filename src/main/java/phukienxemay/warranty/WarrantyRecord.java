package phukienxemay.warranty;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.util.Assert;

@Entity
@Table(name = "WARRANTY_RECORD", uniqueConstraints = @UniqueConstraint(name = "uk_warranty_order_product",
		columnNames = { "order_id", "product_id" }))
public class WarrantyRecord {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "order_id", nullable = false, length = 64)
	@NotBlank
	private String orderId;

	@Column(name = "product_id", nullable = false, length = 64)
	@NotBlank
	private String productId;

	@Column(name = "product_code", nullable = false, length = 48)
	@NotBlank
	private String productCode;

	@Column(name = "product_name", nullable = false, length = 100)
	@NotBlank
	private String productName;

	@Column(name = "warranty_months", nullable = false)
	@Min(0)
	private int warrantyMonths;

	@Column(name = "warranty_start_date", nullable = false)
	@NotNull
	private LocalDate warrantyStartDate;

	@Column(name = "warranty_expiration_date", nullable = false)
	@NotNull
	private LocalDate warrantyExpirationDate;

	@SuppressWarnings("unused")
	private WarrantyRecord() {}

	public WarrantyRecord(String orderId, String productId, String productCode, String productName,
			int warrantyMonths, LocalDate warrantyStartDate) {

		Assert.hasText(orderId, "Order id must not be blank");
		Assert.hasText(productId, "Product id must not be blank");
		Assert.hasText(productCode, "Product code must not be blank");
		Assert.hasText(productName, "Product name must not be blank");
		Assert.isTrue(warrantyMonths >= 0, "Warranty must not be negative");
		Assert.notNull(warrantyStartDate, "Warranty start date must not be null");
		this.orderId = orderId;
		this.productId = productId;
		this.productCode = productCode;
		this.productName = productName;
		this.warrantyMonths = warrantyMonths;
		this.warrantyStartDate = warrantyStartDate;
		this.warrantyExpirationDate = warrantyStartDate.plusMonths(warrantyMonths);
	}

	public Long getId() {
		return id;
	}

	public String getOrderId() {
		return orderId;
	}

	public String getProductId() {
		return productId;
	}

	public String getProductCode() {
		return productCode;
	}

	public String getProductName() {
		return productName;
	}

	public int getWarrantyMonths() {
		return warrantyMonths;
	}

	public LocalDate getWarrantyStartDate() {
		return warrantyStartDate;
	}

	public LocalDate getWarrantyExpirationDate() {
		return warrantyExpirationDate;
	}
}
