import java.io.*;

class TaskRunner {

    public static void main(String[] args) throws IOException {
        ProcessBuilder pb = new ProcessBuilder("java", "--version");

        Process process = pb.start();

        BufferedReader stdInput = new BufferedReader(
            new InputStreamReader(process.getInputStream())
        );

        String s = null;
        while ((s = stdInput.readLine()) != null) {
            System.out.println(s);
        }
    }
}
