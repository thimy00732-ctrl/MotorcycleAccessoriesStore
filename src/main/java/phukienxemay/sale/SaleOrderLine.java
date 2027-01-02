package phukienxemay.sale;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import org.springframework.util.Assert;

@Entity
@Table(name = "SALE_ORDER_LINE")
public class SaleOrderLine {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "sale_order_id", nullable = false)
	private LegacySaleOrder saleOrder;

	@Column(name = "product_id", nullable = false, length = 64)
	private String productId;

	@Column(name = "product_code", nullable = false, length = 48)
	private String productCode;

	@Column(name = "product_name", nullable = false, length = 100)
	private String productName;

	@Column(name = "unit_price", nullable = false, precision = 19, scale = 2)
	private BigDecimal unitPrice;

	@Column(nullable = false)
	private int quantity;

	@Column(name = "warranty_months", nullable = false)
	private int warrantyMonths;

	@Column(name = "warranty_start_date", nullable = false)
	private LocalDate warrantyStartDate;

	@Column(name = "warranty_expiration_date", nullable = false)
	private LocalDate warrantyExpirationDate;

	protected SaleOrderLine() {}

	SaleOrderLine(LegacySaleOrder saleOrder, String productId, String productCode, String productName,
			BigDecimal unitPrice, int quantity, int warrantyMonths, LocalDate startDate) {

		Assert.notNull(saleOrder, "Sale order must not be null");
		Assert.hasText(productId, "Product id must not be blank");
		Assert.hasText(productCode, "Product code must not be blank");
		Assert.hasText(productName, "Product name must not be blank");
		Assert.notNull(unitPrice, "Unit price must not be null");
		Assert.isTrue(quantity > 0, "Quantity must be greater than zero");
		Assert.isTrue(warrantyMonths >= 0, "Warranty must not be negative");
		Assert.notNull(startDate, "Warranty start date must not be null");

		this.saleOrder = saleOrder;
		this.productId = productId;
		this.productCode = productCode;
		this.productName = productName;
		this.unitPrice = unitPrice;
		this.quantity = quantity;
		this.warrantyMonths = warrantyMonths;
		this.warrantyStartDate = startDate;
		this.warrantyExpirationDate = startDate.plusMonths(warrantyMonths);
	}

	public Long getId() { return id; }
	public String getProductId() { return productId; }
	public String getProductCode() { return productCode; }
	public String getProductName() { return productName; }
	public BigDecimal getUnitPrice() { return unitPrice; }
	public int getQuantity() { return quantity; }
	public int getWarrantyMonths() { return warrantyMonths; }
	public LocalDate getWarrantyStartDate() { return warrantyStartDate; }
	public LocalDate getWarrantyExpirationDate() { return warrantyExpirationDate; }
}
