import java.nio.file.Path;
import java.util.List;

public class Task {

    private String name;
    private String command;
    private List<String> arguments;
    private Path workingDirectory;

    public Task(
        String name,
        String command,
        List<String> arguments,
        Path workingDirectory
    ) {
        this.name = name;
        this.command = command;
        this.arguments = arguments;
        this.workingDirectory = workingDirectory;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCommand() {
        return command;
    }

    public void setCommand(String command) {
        this.command = command;
    }

    public List<String> getArguments() {
        return arguments;
    }

    public void setArguments(List<String> arguments) {
        this.arguments = arguments;
    }

    public Path getWorkingDirectory() {
        return workingDirectory;
    }

    public void setWorkingDirectory(Path workingDirectory) {
        this.workingDirectory = workingDirectory;
    }
}
