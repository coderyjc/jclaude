package org.jclaude.tool;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import lombok.AllArgsConstructor;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

@AllArgsConstructor
public class BashTool implements Tool{

    private final File workdir;

    /*
     * {
     *   "name": "bash",
     *   "description": ""Execute a shell command in the current environment and return stdout/stderr.
On Windows, commands are executed using PowerShell; on Linux/macOS, commands are executed using /bin/sh."",
     *   "input_schema": {
     *     "type": "object",
     *     "properties": {
     *       "command": {"type": "string", "description": "Shell command to run"}
     *     },
     *     "required": ["command"]
     *   }
     * }
     * // 这里的 fluentPus 是
     */
    @Override
    public ToolDefinition getDefinition() {
        JSONObject properties = new JSONObject()
                .fluentPut("command", new JSONObject()
                        .fluentPut("type", "string")
                        .fluentPut("description", "Shell(linux) or Powershell(win) command to run"));
        JSONObject schema = new JSONObject()
                .fluentPut("type", "object")
                .fluentPut("properties", properties)
                .fluentPut("required", new JSONArray().fluentAdd("command"));
        return new ToolDefinition("bash", "\"Execute a shell command in the current environment and return stdout/stderr. \n" +
                "On Windows, commands are executed using PowerShell; on Linux/macOS, commands are executed using /bin/sh.\"", schema);
    }

    @Override
    public ToolResult execute(JSONObject input) {
        String command = input == null ? "" : input.getString("command");
        if (command == null || command.isBlank()) {
            return new ToolResult("No command provided");
        }

        try {
            boolean isWindows = System.getProperty("os.name")
                    .toLowerCase()
                    .contains("win");

            ProcessBuilder processBuilder;

            if (isWindows) {
                // Windows 使用 PowerShell
                processBuilder = new ProcessBuilder(
                        "powershell.exe",
                        "-Command",
                        command
                );
            } else {
                // Linux / macOS 使用 shell
                processBuilder = new ProcessBuilder(
                        "/bin/sh",
                        "-c",
                        command
                );
            }

            Process process = processBuilder
                    .directory(workdir)
                    .redirectErrorStream(true)
                    .start();

            String output = readOutput(process);
            int exitCode = process.waitFor();

            return new ToolResult(
                    "exit_code=" + exitCode + "\n" + output
            );

        } catch (IOException e) {
            return new ToolResult(
                    "Command failed to start: " + e.getMessage()
            );
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new ToolResult("Command interrupted");
        }
    }

    private String readOutput(Process process) throws IOException {
        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(),
                StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append('\n');
            }
        }
        return output.toString();
    }
}
