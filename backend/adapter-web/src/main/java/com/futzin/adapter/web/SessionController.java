package com.futzin.adapter.web;

import com.futzin.application.port.in.ChangeTeamSize;
import com.futzin.application.port.in.CreateSession;
import com.futzin.application.port.in.FinishMatch;
import com.futzin.application.port.in.JoinSession;
import com.futzin.application.port.in.StartMatch;
import com.futzin.application.port.in.ViewSession;
import com.futzin.domain.session.Nickname;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sessions")
public class SessionController {

    /** {@code hostNickname} ausente significa que o anfitrião apenas organiza. */
    public record CreateSessionRequest(String hostNickname, Integer teamSize) {
    }

    public record TeamSizeRequest(Integer teamSize) {
    }

    public record JoinSessionRequest(String nickname) {
    }

    /** {@code goalLimit} ausente significa partida sem limite de gols. */
    public record StartMatchRequest(Integer durationMinutes, Integer goalLimit) {
    }

    private final CreateSession createSession;
    private final JoinSession joinSession;
    private final ViewSession viewSession;
    private final StartMatch startMatch;
    private final FinishMatch finishMatch;
    private final ChangeTeamSize changeTeamSize;
    private final PlayerIdentity identity;
    private final Clock clock;

    public SessionController(
            CreateSession createSession,
            JoinSession joinSession,
            ViewSession viewSession,
            StartMatch startMatch,
            FinishMatch finishMatch,
            ChangeTeamSize changeTeamSize,
            PlayerIdentity identity,
            Clock clock) {
        this.createSession = createSession;
        this.joinSession = joinSession;
        this.viewSession = viewSession;
        this.startMatch = startMatch;
        this.finishMatch = finishMatch;
        this.changeTeamSize = changeTeamSize;
        this.identity = identity;
        this.clock = clock;
    }

    @PostMapping
    public ResponseEntity<SessionResponse> create(
            @RequestBody CreateSessionRequest body, HttpServletRequest request) {
        PlayerId player = identity.resolve(request);
        Session session = createSession.create(
                player,
                Optional.ofNullable(body.hostNickname()).map(Nickname::new),
                Optional.ofNullable(body.teamSize()).orElse(Session.DEFAULT_TEAM_SIZE));
        return ResponseEntity.created(URI.create("/api/sessions/" + session.code().value()))
                .body(response(session, player));
    }

    @PostMapping("/{code}/participants")
    public SessionResponse join(
            @PathVariable String code, @RequestBody JoinSessionRequest body, HttpServletRequest request) {
        PlayerId player = identity.resolve(request);
        Session session = joinSession.join(sessionCode(code), player, new Nickname(body.nickname()));
        return response(session, player);
    }

    @GetMapping("/{code}")
    public SessionResponse view(@PathVariable String code, HttpServletRequest request) {
        PlayerId player = identity.resolve(request);
        return response(viewSession.view(sessionCode(code)), player);
    }

    @PostMapping("/{code}/match")
    public SessionResponse start(
            @PathVariable String code, @RequestBody StartMatchRequest body, HttpServletRequest request) {
        PlayerId player = identity.resolve(request);
        if (body.durationMinutes() == null) {
            throw new IllegalArgumentException("A duração da partida é obrigatória");
        }
        Duration duration = Duration.ofMinutes(body.durationMinutes());
        return response(startMatch.start(sessionCode(code), player, duration, body.goalLimit()), player);
    }

    @PostMapping("/{code}/match/finish")
    public SessionResponse finish(@PathVariable String code, HttpServletRequest request) {
        PlayerId player = identity.resolve(request);
        return response(finishMatch.finish(sessionCode(code), player), player);
    }

    @PostMapping("/{code}/team-size")
    public SessionResponse teamSize(
            @PathVariable String code, @RequestBody TeamSizeRequest body, HttpServletRequest request) {
        PlayerId player = identity.resolve(request);
        if (body.teamSize() == null) {
            throw new IllegalArgumentException("Informe quantos jogadores por time");
        }
        return response(changeTeamSize.change(sessionCode(code), player, body.teamSize()), player);
    }

    private SessionResponse response(Session session, PlayerId viewer) {
        return SessionResponse.from(session, viewer, clock.instant());
    }

    /** O código digitado à mão pode vir em minúsculas. */
    private static SessionCode sessionCode(String code) {
        return new SessionCode(code.toUpperCase(Locale.ROOT));
    }
}
