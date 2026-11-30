package com.futzin.domain.session;

import java.util.Objects;
import java.util.Optional;

/**
 * Um gol. Autor e assistente são identificados pelo número do participante.
 *
 * @param assistantNumber nulo quando não há assistência
 */
public record Goal(int id, Team team, int scorer, Integer assistantNumber) {

    public Goal {
        Objects.requireNonNull(team);
        if (assistantNumber != null && assistantNumber == scorer) {
            throw new IllegalArgumentException("O autor do gol não pode dar a própria assistência");
        }
    }

    public Optional<Integer> assistant() {
        return Optional.ofNullable(assistantNumber);
    }

    Goal withAssistant(Integer number) {
        return new Goal(id, team, scorer, number);
    }
}
