package phukienxemay.warranty;

import jakarta.validation.constraints.NotBlank;

public class WarrantySearchForm {

	@NotBlank(message = "{warranty.keyword.required}")
	private String keyword;

	public String getKeyword() {
		return keyword;
	}

	public void setKeyword(String keyword) {
		this.keyword = keyword;
	}
}
