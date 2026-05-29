package com.michaelmark.api4.repository;

import com.michaelmark.api4.model.Task;
import org.springframework.context.annotation.Primary;
import org.springframework.data.jpa.repository.JpaRepository;

@Primary
public interface DatabaseTaskRepository extends JpaRepository<Task, Long>, TaskRepository {
}
