package com.airtribe.taskmanager.app;

import com.airtribe.taskmanager.api.ApiResponse;
import com.airtribe.taskmanager.api.TaskApi;
import com.airtribe.taskmanager.model.TaskRequest;
import com.airtribe.taskmanager.query.TaskQuery;

import java.io.BufferedReader;
import java.io.PrintStream;
import java.util.List;
import java.util.Map;

/**
 * The interactive console menu. Each option asks for its inputs, calls one {@link TaskApi}
 * operation and prints the {@link ApiResponse}. The menu holds no business rules: everything
 * typed goes to the API as raw text, so the API's own validation decides what is accepted.
 *
 * <p>The input and output streams are passed in, so the TestRunner can drive the menu with
 * scripted input.
 */
public class ConsoleMenu {

    private static final String DIVIDER = "==================== Task Manager ====================";

    private final TaskApi api;
    private final Runnable guidedDemo;
    private final ConsoleInput input;
    private final PrintStream out;

    public ConsoleMenu(TaskApi api, Runnable guidedDemo, BufferedReader in, PrintStream out) {
        this.api = api;
        this.guidedDemo = guidedDemo;
        this.input = new ConsoleInput(in, out);
        this.out = out;
    }

    /** Shows the menu until the user chooses 0 or the input ends. */
    public void run() {
        try {
            while (true) {
                printMenu();
                String choice = input.readLine("Choose an option: ");
                if (choice.equals("0")) {
                    out.println("Goodbye.");
                    return;
                }
                handle(choice);
            }
        } catch (InputClosedException e) {
            out.println();
            out.println("Input closed. Goodbye.");
        }
    }

    private void printMenu() {
        out.println();
        out.println(DIVIDER);
        out.println(" Tasks");
        out.println("   1. Create a task");
        out.println("   2. Create a task from a sentence");
        out.println("   3. View a task");
        out.println("   4. List tasks (filter, search, sort, page)");
        out.println("   5. List tasks by priority");
        out.println("   6. Update a task");
        out.println("   7. Delete a task (and its subtasks)");
        out.println(" Subtasks");
        out.println("   8. Add a subtask");
        out.println("   9. List subtasks");
        out.println("  10. Break a task into subtasks");
        out.println(" Other");
        out.println("  11. Run the guided demo");
        out.println("   0. Exit");
    }

    private void handle(String choice) {
        switch (choice) {
            case "1": createTask(); break;
            case "2": createTaskFromText(); break;
            case "3": viewTask(); break;
            case "4": listTasks(); break;
            case "5": listByPriority(); break;
            case "6": updateTask(); break;
            case "7": deleteTask(); break;
            case "8": createSubtask(); break;
            case "9": listSubtasks(); break;
            case "10": breakDownTask(); break;
            case "11": runGuidedDemo(); break;
            default:
                out.println("Unknown option '" + choice + "'. Type one of the numbers above.");
        }
    }

    // ------------------------------------------------------------------ options

    private void createTask() {
        TaskRequest request = readNewTask();
        String key = input.readOptional("Idempotency key (press Enter to skip): ");
        show(api.createTask(request, key));
    }

    private void createTaskFromText() {
        String text = input.readLine("Describe the task in one sentence: ");
        String key = input.readOptional("Idempotency key (press Enter to skip): ");
        show(api.createTaskFromText(text, key));
    }

    private void viewTask() {
        show(api.getTask(input.readInt("Task ID: ")));
    }

    private void listTasks() {
        TaskQuery query = TaskQuery.builder()
                .completed(input.readOptionalBoolean("Only completed (true) or only open (false)? Press Enter for both: "))
                .priority(input.readOptional("Priority LOW, MEDIUM or HIGH (press Enter for any): "))
                .search(input.readOptional("Search the title and description for (press Enter to skip): "))
                .sortBy(input.readOptional("Sort by createdAt or dueDate (press Enter for createdAt): "))
                .order(input.readOptional("Order asc or desc (press Enter for asc): "))
                .page(input.readInt("Page (press Enter for 1): ", TaskQuery.DEFAULT_PAGE))
                .pageSize(input.readInt("Tasks per page (press Enter for 10): ", TaskQuery.DEFAULT_PAGE_SIZE))
                .build();
        show(api.listTasks(query));
    }

    private void listByPriority() {
        show(api.listByPriority(input.readLine("Priority LOW, MEDIUM or HIGH: ")));
    }

