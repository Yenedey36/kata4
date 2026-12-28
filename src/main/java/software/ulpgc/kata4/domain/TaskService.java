package software.ulpgc.kata4.domain;

import software.ulpgc.kata4.domain.model.Task;
import software.ulpgc.kata4.ports.TaskRepository;

import java.util.List;
import java.util.NoSuchElementException;

public class TaskService {

    private final TaskRepository repository;

    public TaskService(TaskRepository repository) {
        this.repository = repository;
    }

    public List<Task> list(Boolean completed) {
        List<Task> tasks = repository.findAll();
        if (completed == null) {
            return tasks;
        }
        return tasks.stream()
                .filter(task -> task.completed() == completed)
                .toList();
    }

    public Task getById(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("Task id must be a positive integer");
        }
        return repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Task not found with id: " + id));
    }

    public Task create(String title, boolean completed) {
        String validTitle = validateTitle(title);
        Task task = new Task(repository.nextId(), validTitle, completed);
        return repository.save(task);
    }

    public Task update(int id, String title, boolean completed) {
        if (id <= 0) {
            throw new IllegalArgumentException("Task id must be a positive integer");
        }
        String validTitle = validateTitle(title);
        if (repository.findById(id).isEmpty()) {
            throw new NoSuchElementException("Task not found with id: " + id);
        }
        Task updated = new Task(id, validTitle, completed);
        return repository.save(updated);
    }

    private String validateTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Task title cannot be null or blank");
        }
        return title.trim();
    }
}
