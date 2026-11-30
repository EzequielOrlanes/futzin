package com.futzin.application;

import com.futzin.domain.session.SessionCode;

public class SessionNotFoundException extends RuntimeException {

    public SessionNotFoundException(SessionCode code) {
        super("Sessão " + code.value() + " não encontrada");
    }
}