    /** Shows the current values; pressing Enter keeps a value. */
    private void updateTask() {
        int id = input.readInt("Task ID: ");
        ApiResponse current = api.getTask(id);
        if (!current.isSuccess()) {
            show(current);
            return;
        }
        Map<String, Object> task = body(current);
        out.println("Press Enter to keep the value in [brackets]. Type none to clear an optional value.");
        TaskRequest request = new TaskRequest(
                keep("Title", task.get("title")),
                keep("Description", task.get("description")),
                keep("Completed (true or false)", task.get("completed")),
                keepOrClear("Due date YYYY-MM-DD", task.get("dueDate")),
                keep("Priority LOW, MEDIUM or HIGH", task.get("priority")),
                keepOrClear("Repeats DAILY, WEEKLY, MONTHLY or YEARLY", task.get("recurrence")));
        show(api.updateTask(id, request));
    }

    private void deleteTask() {
        show(api.deleteTask(input.readInt("Task ID: ")));
    }

    private void createSubtask() {
        int parentId = input.readInt("Parent task ID: ");
        show(api.createSubtask(parentId, readNewTask()));
    }

    private void listSubtasks() {
        show(api.listSubtasks(input.readInt("Parent task ID: ")));
    }

    private void breakDownTask() {
        int id = input.readInt("Task ID to break down: ");
        String key = input.readOptional("Idempotency key (press Enter to skip): ");
        show(api.breakDownTask(id, key));
    }

    private void runGuidedDemo() {
        if (!input.confirm("The guided demo clears the task list first. Continue? (y/n): ")) {
            out.println("Demo cancelled.");
            return;
        }
        guidedDemo.run();
        out.println("The tasks the demo created are still in the list, so you can look at them from the menu.");
    }

    // ------------------------------------------------------------------ input helpers

    /** The fields of a new task. Optional fields become null when the user presses Enter. */
    private TaskRequest readNewTask() {
        return new TaskRequest(
                input.readLine("Title: "),
                input.readLine("Description: "),
                input.readOptional("Completed? true or false (press Enter for false): "),
                input.readOptional("Due date YYYY-MM-DD (press Enter to skip): "),
                input.readOptional("Priority LOW, MEDIUM or HIGH (press Enter for MEDIUM): "),
                input.readOptional("Repeats DAILY, WEEKLY, MONTHLY or YEARLY (press Enter to skip): "));
    }

    private String keep(String label, Object current) {
        String value = current == null ? "" : String.valueOf(current);
        String answer = input.readLine(label + " [" + value + "]: ");
        return answer.isEmpty() ? value : answer;
    }

    private String keepOrClear(String label, Object current) {
        String value = current == null ? null : String.valueOf(current);
        String answer = input.readLine(label + " [" + (value == null ? "none" : value) + "]: ");
        if (answer.isEmpty()) {
            return value;
        }
        return answer.equalsIgnoreCase("none") ? null : answer;
    }

    // ------------------------------------------------------------------ output

    /**
     * Prints the status, then the body. Lists are shown one task per line so they stay readable;
     * everything else is shown as indented JSON, exactly as the API returned it.
     */
    private void show(ApiResponse response) {
        out.println("Response: " + response.getStatus() + " " + reason(response.getStatus()));
        Map<String, Object> body = body(response);
        Object items = body == null ? null : body.get("items");
        if (!response.isSuccess() || !(items instanceof List)) {
            out.println(response.toPrettyJson());
            return;
        }
        List<?> tasks = (List<?>) items;
        if (tasks.isEmpty()) {
            out.println("  (no tasks)");
        }
        for (Object item : tasks) {
            out.println("  " + taskLine(asMap(item)));
        }
        if (body.containsKey("totalPages")) {
            out.println("  Page " + body.get("page") + " of " + body.get("totalPages")
                    + ", " + body.get("totalItems") + " matching task(s)");
        } else {
            out.println("  " + body.get("totalItems") + " task(s)");
        }
    }

    /** One line per task, in the same style as Task.toString(). */
    private static String taskLine(Map<String, Object> task) {
        StringBuilder sb = new StringBuilder();
        sb.append('#').append(task.get("id"))
                .append(Boolean.TRUE.equals(task.get("completed")) ? " [x] " : " [ ] ")
                .append(task.get("title"))
                .append(" (").append(task.get("priority"));
        if (task.get("dueDate") != null) {
            sb.append(", due ").append(task.get("dueDate"));
        }
        if (task.get("recurrence") != null) {
            sb.append(", ").append(task.get("recurrence"));
        }
        if (task.get("parentId") != null) {
            sb.append(", subtask of #").append(task.get("parentId"));
        }
        return sb.append(')').toString();
    }

    private static String reason(int status) {
        switch (status) {
            case 200: return "OK";
            case 201: return "Created";
            case 400: return "Bad Request";
            case 404: return "Not Found";
            case 422: return "Unprocessable Entity";
            case 500: return "Internal Server Error";
            case 502: return "Bad Gateway";
            case 503: return "Service Unavailable";
            default: return "";
        }
    }

    private static Map<String, Object> body(ApiResponse response) {
        return response.getBody() instanceof Map ? asMap(response.getBody()) : null;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object value) {
        return (Map<String, Object>) value;
    }
}
