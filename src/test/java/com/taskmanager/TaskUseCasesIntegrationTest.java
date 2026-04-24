package com.taskmanager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskmanager.domain.TaskStatus;
import com.taskmanager.application.dto.request.TaskCreateItemRequest;
import com.taskmanager.application.dto.request.TaskCreateRequest;
import com.taskmanager.application.dto.request.TaskCreateWithItemsRequest;
import com.taskmanager.application.dto.request.TaskItemCreateRequest;
import com.taskmanager.application.dto.request.TaskItemUpsertRequest;
import com.taskmanager.application.dto.request.TaskUpdateRequest;
import com.taskmanager.application.dto.request.TaskWithItemsUpdateRequest;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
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
class TaskUseCasesIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void createWithItemsPersistsChecklistInProgramado() throws Exception {
		TaskCreateWithItemsRequest body = new TaskCreateWithItemsRequest(
				"Onboarding",
				"new hire",
				null,
				List.of(
						new TaskCreateItemRequest("Desk", null, 0),
						new TaskCreateItemRequest("Badge", "building access", 1)));
		MvcResult res = mockMvc.perform(post("/tasks/with-items")
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(body)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.task.title").value("Onboarding"))
				.andExpect(jsonPath("$.task.status").value("PROGRAMADO"))
				.andExpect(jsonPath("$.items.length()").value(2))
				.andExpect(jsonPath("$.items[0].title").value("Desk"))
				.andExpect(jsonPath("$.items[0].completed").value(false))
				.andExpect(jsonPath("$.items[0].sortOrder").value(0))
				.andExpect(jsonPath("$.items[1].title").value("Badge"))
				.andExpect(jsonPath("$.items[1].completed").value(false))
				.andReturn();
		long taskId = objectMapper.readTree(res.getResponse().getContentAsString()).get("task").get("id").asLong();
		mockMvc.perform(get("/tasks/{taskId}/items", taskId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2));
	}

