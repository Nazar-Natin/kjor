import java.io.BufferedReader;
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

        List<String> configNames = new ArrayList<>();
        List<String> configCommands = new ArrayList<>();
        List<String> configPaths = new ArrayList<>();

        try (BufferedReader br = Files.newBufferedReader(configPath)) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(";");

                configNames.add(parts[0]);
                configCommands.add(parts[1]);
                configPaths.add(parts[2]);
            }
        } catch (FileNotFoundException e) {
            System.err.println("File not found.");
        } catch (IOException e) {
            System.err.println("Input/output error: " + e.getMessage());
        }

        ArrayList<Path> targetPaths = new ArrayList<>();

        configPaths.forEach(cp -> {
            Path targetPath = Path.of(cp);
            targetPath = Path.of("")
                .toAbsolutePath()
                .resolve(targetPath)
                .normalize();

            if (Files.exists(targetPath) && Files.isDirectory(targetPath)) {
                targetPaths.add(targetPath);
            } else {
                System.err.println(
                    "Path indicated in config file does not exist or it's not directory."
                );
                System.exit(1);
            }
        });
    }
}
