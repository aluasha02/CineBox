package kz.cinebox.util;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Многопоточность: долгие операции (запросы к БД, загрузка постеров) выполняются
 * в пуле фоновых потоков, а результат передаётся обратно через callbackExecutor.
 * В интерфейсе callbackExecutor = SwingUtilities::invokeLater, поэтому окна не «зависают».
 */
public final class TaskRunner implements AutoCloseable {
    private final ExecutorService pool;
    private final Executor callbacks;
    private final AtomicInteger running = new AtomicInteger();   // потокобезопасный счётчик

    public TaskRunner(int threads, Executor callbacks) {
        var counter = new AtomicInteger();
        this.pool = Executors.newFixedThreadPool(threads, r -> {
            var t = new Thread(r, "cinebox-worker-" + counter.incrementAndGet());
            t.setDaemon(true);   // не мешает завершению программы
            return t;
        });
        this.callbacks = callbacks;
    }

    /** Запустить задачу в фоне. onSuccess или onError вызываются через callbackExecutor. */
    public <T> Future<?> submit(Callable<T> task, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        running.incrementAndGet();
        return pool.submit(() -> {
            try {
                T result = task.call();
                callbacks.execute(() -> onSuccess.accept(result));
            } catch (Exception e) {
                callbacks.execute(() -> onError.accept(e));
            } finally {
                running.decrementAndGet();
            }
        });
    }

    /** Сколько задач сейчас выполняется. */
    public int runningTasks() { return running.get(); }

    @Override
    public void close() {
        pool.shutdown();
    }
}
