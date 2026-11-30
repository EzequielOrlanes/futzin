package com.futzin.adapter.push;

import static org.assertj.core.api.Assertions.assertThat;

import com.futzin.application.port.out.Notification;
import com.futzin.application.port.out.PlayerNotifier.Delivery;
import com.futzin.application.port.out.PushSubscription;
import java.time.Clock;
import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class SchedulerAndDisabledNotifierTest {

    @Test
    void runsPastTasksRightAwayAndSurvivesFailures() throws Exception {
        CountDownLatch ran = new CountDownLatch(1);
        try (ExecutorTaskScheduler scheduler = new ExecutorTaskScheduler(Clock.systemUTC())) {
            scheduler.schedule(Instant.EPOCH, () -> {
                throw new IllegalStateException("falha");
            });
            scheduler.schedule(Instant.EPOCH, ran::countDown);

            assertThat(ran.await(5, TimeUnit.SECONDS)).isTrue();
        }
    }

    @Test
    void disabledNotifierOffersNoKeyAndSendsNothing() {
        DisabledNotifier notifier = new DisabledNotifier();
        PushSubscription subscription = new PushSubscription("https://fcm.googleapis.com/x", "k", "a");

        assertThat(notifier.publicKey()).isEmpty();
        assertThat(notifier.supports(subscription)).isFalse();
        assertThat(notifier.send(subscription, new Notification("a", "b", "/")).toCompletableFuture().join())
                .isEqualTo(Delivery.FAILED);
    }
}
