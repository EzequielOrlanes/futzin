package com.futzin.bootstrap;

import com.futzin.application.ChangeTeamSizeService;
import com.futzin.application.CreateSessionService;
import com.futzin.application.FinishMatchService;
import com.futzin.application.MatchTimer;
import com.futzin.application.JoinSessionService;
import com.futzin.application.MatchAnnouncer;
import com.futzin.application.ScoreMatchService;
import com.futzin.application.StartMatchService;
import com.futzin.application.ViewSessionService;
import com.futzin.application.port.in.ChangeTeamSize;
import com.futzin.application.port.in.CreateSession;
import com.futzin.application.port.in.FinishMatch;
import com.futzin.application.port.in.JoinSession;
import com.futzin.application.port.in.ScoreMatch;
import com.futzin.application.port.in.StartMatch;
import com.futzin.application.port.in.ViewSession;
import com.futzin.application.port.out.CodeGenerator;
import com.futzin.application.port.out.SessionRepository;
import com.futzin.application.port.out.TaskScheduler;
import com.futzin.domain.session.RandomSource;
import java.security.SecureRandom;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Liga os casos de uso às portas de saída. */
@Configuration
class UseCaseConfiguration {

    @Bean
    RandomSource randomSource() {
        return new SecureRandom()::nextInt;
    }

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    MatchTimer matchTimer(
            SessionRepository sessions,
            TaskScheduler scheduler,
            Clock clock,
            RandomSource random,
            MatchAnnouncer announcer) {
        return new MatchTimer(sessions, scheduler, clock, random, announcer);
    }

    @Bean
    StartMatch startMatch(
            SessionRepository sessions,
            Clock clock,
            RandomSource random,
            MatchTimer timer,
            MatchAnnouncer announcer) {
        return new StartMatchService(sessions, clock, random, timer, announcer);
    }

    @Bean
    FinishMatch finishMatch(
            SessionRepository sessions, Clock clock, RandomSource random, MatchAnnouncer announcer) {
        return new FinishMatchService(sessions, clock, random, announcer);
    }

    @Bean
    ChangeTeamSize changeTeamSize(SessionRepository sessions, Clock clock, RandomSource random) {
        return new ChangeTeamSizeService(sessions, clock, random);
    }

    @Bean
    ScoreMatch scoreMatch(SessionRepository sessions, Clock clock) {
        return new ScoreMatchService(sessions, clock);
    }

    @Bean
    CodeGenerator codeGenerator(RandomSource random) {
        return new RandomCodeGenerator(random);
    }

    @Bean
    CreateSession createSession(SessionRepository sessions, CodeGenerator codes, RandomSource random) {
        return new CreateSessionService(sessions, codes, random);
    }

    @Bean
    JoinSession joinSession(SessionRepository sessions, RandomSource random) {
        return new JoinSessionService(sessions, random);
    }

    @Bean
    ViewSession viewSession(SessionRepository sessions) {
        return new ViewSessionService(sessions);
    }
}
