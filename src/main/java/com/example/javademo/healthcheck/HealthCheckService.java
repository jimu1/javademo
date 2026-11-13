package com.example.javademo.healthcheck;

import com.example.javademo.web.AuditLogger;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Runs the configured health-check command. The command is an argv array read
 * from trusted config and executed by {@link CommandExecutor} — no shell, and
 * never concatenated with user input.
 */
@Service
public class HealthCheckService {

    private final HealthCheckProperties properties;
    private final AuditLogger audit;
    private final CommandExecutor executor;

    public HealthCheckService(HealthCheckProperties properties, AuditLogger audit, CommandExecutor executor) {
        this.properties = properties;
        this.audit = audit;
        this.executor = executor;
    }

    public HealthResult run() {
        List<String> command = properties.getCommand();
        if (command == null || command.isEmpty()) {
            return new HealthResult(false, -1, "CONFIG_ERROR", "No health-check command configured");
        }

        CommandExecutor.CommandResult result =
                executor.execute(command, properties.getTimeoutMs(), properties.getMaxOutputBytes());
        audit.log("healthcheck", commandLabel(command), result.status());
        return new HealthResult(result.ok(), result.exitCode(), result.status(), result.output());
    }

    private static String commandLabel(List<String> command) {
        String first = command.isEmpty() ? "" : command.get(0);
        return first.isEmpty() ? "?" : PathUtil.fileName(first);
    }

    /** Tiny helper so the audit label does not depend on java.nio.file in one place. */
    private static final class PathUtil {
        private PathUtil() {
        }

        static String fileName(String path) {
            int idx = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
            return idx >= 0 ? path.substring(idx + 1) : path;
        }
    }
}
