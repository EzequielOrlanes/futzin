package com.futzin.adapter.push;

import com.futzin.application.port.out.TaskScheduler;
import java.lang.System.Logger.Level;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Agenda tarefas na memória do servidor: elas se perdem se ele reiniciar. */
public class ExecutorTaskScheduler implements TaskScheduler, AutoCloseable {

    private static final System.Logger LOG = System.getLogger(ExecutorTaskScheduler.class.getName());

    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "futzin-scheduler");
        thread.setDaemon(true);
        return thread;
    });
    private final Clock clock;

    public ExecutorTaskScheduler(Clock clock) {
        this.clock = clock;
    }

    @Override
    public void schedule(Instant when, Runnable task) {
        long delay = Math.max(0, Duration.between(clock.instant(), when).toMillis());
        executor.schedule(() -> run(task), delay, TimeUnit.MILLISECONDS);
    }

    private static void run(Runnable task) {
        try {
            task.run();
        } catch (RuntimeException failure) {
            LOG.log(Level.WARNING, "Falha em tarefa agendada", failure);
        }
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
