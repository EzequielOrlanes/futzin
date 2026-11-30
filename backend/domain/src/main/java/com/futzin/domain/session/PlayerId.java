package com.futzin.domain.session;

/** Identificador anônimo do jogador. */
public record PlayerId(String value) {

    public PlayerId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("O identificador do jogador é obrigatório");
        }
    }
}
