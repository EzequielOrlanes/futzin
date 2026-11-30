package com.futzin.domain.session;

/** A situação atual da sessão não permite a ação sobre a partida. */
public class MatchNotAllowedException extends RuntimeException {

    public MatchNotAllowedException(String message) {
        super(message);
    }
}
