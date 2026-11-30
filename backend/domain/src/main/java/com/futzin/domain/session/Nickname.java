package com.futzin.domain.session;

/** Apelido do jogador, sem espaços nas pontas e com até {@value #MAX_LENGTH} caracteres. */
public record Nickname(String value) {

    public static final int MAX_LENGTH = 20;

    public Nickname {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("O apelido é obrigatório");
        }
        value = value.strip();
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("O apelido aceita até " + MAX_LENGTH + " caracteres");
        }
    }
}
