package com.taskmanager.api;

import com.taskmanager.application.AlertService;
import com.taskmanager.application.dto.response.AlertResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
public class AlertController {

	private final AlertService alertService;

	@GetMapping
	public List<AlertResponse> list() {
		return alertService.listAlerts();
	}
}
