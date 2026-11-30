package com.futzin.adapter.web;

import com.futzin.application.port.in.ScoreMatch;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Clock;
import java.util.Locale;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sessions/{code}/match")
public class ScoreController {

    /** @param player número do participante na sessão */
    public record ScoreRequest(Integer player) {

        int requiredPlayer() {
            if (player == null) {
                throw new IllegalArgumentException("Informe o jogador");
            }
            return player;
        }
    }

    private final ScoreMatch score;
    private final PlayerIdentity identity;
    private final Clock clock;

    public ScoreController(ScoreMatch score, PlayerIdentity identity, Clock clock) {
        this.score = score;
        this.identity = identity;
        this.clock = clock;
    }

    @PostMapping("/goals")
    public SessionResponse addGoal(
            @PathVariable String code, @RequestBody ScoreRequest body, HttpServletRequest request) {
        PlayerId player = identity.resolve(request);
        return response(score.addGoal(sessionCode(code), player, body.requiredPlayer()), player);
    }

    @PostMapping("/assists")
    public SessionResponse addAssist(
            @PathVariable String code, @RequestBody ScoreRequest body, HttpServletRequest request) {
        PlayerId player = identity.resolve(request);
        return response(score.addAssist(sessionCode(code), player, body.requiredPlayer()), player);
    }

    @DeleteMapping("/goals/{goalId}")
    public SessionResponse removeGoal(
            @PathVariable String code, @PathVariable int goalId, HttpServletRequest request) {
        PlayerId player = identity.resolve(request);
        return response(score.removeGoal(sessionCode(code), player, goalId), player);
    }

    @DeleteMapping("/goals/{goalId}/assist")
    public SessionResponse removeAssist(
            @PathVariable String code, @PathVariable int goalId, HttpServletRequest request) {
        PlayerId player = identity.resolve(request);
        return response(score.removeAssist(sessionCode(code), player, goalId), player);
    }

    private SessionResponse response(Session session, PlayerId viewer) {
        return SessionResponse.from(session, viewer, clock.instant());
    }

    private static SessionCode sessionCode(String code) {
        return new SessionCode(code.toUpperCase(Locale.ROOT));
    }
}
