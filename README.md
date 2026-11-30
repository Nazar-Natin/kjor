# Kjør - Process and Job Orchestrator

Kjør is a Java 25 CLI tool that runs sequential or parallel OS commands from a config file, drains output streams on Virtual Threads to prevent pipe deadlocks, and enforces per-task timeouts.

## Features

- **Custom Task Configuration:** Define sequential or parallel jobs using a `;`-delimited config format with support for `#` comments and per-task working directories.
- **Process Management & Deadlock Prevention:** Spawns OS processes via `ProcessBuilder`, merges `stdout`/`stderr`, and drains output streams concurrently using Java Virtual Threads (`Thread.ofVirtual()`) to prevent pipe-buffer deadlocks.
- **Timeout Enforcement:** Enforces configurable per-task timeouts (`--timeout`) and forcibly terminates hung processes (`TIMEOUT`).
- **Sequential & Parallel Execution:** Run tasks in order by default or concurrently across threads using `--parallel`.
- **Execution Summary & Logs:** Prints a formatted console summary table (`SUCCESS`, `FAILED`, `TIMEOUT`, duration, exit code) and writes full process outputs to individual files under `logs/`.

## Project Structure

```text
├── lib/                                                 # (Not tracked in git) Place JUnit 5 standalone JAR here
│   └── junit-platform-console-standalone-*.jar
├── src/
│   ├── TaskRunner.java
│   ├── Task.java
│   └── TaskResult.java
└── test/
    └── TaskRunnerTest.java
```

## **Requirements**

- **Java 25+**
- **JUnit 5 (Optional, for running tests):** Download `junit-platform-console-standalone` from [Maven](https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/) and place the JAR inside a `lib/` folder in the project root.

## **Configuration Format**

Create a plain-text configuration file (e.g., tasks.txt) using the format:

```text
<Task Name>; <Command Arguments and>; [Optional Working Directory]
```

**Example tasks.txt:**

```text
# Lines starting with # and blank lines are ignored
Check Java; java -version
List Files; ls -la; ./src
Build Project; ./gradlew build; ./app
```

## **Usage**

### **1. Compile**

```bash
javac -d out src/*.java
```

### **2. Run**

```bash
java -cp out TaskRunner --config tasks.txt [options]
```

### **CLI Options**

| Flag                   | Description                                      | Default |
| :--------------------- | :----------------------------------------------- | :------ |
| \--config \<path\>     | Path to the task configuration file _(required)_ | —       |
| \--timeout \<seconds\> | Maximum execution time allowed per task          | 60      |
| \--parallel            | Execute all defined tasks concurrently           | false   |

**Example:**

```bash
java -cp out TaskRunner --config tasks.txt --timeout 30 --parallel
```

### **Example Output**

```text
======== Task Results ========
| Check Java         | SUCCESS  |       42ms |    0 |
| List Files         | SUCCESS  |       18ms |    0 |
| Slow Task          | TIMEOUT  |    2008ms  |   -1 |
```

Detailed logs for each task are saved to ./logs/\<task\_name\>.txt.

## **Running Tests**

Unit tests are written with **JUnit 5** and run directly via the standalone console launcher in lib/:

```bash
javac -d out -cp "lib/*" src/*.java test/*.java
java -jar lib/junit-platform-console-standalone-*.jar execute --class-path out --scan-class-path
```
