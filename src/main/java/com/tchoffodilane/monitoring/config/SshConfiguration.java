package com.tchoffodilane.monitoring.config;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

import java.util.Optional;

@ConfigMapping(prefix = "ssh")
public interface SshConfiguration {

    String host();

    @WithDefault("22")
    int port();

    String username();

    Optional<String> password();

    Optional<String> privateKeyPath();

    Optional<String> privateKeyPassphrase();

    @WithDefault("30000")
    int connectionTimeout();

    @WithDefault("30000")
    int authTimeout();

    @WithDefault("false")
    boolean strictHostKeyChecking();

    Optional<String> knownHostsPath();
}