package com.futzin.application;

import com.futzin.application.port.out.Notification;
import com.futzin.application.port.out.PlayerNotifier;
import com.futzin.application.port.out.PushSubscription;
import com.futzin.application.port.out.PushSubscriptionRepository;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.SessionCode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/** Notificador e repositório de inscrições em memória. */
class FakePush implements PlayerNotifier, PushSubscriptionRepository {

    final List<Notification> sent = new ArrayList<>();
    final Map<String, PushSubscription> saved = new LinkedHashMap<>();
    Delivery delivery = Delivery.SENT;
    boolean supported = true;

    @Override
    public Optional<String> publicKey() {
        return Optional.of("chave");
    }

    @Override
    public boolean supports(PushSubscription subscription) {
        return supported;
    }

    @Override
    public CompletionStage<Delivery> send(PushSubscription subscription, Notification notification) {
        sent.add(notification);
        return CompletableFuture.completedFuture(delivery);
    }

    @Override
    public void save(SessionCode code, PlayerId playerId, PushSubscription subscription) {
        saved.put(code.value() + "/" + playerId.value(), subscription);
    }

    @Override
    public List<PushSubscription> findBySession(SessionCode code) {
        return saved.entrySet().stream()
                .filter(entry -> entry.getKey().startsWith(code.value() + "/"))
                .map(Map.Entry::getValue)
                .toList();
    }

    @Override
    public void delete(PushSubscription subscription) {
        saved.values().remove(subscription);
    }
}
