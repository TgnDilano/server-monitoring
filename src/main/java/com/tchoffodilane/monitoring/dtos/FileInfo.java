package com.tchoffodilane.monitoring.dtos;

/**
 * File information
 */
public record FileInfo(
        String name,
        long size,
        boolean isDirectory,
        long lastModified
) {
}