	@Test
	void updateTaskDropsItemsMissingFromPayloadAndCreatesNewRows() throws Exception {
		long taskId = createTask("Deploy");
		mockMvc.perform(post("/tasks/{taskId}/items", taskId)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new TaskItemCreateRequest("Step A", null))))
				.andExpect(status().isCreated());
		mockMvc.perform(post("/tasks/{taskId}/items", taskId)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new TaskItemCreateRequest("Step B", null))))
				.andExpect(status().isCreated());

		TaskWithItemsUpdateRequest body = new TaskWithItemsUpdateRequest(
				"Deploy v2",
				"notes",
				TaskStatus.EN_EJECUCION,
				null,
				List.of(new TaskItemUpsertRequest(null, "Only step", null, false, 0)));
		mockMvc.perform(put("/tasks/{id}/with-items", taskId)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(body)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.task.title").value("Deploy v2"))
				.andExpect(jsonPath("$.task.status").value("EN_EJECUCION"))
				.andExpect(jsonPath("$.items.length()").value(1))
				.andExpect(jsonPath("$.items[0].title").value("Only step"));
	}

	@Test
	void updateTaskUpdatesExistingItemsInPlaceAndPreservesIds() throws Exception {
		long taskId = createTask("Checklist");
		mockMvc.perform(post("/tasks/{taskId}/items", taskId)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new TaskItemCreateRequest("A", null))))
				.andExpect(status().isCreated());
		mockMvc.perform(post("/tasks/{taskId}/items", taskId)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new TaskItemCreateRequest("B", null))))
				.andExpect(status().isCreated());

		JsonNode itemsBefore =
				objectMapper.readTree(mockMvc.perform(get("/tasks/{taskId}/items", taskId))
						.andExpect(status().isOk())
						.andReturn()
						.getResponse()
						.getContentAsString());
		long idA = itemsBefore.get(0).get("id").asLong();
		long idB = itemsBefore.get(1).get("id").asLong();

		TaskWithItemsUpdateRequest body = new TaskWithItemsUpdateRequest(
				"Checklist v2",
				null,
				TaskStatus.EN_EJECUCION,
				null,
				List.of(
						new TaskItemUpsertRequest(idA, "A prime", null, true, 1),
						new TaskItemUpsertRequest(idB, "B", "desc", false, 0)));
		mockMvc.perform(put("/tasks/{id}/with-items", taskId)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(body)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items.length()").value(2));

		JsonNode itemsAfter =
				objectMapper.readTree(mockMvc.perform(get("/tasks/{taskId}/items", taskId))
						.andExpect(status().isOk())
						.andReturn()
						.getResponse()
						.getContentAsString());
		assertThat(itemsAfter.get(0).get("id").asLong()).isEqualTo(idB);
		assertThat(itemsAfter.get(0).get("title").asText()).isEqualTo("B");
		assertThat(itemsAfter.get(1).get("id").asLong()).isEqualTo(idA);
		assertThat(itemsAfter.get(1).get("title").asText()).isEqualTo("A prime");
		assertThat(itemsAfter.get(1).get("completed").asBoolean()).isTrue();
	}

	@Test
	void searchByQueryMatchesTitle() throws Exception {
		String token = "SearchToken-" + UUID.randomUUID();
		createTask(token);
		createTask("Other");
		mockMvc.perform(get("/tasks").param("q", token).param("page", "0").param("size", "20"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].title").value(token));
	}

	@Test
	void searchTasksMatchesTitleOrDescriptionWithOptionalStatusAndPagination() throws Exception {
		String token = "SearchApi-" + UUID.randomUUID();
		createTask("ignore");
		createTask("title-has-" + token);
		createTask("other", "description has " + token + " inside");
		long terminalId = createTask(token + "-terminal");
		mockMvc.perform(put("/tasks/{id}", terminalId)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new TaskUpdateRequest(token + "-terminal", null, TaskStatus.EN_EJECUCION, null))))
				.andExpect(status().isOk());
		mockMvc.perform(put("/tasks/{id}", terminalId)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new TaskUpdateRequest(token + "-terminal", null, TaskStatus.FINALIZADA, null))))
				.andExpect(status().isOk());

		mockMvc.perform(get("/tasks/search").param("q", token).param("size", "50"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(3));

		mockMvc.perform(get("/tasks/search")
						.param("q", token)
						.param("status", "PROGRAMADO")
						.param("size", "50"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(2));

		mockMvc.perform(get("/tasks/search")
						.param("q", token)
						.param("page", "0")
						.param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(2))
				.andExpect(jsonPath("$.totalElements").value(3));
	}

	@Test
	void pendingTasksListsProgramadoWithExecutionOnOrBeforeNowPaginated() throws Exception {
		OffsetDateTime past = OffsetDateTime.now().minusDays(1);
		OffsetDateTime future = OffsetDateTime.now().plusDays(7);
		mockMvc.perform(post("/tasks")
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new TaskCreateRequest("Exec-past", null, null, null, past))))
				.andExpect(status().isCreated());
		mockMvc.perform(post("/tasks")
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new TaskCreateRequest("Exec-future", null, null, null, future))))
				.andExpect(status().isCreated());
		mockMvc.perform(post("/tasks")
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new TaskCreateRequest("No-exec", null, null, null))))
				.andExpect(status().isCreated());
		mockMvc.perform(post("/tasks")
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new TaskCreateRequest("Started", null, null, null, past))))
				.andExpect(status().isCreated());
		long startedId = objectMapper
				.readTree(mockMvc.perform(get("/tasks/search")
								.param("q", "Started")
								.param("size", "5"))
						.andExpect(status().isOk())
						.andReturn()
						.getResponse()
						.getContentAsString())
				.get("content")
				.get(0)
				.get("id")
				.asLong();
		mockMvc.perform(put("/tasks/{id}", startedId)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new TaskUpdateRequest("Started", null, TaskStatus.EN_EJECUCION, null))))
				.andExpect(status().isOk());

		mockMvc.perform(get("/tasks/pending").param("size", "50"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].title").value("Exec-past"));

		mockMvc.perform(post("/tasks")
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new TaskCreateRequest("Exec-past-2", null, null, null, past))))
				.andExpect(status().isCreated());
		mockMvc.perform(post("/tasks")
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new TaskCreateRequest("Exec-past-3", null, null, null, past))))
				.andExpect(status().isCreated());

		mockMvc.perform(get("/tasks/pending").param("page", "0").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(2))
				.andExpect(jsonPath("$.totalElements").value(3));
	}

	@Test
	void titleContainsAndDescriptionContainsAreAndComposed() throws Exception {
		String marker = "SplitSearch-" + UUID.randomUUID();
		createTask(marker, "body has UNIQUEXYZ token");
		createTask(marker, "other body without token");
		mockMvc.perform(get("/tasks")
						.param("titleContains", marker)
						.param("descriptionContains", "UNIQUEXYZ")
						.param("size", "50"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].title").value(marker));
	}

	@Test
	void pendingFilterExcludesTerminalTasks() throws Exception {
		long openId = createTask("Open work");
		long closedId = createTask("Done work");
		mockMvc.perform(put("/tasks/{id}", closedId)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new TaskUpdateRequest("Done work", null, TaskStatus.EN_EJECUCION, null))))
				.andExpect(status().isOk());
		mockMvc.perform(put("/tasks/{id}", closedId)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new TaskUpdateRequest("Done work", null, TaskStatus.FINALIZADA, null))))
				.andExpect(status().isOk());

		JsonNode root = objectMapper.readTree(
				mockMvc.perform(get("/tasks").param("pending", "true").param("size", "50"))
						.andExpect(status().isOk())
						.andReturn()
						.getResponse()
						.getContentAsString());
		List<Long> pendingIds = new ArrayList<>();
		for (JsonNode n : root.get("content")) {
			pendingIds.add(n.get("id").asLong());
			assertThat(n.get("status").asText()).isIn("PROGRAMADO", "EN_EJECUCION");
		}
		assertThat(pendingIds).contains(openId).doesNotContain(closedId);
	}

	@Test
	void alertsIncludeOverdueAndDueSoon() throws Exception {
		OffsetDateTime past = OffsetDateTime.now().minusDays(2);
		OffsetDateTime soon = OffsetDateTime.now().plusDays(2);
		createTaskWithDueDate("Late task", past);
		createTaskWithDueDate("Soon task", soon);

		MvcResult res = mockMvc.perform(get("/api/alerts")).andExpect(status().isOk()).andReturn();
		JsonNode arr = objectMapper.readTree(res.getResponse().getContentAsString());
		assertThat(arr.isArray()).isTrue();
		assertThat(arr.toString()).contains("OVERDUE");
		assertThat(arr.toString()).contains("DUE_SOON");
	}

	private long createTask(String title) throws Exception {
		return createTask(title, null);
	}

	private long createTask(String title, String description) throws Exception {
		MvcResult r = mockMvc.perform(post("/tasks")
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new TaskCreateRequest(title, description, null, null))))
				.andExpect(status().isCreated())
				.andReturn();
		return objectMapper.readTree(r.getResponse().getContentAsString()).get("id").asLong();
	}

	private void createTaskWithDueDate(String title, OffsetDateTime due) throws Exception {
		ObjectMapper om = objectMapper;
		var node = om.createObjectNode();
		node.put("title", title);
		node.putNull("description");
		node.put("status", "PROGRAMADO");
		node.put("dueDate", due.toString());
		mockMvc.perform(post("/tasks").contentType(APPLICATION_JSON).content(node.toString()))
				.andExpect(status().isCreated());
	}
}
