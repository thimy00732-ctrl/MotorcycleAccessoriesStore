package phukienxemay.catalog;

public class InvalidVehicleTypeSelectionException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public InvalidVehicleTypeSelectionException() {
		super("Đã chọn loại xe không hợp lệ. Vui lòng tải lại biểu mẫu.");
	}
}
