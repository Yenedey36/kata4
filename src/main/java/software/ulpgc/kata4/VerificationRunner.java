package software.ulpgc.kata4;

import io.javalin.Javalin;
import software.ulpgc.kata4.adapters.InMemoryTaskRepository;
import software.ulpgc.kata4.domain.TaskService;
import software.ulpgc.kata4.domain.model.Task;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.NoSuchElementException;

public class VerificationRunner {

    public static void main(String[] args) throws IOException, InterruptedException {
        verifyDomainWithoutServer();
        verifyHttpEndpoints();
    }

    private static void verifyDomainWithoutServer() {
        System.out.println("=== 1. Domain verification (without Javalin) ===");
        TaskService service = new TaskService(new InMemoryTaskRepository());

        Task created = service.create("Write domain tests", false);
        check("Create task assigns id 1", created.id() == 1 && created.title().equals("Write domain tests"));

        Task updated = service.update(created.id(), "Write domain tests (done)", true);
        check("Update task modifies title and status", updated.completed() && updated.title().endsWith("(done)"));

        List<Task> completedOnly = service.list(true);
        check("Filter completed tasks returns 1 item", completedOnly.size() == 1);

        boolean blankTitleRejected = false;
        try {
            service.create("   ", false);
        } catch (IllegalArgumentException e) {
            blankTitleRejected = true;
        }
        check("Blank title throws IllegalArgumentException", blankTitleRejected);

        boolean missingIdRejected = false;
        try {
            service.getById(999);
        } catch (NoSuchElementException e) {
            missingIdRejected = true;
        }
        check("Unknown id throws NoSuchElementException", missingIdRejected);
    }

    private static void verifyHttpEndpoints() throws IOException, InterruptedException {
        System.out.println("\n=== 2. HTTP verification (Javalin + HttpClient) ===");
        Javalin app = Main.createApp(Main.createDefaultService());
        app.start(0);
        String baseUrl = "http://127.0.0.1:" + app.port();

        try (HttpClient client = HttpClient.newHttpClient()) {
            // GET /tasks
            HttpResponse<String> listAll = send(client, "GET", baseUrl + "/tasks", null);
            check("GET /tasks -> 200 & JSON", listAll.statusCode() == 200 && isJson(listAll));
            printResponse("GET /tasks", listAll);

            // GET /tasks?completed=true
            HttpResponse<String> listCompleted = send(client, "GET", baseUrl + "/tasks?completed=true", null);
            check("GET /tasks?completed=true -> 200", listCompleted.statusCode() == 200
                    && listCompleted.body().contains("Prepare Kata 4 architecture")
                    && !listCompleted.body().contains("Verify HTTP routes"));

            // POST /tasks (valid)
            String createBody = """
                    {"title": "Record Kata 4 video", "completed": false}
                    """;
            HttpResponse<String> created = send(client, "POST", baseUrl + "/tasks", createBody);
            check("POST /tasks -> 201 & JSON", created.statusCode() == 201 && isJson(created));
            printResponse("POST /tasks", created);

            // Verify creation persisted via GET /tasks/3
            HttpResponse<String> fetchedCreated = send(client, "GET", baseUrl + "/tasks/3", null);
            check("GET /tasks/3 -> 200 (persisted)", fetchedCreated.statusCode() == 200
                    && fetchedCreated.body().contains("Record Kata 4 video"));

            // PUT /tasks/3 (valid)
            String updateBody = """
                    {"title": "Record Kata 4 video", "completed": true}
                    """;
            HttpResponse<String> updated = send(client, "PUT", baseUrl + "/tasks/3", updateBody);
            check("PUT /tasks/3 -> 200 & JSON", updated.statusCode() == 200 && isJson(updated));
            printResponse("PUT /tasks/3", updated);

            // Verify update persisted via GET /tasks/3
            HttpResponse<String> fetchedUpdated = send(client, "GET", baseUrl + "/tasks/3", null);
            check("GET /tasks/3 -> completed is now true", fetchedUpdated.statusCode() == 200
                    && fetchedUpdated.body().contains("\"completed\": true"));

            // Invalid requests (400 and 404)
            HttpResponse<String> blankTitle = send(client, "POST", baseUrl + "/tasks", "{\"title\": \"   \"}");
            check("POST /tasks (blank title) -> 400", blankTitle.statusCode() == 400 && isJson(blankTitle));
            printResponse("POST /tasks (invalid)", blankTitle);

            HttpResponse<String> malformedJson = send(client, "POST", baseUrl + "/tasks", "{invalid json");
            check("POST /tasks (malformed JSON) -> 400", malformedJson.statusCode() == 400 && isJson(malformedJson));

            HttpResponse<String> invalidId = send(client, "GET", baseUrl + "/tasks/abc", null);
            check("GET /tasks/abc -> 400", invalidId.statusCode() == 400 && isJson(invalidId));

            HttpResponse<String> notFound = send(client, "GET", baseUrl + "/tasks/999", null);
            check("GET /tasks/999 -> 404", notFound.statusCode() == 404 && isJson(notFound));
            printResponse("GET /tasks/999 (not found)", notFound);

            HttpResponse<String> updateNotFound = send(client, "PUT", baseUrl + "/tasks/999", updateBody);
            check("PUT /tasks/999 -> 404", updateNotFound.statusCode() == 404 && isJson(updateNotFound));
        } finally {
            app.stop();
        }
    }

    private static HttpResponse<String> send(HttpClient client, String method, String url, String jsonBody)
            throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url));
        if (jsonBody != null) {
            builder.header("Content-Type", "application/json");
            builder.method(method, HttpRequest.BodyPublishers.ofString(jsonBody));
        } else {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        }
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static boolean isJson(HttpResponse<String> response) {
        return response.headers().firstValue("Content-Type")
                .map(value -> value.contains("application/json"))
                .orElse(false);
    }

    private static void check(String description, boolean condition) {
        System.out.println((condition ? "[OK]   " : "[FAIL] ") + description);
    }

    private static void printResponse(String label, HttpResponse<String> response) {
        System.out.println("  -> " + label + " (HTTP " + response.statusCode() + "):\n" + response.body());
    }
}
