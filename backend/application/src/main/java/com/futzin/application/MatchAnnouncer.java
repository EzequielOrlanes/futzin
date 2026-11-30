package com.futzin.application;

import com.futzin.domain.session.Session;

public interface MatchAnnouncer {

    void matchStarted(Session session);

    /** @param timeIsUp falso quando o anfitrião encerrou antes do tempo */
    void matchEnded(Session session, boolean timeIsUp);
}
