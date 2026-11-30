import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TaskRunnerTest {

    @Test
    void shouldParseValidTaskLine(@TempDir Path tempDir) throws Exception {
        Path appDir = Files.createDirectory(tempDir.resolve("app"));
        Path configFile = tempDir.resolve("tasks.txt");
        Files.writeString(configFile, "Build; java -version; ./app\n");

        List<Task> tasks = TaskRunner.parseConfig(configFile, tempDir);

        assertEquals(1, tasks.size());
        assertEquals("Build", tasks.get(0).getName());
        assertEquals("java", tasks.get(0).getCommand());
        assertEquals(List.of("-version"), tasks.get(0).getArguments());
        assertEquals(appDir, tasks.get(0).getWorkingDirectory());
    }
}
