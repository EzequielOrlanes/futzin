package com.futzin.application.port.in;

import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;

/**
 * Gols e assistências. Cada jogador altera somente os próprios lances; o anfitrião altera os de
 * qualquer um. Todos os métodos devolvem a sessão atualizada.
 */
public interface ScoreMatch {

    Session addGoal(SessionCode code, PlayerId requester, int playerNumber);

    Session addAssist(SessionCode code, PlayerId requester, int playerNumber);

    Session removeGoal(SessionCode code, PlayerId requester, int goalId);

    Session removeAssist(SessionCode code, PlayerId requester, int goalId);
}
