package software.ulpgc.kata4.ports;

import software.ulpgc.kata4.domain.model.Task;

import java.util.List;
import java.util.Optional;

public interface TaskRepository {
    List<Task> findAll();
    Optional<Task> findById(int id);
    Task save(Task task);
    int nextId();
}
