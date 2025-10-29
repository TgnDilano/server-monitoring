package com.tchoffodilane.monitoring.services;

import com.tchoffodilane.monitoring.config.SshConfiguration;
import com.tchoffodilane.monitoring.dtos.CommandResult;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.apache.sshd.client.session.ClientSession;
import org.apache.sshd.common.keyprovider.FileKeyPairProvider;
import org.jboss.logging.Logger;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * Service for SSH operations
 */
@ApplicationScoped
public class SshService {

    private static final Logger LOG = Logger.getLogger(SshService.class);

    @Inject
    SshClientManager clientManager;

    @Inject
    SshConfiguration config;

    /**
     * Create and authenticate a new SSH session
     */
    public ClientSession createSession() throws Exception {
        LOG.debugf("Creating SSH session to %s@%s:%d",
                config.username(), config.host(), config.port());

        ClientSession session = clientManager.getClient()
                .connect(config.username(), config.host(), config.port())
                .verify(config.connectionTimeout(), TimeUnit.MILLISECONDS)
                .getSession();

        // Authenticate using password or private key
        if (config.password().isPresent()) {
            LOG.debug("Authenticating with password");
            session.addPasswordIdentity(config.password().get());
        } else if (config.privateKeyPath().isPresent()) {
            LOG.debug("Authenticating with private key");
            FileKeyPairProvider keyProvider = new FileKeyPairProvider(
                    Paths.get(config.privateKeyPath().get())
            );

            if (config.privateKeyPassphrase().isPresent()) {
                // Set passphrase if provided
                keyProvider.setPasswordFinder((session1, resourceKey, retryIndex) ->
                        config.privateKeyPassphrase().get()
                );
            }

            session.setKeyIdentityProvider(keyProvider);
        } else {
            throw new IllegalStateException("No authentication method configured");
        }

        // Perform authentication
        session.auth().verify(config.authTimeout(), TimeUnit.MILLISECONDS);
        LOG.info("SSH session authenticated successfully");

        return session;
    }

    /**
     * Execute a remote command
     */
    public CommandResult executeCommand(String command) {
        LOG.infof("Executing command: %s", command);

        try (ClientSession session = createSession()) {
            ByteArrayOutputStream stdout = new ByteArrayOutputStream();
            ByteArrayOutputStream stderr = new ByteArrayOutputStream();

            // Execute the command
            session.executeRemoteCommand(
                    command,
                    stdout,
                    stderr,
                    StandardCharsets.UTF_8
            );

            String stdoutStr = stdout.toString(StandardCharsets.UTF_8);
            String stderrStr = stderr.toString(StandardCharsets.UTF_8);

            LOG.debugf("Command output: %s", stdoutStr);
            if (!stderrStr.isEmpty()) {
                LOG.debugf("Command stderr: %s", stderrStr);
            }

            return new CommandResult(stdoutStr, stderrStr, 0);

        } catch (Exception e) {
            LOG.error("Error executing command: " + command, e);
            return new CommandResult("", e.getMessage(), 1);
        }
    }

    /**
     * Execute a command with a custom timeout
     */
    public CommandResult executeCommand(String command, long timeout, TimeUnit unit) {
        LOG.infof("Executing command with timeout %d %s: %s", timeout, unit, command);

        try (ClientSession session = createSession()) {
            ByteArrayOutputStream stdout = new ByteArrayOutputStream();
            ByteArrayOutputStream stderr = new ByteArrayOutputStream();

            session.executeRemoteCommand(
                    command,
                    stdout,
                    stderr,
                    StandardCharsets.UTF_8
            );

            return new CommandResult(
                    stdout.toString(StandardCharsets.UTF_8),
                    stderr.toString(StandardCharsets.UTF_8),
                    0
            );

        } catch (Exception e) {
            LOG.error("Error executing command: " + command, e);
            return new CommandResult("", e.getMessage(), 1);
        }
    }

    /**
     * Test SSH connectivity
     */
    public boolean testConnection() {
        LOG.info("Testing SSH connection");
        try (ClientSession session = createSession()) {
            boolean connected = session.isOpen() && session.isAuthenticated();
            LOG.infof("Connection test result: %s", connected ? "SUCCESS" : "FAILED");
            return connected;
        } catch (Exception e) {
            LOG.error("Connection test failed", e);
            return false;
        }
    }
}