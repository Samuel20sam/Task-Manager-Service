package com.airtribe.taskmanager.app;

import com.airtribe.taskmanager.api.IdempotencyStore;
import com.airtribe.taskmanager.api.TaskApi;
import com.airtribe.taskmanager.event.AuditTrailListener;
import com.airtribe.taskmanager.event.ConsoleLogListener;
import com.airtribe.taskmanager.parser.BreakdownStrategy;
import com.airtribe.taskmanager.parser.ParserFactory;
import com.airtribe.taskmanager.parser.TaskParser;
import com.airtribe.taskmanager.repository.InMemoryTaskRepository;
import com.airtribe.taskmanager.service.TaskService;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Arrays;
import java.util.List;

/**
 * Wires the application together, then opens the interactive menu.
 *
 * <pre>
 * java -cp out com.airtribe.taskmanager.app.Main                    # menu; LLM if LLM_API_KEY is set, else rule-based
 * java -cp out com.airtribe.taskmanager.app.Main --offline          # menu; always rule-based, no network
 * java -cp out com.airtribe.taskmanager.app.Main --demo             # no menu: run the guided demo of every operation
 * java -cp out com.airtribe.taskmanager.app.Main --demo --offline   # guided demo, offline
 * </pre>
 */
public class Main {

    public static void main(String[] args) {
        System.out.println("Task Manager started");
        List<String> options = Arrays.asList(args);

        String apiKey = ParserFactory.apiKeyFromEnvironment();
        ParserFactory.Mode mode = options.contains("--offline")
                ? ParserFactory.Mode.RULE_BASED
                : ParserFactory.Mode.AUTO;
        ParserFactory.Mode resolved = ParserFactory.resolve(mode, apiKey);
        System.out.println("AI features: " + (resolved == ParserFactory.Mode.LLM
                ? "language model (LLM_API_KEY is set)"
                : "rule-based parser, offline (set LLM_API_KEY to use the language model)"));

        TaskParser parser = ParserFactory.createTaskParser(mode, apiKey);
        BreakdownStrategy breakdown = ParserFactory.createBreakdownStrategy(mode, apiKey);
        TaskService service = new TaskService(InMemoryTaskRepository.getInstance(), parser, breakdown);
        ConsoleLogListener consoleLog = new ConsoleLogListener();
        AuditTrailListener audit = new AuditTrailListener();
        service.addListener(consoleLog);
        service.addListener(audit);
        TaskApi api = new TaskApi(service, IdempotencyStore.getInstance());

        GuidedDemo demo = new GuidedDemo(api, service, consoleLog, audit);
        if (options.contains("--demo")) {
            demo.run();
            return;
        }
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        new ConsoleMenu(api, demo, in, System.out).run();
    }
}
