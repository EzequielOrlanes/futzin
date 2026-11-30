package com.futzin.application;

import com.futzin.application.port.in.ViewSession;
import com.futzin.application.port.out.SessionRepository;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import java.util.Objects;

public class ViewSessionService implements ViewSession {

    private final SessionRepository sessions;

    public ViewSessionService(SessionRepository sessions) {
        this.sessions = Objects.requireNonNull(sessions);
    }

    @Override
    public Session view(SessionCode code) {
        return sessions.findByCode(code).orElseThrow(() -> new SessionNotFoundException(code));
    }
}
