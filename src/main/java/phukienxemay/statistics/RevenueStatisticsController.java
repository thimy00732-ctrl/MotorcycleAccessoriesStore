package phukienxemay.statistics;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@PreAuthorize("hasRole('MANAGER')")
class RevenueStatisticsController {

	private final RevenueStatisticsService statistics;

	RevenueStatisticsController(RevenueStatisticsService statistics) {
		this.statistics = statistics;
	}

	@GetMapping("/statistics/revenue")
	String revenue(@RequestParam(defaultValue = "DAY") RevenuePeriod period, Model model) {
		model.addAttribute("title", "Thống kê doanh thu");
		model.addAttribute("period", period);
		model.addAttribute("entries", statistics.findRevenue(period));
		return "statistics/revenue";
	}
}
