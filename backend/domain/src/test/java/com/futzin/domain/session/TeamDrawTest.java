package com.futzin.domain.session;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TeamDrawTest {

    private static final RandomSource UNUSED = bound -> {
        throw new AssertionError("O sorteio aleatório não deveria ser usado");
    };

    @ParameterizedTest
    @CsvSource({"0, 1, RED", "2, 4, RED", "1, 0, BLUE", "5, 4, BLUE"})
    void picksTheTeamWithFewerPlayers(int red, int blue, Team expected) {
        assertThat(TeamDraw.draw(red, blue, 5, UNUSED)).contains(expected);
    }

    @ParameterizedTest
    @CsvSource({"0, RED", "1, BLUE"})
    void drawsRandomlyWhenTeamsAreTied(int randomValue, Team expected) {
        RandomSource random = bound -> {
            assertThat(bound).isEqualTo(2);
            return randomValue;
        };

        assertThat(TeamDraw.draw(3, 3, 5, random)).contains(expected);
    }

    @Test
    void picksNoTeamWhenBothAreFull() {
        assertThat(TeamDraw.draw(5, 5, 5, UNUSED)).isEmpty();
    }
}
