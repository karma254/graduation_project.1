package cn.tycoding;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;

/** Starts this project's local dependencies before launching the application from IDEA. */
public final class LocalDevLauncher {

    private LocalDevLauncher() {
    }

    public static void main(String[] args) throws Exception {
        Path projectRoot = Paths.get(System.getProperty("user.dir")).toAbsolutePath();
        Path startupScript = projectRoot.resolve("scripts/start-local.ps1");
        if (!Files.isRegularFile(startupScript)) {
            throw new IllegalStateException("Local startup script not found: " + startupScript);
        }

        Process process = new ProcessBuilder(Arrays.asList(
                "powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass",
                "-File", startupScript.toString(), "-DependenciesOnly"))
                .directory(projectRoot.toFile())
                .inheritIO()
                .start();
        int exitCode = process.waitFor();
        if (exitCode != 0) {
            throw new IllegalStateException("Local dependencies failed to start (exit code " + exitCode + ")");
        }

        SpringbootApplication.main(args);
    }
}
