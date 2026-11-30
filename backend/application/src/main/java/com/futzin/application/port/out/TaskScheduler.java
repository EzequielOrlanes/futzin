package com.futzin.application.port.out;

import java.time.Instant;

public interface TaskScheduler {

    void schedule(Instant when, Runnable task);
}
