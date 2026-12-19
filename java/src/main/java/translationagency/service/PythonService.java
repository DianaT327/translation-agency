package translationagency.service;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
public class PythonService {

    private final String executable;
    private final Path scriptPath;
    private final long timeoutSeconds;

    private final Gson gson = new Gson();

    public PythonService(
            @Value("${python.executable}") String executable,
            @Value("${python.script-path}") String scriptPath,
            @Value("${python.timeout-seconds}") long timeoutSeconds
    ) {
        this.executable = executable;

        this.scriptPath = Path.of(scriptPath)
                .toAbsolutePath()
                .normalize();

        this.timeoutSeconds = timeoutSeconds;
    }

    public JsonElement execute(String operation, Object data) {

        if (!Files.isRegularFile(scriptPath)) {
            throw new IllegalStateException(
                    "Python-скрипт не найден: " + scriptPath
            );
        }

        JsonObject request = new JsonObject();

        request.addProperty("operation", operation);
        request.add("data", gson.toJsonTree(data));

        Process process = null;

        ExecutorService executor =
                Executors.newVirtualThreadPerTaskExecutor();

        try {

            ProcessBuilder processBuilder = new ProcessBuilder(
                    executable,
                    scriptPath.toString()
            );

            process = processBuilder.start();

            Process runningProcess = process;

            long deadline = System.nanoTime()
                    + TimeUnit.SECONDS.toNanos(timeoutSeconds);

            Future<String> outputFuture = executor.submit(
                    () -> new String(
                            runningProcess.getInputStream()
                                    .readAllBytes(),
                            StandardCharsets.UTF_8
                    )
            );

            Future<String> errorFuture = executor.submit(
                    () -> new String(
                            runningProcess.getErrorStream()
                                    .readAllBytes(),
                            StandardCharsets.UTF_8
                    )
            );

            Future<Void> inputFuture = executor.submit(() -> {

                try (var input = runningProcess.getOutputStream()) {

                    input.write(
                            gson.toJson(request)
                                    .getBytes(StandardCharsets.UTF_8)
                    );
                }

                return null;
            });

            inputFuture.get(
                    remainingTime(deadline),
                    TimeUnit.NANOSECONDS
            );

            boolean finished = process.waitFor(
                    remainingTime(deadline),
                    TimeUnit.NANOSECONDS
            );

            if (!finished) {
                throw new TimeoutException();
            }

            String output = outputFuture.get(
                    remainingTime(deadline),
                    TimeUnit.NANOSECONDS
            );

            String error = errorFuture.get(
                    remainingTime(deadline),
                    TimeUnit.NANOSECONDS
            );

            if (process.exitValue() != 0) {
                throw new IllegalStateException(
                        "Ошибка выполнения Python: " + error
                );
            }

            JsonObject response = JsonParser
                    .parseString(output)
                    .getAsJsonObject();

            if (!response.has("success")) {
                throw new IllegalStateException(
                        "Некорректный ответ Python"
                );
            }

            if (!response.get("success").getAsBoolean()) {

                String message = response.has("error")
                        ? response.get("error").getAsString()
                        : "Неизвестная ошибка вычислений";

                throw new IllegalArgumentException(message);
            }

            if (!response.has("data")) {
                throw new IllegalStateException(
                        "Python не вернул результат"
                );
            }

            return response.get("data");

        } catch (IOException e) {

            throw new IllegalStateException(
                    "Не удалось запустить Python", e
            );

        } catch (TimeoutException e) {

            throw new IllegalStateException(
                    "Превышено время выполнения Python-операции", e
            );

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Выполнение Python-операции прервано", e
            );

        } catch (ExecutionException e) {

            throw new IllegalStateException(
                    "Ошибка обмена данными с Python", e
            );

        } finally {

            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }

            executor.shutdownNow();
        }
    }

    private long remainingTime(long deadline)
            throws TimeoutException {

        long remaining = deadline - System.nanoTime();

        if (remaining <= 0) {
            throw new TimeoutException();
        }

        return remaining;
    }
}
