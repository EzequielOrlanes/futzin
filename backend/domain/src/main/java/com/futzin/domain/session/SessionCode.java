package com.futzin.domain.session;

import java.util.regex.Pattern;

/** Código curto que identifica a sessão no QR e na entrada manual. */
public record SessionCode(String value) {

    private static final Pattern FORMAT = Pattern.compile("[A-Z0-9]{6}");

    public SessionCode {
        if (value == null || !FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("O código da sessão tem 6 letras maiúsculas ou números");
        }
    }
}
