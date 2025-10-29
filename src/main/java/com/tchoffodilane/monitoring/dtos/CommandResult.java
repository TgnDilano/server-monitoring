package com.tchoffodilane.monitoring.dtos;

/**
 * Result of a command execution
 */
public record CommandResult(String stdout, String stderr, int exitCode) {
    public boolean isSuccess() {
        return exitCode == 0;
    }
}