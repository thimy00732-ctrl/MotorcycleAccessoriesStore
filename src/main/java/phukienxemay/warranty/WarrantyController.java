package phukienxemay.warranty;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
@PreAuthorize("hasAnyRole('MANAGER', 'SALES_STAFF')")
class WarrantyController {

	private final WarrantyRecordService warranty;

	WarrantyController(WarrantyRecordService warranty) {
		this.warranty = warranty;
	}

	@GetMapping("/warranty")
	String page(Model model) {
		return show(new WarrantySearchForm(), List.of(), false, model);
	}

	@PostMapping("/warranty/search")
	String search(@Valid @ModelAttribute("warrantySearchForm") WarrantySearchForm form, BindingResult errors,
			Model model) {

		if (errors.hasErrors()) {
			return show(form, List.of(), false, model);
		}

		return show(form, warranty.search(form.getKeyword()), true, model);
	}

	private String show(WarrantySearchForm form, List<WarrantyLookupResult> results, boolean searched, Model model) {
		model.addAttribute("warrantySearchForm", form);
		model.addAttribute("results", results);
		model.addAttribute("searched", searched);
		return "warranty";
	}
}
