import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileNotFoundException;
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
        }

        if (usrInput.contains(CONFIGURATION)) {
            int index = usrInput.indexOf(CONFIGURATION);
            configValue = usrInput.get(index + 1);
        }
        if (usrInput.contains(TIMEOUT)) {
            int index = usrInput.indexOf(TIMEOUT);
            timeoutValue = Integer.parseInt(usrInput.get(index + 1));
        }
        if (usrInput.contains(PARALLEL)) {
            parallel = true;
        }

        Path configPath = null;

        if (!configValue.isEmpty() || !configValue.isBlank()) {
            configPath = Path.of(configValue);
            configPath = configPath.toAbsolutePath();
        }

        if (!Files.isReadable(configPath)) {
            System.err.println("Config directory should be readable.");
            System.exit(1);
        }

        ArrayList<Task> tasks = new ArrayList<>();

        try (BufferedReader br = Files.newBufferedReader(configPath)) {
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.isBlank() && !line.trim().startsWith("#")) {
                    String[] parts = line.split(";");
                    String name = "";
                    String command = "";
                    List<String> arguments = new ArrayList<>();
                    Path target = null;
                    if (!parts[0].isBlank()) {
                        name = parts[0].trim();
                    } else {
                        System.err.println("Name field can't be empty.");
                        System.exit(1);
                    }
                    if (!parts[1].isBlank()) {
                        String[] commandAndArgs = parts[1].trim().split("\\s+");
                        command = commandAndArgs[0];
                        if (commandAndArgs.length > 1) {
                            for (int i = 1; i < commandAndArgs.length; i++) {
                                arguments.add(commandAndArgs[i]);
                            }
                        }
                    } else {
                        System.err.println("Command field can't be empty.");
                        System.exit(1);
                    }
                    if (parts.length > 2 && !parts[2].isBlank()) {
                        target = Path.of(parts[2].trim());
                    } else {
                        target = Path.of("").toAbsolutePath().normalize();
                    }

                    tasks.add(new Task(name, command, arguments, target));
                }
            }
        } catch (FileNotFoundException e) {
            System.err.println("File not found.");
        } catch (IOException e) {
            System.err.println("Input/output error: " + e.getMessage());
        }

        List<Callable<TaskResult>> taskResults = new ArrayList<>();

        tasks.forEach(t -> {
            Path targetPath = t.getWorkingDirectory();
            targetPath = Path.of("")
                .toAbsolutePath()
                .resolve(targetPath)
                .normalize();

            if (Files.exists(targetPath) && Files.isDirectory(targetPath)) {
                t.setWorkingDirectory(targetPath);
            } else {
                System.err.println(
                    "Path indicated in config file does not exist or it's not directory."
                );
                System.exit(1);
            }

            Callable<TaskResult> c = new Callable<TaskResult>() {
                public TaskResult call() throws Exception {
                    return commpute(t);
                }
            };
            taskResults.add(c);
        });

        List<Future<TaskResult>> results = null;

        try (
            ExecutorService es = parallel
                ? Executors.newCachedThreadPool()
                : Executors.newSingleThreadExecutor()
        ) {
            results = es.invokeAll(taskResults);
        } catch (InterruptedException e) {
            System.err.println("Execution was interrupted.");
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
                System.err.println("Execution error.");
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

        long duration = 0;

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

        duration = TimeUnit.NANOSECONDS.toMillis(endTime - startTime);

        readerThread.join();
        return new TaskResult(
            t.getName(),
            status,
            duration,
            exitValue,
            output.toString()
        );
    }
}
