package com.tchoffodilane.monitoring.apis;

import com.tchoffodilane.monitoring.dtos.*;
import com.tchoffodilane.monitoring.services.SftpService;
import com.tchoffodilane.monitoring.services.SshService;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;

import java.util.List;

/**
 * REST API for SSH operations
 */
@Path("/ssh")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SshResource {
    private static final Logger LOG = Logger.getLogger(SshResource.class);

    @Inject
    SshService sshService;

    @Inject
    SftpService sftpService;

    /**
     * Test SSH connection
     */
    @GET
    @Path("/test")
    public Response testConnection() {
        try {
            boolean connected = sshService.testConnection();
            if (connected) {
                return Response.ok(new StatusResponse("success", "SSH connection successful"))
                        .build();
            } else {
                return Response.status(Response.Status.SERVICE_UNAVAILABLE)
                        .entity(new StatusResponse("error", "SSH connection failed"))
                        .build();
            }
        } catch (Exception e) {
            LOG.error("Error testing connection", e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(new StatusResponse("error", e.getMessage()))
                    .build();
        }
    }

    /**
     * Execute a remote command
     */
    @POST
    @Path("/execute")
    public Response executeCommand(CommandRequest request) {
        if (request.command() == null || request.command().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new StatusResponse("error", "Command is required"))
                    .build();
        }

        try {
            CommandResult result = sshService.executeCommand(request.command());
            return Response.ok(new CommandResponse(
                    result.stdout(),
                    result.stderr(),
                    result.exitCode(),
                    result.isSuccess() ? "success" : "error"
            )).build();

        } catch (Exception e) {
            LOG.error("Error executing command", e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(new StatusResponse("error", e.getMessage()))
                    .build();
        }
    }

    /**
     * List files in a directory
     */
    @GET
    @Path("/sftp/list")
    public Response listFiles(@QueryParam("path") @DefaultValue("/") String path) {
        try {
            List<FileInfo> files = sftpService.listFiles(path);
            return Response.ok(files).build();
        } catch (Exception e) {
            LOG.error("Error listing files", e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(new StatusResponse("error", e.getMessage()))
                    .build();
        }
    }

    /**
     * Check if file exists
     */
    @GET
    @Path("/sftp/exists")
    public Response fileExists(@QueryParam("path") String path) {
        if (path == null || path.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new StatusResponse("error", "Path is required"))
                    .build();
        }

        try {
            boolean exists = sftpService.fileExists(path);
            return Response.ok(new FileExistsResponse(exists, path)).build();
        } catch (Exception e) {
            LOG.error("Error checking file existence", e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(new StatusResponse("error", e.getMessage()))
                    .build();
        }
    }

    /**
     * Upload file content
     */
    @POST
    @Path("/sftp/upload")
    @Consumes(MediaType.TEXT_PLAIN)
    public Response uploadFile(
            @QueryParam("path") String remotePath,
            String content) {

        if (remotePath == null || remotePath.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new StatusResponse("error", "Remote path is required"))
                    .build();
        }

        try {
            sftpService.uploadFile(content.getBytes(), remotePath);
            return Response.ok(new StatusResponse("success", "File uploaded successfully"))
                    .build();
        } catch (Exception e) {
            LOG.error("Error uploading file", e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(new StatusResponse("error", e.getMessage()))
                    .build();
        }
    }

    /**
     * Download file content
     */
    @GET
    @Path("/sftp/download")
    @Produces(MediaType.TEXT_PLAIN)
    public Response downloadFile(@QueryParam("path") String remotePath) {
        if (remotePath == null || remotePath.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new StatusResponse("error", "Remote path is required"))
                    .build();
        }

        try {
            byte[] content = sftpService.downloadFile(remotePath);
            return Response.ok(new String(content))
                    .build();
        } catch (Exception e) {
            LOG.error("Error downloading file", e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(new StatusResponse("error", e.getMessage()))
                    .build();
        }
    }

    /**
     * Delete a file
     */
    @DELETE
    @Path("/sftp/delete")
    public Response deleteFile(@QueryParam("path") String remotePath) {
        if (remotePath == null || remotePath.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new StatusResponse("error", "Remote path is required"))
                    .build();
        }

        try {
            sftpService.deleteFile(remotePath);
            return Response.ok(new StatusResponse("success", "File deleted successfully"))
                    .build();
        } catch (Exception e) {
            LOG.error("Error deleting file", e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(new StatusResponse("error", e.getMessage()))
                    .build();
        }
    }

    /**
     * Create a directory
     */
    @POST
    @Path("/sftp/mkdir")
    public Response createDirectory(DirectoryRequest request) {
        if (request.path() == null || request.path().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new StatusResponse("error", "Path is required"))
                    .build();
        }

        try {
            sftpService.createDirectory(request.path());
            return Response.ok(new StatusResponse("success", "Directory created successfully"))
                    .build();
        } catch (Exception e) {
            LOG.error("Error creating directory", e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(new StatusResponse("error", e.getMessage()))
                    .build();
        }
    }
}