package com.tchoffodilane.monitoring.dtos;

public record CommandResponse(
        String stdout,
        String stderr,
        int exitCode,
        String status
) {
}
