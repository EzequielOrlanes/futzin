package com.futzin.adapter.push;

import com.futzin.application.port.out.Notification;
import com.futzin.application.port.out.PlayerNotifier;
import com.futzin.application.port.out.PushSubscription;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/** Usado quando não há chaves VAPID configuradas. */
public class DisabledNotifier implements PlayerNotifier {

    @Override
    public Optional<String> publicKey() {
        return Optional.empty();
    }

    @Override
    public boolean supports(PushSubscription subscription) {
        return false;
    }

    @Override
    public CompletionStage<Delivery> send(PushSubscription subscription, Notification notification) {
        return CompletableFuture.completedFuture(Delivery.FAILED);
    }
}
