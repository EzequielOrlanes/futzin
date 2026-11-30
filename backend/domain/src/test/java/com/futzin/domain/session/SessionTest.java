package com.futzin.domain.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Random;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class SessionTest {

    private static final SessionCode CODE = new SessionCode("FUT123");
    private static final PlayerId HOST = new PlayerId("host");
    private static final RandomSource ALWAYS_FIRST = bound -> 0;

    @Test
    void organizerOnlyHostDoesNotTakeASpot() {
        Session session = Session.organizedBy(CODE, HOST);

        assertThat(session.code()).isEqualTo(CODE);
        assertThat(session.hostId()).isEqualTo(HOST);
        assertThat(session.participants()).isEmpty();
    }

    @Test
    void playingHostEntersTheDraw() {
        Session session = Session.playedBy(CODE, HOST, new Nickname("Dono"), bound -> 1);

        assertThat(session.participant(HOST)).hasValueSatisfying(
                host -> assertThat(host.team()).contains(Team.BLUE));
    }

    @Test
    void identifiesTheHost() {
        Session session = Session.organizedBy(CODE, HOST);

        assertThat(session.isHost(HOST)).isTrue();
        assertThat(session.isHost(new PlayerId("outro"))).isFalse();
    }

    @Test
    void secondPlayerGoesToTheOtherTeam() {
        Session session = Session.organizedBy(CODE, HOST);

        Participant first = join(session, 1, ALWAYS_FIRST);
        Participant second = join(session, 2, ALWAYS_FIRST);

        assertThat(first.team()).contains(Team.RED);
        assertThat(second.team()).contains(Team.BLUE);
    }

    @Test
    void tenPlayersMakeFiveAgainstFive() {
        for (int seed = 0; seed < 100; seed++) {
            Random random = new Random(seed);
            Session session = Session.organizedBy(CODE, HOST);

            IntStream.rangeClosed(1, 10).forEach(n -> join(session, n, random::nextInt));

            assertThat(session.playersOf(Team.RED)).hasSize(5);
            assertThat(session.playersOf(Team.BLUE)).hasSize(5);
            assertThat(session.queue()).isEmpty();
        }
    }

    @Test
    void eleventhPlayerGoesToTheQueue() {
        Session session = fullSession();

        Participant eleventh = join(session, 11, ALWAYS_FIRST);

        assertThat(eleventh.isReserve()).isTrue();
        assertThat(eleventh.team()).isEmpty();
        assertThat(session.queue()).containsExactly(eleventh);
    }

    @Test
    void queueKeepsTheArrivalOrder() {
        Session session = fullSession();

        Participant eleventh = join(session, 11, ALWAYS_FIRST);
        Participant twelfth = join(session, 12, ALWAYS_FIRST);

        assertThat(session.queue()).containsExactly(eleventh, twelfth);
    }

    @Test
    void joiningAgainKeepsTheSameSpot() {
        Session session = Session.organizedBy(CODE, HOST);
        Participant first = join(session, 1, ALWAYS_FIRST);

        Participant again = session.join(first.id(), new Nickname("Outro nome"), bound -> 1);

        assertThat(again).isSameAs(first);
        assertThat(session.participants()).containsExactly(first);
    }

    @Test
    void joiningAgainKeepsTheQueuePosition() {
        Session session = fullSession();
        Participant eleventh = join(session, 11, ALWAYS_FIRST);
        Participant twelfth = join(session, 12, ALWAYS_FIRST);

        join(session, 11, ALWAYS_FIRST);

        assertThat(session.queue()).containsExactly(eleventh, twelfth);
    }

    @Test
    void exposedListsCannotChangeTheSession() {
        Session session = fullSession();

        assertThatThrownBy(() -> session.participants().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> session.playersOf(Team.RED).clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> session.queue().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void copyIsIndependentAndKeepsTheOrder() {
        Session original = fullSession();
        Participant eleventh = join(original, 11, ALWAYS_FIRST);

        Session copy = original.copy();
        join(copy, 12, ALWAYS_FIRST);

        assertThat(copy.code()).isEqualTo(original.code());
        assertThat(copy.hostId()).isEqualTo(original.hostId());
        assertThat(copy.participants()).startsWith(original.participants().toArray(Participant[]::new));
        assertThat(original.queue()).containsExactly(eleventh);
        assertThat(copy.queue()).hasSize(2);
    }

    private static Session fullSession() {
        Session session = Session.organizedBy(CODE, HOST);
        IntStream.rangeClosed(1, 10).forEach(n -> join(session, n, ALWAYS_FIRST));
        return session;
    }

    private static Participant join(Session session, int number, RandomSource random) {
        return session.join(new PlayerId("player-" + number), new Nickname("Jogador " + number), random);
    }
}
