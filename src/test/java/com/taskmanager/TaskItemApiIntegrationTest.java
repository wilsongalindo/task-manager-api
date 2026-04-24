package com.taskmanager;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskmanager.application.dto.request.TaskCreateRequest;
import com.taskmanager.application.dto.request.TaskItemCreateRequest;
import com.taskmanager.application.dto.request.TaskItemUpdateRequest;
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
class TaskItemApiIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void itemCrudAndList() throws Exception {
		String taskBody = objectMapper.writeValueAsString(new TaskCreateRequest("Deploy", null, null, null));
		MvcResult taskResult = mockMvc.perform(post("/tasks").contentType(APPLICATION_JSON).content(taskBody))
				.andExpect(status().isCreated())
				.andReturn();
		long taskId = objectMapper.readTree(taskResult.getResponse().getContentAsString()).get("id").asLong();

		String item1 = objectMapper.writeValueAsString(new TaskItemCreateRequest("Migrate DB", null));
		mockMvc.perform(post("/tasks/{taskId}/items", taskId).contentType(APPLICATION_JSON).content(item1))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.title").value("Migrate DB"))
				.andExpect(jsonPath("$.completed").value(false))
				.andExpect(jsonPath("$.sortOrder").value(0));

		String item2 = objectMapper.writeValueAsString(new TaskItemCreateRequest("Smoke test", "prod"));
		MvcResult created2 = mockMvc
				.perform(post("/tasks/{taskId}/items", taskId).contentType(APPLICATION_JSON).content(item2))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.sortOrder").value(1))
				.andReturn();
		long item2Id = objectMapper.readTree(created2.getResponse().getContentAsString()).get("id").asLong();

		mockMvc.perform(get("/tasks/{taskId}/items", taskId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].title").value("Migrate DB"))
				.andExpect(jsonPath("$[1].title").value("Smoke test"));

		mockMvc.perform(get("/tasks/{taskId}/items/{itemId}", taskId, item2Id))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(item2Id))
				.andExpect(jsonPath("$.description").value("prod"));

		String update = objectMapper.writeValueAsString(new TaskItemUpdateRequest("Smoke test", "prod", true, 1));
		mockMvc.perform(put("/tasks/{taskId}/items/{itemId}", taskId, item2Id)
						.contentType(APPLICATION_JSON)
						.content(update))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.completed").value(true));

		mockMvc.perform(delete("/tasks/{taskId}/items/{itemId}", taskId, item2Id))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/tasks/{taskId}/items", taskId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1));

		mockMvc.perform(delete("/tasks/{taskId}", taskId)).andExpect(status().isNoContent());

		mockMvc.perform(get("/tasks/{taskId}/items", taskId)).andExpect(status().isNotFound());
	}

	@Test
	void duplicateSortOrderOnUpdateReturns400() throws Exception {
		String taskBody = objectMapper.writeValueAsString(new TaskCreateRequest("T", null, null, null));
		MvcResult taskResult = mockMvc.perform(post("/tasks").contentType(APPLICATION_JSON).content(taskBody))
				.andExpect(status().isCreated())
				.andReturn();
		long taskId = objectMapper.readTree(taskResult.getResponse().getContentAsString()).get("id").asLong();

		mockMvc.perform(post("/tasks/{taskId}/items", taskId)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new TaskItemCreateRequest("A", null))))
				.andExpect(status().isCreated());
		MvcResult b = mockMvc.perform(post("/tasks/{taskId}/items", taskId)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new TaskItemCreateRequest("B", null))))
				.andExpect(status().isCreated())
				.andReturn();
		long itemBId = objectMapper.readTree(b.getResponse().getContentAsString()).get("id").asLong();

		String conflict = objectMapper.writeValueAsString(new TaskItemUpdateRequest("B", null, false, 0));
		mockMvc.perform(put("/tasks/{taskId}/items/{itemId}", taskId, itemBId)
						.contentType(APPLICATION_JSON)
						.content(conflict))
				.andExpect(status().isBadRequest());
	}

	@Test
	void listItemsForMissingTaskReturns404() throws Exception {
		mockMvc.perform(get("/tasks/{taskId}/items", 999_999L)).andExpect(status().isNotFound());
	}

	@Test
	void toggleItemFlipsCompletedAndValidatesExistence() throws Exception {
		String taskBody = objectMapper.writeValueAsString(new TaskCreateRequest("Checklist", null, null, null));
		MvcResult taskResult = mockMvc.perform(post("/tasks").contentType(APPLICATION_JSON).content(taskBody))
				.andExpect(status().isCreated())
				.andReturn();
		long taskId = objectMapper.readTree(taskResult.getResponse().getContentAsString()).get("id").asLong();

		MvcResult itemRes = mockMvc.perform(post("/tasks/{taskId}/items", taskId)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new TaskItemCreateRequest("Step", null))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.completed").value(false))
				.andReturn();
		long itemId = objectMapper.readTree(itemRes.getResponse().getContentAsString()).get("id").asLong();

		mockMvc.perform(patch("/tasks/{taskId}/items/{itemId}/toggle", taskId, itemId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(itemId))
				.andExpect(jsonPath("$.completed").value(true));

		mockMvc.perform(patch("/tasks/{taskId}/items/{itemId}/toggle", taskId, itemId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.completed").value(false));

		mockMvc.perform(patch("/tasks/{taskId}/items/{itemId}/toggle", taskId, 999_999L))
				.andExpect(status().isNotFound());
	}
}
