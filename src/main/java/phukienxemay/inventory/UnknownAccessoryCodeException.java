package phukienxemay.inventory;

public class UnknownAccessoryCodeException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public UnknownAccessoryCodeException(String code) {
		super("Không tìm thấy phụ kiện có mã: " + code);
	}
}
