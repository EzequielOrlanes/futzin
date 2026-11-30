package com.futzin.adapter.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import com.futzin.domain.session.Nickname;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import com.futzin.domain.session.Team;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class InMemorySessionRepositoryTest {

    private static final SessionCode CODE = new SessionCode("FUT123");
    private static final PlayerId HOST = new PlayerId("host");

    private final InMemorySessionRepository repository = new InMemorySessionRepository();

    @Test
    void findsAnAddedSession() {
        assertThat(repository.add(Session.organizedBy(CODE, HOST))).isTrue();

        assertThat(repository.findByCode(CODE)).hasValueSatisfying(
                session -> assertThat(session.hostId()).isEqualTo(HOST));
    }

    @Test
    void doesNotOverwriteATakenCode() {
        repository.add(Session.organizedBy(CODE, HOST));

        assertThat(repository.add(Session.organizedBy(CODE, new PlayerId("outro")))).isFalse();
        assertThat(repository.findByCode(CODE).orElseThrow().hostId()).isEqualTo(HOST);
    }

    @Test
    void changesOutsideUpdateAreNotSaved() {
        Session added = Session.organizedBy(CODE, HOST);
        repository.add(added);

        join(added, 1);
        join(repository.findByCode(CODE).orElseThrow(), 2);

        assertThat(repository.findByCode(CODE).orElseThrow().participants()).isEmpty();
    }

    @Test
    void updateSavesTheChange() {
        repository.add(Session.organizedBy(CODE, HOST));

        assertThat(repository.update(CODE, session -> join(session, 1))).contains("player-1");

        assertThat(repository.findByCode(CODE).orElseThrow().participants()).hasSize(1);
    }

    @Test
    void failedUpdateSavesNothing() {
        repository.add(Session.organizedBy(CODE, HOST));

        assertThatIllegalStateException().isThrownBy(() -> repository.update(CODE, session -> {
            join(session, 1);
            throw new IllegalStateException("falha");
        }));

        assertThat(repository.findByCode(CODE).orElseThrow().participants()).isEmpty();
    }

    @Test
    void unknownCodeReturnsEmpty() {
        assertThat(repository.findByCode(CODE)).isEmpty();
        assertThat(repository.update(CODE, session -> join(session, 1))).isEmpty();
    }

    @Test
    void simultaneousJoinsKeepTheTeamsBalanced() {
        repository.add(Session.organizedBy(CODE, HOST));
        ExecutorService executor = Executors.newFixedThreadPool(8);
        try {
            CompletableFuture<?>[] joins = IntStream.rangeClosed(1, 50)
                    .mapToObj(n -> CompletableFuture.runAsync(
                            () -> repository.update(CODE, session -> join(session, n)), executor))
                    .toArray(CompletableFuture[]::new);
            CompletableFuture.allOf(joins).join();
        } finally {
            executor.shutdown();
        }

        Session result = repository.findByCode(CODE).orElseThrow();
        assertThat(result.participants()).hasSize(50);
        assertThat(result.playersOf(Team.RED)).hasSize(5);
        assertThat(result.playersOf(Team.BLUE)).hasSize(5);
        assertThat(result.queue()).hasSize(40);
    }

    private static String join(Session session, int number) {
        return session.join(new PlayerId("player-" + number), new Nickname("Jogador " + number), bound -> 0)
                .id()
                .value();
    }
}
