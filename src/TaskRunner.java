import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

class TaskRunner {

    private static String CONFIGURATION = "--config";
    private static String TIMEOUT = "--timeout";
    private static String PARALLEL = "--parallel";

    public static void main(String[] args) {
        String configValue = null;
        int timeoutValue;
        boolean parallel = false;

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
                        target = Path.of(parts[2]);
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
        });
    }
}
