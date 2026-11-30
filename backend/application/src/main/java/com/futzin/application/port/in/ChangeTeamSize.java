package com.futzin.application.port.in;

import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;

public interface ChangeTeamSize {

    /** O anfitrião muda quantos jogam de cada lado, entre partidas. */
    Session change(SessionCode code, PlayerId requester, int teamSize);
}
