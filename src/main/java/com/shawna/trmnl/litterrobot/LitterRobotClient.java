package com.shawna.trmnl.litterrobot;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public final class LitterRobotClient {

    private static final Duration PROCESS_TIMEOUT = Duration.ofMinutes(1);

    private final Path pythonDirectory;
    private final Path envFile;
    private final ObjectMapper objectMapper;

    public LitterRobotClient(
            Path pythonDirectory,
            Path envFile
    ) {
        this.pythonDirectory = pythonDirectory.toAbsolutePath();
        this.envFile = envFile == null
                ? null
                : envFile.toAbsolutePath();

        this.objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule());
    }

    public LitterRobotModels.Status fetchStatus() {
        ProcessBuilder processBuilder = new ProcessBuilder(buildCommand());
        processBuilder.directory(pythonDirectory.toFile());

        try {
            Process process = processBuilder.start();

            try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
                Future<String> stdoutFuture = executor.submit(
                        () -> readStream(process.getInputStream())
                );

                Future<String> stderrFuture = executor.submit(
                        () -> readStream(process.getErrorStream())
                );

                boolean completed = process.waitFor(
                        PROCESS_TIMEOUT.toSeconds(),
                        TimeUnit.SECONDS
                );

                if (!completed) {
                    process.destroyForcibly();

                    throw new IllegalStateException(
                            "Litter Robot Python process timed out"
                    );
                }

                String stdout = getFuture(stdoutFuture);
                String stderr = getFuture(stderrFuture);

                if (process.exitValue() != 0) {
                    throw new IllegalStateException(
                            "Litter Robot Python process failed with exit code "
                                    + process.exitValue()
                                    + System.lineSeparator()
                                    + stderr
                    );
                }

                if (stdout.isBlank()) {
                    throw new IllegalStateException(
                            "Litter Robot Python process returned no JSON"
                    );
                }

                return objectMapper.readValue(
                        stdout,
                        LitterRobotModels.Status.class
                );
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Interrupted while running Litter Robot Python process",
                    exception
            );
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to run or parse Litter Robot Python process",
                    exception
            );
        }
    }

    private List<String> buildCommand() {
        List<String> command = new ArrayList<>();

        command.add("uv");
        command.add("run");

        if (envFile != null) {
            command.add("--env-file");
            command.add(envFile.toString());
        }

        command.add("litter-robot-client");

        return List.copyOf(command);
    }

    private static String readStream(java.io.InputStream stream)
            throws IOException {

        return new String(
                stream.readAllBytes(),
                StandardCharsets.UTF_8
        );
    }

    private static String getFuture(Future<String> future)
            throws InterruptedException {

        try {
            return future.get();
        } catch (ExecutionException exception) {
            throw new IllegalStateException(
                    "Unable to read Python process output",
                    exception.getCause()
            );
        }
    }
}