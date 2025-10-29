package com.tchoffodilane.monitoring.services;

import io.quarkus.runtime.Startup;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import org.apache.sshd.client.SshClient;
import org.jboss.logging.Logger;

/**
 * Manages the SSH client lifecycle
 */
@Startup
@ApplicationScoped
public class SshClientManager {

    private static final Logger LOG = Logger.getLogger(SshClientManager.class);

    private SshClient sshClient;

    @PostConstruct
    void initialize() {
        LOG.info("Initializing SSH client");
        sshClient = SshClient.setUpDefaultClient();

        // Configure the client
        sshClient.setServerKeyVerifier((clientSession, remoteAddress, serverKey) -> {
            // In production, implement proper host key verification
            LOG.debug("Server key verification for: " + remoteAddress);
            return true; // Accept all for now - CHANGE THIS IN PRODUCTION!
        });

        sshClient.start();
        LOG.info("SSH client started successfully");
    }

    @PreDestroy
    void cleanup() {
        if (sshClient != null && sshClient.isStarted()) {
            LOG.info("Stopping SSH client");
            try {
                sshClient.stop();
                LOG.info("SSH client stopped successfully");
            } catch (Exception e) {
                LOG.error("Error stopping SSH client", e);
            }
        }
    }

    public SshClient getClient() {
        if (sshClient == null || !sshClient.isStarted()) {
            throw new IllegalStateException("SSH client is not initialized or started");
        }
        return sshClient;
    }
}