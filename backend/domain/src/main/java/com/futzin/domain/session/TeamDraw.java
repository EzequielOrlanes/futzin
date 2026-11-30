package com.futzin.domain.session;

import java.util.Optional;

/** Regra do sorteio: o time com menos jogadores recebe o próximo; no empate, é aleatório. */
final class TeamDraw {

    private TeamDraw() {
    }

    /** Vazio quando os dois times estão completos. */
    static Optional<Team> draw(int redPlayers, int bluePlayers, int teamSize, RandomSource random) {
        if (redPlayers >= teamSize && bluePlayers >= teamSize) {
            return Optional.empty();
        }
        if (redPlayers < bluePlayers) {
            return Optional.of(Team.RED);
        }
        if (bluePlayers < redPlayers) {
            return Optional.of(Team.BLUE);
        }
        Team[] teams = Team.values();
        return Optional.of(teams[random.nextInt(teams.length)]);
    }
}
