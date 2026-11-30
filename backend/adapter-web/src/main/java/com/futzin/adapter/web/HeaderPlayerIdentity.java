package com.futzin.adapter.web;

import com.futzin.domain.session.PlayerId;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Identificação provisória, apenas para desenvolvimento local: confia no cabeçalho enviado pelo
 * cliente. Não pode ser usada em produção, onde o token do Supabase deve ser validado.
 */
public class HeaderPlayerIdentity implements PlayerIdentity {

    public static final String HEADER = "X-Player-Id";

    @Override
    public PlayerId resolve(HttpServletRequest request) {
        String value = request.getHeader(HEADER);
        if (value == null || value.isBlank()) {
            throw new UnidentifiedPlayerException();
        }
        return new PlayerId(value);
    }
}
