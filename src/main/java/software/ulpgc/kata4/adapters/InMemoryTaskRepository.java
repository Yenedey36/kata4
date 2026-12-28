package software.ulpgc.kata4.adapters;

import software.ulpgc.kata4.domain.model.Task;
import software.ulpgc.kata4.ports.TaskRepository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class InMemoryTaskRepository implements TaskRepository {

    private final Map<Integer, Task> storage = new ConcurrentHashMap<>();
    private final AtomicInteger sequence = new AtomicInteger(0);

    @Override
    public List<Task> findAll() {
        return storage.values().stream()
                .sorted(Comparator.comparingInt(Task::id))
                .toList();
    }

    @Override
    public Optional<Task> findById(int id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public Task save(Task task) {
        storage.put(task.id(), task);
        return task;
    }

    @Override
    public int nextId() {
        return sequence.incrementAndGet();
    }
}
