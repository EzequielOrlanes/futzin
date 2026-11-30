package com.futzin.application;

public class NotHostException extends RuntimeException {

    public NotHostException() {
        super("Somente o anfitrião pode controlar a partida");
    }
}
