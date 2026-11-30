package com.futzin.application.port.in;

import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import java.time.Duration;

public interface StartMatch {

    /**
     * @param goalLimit gols que um time precisa para a partida acabar; nulo se não houver limite
     * @return a sessão com a partida iniciada
     * @throws com.futzin.application.SessionNotFoundException se o código não existir
     * @throws com.futzin.application.NotHostException se o jogador não for o anfitrião
     * @throws com.futzin.domain.session.MatchNotAllowedException se a partida não puder começar
     */
    Session start(SessionCode code, PlayerId requester, Duration duration, Integer goalLimit);
}
