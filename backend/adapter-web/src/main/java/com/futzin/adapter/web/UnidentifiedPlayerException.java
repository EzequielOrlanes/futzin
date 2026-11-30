package com.futzin.adapter.web;

public class UnidentifiedPlayerException extends RuntimeException {

    public UnidentifiedPlayerException() {
        super("Jogador não identificado");
    }
}
