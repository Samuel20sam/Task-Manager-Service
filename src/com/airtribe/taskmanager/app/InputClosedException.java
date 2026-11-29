package com.airtribe.taskmanager.app;

/** Thrown by {@link ConsoleInput} when there is no more input (Ctrl+D / Ctrl+Z, or the end of piped input). */
class InputClosedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    InputClosedException() {
        super("input closed");
    }
}
