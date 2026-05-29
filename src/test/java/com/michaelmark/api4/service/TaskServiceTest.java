package com.michaelmark.api4.service;

import com.michaelmark.api4.dto.CreateTaskRequest;
import com.michaelmark.api4.dto.TaskResponse;
import com.michaelmark.api4.exception.TaskNotFoundException;
import com.michaelmark.api4.model.Task;
import com.michaelmark.api4.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private TaskService taskService;

    private Task existingTask;
    private final Long taskId = 1L;

    @BeforeEach
    void setUp() {
        Instant now = Instant.now();

        existingTask = Task.builder()
                .id(taskId)
                .title("Buy milk")
                .description("2%")
                .completed(false)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    @Test
    void createTask_savesAndReturnsTask() {
        CreateTaskRequest request = new CreateTaskRequest();
        request.setTitle("Buy milk");
        request.setDescription("2%");

        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> {
                    Task t = invocation.getArgument(0);
                    t.setId(taskId);
                    return t;
                });

        TaskResponse response = taskService.createTask(request);

        assertThat(response.getId()).isEqualTo(taskId);
        assertThat(response.getTitle()).isEqualTo("Buy milk");
        assertThat(response.getDescription()).isEqualTo("2%");
        assertThat(response.isCompleted()).isFalse();
        assertThat(response.getCreatedAt()).isNotNull();
        assertThat(response.getUpdatedAt()).isAfterOrEqualTo(response.getCreatedAt());
    }

    @Test
    void getTaskById_throwsWhenNotFound() {
        when(taskRepository.findById(taskId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.getTaskById(taskId))
                .isInstanceOf(TaskNotFoundException.class)
                .hasMessageContaining(taskId.toString());
    }


}
