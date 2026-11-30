package com.futzin.bootstrap;

import com.futzin.adapter.push.DisabledNotifier;
import com.futzin.adapter.push.ExecutorTaskScheduler;
import com.futzin.adapter.push.VapidKeys;
import com.futzin.adapter.push.WebPushNotifier;
import com.futzin.application.MatchAnnouncer;
import com.futzin.application.PushMatchAnnouncer;
import com.futzin.application.SubscribeToNotificationsService;
import com.futzin.application.port.in.SubscribeToNotifications;
import com.futzin.application.port.out.PlayerNotifier;
import com.futzin.application.port.out.PushSubscriptionRepository;
import com.futzin.application.port.out.SessionRepository;
import com.futzin.application.port.out.TaskScheduler;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class NotificationConfiguration {

    /** Sem as duas chaves VAPID, as notificações ficam desligadas. */
    @Bean
    PlayerNotifier playerNotifier(
            @Value("${futzin.push.public-key:}") String publicKey,
            @Value("${futzin.push.private-key:}") String privateKey,
            @Value("${futzin.push.subject:https://futzin.example}") String subject) {
        if (publicKey.isBlank() || privateKey.isBlank()) {
            return new DisabledNotifier();
        }
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        return new WebPushNotifier(
                VapidKeys.of(publicKey, privateKey),
                subject,
                request -> client.sendAsync(request, HttpResponse.BodyHandlers.ofString()));
    }

    @Bean
    TaskScheduler taskScheduler(Clock clock) {
        return new ExecutorTaskScheduler(clock);
    }

    @Bean
    MatchAnnouncer matchAnnouncer(PushSubscriptionRepository subscriptions, PlayerNotifier notifier) {
        return new PushMatchAnnouncer(subscriptions, notifier);
    }

    @Bean
    SubscribeToNotifications subscribeToNotifications(
            SessionRepository sessions, PushSubscriptionRepository subscriptions, PlayerNotifier notifier) {
        return new SubscribeToNotificationsService(sessions, subscriptions, notifier);
    }
}
