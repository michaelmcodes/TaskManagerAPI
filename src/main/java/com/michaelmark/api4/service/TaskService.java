package com.michaelmark.api4.service;

import com.michaelmark.api4.dto.CreateTaskRequest;
import com.michaelmark.api4.dto.TaskResponse;
import com.michaelmark.api4.dto.UpdateTaskRequest;
import com.michaelmark.api4.exception.TaskNotFoundException;
import com.michaelmark.api4.model.Task;
import com.michaelmark.api4.repository.TaskRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

@Service
public class TaskService {
    private final TaskRepository taskRepository;

    public TaskService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    public TaskResponse createTask(CreateTaskRequest request) {
        Instant now = Instant.now();

        Task task = Task.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .completed(false)
                .createdAt(now)
                .updatedAt(now)
                .build();

        Task saved = taskRepository.save(task);
        return toResponse(saved);
    }

    public List<TaskResponse> getAllTasks(Boolean completed, String sortBy, String order) {
        Stream<Task> stream = taskRepository.findAll().stream();

        if(completed != null) {
            stream = stream.filter(task -> task.isCompleted() == completed);
        }

        Comparator<Task> comparator = buildComparator(sortBy);

        if("asc".equalsIgnoreCase(order)) {
            stream = stream.sorted(comparator);
        } else {
            stream = stream.sorted(comparator.reversed());
        }

        return stream.map(this::toResponse).toList();
    }

    public TaskResponse getTaskById(Long id) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));

        return toResponse(task);
    }

    private Comparator<Task> buildComparator(String sortBy) {
        if(sortBy == null) {
            return Comparator.comparing(Task::getCreatedAt);
        }

        return switch (sortBy.toLowerCase().trim()) {
            case "title" -> Comparator.comparing(Task::getTitle);
            case "updatedat" -> Comparator.comparing(Task::getUpdatedAt);
            case "createdat" -> Comparator.comparing(Task::getCreatedAt);
            default -> Comparator.comparing(Task::getCreatedAt);
        };
    }

    public TaskResponse markComplete(Long id) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));

        task.setCompleted(true);

        Task saved = taskRepository.save(task);
        return toResponse(task);
    }

    public void deleteTask(Long id) {
        taskRepository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));

        taskRepository.deleteById(id);
    }

    public TaskResponse updateTask(Long id, UpdateTaskRequest request) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));

        if(request.getTitle() != null) {
            task.setTitle(request.getTitle());
        }

        if(request.getDescription() != null) {
            task.setDescription(request.getDescription());
        }

        task.setUpdatedAt(Instant.now());

        Task saved = taskRepository.save(task);
        return toResponse(saved);
    }

    private TaskResponse toResponse(Task task) {
        return TaskResponse.builder()
                .id(task.getId())
                .title(task.getTitle())
                .description(task.getDescription())
                .completed(task.isCompleted())
                .createdAt(task.getCreatedAt())
                .updatedAt(task.getUpdatedAt())
                .build();
    }
}
