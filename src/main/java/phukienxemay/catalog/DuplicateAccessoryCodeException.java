package phukienxemay.catalog;

public class DuplicateAccessoryCodeException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public DuplicateAccessoryCodeException(String code) {
		super("Mã phụ kiện đã tồn tại: " + code);
	}
}
