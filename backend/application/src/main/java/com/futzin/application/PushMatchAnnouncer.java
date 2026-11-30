package com.futzin.application;

import com.futzin.application.port.out.Notification;
import com.futzin.application.port.out.PlayerNotifier;
import com.futzin.application.port.out.PushSubscription;
import com.futzin.application.port.out.PushSubscriptionRepository;
import com.futzin.domain.session.Match;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import com.futzin.domain.session.Team;
import java.util.Objects;

/** Avisa o começo e o fim da partida. */
public class PushMatchAnnouncer implements MatchAnnouncer {

    private final PushSubscriptionRepository subscriptions;
    private final PlayerNotifier notifier;

    public PushMatchAnnouncer(PushSubscriptionRepository subscriptions, PlayerNotifier notifier) {
        this.subscriptions = Objects.requireNonNull(subscriptions);
        this.notifier = Objects.requireNonNull(notifier);
    }

    @Override
    public void matchStarted(Session session) {
        long minutes = session.match().orElseThrow().duration().toMinutes();
        broadcast(
                session.code(),
                "A partida começou! ⚽",
                minutes + (minutes == 1 ? " minuto" : " minutos") + " no relógio");
    }

    @Override
    public void matchEnded(Session session, boolean timeIsUp) {
        Match match = session.match().orElseThrow();
        String score = "Vermelho " + match.scoreOf(Team.RED) + " x " + match.scoreOf(Team.BLUE) + " Azul";
        String swap = match.rotation() == null ? "" : ". Times atualizados com a reserva";
        broadcast(session.code(), timeIsUp ? "Tempo esgotado! ⏱️" : "Partida encerrada 🏁", score + swap);
    }

    private void broadcast(SessionCode code, String title, String body) {
        Notification notification = new Notification(title, body, "/j/" + code.value());
        for (PushSubscription subscription : subscriptions.findBySession(code)) {
            notifier.send(subscription, notification).thenAccept(delivery -> {
                if (delivery == PlayerNotifier.Delivery.EXPIRED) {
                    subscriptions.delete(subscription);
                }
            });
        }
    }
}
