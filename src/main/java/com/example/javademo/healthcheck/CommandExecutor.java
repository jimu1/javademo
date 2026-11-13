package com.example.javademo.healthcheck;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Runs an argv command directly via {@link ProcessBuilder} — no shell, and never
 * concatenated with user input. Output is collected on a separate thread and
 * bounded to avoid pipe deadlocks and memory exhaustion. Shared by the static
 * health check and the per-partner connectivity diagnosis.
 */
@Component
public class CommandExecutor {

    private static final Logger log = LoggerFactory.getLogger(CommandExecutor.class);

    public CommandResult execute(List<String> command, long timeoutMs, int maxOutputBytes) {
        if (command == null || command.isEmpty()) {
            return new CommandResult(false, -1, "CONFIG_ERROR", "No command configured");
        }

        ProcessBuilder builder = new ProcessBuilder(command);
        builder.redirectErrorStream(true);

        Process process;
        try {
            process = builder.start();
        } catch (IOException e) {
            log.warn("Command could not start: {}", e.getMessage());
            return new CommandResult(false, -1, "FAIL", "Could not start command: " + e.getMessage());
        }

        OutputCollector collector = new OutputCollector(process.getInputStream(), maxOutputBytes);
        Thread reader = new Thread(collector, "command-output-reader");
        reader.setDaemon(true);
        reader.start();

        boolean finished;
        try {
            finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
            return new CommandResult(false, -1, "FAIL", "Interrupted while waiting for command");
        }

        if (!finished) {
            process.destroyForcibly();
            joinQuietly(reader);
            return new CommandResult(false, -1, "TIMEOUT", "Command timed out after " + timeoutMs + "ms");
        }

        joinQuietly(reader);
        int exitCode = process.exitValue();
        return new CommandResult(exitCode == 0, exitCode, exitCode == 0 ? "OK" : "FAIL", collector.getOutput());
    }

    private static void joinQuietly(Thread t) {
        try {
            t.join(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Outcome of a command run. */
    public record CommandResult(boolean ok, int exitCode, String status, String output) {
    }

    /** Reads the child's merged stdout+stderr on a worker thread, bounded to maxBytes. */
    private static final class OutputCollector implements Runnable {

        private final InputStream in;
        private final int maxBytes;
        private final StringBuilder sb = new StringBuilder();
        private int readBytes;

        OutputCollector(InputStream in, int maxBytes) {
            this.in = in;
            this.maxBytes = maxBytes;
        }

        @Override
        public void run() {
            byte[] buf = new byte[4096];
            try (in) {
                int n;
                while ((n = in.read(buf)) != -1) {
                    if (readBytes < maxBytes) {
                        int take = Math.min(n, maxBytes - readBytes);
                        sb.append(new String(buf, 0, take, StandardCharsets.UTF_8));
                        readBytes += take;
                    }
                }
            } catch (IOException ignored) {
                // Output truncated or stream closed; keep what we already captured.
            }
        }

        String getOutput() {
            return sb.toString().trim();
        }
    }
}
