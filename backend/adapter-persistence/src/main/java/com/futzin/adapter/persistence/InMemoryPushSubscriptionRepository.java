package com.futzin.adapter.persistence;

import com.futzin.application.port.out.PushSubscription;
import com.futzin.application.port.out.PushSubscriptionRepository;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.SessionCode;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Guarda as inscrições em memória: elas se perdem quando o servidor para. */
public class InMemoryPushSubscriptionRepository implements PushSubscriptionRepository {

    private final Map<SessionCode, Map<PlayerId, PushSubscription>> sessions = new ConcurrentHashMap<>();

    @Override
    public void save(SessionCode code, PlayerId playerId, PushSubscription subscription) {
        sessions.computeIfAbsent(code, key -> new ConcurrentHashMap<>()).put(playerId, subscription);
    }

    @Override
    public List<PushSubscription> findBySession(SessionCode code) {
        return List.copyOf(sessions.getOrDefault(code, Map.of()).values());
    }

    @Override
    public void delete(PushSubscription subscription) {
        sessions.values().forEach(players ->
                players.values().removeIf(saved -> saved.endpoint().equals(subscription.endpoint())));
    }
}
