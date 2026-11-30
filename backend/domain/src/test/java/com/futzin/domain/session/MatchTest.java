package com.futzin.domain.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MatchTest {

    private static final Instant START = Instant.parse("2026-01-01T20:00:00Z");
    private final Match match = new Match(START, Duration.ofMinutes(10));

    @Test
    void countsDownFromTheStart() {
        assertThat(match.remainingAt(START)).isEqualTo(Duration.ofMinutes(10));
        assertThat(match.remainingAt(START.plusSeconds(90))).isEqualTo(Duration.ofSeconds(510));
        assertThat(match.isOverAt(START.plusSeconds(599))).isFalse();
    }

    @Test
    void endsAtZeroAndNeverGoesNegative() {
        assertThat(match.isOverAt(START.plusSeconds(600))).isTrue();
        assertThat(match.remainingAt(START.plusSeconds(900))).isEqualTo(Duration.ZERO);
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 90})
    void acceptsTheDurationLimits(long minutes) {
        assertThat(new Match(START, Duration.ofMinutes(minutes)).duration().toMinutes()).isEqualTo(minutes);
    }

    @ParameterizedTest
    @ValueSource(longs = {-1, 0, 91})
    void rejectsDurationsOutsideTheLimits(long minutes) {
        assertThatIllegalArgumentException().isThrownBy(() -> new Match(START, Duration.ofMinutes(minutes)));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 20})
    void acceptsTheGoalLimits(int goalLimit) {
        assertThat(new Match(START, Duration.ofMinutes(10), goalLimit).goalLimit()).isEqualTo(goalLimit);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 21})
    void rejectsGoalLimitsOutsideTheRange(int goalLimit) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Match(START, Duration.ofMinutes(10), goalLimit));
    }
}
