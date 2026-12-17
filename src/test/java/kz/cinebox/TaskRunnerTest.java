package kz.cinebox;

import kz.cinebox.util.TaskRunner;
import org.junit.jupiter.api.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Многопоточность: фоновые задачи")
class TaskRunnerTest {

    @Test @DisplayName("Задача выполняется не в вызывающем потоке")
    void runsInBackground() throws Exception {
        try (var runner = new TaskRunner(2, Runnable::run)) {
            var worker = new CompletableFuture<String>();
            runner.submit(() -> Thread.currentThread().getName(), worker::complete, worker::completeExceptionally);
            String name = worker.get(5, TimeUnit.SECONDS);
            assertNotEquals(Thread.currentThread().getName(), name);
            assertTrue(name.startsWith("cinebox-worker-"));
        }
    }

    @Test @DisplayName("100 задач в 4 потоках выполняются все, без потерь")
    void manyTasks() throws Exception {
        try (var runner = new TaskRunner(4, Runnable::run)) {
            var done = new CountDownLatch(100);
            var sum = new AtomicInteger();
            var threads = ConcurrentHashMap.<String>newKeySet();
            for (int i = 1; i <= 100; i++) {
                int n = i;
                runner.submit(() -> {
                    threads.add(Thread.currentThread().getName());
                    Thread.sleep(5);
                    return n;
                }, x -> { sum.addAndGet(x); done.countDown(); }, e -> done.countDown());
            }
            assertTrue(done.await(10, TimeUnit.SECONDS));
            assertEquals(5050, sum.get());
            assertTrue(threads.size() > 1, "работало несколько потоков");
        }
    }

    @Test @DisplayName("Исключение в задаче передаётся в обработчик ошибок")
    void errorsAreDelivered() throws Exception {
        try (var runner = new TaskRunner(1, Runnable::run)) {
            var error = new CompletableFuture<Throwable>();
            runner.submit(() -> { throw new IllegalStateException("сбой"); }, x -> {}, error::complete);
            assertEquals("сбой", error.get(5, TimeUnit.SECONDS).getMessage());
        }
    }
}
