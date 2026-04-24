package com.taskmanager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.taskmanager.domain.TaskStatus;
import com.taskmanager.application.dto.request.TaskCreateRequest;
import com.taskmanager.application.dto.request.TaskStatusChangeRequest;
import com.taskmanager.application.dto.request.TaskUpdateRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TaskApiIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void crudAndList() throws Exception {
		String createBody = objectMapper.writeValueAsString(new TaskCreateRequest("Buy milk", "2%", null, null));
		MvcResult created = mockMvc.perform(post("/tasks").contentType(APPLICATION_JSON).content(createBody))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.title").value("Buy milk"))
				.andExpect(jsonPath("$.status").value("PROGRAMADO"))
				.andReturn();

		long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

		mockMvc.perform(get("/tasks/{id}", id))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.title").value("Buy milk"));

		String toProgress = objectMapper.writeValueAsString(
				new TaskUpdateRequest("Buy milk", "2%", TaskStatus.EN_EJECUCION, null));
		mockMvc.perform(put("/tasks/{id}", id).contentType(APPLICATION_JSON).content(toProgress))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("EN_EJECUCION"));

		String updateBody = objectMapper.writeValueAsString(
				new TaskUpdateRequest("Buy milk", "Organic", TaskStatus.FINALIZADA, null));
		mockMvc.perform(put("/tasks/{id}", id).contentType(APPLICATION_JSON).content(updateBody))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("FINALIZADA"))
				.andExpect(jsonPath("$.description").value("Organic"));

		mockMvc.perform(get("/tasks").param("page", "0").param("size", "10"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isArray())
				.andExpect(jsonPath("$.content[0].id").value(id));

		mockMvc.perform(delete("/tasks/{id}", id)).andExpect(status().isNoContent());

		mockMvc.perform(get("/tasks/{id}", id)).andExpect(status().isNotFound());
	}

	@Test
	void createWithInvalidTitleReturns400() throws Exception {
		String body = objectMapper.writeValueAsString(new TaskCreateRequest("", null, null, null));
		MvcResult result = mockMvc.perform(post("/tasks").contentType(APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest())
				.andReturn();
		JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
		assertThat(root.get("message").asText()).isEqualTo("Validation failed");
		assertThat(root.get("fieldErrors")).isNotEmpty();
	}

	@Test
	void createWithNonProgramadoStatusReturns400() throws Exception {
		ObjectNode body = objectMapper.createObjectNode();
		body.put("title", "X");
		body.put("status", "EN_EJECUCION");
		mockMvc.perform(post("/tasks").contentType(APPLICATION_JSON).content(body.toString()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("New tasks must start in PROGRAMADO state"));
	}

	@Test
	void changeStatusUsesStateMachineAndRejectsInvalidTransition() throws Exception {
		String createBody = objectMapper.writeValueAsString(new TaskCreateRequest("T", null, null, null));
		MvcResult created = mockMvc.perform(post("/tasks").contentType(APPLICATION_JSON).content(createBody))
				.andExpect(status().isCreated())
				.andReturn();
		long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

		String patchOk = objectMapper.writeValueAsString(new TaskStatusChangeRequest(TaskStatus.EN_EJECUCION));
		mockMvc.perform(patch("/tasks/{id}/status", id).contentType(APPLICATION_JSON).content(patchOk))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("EN_EJECUCION"));

		String patchBad = objectMapper.writeValueAsString(new TaskStatusChangeRequest(TaskStatus.PROGRAMADO));
		mockMvc.perform(patch("/tasks/{id}/status", id).contentType(APPLICATION_JSON).content(patchBad))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Invalid status transition: EN_EJECUCION -> PROGRAMADO"));
	}

	@Test
	void invalidTransitionProgramadoToFinalizadaReturns400() throws Exception {
		String createBody = objectMapper.writeValueAsString(new TaskCreateRequest("T", null, null, null));
		MvcResult created = mockMvc.perform(post("/tasks").contentType(APPLICATION_JSON).content(createBody))
				.andExpect(status().isCreated())
				.andReturn();
		long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

		String bad = objectMapper.writeValueAsString(new TaskUpdateRequest("T", null, TaskStatus.FINALIZADA, null));
		mockMvc.perform(put("/tasks/{id}", id).contentType(APPLICATION_JSON).content(bad))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Invalid status transition: PROGRAMADO -> FINALIZADA"));
	}

	@Test
	void changeStatusFromTerminalStateReturns400() throws Exception {
		String createBody = objectMapper.writeValueAsString(new TaskCreateRequest("T", null, null, null));
		MvcResult created = mockMvc.perform(post("/tasks").contentType(APPLICATION_JSON).content(createBody))
				.andExpect(status().isCreated())
				.andReturn();
		long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();
		mockMvc.perform(put("/tasks/{id}", id)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new TaskUpdateRequest("T", null, TaskStatus.EN_EJECUCION, null))))
				.andExpect(status().isOk());
		mockMvc.perform(put("/tasks/{id}", id)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new TaskUpdateRequest("T", null, TaskStatus.FINALIZADA, null))))
				.andExpect(status().isOk());

		String patch = objectMapper.writeValueAsString(new TaskStatusChangeRequest(TaskStatus.EN_EJECUCION));
		mockMvc.perform(patch("/tasks/{id}/status", id).contentType(APPLICATION_JSON).content(patch))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Cannot change status from a terminal state"));
	}

	@Test
	void cannotChangeStatusFromTerminalState() throws Exception {
		String createBody = objectMapper.writeValueAsString(new TaskCreateRequest("T", null, null, null));
		MvcResult created = mockMvc.perform(post("/tasks").contentType(APPLICATION_JSON).content(createBody))
				.andExpect(status().isCreated())
				.andReturn();
		long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

		mockMvc.perform(put("/tasks/{id}", id)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new TaskUpdateRequest("T", null, TaskStatus.EN_EJECUCION, null))))
				.andExpect(status().isOk());
		mockMvc.perform(put("/tasks/{id}", id)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new TaskUpdateRequest("T", null, TaskStatus.FINALIZADA, null))))
				.andExpect(status().isOk());

		String reopen = objectMapper.writeValueAsString(new TaskUpdateRequest("T", "x", TaskStatus.EN_EJECUCION, null));
		mockMvc.perform(put("/tasks/{id}", id).contentType(APPLICATION_JSON).content(reopen))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Cannot change status from a terminal state"));
	}
}
