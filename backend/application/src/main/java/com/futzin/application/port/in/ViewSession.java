package com.futzin.application.port.in;

import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;

public interface ViewSession {

    /**
     * @throws com.futzin.application.SessionNotFoundException se o código não existir
     */
    Session view(SessionCode code);
}
