package phukienxemay.inventory;

import java.time.LocalDateTime;
import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import phukienxemay.catalog.Accessory;

@Entity
@Table(name = "STOCK_IMPORT")
public class StockImport {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "import_code", length = 40)
	private String importCode;

	@ManyToOne(fetch = FetchType.EAGER, optional = false)
	@JoinColumn(name = "accessory_id", nullable = false)
	@NotNull
	private Accessory accessory;

	@Column(nullable = false)
	@Positive
	private int quantity;

	@Column(name = "stock_after_import", precision = 19, scale = 3)
	private BigDecimal stockAfterImport;

	@Column(nullable = false)
	@NotNull
	private LocalDateTime importedAt;

	@Column(nullable = false, length = 100)
	private String importedBy;

	@SuppressWarnings("unused")
	private StockImport() {}

	public StockImport(Accessory accessory, int quantity, LocalDateTime importedAt, String importedBy) {
		this(accessory, quantity, importedAt, importedBy, newImportCode(), null);
	}

	public StockImport(Accessory accessory, int quantity, LocalDateTime importedAt, String importedBy,
			String importCode, BigDecimal stockAfterImport) {

		if (quantity <= 0) {
			throw new IllegalArgumentException("Import quantity must be greater than zero");
		}
		this.accessory = java.util.Objects.requireNonNull(accessory, "Accessory must not be null");
		this.importedAt = java.util.Objects.requireNonNull(importedAt, "Import time must not be null");
		org.springframework.util.Assert.hasText(importedBy, "Importer must not be blank");
		this.importedBy = importedBy.trim();
		this.quantity = quantity;
		org.springframework.util.Assert.hasText(importCode, "Import code must not be blank");
		this.importCode = importCode;
		this.stockAfterImport = stockAfterImport;
	}

	static String newImportCode() {
		return "PN-" + java.util.UUID.randomUUID().toString().replace("-", "").toUpperCase();
	}

	public Long getId() {
		return id;
	}

	public String getImportCode() {
		return importCode;
	}

	void assignImportCode(String importCode) {
		org.springframework.util.Assert.hasText(importCode, "Import code must not be blank");
		this.importCode = importCode;
	}

	public Accessory getAccessory() {
		return accessory;
	}

	public int getQuantity() {
		return quantity;
	}

	public BigDecimal getStockAfterImport() {
		return stockAfterImport;
	}

	public LocalDateTime getImportedAt() {
		return importedAt;
	}

	public String getImportedBy() {
		return importedBy;
	}
}
