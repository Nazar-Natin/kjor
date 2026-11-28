// import java.io.*;
import java.util.ArrayList;
import java.util.List;

class TaskRunner {

    private static String CONFIGURATION = "--config";
    private static String TIMEOUT = "--timeout";
    private static String PARALLEL = "--parallel";

    public static void main(String[] args) {
        String configValue;
        int timeoutValue;
        boolean parallel = false;

        if (args.length == 0) {
            System.err.println("You need to introduce an argument first.");
            return;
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

        //         ProcessBuilder pb = new ProcessBuilder(usrInput);
        //
        //         pb.redirectErrorStream(true);
        //
        //         try {
        //             Process process = pb.start();
        //
        //             BufferedReader stdInput = new BufferedReader(
        //                 new InputStreamReader(process.getInputStream())
        //             );
        //             String s = null;
        //             while ((s = stdInput.readLine()) != null) {
        //                 System.out.println(s);
        //             }
        //
        //             stdInput.close();
        //
        //             int exitValue = process.waitFor();
        //             System.out.println(
        //                 exitValue == 0
        //                     ? "Command executed successfully."
        //                     : "Error on command execution. Check command introduced and try again."
        //             );
        //         } catch (IOException e) {
        //             System.err.println("Input/output error: " + e.getMessage());
        //         } catch (InterruptedException e) {
        //             Thread.currentThread().interrupt();
        //             System.err.println("Command execution was interrupted.");
        //         }
    }
}
