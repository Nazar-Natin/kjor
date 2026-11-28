import java.io.*;
import java.util.ArrayList;
import java.util.List;

class TaskRunner {

    public static void main(String[] args) {
        if (args.length == 0) {
            System.err.println("You need to introduce a command first.");
            return;
        }

        List<String> usrInput = new ArrayList<String>();
        usrInput.add("cmd");
        usrInput.add("/c");

        for (String argument : args) {
            if (!argument.toString().isBlank()) {
                usrInput.add(argument.toString().trim());
            }
        }

        ProcessBuilder pb = new ProcessBuilder(usrInput);

        pb.redirectErrorStream(true);

        try {
            Process process = pb.start();

            BufferedReader stdInput = new BufferedReader(
                new InputStreamReader(process.getInputStream())
            );
            String s = null;
            while ((s = stdInput.readLine()) != null) {
                System.out.println(s);
            }

            stdInput.close();

            int exitValue = process.waitFor();
            System.out.println(
                exitValue == 0
                    ? "Command executed successfully."
                    : "Error on command execution. Check command introduced and try again."
            );
        } catch (IOException e) {
            System.err.println("Input/output error: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Command execution was interrupted.");
        }
    }
}
