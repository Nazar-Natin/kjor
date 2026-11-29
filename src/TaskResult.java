public class TaskResult {

    private String name;
    private String status;
    private long duration;
    private int exitValue;
    private String output;

    public TaskResult(
        String name,
        String status,
        long duration,
        int exitValue,
        String output
    ) {
        this.name = name;
        this.status = status;
        this.duration = duration;
        this.exitValue = exitValue;
        this.output = output;
    }

    @Override
    public String toString() {
        return (
            "Task: " +
            name +
            "\nStatus: " +
            status +
            "\nRan for: " +
            duration +
            "ms\nExit value: " +
            exitValue +
            "\nOutput: " +
            output
        );
    }

    public String getName() {
        return name;
    }

    public String getStatus() {
        return status;
    }

    public long getDuration() {
        return duration;
    }

    public int getExitValue() {
        return exitValue;
    }

    public String getOutput() {
        return output;
    }
}
