package software.ulpgc.kata4.adapters;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import io.javalin.Javalin;
import io.javalin.http.Context;
import software.ulpgc.kata4.domain.TaskService;
import software.ulpgc.kata4.domain.model.Task;

import java.util.List;
import java.util.NoSuchElementException;

public class TaskHttpAdapter {

    private final TaskService service;
    private final Gson gson;

    public TaskHttpAdapter(TaskService service) {
        this.service = service;
        this.gson = new GsonBuilder()
                .setPrettyPrinting()
                .create();
    }

    public void registerRoutes(Javalin app) {
        app.get("/tasks", this::list);
        app.get("/tasks/{id}", this::getById);
        app.post("/tasks", this::create);
        app.put("/tasks/{id}", this::update);
    }

    private void list(Context ctx) {
        try {
            Boolean completed = parseOptionalBoolean(ctx.queryParam("completed"));
            List<Task> tasks = service.list(completed);
            sendJson(ctx, 200, tasks);
        } catch (IllegalArgumentException e) {
            sendJson(ctx, 400, new ErrorResponseDto(e.getMessage()));
        }
    }

    private void getById(Context ctx) {
        try {
            int id = parseId(ctx.pathParam("id"));
            Task task = service.getById(id);
            sendJson(ctx, 200, task);
        } catch (IllegalArgumentException e) {
            sendJson(ctx, 400, new ErrorResponseDto(e.getMessage()));
        } catch (NoSuchElementException e) {
            sendJson(ctx, 404, new ErrorResponseDto(e.getMessage()));
        }
    }

    private void create(Context ctx) {
        try {
            TaskRequestDto dto = parseBody(ctx);
            Task created = service.create(dto.title, dto.completed);
            sendJson(ctx, 201, created);
        } catch (IllegalArgumentException e) {
            sendJson(ctx, 400, new ErrorResponseDto(e.getMessage()));
        }
    }

    private void update(Context ctx) {
        try {
            int id = parseId(ctx.pathParam("id"));
            TaskRequestDto dto = parseBody(ctx);
            Task updated = service.update(id, dto.title, dto.completed);
            sendJson(ctx, 200, updated);
        } catch (IllegalArgumentException e) {
            sendJson(ctx, 400, new ErrorResponseDto(e.getMessage()));
        } catch (NoSuchElementException e) {
            sendJson(ctx, 404, new ErrorResponseDto(e.getMessage()));
        }
    }

    private int parseId(String rawId) {
        try {
            return Integer.parseInt(rawId);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Task id must be an integer: " + rawId);
        }
    }

    private Boolean parseOptionalBoolean(String value) {
        if (value == null) {
            return null;
        }
        if (value.equalsIgnoreCase("true")) {
            return true;
        }
        if (value.equalsIgnoreCase("false")) {
            return false;
        }
        throw new IllegalArgumentException("Query parameter 'completed' must be 'true' or 'false'");
    }

    private TaskRequestDto parseBody(Context ctx) {
        try {
            TaskRequestDto dto = gson.fromJson(ctx.body(), TaskRequestDto.class);
            if (dto == null) {
                throw new IllegalArgumentException("Request body cannot be empty");
            }
            return dto;
        } catch (JsonParseException e) {
            throw new IllegalArgumentException("Invalid JSON body: " + e.getMessage());
        }
    }

    private void sendJson(Context ctx, int status, Object payload) {
        ctx.status(status)
                .contentType("application/json")
                .result(gson.toJson(payload));
    }
}
