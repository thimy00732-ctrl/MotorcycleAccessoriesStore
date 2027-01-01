package phukienxemay.catalog;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
@PreAuthorize("hasAnyRole('MANAGER', 'SALES_STAFF')")
class ProductController {

	private final AccessoryService accessories;

	ProductController(AccessoryService accessories) {
		this.accessories = accessories;
	}

	@GetMapping("/products")
	String list(@RequestParam(required = false) String keyword,
			@RequestParam(required = false) Long vehicleTypeId, Model model) {

		model.addAttribute("accessories", accessories.search(keyword, vehicleTypeId));
		model.addAttribute("vehicleTypes", accessories.findVehicleTypes());
		model.addAttribute("keyword", keyword == null ? "" : keyword);
		model.addAttribute("selectedVehicleTypeId", vehicleTypeId);
		return "products/list";
	}

	@GetMapping("/products/new")
	@PreAuthorize("hasRole('MANAGER')")
	String createForm(Model model) {
		return showForm(new AccessoryForm(), "products.addTitle", "/products", model);
	}

	@PostMapping("/products")
	@PreAuthorize("hasRole('MANAGER')")
	String create(@Valid @ModelAttribute("accessoryForm") AccessoryForm form, BindingResult errors, Model model) {

		form.validate(errors);
		if (!errors.hasErrors()) {
			try {
				accessories.create(form);
				return "redirect:/products";
			} catch (DuplicateAccessoryCodeException ex) {
				errors.rejectValue("code", "accessory.code.duplicate", ex.getMessage());
			} catch (InvalidVehicleTypeSelectionException ex) {
				errors.rejectValue("vehicleTypeIds", "accessory.vehicleTypes.invalid", ex.getMessage());
			}
		}

		return showForm(form, "products.addTitle", "/products", model);
	}

	@GetMapping("/products/{code}/edit")
	@PreAuthorize("hasRole('MANAGER')")
	String editForm(@PathVariable String code, Model model) {

		var accessory = accessories.findOptionalByCode(code)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		return showForm(accessories.toForm(accessory), "products.editTitle", "/products/" + accessory.getCode(), model);
	}

	@PostMapping("/products/{code}")
	@PreAuthorize("hasRole('MANAGER')")
	String update(@PathVariable String code, @Valid @ModelAttribute("accessoryForm") AccessoryForm form,
			BindingResult errors, Model model) {

		form.validate(errors);
		if (!errors.hasErrors()) {
			try {
				accessories.update(code, form);
				return "redirect:/products";
			} catch (DuplicateAccessoryCodeException ex) {
				errors.rejectValue("code", "accessory.code.duplicate", ex.getMessage());
			} catch (InvalidVehicleTypeSelectionException ex) {
				errors.rejectValue("vehicleTypeIds", "accessory.vehicleTypes.invalid", ex.getMessage());
			}
		}

		return showForm(form, "products.editTitle", "/products/" + code, model);
	}

	@PostMapping("/products/{code}/stop-selling")
	@PreAuthorize("hasRole('MANAGER')")
	String stopSelling(@PathVariable String code) {
		accessories.stopSelling(code);
		return "redirect:/products";
	}

	private String showForm(AccessoryForm form, String pageTitle, String formAction, Model model) {

		model.addAttribute("accessoryForm", form);
		model.addAttribute("vehicleTypes", accessories.findVehicleTypes());
		model.addAttribute("accessoryTypes", AccessoryType.values());
		model.addAttribute("pageTitle", pageTitle);
		model.addAttribute("formAction", formAction);
		return "products/form";
	}
}
