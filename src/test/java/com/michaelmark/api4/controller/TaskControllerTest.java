package com.michaelmark.api4.controller;

import com.michaelmark.api4.dto.CreateTaskRequest;
import com.michaelmark.api4.dto.TaskResponse;
import com.michaelmark.api4.service.TaskService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaskController.class)
public class TaskControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TaskService taskService;

    void createTask_returns201WithBody() throws Exception{
        CreateTaskRequest request = new CreateTaskRequest();
        request.setTitle("Buy milk");
        request.setDescription("2%");

        Instant now = Instant.now();

        TaskResponse response = TaskResponse.builder()
                .id(1L)
                .title(request.getTitle())
                .description(request.getDescription())
                .completed(false)
                .createdAt(now)
                .updatedAt(now)
                .build();

        when(taskService.createTask(any(CreateTaskRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Buy Milk"))
                .andExpect(jsonPath("$.completed").value(false));
    }

    @Test
    void createTask_returns400WithNoTitle() throws Exception{
        CreateTaskRequest request = new CreateTaskRequest();

        mockMvc.perform(post("/api/v1/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

}
