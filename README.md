# Kata 4 — Task Web Service with Javalin

Small Java web service built with **Javalin** and **Gson** following a ports-and-adapters architecture. It exposes a task management domain (`Task`) over HTTP, validates inputs, returns `application/json` responses with appropriate HTTP status codes, and keeps all domain and use-case logic free of framework dependencies.

## Video Walkthrough

* **Video link:** [Video](https://drive.google.com/file/d/1GhGoYLg0vJWyCP-BX1ojtHeWVSUn6e0F/view?usp=sharing)
* **Main branch:** `master` (contains the final evaluable version; development performed on `develop`)

---

## Objective

Expose Java domain operations as an HTTP web service with Javalin while maintaining a clean separation between:

* **Domain & use cases (`domain`):** pure business logic and validation, testable without starting the server.
* **Ports (`ports`):** repository contract decoupling persistence from business rules.
* **Adapters (`adapters`):** in-memory storage, DTOs, Javalin HTTP route handlers, and Gson serialization.

---

## Requirements and Tech Stack

* **JDK:** OpenJDK 24 (`maven.compiler.source` and `maven.compiler.target` set to `24`)
* **Build tool:** Apache Maven
* **Dependencies (`pom.xml`):**
  * `io.javalin:javalin:6.4.0` (embedded HTTP server and routing)
  * `org.slf4j:slf4j-simple:2.0.16` (console logging for Javalin startup/shutdown)
  * `com.google.code.gson:gson:2.11.0` (JSON serialization and deserialization)
* **Verification client:** `java.net.http.HttpClient` (standard JDK library)

---

## Project Structure

```text
src/main/java/software/ulpgc/kata4/
├── Main.java                       # Server entry point (default port 7070) and app wiring
├── VerificationRunner.java         # Domain checks (no server) + automated HTTP verification
├── domain/
│   ├── TaskService.java            # Use case and validation rules (no Javalin/Gson imports)
│   └── model/
│       └── Task.java               # Immutable domain record (id, title, completed)
├── ports/
│   └── TaskRepository.java         # Persistence port interface
└── adapters/
    ├── InMemoryTaskRepository.java # Thread-safe in-memory repository (ConcurrentHashMap + AtomicInteger)
    ├── TaskRequestDto.java         # Input DTO for POST/PUT JSON bodies
    ├── ErrorResponseDto.java       # Standard JSON error payload ({"error": "..."})
    └── TaskHttpAdapter.java        # Javalin input adapter handling routes, Gson, and status codes
```

---

## HTTP API Contract

* **Base URL (default):** `http://localhost:7070` (configurable via `args[0]`)
* **Response content type:** `application/json`
* **Initial seed data loaded on startup:**
  1. `id: 1` — `"Prepare Kata 4 architecture"` (`completed: true`)
  2. `id: 2` — `"Verify HTTP routes with Javalin"` (`completed: false`)

| Method & Route | Parameters / Body | Success | Error Responses |
| :--- | :--- | :--- | :--- |
| `GET /tasks` | Optional query param: `?completed=true` or `false` | `200 OK` — JSON array of tasks | `400 Bad Request` (invalid `completed` value) |
| `GET /tasks/{id}` | Path param: positive integer `id` | `200 OK` — JSON task object | `400 Bad Request` (non-integer or `<= 0` id), `404 Not Found` (unknown id) |
| `POST /tasks` | JSON body: `{"title": "...", "completed": false}` | `201 Created` — created task with assigned `id` | `400 Bad Request` (empty body, malformed JSON, or blank/null `title`) |
| `PUT /tasks/{id}` | Path param `id` + JSON body: `{"title": "...", "completed": true}` | `200 OK` — updated task object | `400 Bad Request` (invalid id, JSON, or blank `title`), `404 Not Found` (unknown id) |


```

## Reproducible Request Examples

### Bash / Linux / macOS (`curl`)

#### 1. List all tasks (`GET /tasks` → `200 OK`)

```bash
curl -i http://localhost:7070/tasks
```

Response:

```json
[
  {
    "id": 1,
    "title": "Prepare Kata 4 architecture",
    "completed": true
  },
  {
    "id": 2,
    "title": "Verify HTTP routes with Javalin",
    "completed": false
  }
]
```

#### 2. Filter completed tasks (`GET /tasks?completed=true` → `200 OK`)

```bash
curl -i "http://localhost:7070/tasks?completed=true"
```

#### 3. Create a task (`POST /tasks` → `201 Created`)

```bash
curl -i -X POST http://localhost:7070/tasks \
  -H "Content-Type: application/json" \
  -d '{"title":"Record Kata 4 video","completed":false}'
```

Response:

```json
{
  "id": 3,
  "title": "Record Kata 4 video",
  "completed": false
}
```

#### 4. Verify creation persisted (`GET /tasks/3` → `200 OK`)

```bash
curl -i http://localhost:7070/tasks/3
```

#### 5. Update a task (`PUT /tasks/3` → `200 OK`)

```bash
curl -i -X PUT http://localhost:7070/tasks/3 \
  -H "Content-Type: application/json" \
  -d '{"title":"Record Kata 4 video","completed":true}'
```

Response:

```json
{
  "id": 3,
  "title": "Record Kata 4 video",
  "completed": true
}
```

#### 6. Invalid input examples (`400 Bad Request` and `404 Not Found`)

```bash
# Blank title -> 400
curl -i -X POST http://localhost:7070/tasks \
  -H "Content-Type: application/json" \
  -d '{"title":"   ","completed":false}'
# Response: {"error": "Task title cannot be null or blank"}

# Non-numeric id -> 400
curl -i http://localhost:7070/tasks/abc
# Response: {"error": "Task id must be an integer: abc"}

# Non-existent resource -> 404
curl -i http://localhost:7070/tasks/999
# Response: {"error": "Task not found with id: 999"}
```

### Windows PowerShell (`curl.exe`)

Pipe the JSON body through stdin to avoid quote-escaping issues:

```powershell
'{"title":"Record Kata 4 video","completed":false}' | curl.exe -i -X POST http://localhost:7070/tasks -H "Content-Type: application/json" -d "@-"
'{"title":"Record Kata 4 video","completed":true}'  | curl.exe -i -X PUT http://localhost:7070/tasks/3 -H "Content-Type: application/json" -d "@-"
'{"title":"   ","completed":false}'                 | curl.exe -i -X POST http://localhost:7070/tasks -H "Content-Type: application/json" -d "@-"
```

---

## Verification Evidence

In addition to manual `curl` checks against `Main`, `VerificationRunner` executes both isolated domain tests and end-to-end HTTP checks automatically (starting Javalin on an ephemeral port `0` and sending requests with `HttpClient`):

```bash
mvn exec:java -Dexec.mainClass="software.ulpgc.kata4.VerificationRunner"
```

### Verified checks (all passing, exit code `0`)

1. **Domain logic without Javalin (`TaskService`):**
   * Creating a task assigns `id = 1` and stores the trimmed title.
   * Updating modifies title and completion status.
   * Filtering by `completed = true` returns only matching tasks.
   * Blank title throws `IllegalArgumentException`.
   * Unknown id (`999`) throws `NoSuchElementException`.
2. **HTTP endpoints (Javalin + `HttpClient`):**
   * `GET /tasks` → `200 OK`, `application/json` (returns initial tasks `1` and `2`).
   * `GET /tasks?completed=true` → `200 OK` (returns only completed task `1`).
   * `POST /tasks` (valid JSON) → `201 Created`, `application/json` (creates task `3`).
   * `GET /tasks/3` → `200 OK` (confirms created task is persisted in memory).
   * `PUT /tasks/3` (valid JSON) → `200 OK`, `application/json` (sets `completed` to `true`).
   * `GET /tasks/3` → `200 OK` (confirms update persisted: `"completed": true`).
   * `POST /tasks` (blank title) → `400 Bad Request` (`"Task title cannot be null or blank"`).
   * `POST /tasks` (malformed JSON) → `400 Bad Request`.
   * `GET /tasks/abc` → `400 Bad Request`.
   * `GET /tasks/999` → `404 Not Found` (`"Task not found with id: 999"`).
   * `PUT /tasks/999` → `404 Not Found`.
