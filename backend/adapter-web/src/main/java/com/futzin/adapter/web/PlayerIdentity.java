package com.futzin.adapter.web;

import com.futzin.domain.session.PlayerId;
import jakarta.servlet.http.HttpServletRequest;

/** Descobre quem está fazendo a requisição. */
public interface PlayerIdentity {

    /**
     * @throws UnidentifiedPlayerException se a requisição não identificar o jogador
     */
    PlayerId resolve(HttpServletRequest request);
}
