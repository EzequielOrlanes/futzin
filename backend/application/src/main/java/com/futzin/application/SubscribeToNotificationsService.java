package com.futzin.application;

import com.futzin.application.port.in.SubscribeToNotifications;
import com.futzin.application.port.out.PlayerNotifier;
import com.futzin.application.port.out.PushSubscription;
import com.futzin.application.port.out.PushSubscriptionRepository;
import com.futzin.application.port.out.SessionRepository;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import java.util.Objects;
import java.util.Optional;

public class SubscribeToNotificationsService implements SubscribeToNotifications {

    private final SessionRepository sessions;
    private final PushSubscriptionRepository subscriptions;
    private final PlayerNotifier notifier;

    public SubscribeToNotificationsService(
            SessionRepository sessions, PushSubscriptionRepository subscriptions, PlayerNotifier notifier) {
        this.sessions = Objects.requireNonNull(sessions);
        this.subscriptions = Objects.requireNonNull(subscriptions);
        this.notifier = Objects.requireNonNull(notifier);
    }

    @Override
    public Optional<String> publicKey() {
        return notifier.publicKey();
    }

    @Override
    public void subscribe(SessionCode code, PlayerId playerId, PushSubscription subscription) {
        Session session = sessions.findByCode(code).orElseThrow(() -> new SessionNotFoundException(code));
        if (!session.isHost(playerId) && session.participant(playerId).isEmpty()) {
            throw new NotAllowedException("Entre na partida para receber os avisos");
        }
        if (!notifier.supports(subscription)) {
            throw new IllegalArgumentException("Serviço de notificações não suportado");
        }
        subscriptions.save(code, playerId, subscription);
    }
}
