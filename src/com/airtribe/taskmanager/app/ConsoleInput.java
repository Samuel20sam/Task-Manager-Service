package com.airtribe.taskmanager.app;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;

/**
 * Reads answers from the console for {@link ConsoleMenu}. Every method prints a prompt, reads one
 * line and trims it. When input ends, it throws {@link InputClosedException} so the menu can stop
 * cleanly instead of looping forever.
 */
final class ConsoleInput {

    private final BufferedReader in;
    private final PrintStream out;

    ConsoleInput(BufferedReader in, PrintStream out) {
        this.in = in;
        this.out = out;
    }

    /** The answer, trimmed. Can be empty. */
    String readLine(String prompt) {
        out.print(prompt);
        out.flush();
        String line;
        try {
            line = in.readLine();
        } catch (IOException e) {
            throw new InputClosedException();
        }
        if (line == null) {
            throw new InputClosedException();
        }
        return line.trim();
    }

    /** The answer, or null when the user just presses Enter. */
    String readOptional(String prompt) {
        String answer = readLine(prompt);
        return answer.isEmpty() ? null : answer;
    }

    /** Asks again until the answer is a whole number. */
    int readInt(String prompt) {
        while (true) {
            Integer value = parseInt(readLine(prompt));
            if (value != null) {
                return value;
            }
            out.println("Please enter a whole number.");
        }
    }

    /** A whole number, or {@code defaultValue} when the user just presses Enter. */
    int readInt(String prompt, int defaultValue) {
        while (true) {
            String answer = readLine(prompt);
            if (answer.isEmpty()) {
                return defaultValue;
            }
            Integer value = parseInt(answer);
            if (value != null) {
                return value;
            }
            out.println("Please enter a whole number, or press Enter for " + defaultValue + ".");
        }
    }

    /** true, false, or null when the user just presses Enter. Asks again for anything else. */
    Boolean readOptionalBoolean(String prompt) {
        while (true) {
            String answer = readLine(prompt);
            if (answer.isEmpty()) {
                return null;
            }
            if (answer.equalsIgnoreCase("true")) {
                return Boolean.TRUE;
            }
            if (answer.equalsIgnoreCase("false")) {
                return Boolean.FALSE;
            }
            out.println("Please type true or false, or press Enter to skip.");
        }
    }

    /** True only for "y" or "yes". */
    boolean confirm(String prompt) {
        String answer = readLine(prompt);
        return answer.equalsIgnoreCase("y") || answer.equalsIgnoreCase("yes");
    }

    private static Integer parseInt(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
