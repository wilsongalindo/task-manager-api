package com.taskmanager.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {

	@Bean
	public OpenAPI taskManagerOpenApi() {
		return new OpenAPI()
				.info(new Info()
						.title("Task Manager API")
						.description("REST API for tasks, checklist items, search, and alerts.")
						.version("0.0.1"));
	}
}
