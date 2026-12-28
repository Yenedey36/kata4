package software.ulpgc.kata4;

import io.javalin.Javalin;
import software.ulpgc.kata4.adapters.InMemoryTaskRepository;
import software.ulpgc.kata4.adapters.TaskHttpAdapter;
import software.ulpgc.kata4.domain.TaskService;
import software.ulpgc.kata4.ports.TaskRepository;

public class Main {

    private static final int DEFAULT_PORT = 7070;

    public static void main(String[] args) {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;

        TaskService service = createDefaultService();
        Javalin app = createApp(service);
        app.start(port);

        System.out.println("Task service running on http://localhost:" + app.port() + "/tasks");
    }

    public static TaskService createDefaultService() {
        TaskRepository repository = new InMemoryTaskRepository();
        TaskService service = new TaskService(repository);
        service.create("Prepare Kata 4 architecture", true);
        service.create("Verify HTTP routes with Javalin", false);
        return service;
    }

    public static Javalin createApp(TaskService service) {
        Javalin app = Javalin.create();
        TaskHttpAdapter adapter = new TaskHttpAdapter(service);
        adapter.registerRoutes(app);
        return app;
    }
}
