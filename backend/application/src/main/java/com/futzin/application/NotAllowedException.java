package com.futzin.application;

/** O jogador não tem permissão para a ação. */
public class NotAllowedException extends RuntimeException {

    public NotAllowedException(String message) {
        super(message);
    }
}
