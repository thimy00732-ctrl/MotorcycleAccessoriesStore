package phukienxemay.inventory;

public class UnknownStockImportCodeException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public UnknownStockImportCodeException(String code) {
		super("Không tìm thấy phiếu nhập có mã: " + code);
	}
}
