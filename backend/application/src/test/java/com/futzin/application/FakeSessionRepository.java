package com.futzin.application;

import com.futzin.application.port.out.SessionRepository;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

class FakeSessionRepository implements SessionRepository {

    private final Map<SessionCode, Session> stored = new HashMap<>();

    @Override
    public boolean add(Session session) {
        return stored.putIfAbsent(session.code(), session.copy()) == null;
    }

    @Override
    public Optional<Session> findByCode(SessionCode code) {
        return Optional.ofNullable(stored.get(code)).map(Session::copy);
    }

    @Override
    public <T> Optional<T> update(SessionCode code, Function<Session, T> change) {
        return findByCode(code).map(session -> {
            T result = change.apply(session);
            stored.put(code, session);
            return result;
        });
    }
}
