package com.futzin.adapter.persistence;

import com.futzin.application.port.out.SessionRepository;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

/** Guarda as sessões em memória: elas se perdem quando o servidor para. */
public class InMemorySessionRepository implements SessionRepository {

    /** As sessões guardadas nunca são alteradas; cada mudança grava uma cópia nova. */
    private final Map<SessionCode, Session> sessions = new ConcurrentHashMap<>();

    @Override
    public boolean add(Session session) {
        return sessions.putIfAbsent(session.code(), session.copy()) == null;
    }

    @Override
    public Optional<Session> findByCode(SessionCode code) {
        return Optional.ofNullable(sessions.get(code)).map(Session::copy);
    }

    @Override
    public <T> Optional<T> update(SessionCode code, Function<Session, T> change) {
        AtomicReference<T> result = new AtomicReference<>();
        Session updated = sessions.computeIfPresent(code, (key, stored) -> {
            Session working = stored.copy();
            result.set(change.apply(working));
            return working.copy();
        });
        return updated == null ? Optional.empty() : Optional.ofNullable(result.get());
    }
}
