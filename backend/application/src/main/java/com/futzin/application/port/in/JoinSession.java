package com.futzin.application.port.in;

import com.futzin.domain.session.Nickname;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;

public interface JoinSession {

    /**
     * @return a sessão já com o jogador
     * @throws com.futzin.application.SessionNotFoundException se o código não existir
     */
    Session join(SessionCode code, PlayerId playerId, Nickname nickname);
}
