package com.taskmanager.infrastructure.scheduling;

import com.taskmanager.application.AlertService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class AlertPollJob {

	private final AlertService alertService;

	@Scheduled(fixedRateString = "${app.alerts.poll-ms:3600000}")
	public void pollAlerts() {
		log.debug("Scheduled alert poll: {} alerts", alertService.listAlerts().size());
	}
}
