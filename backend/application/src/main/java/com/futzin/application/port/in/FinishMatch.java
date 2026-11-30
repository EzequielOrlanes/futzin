package com.futzin.application.port.in;

import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;

public interface FinishMatch {

    /** O anfitrião encerra a partida antes do tempo; os reservas entram. */
    Session finish(SessionCode code, PlayerId requester);
}
