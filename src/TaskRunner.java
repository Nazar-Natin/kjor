import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

class TaskRunner {

    private static String CONFIGURATION = "--config";
    private static String TIMEOUT = "--timeout";
    private static String PARALLEL = "--parallel";

    public static String configValue = null;
    public static int timeoutValue = 60;
    public static boolean parallel = false;

    public static void main(String[] args) {
        if (args.length == 0) {
            System.err.println("You need to introduce an argument first.");
            System.exit(1);
        }

        List<String> usrInput = new ArrayList<String>();
        for (String argument : args) {
            if (!argument.isBlank()) {
                usrInput.add(argument.trim());
            }
        }

        if (
            !usrInput.contains(CONFIGURATION) &&
            !usrInput.contains(TIMEOUT) &&
            !usrInput.contains(PARALLEL)
        ) {
            System.err.println("You need to introduce at least one argument.");
            System.exit(1);
        }

        if (usrInput.contains(CONFIGURATION)) {
            int index = usrInput.indexOf(CONFIGURATION);
            if (index + 1 >= usrInput.size()) {
                System.err.println("Missing path after --config.");
                System.exit(1);
            }
            configValue = usrInput.get(index + 1);
        }
        if (usrInput.contains(TIMEOUT)) {
            int index = usrInput.indexOf(TIMEOUT);
            if (index + 1 >= usrInput.size()) {
                System.err.println("Missing value after --timeout.");
                System.exit(1);
            }
            timeoutValue = Integer.parseInt(usrInput.get(index + 1));
        }
        if (usrInput.contains(PARALLEL)) {
            parallel = true;
        }

        if (configValue == null || configValue.isBlank()) {
            System.err.println("Config file path must be provided.");
            System.exit(1);
        }

        Path projectRoot = Path.of("").toAbsolutePath().normalize();
        Path configPath = Path.of(configValue).toAbsolutePath().normalize();

        List<Task> tasks = null;
        try {
            tasks = parseConfig(configPath, projectRoot);
        } catch (IllegalArgumentException | IOException e) {
            System.err.println(e.getMessage());
            System.exit(1);
        }

        List<Callable<TaskResult>> callables = new ArrayList<>();
        for (Task t : tasks) {
            callables.add(() -> commpute(t));
        }

        List<Future<TaskResult>> results = List.of();
        try (
            ExecutorService es = parallel
                ? Executors.newCachedThreadPool()
                : Executors.newSingleThreadExecutor()
        ) {
            results = es.invokeAll(callables);
        } catch (InterruptedException e) {
            System.err.println("Execution was interrupted.");
            Thread.currentThread().interrupt();
        }

        System.out.println("======== Task Results ========");

        Path logDir = Path.of("./logs");
        if (!Files.exists(logDir)) {
            try {
                Files.createDirectory(logDir);
            } catch (IOException e) {
                System.err.println("Input/output error: " + e.getMessage());
            }
        }

        results.forEach(r -> {
            TaskResult tr = null;
            try {
                tr = r.get();
            } catch (InterruptedException e) {
                System.err.println("Execution was interrupted.");
            } catch (ExecutionException e) {
                System.err.println(
                    "Execution error: " + e.getCause().getMessage()
                );
            }

            if (tr != null) {
                System.out.printf(
                    "| %-18s | %-8s | %10s | %4s |%n",
                    tr.getName(),
                    tr.getStatus(),
                    tr.getDuration() + "ms",
                    tr.getExitValue()
                );

                String logFileName =
                    tr
                        .getName()
                        .trim()
                        .toLowerCase()
                        .replaceAll("[^a-zA-Z0-9]", "_") + ".txt";

                Path logFile = logDir.resolve(logFileName);

                try (
                    BufferedWriter bw = new BufferedWriter(
                        new FileWriter(logFile.toFile())
                    );
                ) {
                    bw.write(tr.toString());
                    bw.newLine();
                } catch (IOException e) {
                    System.err.println("Input/output error: " + e.getMessage());
                }
            }
        });
    }

    public static TaskResult commpute(Task t)
        throws InterruptedException, IOException
    {
        List<String> command = new ArrayList<>();
        command.add(t.getCommand());
        t.getArguments().forEach(a -> command.add(a));
        ProcessBuilder pb = new ProcessBuilder(command)
            .directory(t.getWorkingDirectory().toFile())
            .redirectErrorStream(true);

        long startTime = System.nanoTime();

        Process process = pb.start();

        StringBuffer output = new StringBuffer();

        Thread readerThread = Thread.ofVirtual().start(() -> {
            try (
                BufferedReader br = new BufferedReader(
                    new InputStreamReader(process.getInputStream())
                );
            ) {
                String line;
                while ((line = br.readLine()) != null) {
                    output.append(line).append("\n");
                }
            } catch (IOException e) {
                System.err.println("Input/output error: " + e.getMessage());
            }
        });

        boolean processResult = process.waitFor(
            TaskRunner.timeoutValue,
            TimeUnit.SECONDS
        );

        String status;
        int exitValue = 1;

        if (processResult) {
            exitValue = process.exitValue();
            status = exitValue == 0 ? "SUCCESS" : "FAILED";
        } else {
            process.destroyForcibly();
            status = "TIMEOUT";
            exitValue = -1;
        }

        long endTime = System.nanoTime();

        long duration = TimeUnit.NANOSECONDS.toMillis(endTime - startTime);

        readerThread.join();
        return new TaskResult(
            t.getName(),
            status,
            duration,
            exitValue,
            output.toString()
        );
    }

    static Path resolvePath(Path baseDir, String rawPath) {
        Path resolved =
            rawPath == null || rawPath.isBlank()
                ? baseDir.toAbsolutePath().normalize()
                : baseDir.toAbsolutePath().resolve(rawPath.trim()).normalize();

        if (!Files.exists(resolved) || !Files.isDirectory(resolved)) {
            throw new IllegalArgumentException(
                "Path indicated in config file does not exist or is not a directory: " +
                    resolved
            );
        }
        return resolved;
    }

    static List<Task> parseConfig(
        Path configPath,
        Path baseDir
    ) throws IOException {
        if (configPath == null || !Files.isReadable(configPath)) {
            throw new IllegalArgumentException(
                "Config file does not exist or is not readable."
            );
        }

        List<Task> tasks = new ArrayList<>();

        try (BufferedReader br = Files.newBufferedReader(configPath)) {
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.isBlank() && !line.trim().startsWith("#")) {
                    String[] parts = line.split(";");
                    if (parts.length < 2) {
                        throw new IllegalArgumentException(
                            "Invalid config line: " + line
                        );
                    }

                    String name = parts[0].trim();
                    if (name.isEmpty()) {
                        throw new IllegalArgumentException(
                            "Name field can not be empty."
                        );
                    }

                    String rawCommand = parts[1].trim();
                    if (rawCommand.isEmpty()) {
                        throw new IllegalArgumentException(
                            "Command field can not be empty."
                        );
                    }

                    String[] commandAndArgs = rawCommand.split("\\s+");
                    String command = commandAndArgs[0];
                    List<String> arguments = new ArrayList<>();
                    for (int i = 1; i < commandAndArgs.length; i++) {
                        arguments.add(commandAndArgs[i]);
                    }

                    String rawTarget = parts.length > 2 ? parts[2] : null;
                    Path target = resolvePath(baseDir, rawTarget);

                    tasks.add(new Task(name, command, arguments, target));
                }
            }
        }

        return tasks;
    }
}
