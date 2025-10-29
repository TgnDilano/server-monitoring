package com.tchoffodilane.monitoring.services;

import com.tchoffodilane.monitoring.dtos.FileInfo;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.apache.sshd.client.session.ClientSession;
import org.apache.sshd.sftp.client.SftpClient;
import org.apache.sshd.sftp.client.SftpClientFactory;
import org.apache.sshd.sftp.common.SftpException;
import org.jboss.logging.Logger;
import org.apache.sshd.sftp.common.SftpConstants;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Service for SFTP operations
 */
@ApplicationScoped
public class SftpService {

    private static final Logger LOG = Logger.getLogger(SftpService.class);

    @Inject
    SshService sshService;

    /**
     * Upload a file to remote server
     */
    public void uploadFile(String localPath, String remotePath) throws Exception {
        LOG.infof("Uploading file: %s -> %s", localPath, remotePath);

        Path localFile = Paths.get(localPath);
        if (!Files.exists(localFile)) {
            throw new FileNotFoundException("Local file not found: " + localPath);
        }

        try (ClientSession session = sshService.createSession();
             SftpClient sftpClient = SftpClientFactory.instance().createSftpClient(session)) {

            try (InputStream inputStream = Files.newInputStream(localFile);
                 OutputStream outputStream = sftpClient.write(remotePath)) {

                inputStream.transferTo(outputStream);
            }

            LOG.infof("File uploaded successfully: %s", remotePath);
        }
    }

    /**
     * Upload file from byte array
     */
    public void uploadFile(byte[] content, String remotePath) throws Exception {
        LOG.infof("Uploading content to: %s", remotePath);

        try (ClientSession session = sshService.createSession();
             SftpClient sftpClient = SftpClientFactory.instance().createSftpClient(session)) {

            try (ByteArrayInputStream inputStream = new ByteArrayInputStream(content);
                 OutputStream outputStream = sftpClient.write(remotePath)) {

                inputStream.transferTo(outputStream);
            }

            LOG.infof("Content uploaded successfully: %s", remotePath);
        }
    }

    /**
     * Download a file from remote server
     */
    public void downloadFile(String remotePath, String localPath) throws Exception {
        LOG.infof("Downloading file: %s -> %s", remotePath, localPath);

        Path localFile = Paths.get(localPath);
        Files.createDirectories(localFile.getParent());

        try (ClientSession session = sshService.createSession();
             SftpClient sftpClient = SftpClientFactory.instance().createSftpClient(session)) {

            try (InputStream inputStream = sftpClient.read(remotePath);
                 OutputStream outputStream = Files.newOutputStream(localFile)) {

                inputStream.transferTo(outputStream);
            }

            LOG.infof("File downloaded successfully: %s", localPath);
        }
    }

    /**
     * Download file as byte array
     */
    public byte[] downloadFile(String remotePath) throws Exception {
        LOG.infof("Downloading file to memory: %s", remotePath);

        try (ClientSession session = sshService.createSession();
             SftpClient sftpClient = SftpClientFactory.instance().createSftpClient(session)) {

            try (InputStream inputStream = sftpClient.read(remotePath);
                 ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

                inputStream.transferTo(outputStream);
                return outputStream.toByteArray();
            }
        }
    }

    /**
     * List files in a remote directory
     */
    public List<FileInfo> listFiles(String remotePath) throws Exception {
        LOG.infof("Listing files in: %s", remotePath);

        try (ClientSession session = sshService.createSession();
             SftpClient sftpClient = SftpClientFactory.instance().createSftpClient(session)) {

            List<FileInfo> files = new ArrayList<>();

            for (SftpClient.DirEntry entry : sftpClient.readDir(remotePath)) {
                String filename = entry.getFilename();
                // Skip . and ..
                if (".".equals(filename) || "..".equals(filename)) {
                    continue;
                }

                SftpClient.Attributes attrs = entry.getAttributes();
                files.add(new FileInfo(
                        filename,
                        attrs.getSize(),
                        attrs.isDirectory(),
                        attrs.getModifyTime().toMillis()
                ));
            }

            LOG.infof("Found %d files in %s", files.size(), remotePath);
            return files;
        }
    }

    /**
     * Delete a remote file
     */
    public void deleteFile(String remotePath) throws Exception {
        LOG.infof("Deleting file: %s", remotePath);

        try (ClientSession session = sshService.createSession();
             SftpClient sftpClient = SftpClientFactory.instance().createSftpClient(session)) {

            sftpClient.remove(remotePath);
            LOG.infof("File deleted successfully: %s", remotePath);
        }
    }

    /**
     * Create a remote directory
     */
    public void createDirectory(String remotePath) throws Exception {
        LOG.infof("Creating directory: %s", remotePath);

        try (ClientSession session = sshService.createSession();
             SftpClient sftpClient = SftpClientFactory.instance().createSftpClient(session)) {

            sftpClient.mkdir(remotePath);
            LOG.infof("Directory created successfully: %s", remotePath);
        }
    }

    /**
     * Check if a remote file exists
     */
    public boolean fileExists(String remotePath) throws Exception {
        LOG.infof("Checking if file exists: %s", remotePath);

        try (ClientSession session = sshService.createSession();
             SftpClient sftpClient = SftpClientFactory.instance().createSftpClient(session)) {

            try {
                sftpClient.stat(remotePath);
                return true;
            } catch (SftpException e) {
                if (e.getStatus() == SftpConstants.SSH_FX_NO_SUCH_FILE) {
                    return false;
                }
                throw e;
            }
        }
    }
}