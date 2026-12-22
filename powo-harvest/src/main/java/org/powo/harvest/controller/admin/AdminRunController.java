package org.powo.harvest.controller.admin;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

import org.powo.harvest.service.HarvestRunService;
import org.powo.harvest.service.JobExecutionService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/runs")
public class AdminRunController extends AdminControllerSupport {

	private static final int RUN_HISTORY_LIMIT = 100;

	private final HarvestRunService harvestRunService;

	private final JobExecutionService jobExecutionService;

	public AdminRunController(
			final HarvestRunService harvestRunService,
			final JobExecutionService jobExecutionService) {
		super(harvestRunService);
		this.harvestRunService = harvestRunService;
		this.jobExecutionService = jobExecutionService;
	}

	@GetMapping
	public String list(final HttpServletRequest request, final Model model) {
		List<RunRow> runs = jobExecutionService.recentRuns(RUN_HISTORY_LIMIT).stream()
				.map(run -> new RunRow(run, AdminFormat.date(run.getStartTime()),
						AdminFormat.duration(run.getDuration())))
				.toList();
		model.addAttribute("page", page("Runs", "runs", request, model));
		model.addAttribute("runs", runs);
		return "admin/runs/list";
	}

	@PostMapping("/run-all")
	public String runAll(final RedirectAttributes redirect) {
		try {
			harvestRunService.runAll();
			redirect.addFlashAttribute("message", "Started harvesting all resources");
		} catch (IllegalStateException e) {
			redirect.addFlashAttribute("error", "A harvest is already running");
		}
		return "redirect:/admin/runs";
	}

	@PostMapping("/reindex")
	public String reindex(final RedirectAttributes redirect) {
		try {
			harvestRunService.runReindex();
			redirect.addFlashAttribute("message", "Started reindexing taxa");
		} catch (IllegalStateException e) {
			redirect.addFlashAttribute("error", "A harvest is already running");
		}
		return "redirect:/admin/runs";
	}
}
