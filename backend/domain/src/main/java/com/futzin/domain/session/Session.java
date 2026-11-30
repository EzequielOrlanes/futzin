package com.futzin.domain.session;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** A pelada: reúne os participantes que entraram pelo mesmo código. */
public final class Session {

    public static final int DEFAULT_TEAM_SIZE = 5;
    public static final int MIN_TEAM_SIZE = 1;
    public static final int MAX_TEAM_SIZE = 11;

    private final SessionCode code;
    private final PlayerId hostId;
    /** Por ordem de chegada. */
    private final Map<PlayerId, Participant> participants = new LinkedHashMap<>();
    /** Reservas, na ordem em que vão entrar. */
    private final List<PlayerId> reserves = new ArrayList<>();

    private int teamSize;

    /** A partida mais recente; nula antes da primeira. */
    private Match match;

    /** Os números de gol não se repetem na sessão, nem entre partidas. */
    private int lastGoalId;

    private Session(SessionCode code, PlayerId hostId, int teamSize) {
        this.code = Objects.requireNonNull(code);
        this.hostId = Objects.requireNonNull(hostId);
        this.teamSize = validTeamSize(teamSize);
    }

    /** Sessão em que o anfitrião apenas organiza. */
    public static Session organizedBy(SessionCode code, PlayerId hostId) {
        return organizedBy(code, hostId, DEFAULT_TEAM_SIZE);
    }

    public static Session organizedBy(SessionCode code, PlayerId hostId, int teamSize) {
        return new Session(code, hostId, teamSize);
    }

    /** Sessão em que o anfitrião também joga e entra no sorteio. */
    public static Session playedBy(SessionCode code, PlayerId hostId, Nickname hostNickname, RandomSource random) {
        return playedBy(code, hostId, hostNickname, DEFAULT_TEAM_SIZE, random);
    }

    public static Session playedBy(
            SessionCode code, PlayerId hostId, Nickname hostNickname, int teamSize, RandomSource random) {
        Session session = new Session(code, hostId, teamSize);
        session.join(hostId, hostNickname, random);
        return session;
    }

    /** Cópia independente: alterar uma não afeta a outra. */
    public Session copy() {
        Session copy = new Session(code, hostId, teamSize);
        copy.participants.putAll(participants);
        copy.reserves.addAll(reserves);
        copy.match = match;
        copy.lastGoalId = lastGoalId;
        return copy;
    }

    /**
     * Sorteia o jogador em um time ou o coloca na reserva. Entrar novamente com o mesmo identificador
     * devolve a vaga já ocupada, sem alterar nada.
     */
    public Participant join(PlayerId playerId, Nickname nickname, RandomSource random) {
        Objects.requireNonNull(playerId);
        Objects.requireNonNull(nickname);
        Objects.requireNonNull(random);

        Participant current = participants.get(playerId);
        if (current != null) {
            return current;
        }
        int number = participants.size() + 1;
        Participant joined = drawTeam(random)
                .map(team -> Participant.starter(number, playerId, nickname, team))
                .orElseGet(() -> Participant.reserve(number, playerId, nickname));
        participants.put(playerId, joined);
        if (joined.isReserve()) {
            reserves.add(playerId);
        }
        return joined;
    }

    /**
     * Muda quantos jogam de cada lado, entre partidas. Ao aumentar, os reservas ocupam as vagas; ao
     * diminuir, os últimos a chegar em cada time passam para o começo da reserva.
     */
    public void changeTeamSize(int newSize, Instant now, RandomSource random) {
        validTeamSize(newSize);
        finishMatchIfTimeIsUp(now, random);
        if (match != null && !match.isFinished()) {
            throw new MatchNotAllowedException("Não dá para mudar os times durante a partida");
        }
        teamSize = newSize;

        List<PlayerId> excess = new ArrayList<>();
        for (Team team : Team.values()) {
            playersOf(team).stream().skip(newSize).forEach(player -> excess.add(player.id()));
        }
        excess.forEach(this::bench);
        reserves.addAll(0, excess);
        fillVacancies(random);
    }

    /**
     * Inicia uma partida. Não é preciso ter os dois times completos, mas cada um precisa de ao menos
     * um jogador. Uma nova partida só começa depois que a anterior termina.
     */
    public void startMatch(Duration duration, Instant now, RandomSource random) {
        startMatch(duration, null, now, random);
    }

    /** @param goalLimit gols que um time precisa para a partida acabar; nulo se não houver limite */
    public void startMatch(Duration duration, Integer goalLimit, Instant now, RandomSource random) {
        finishMatchIfTimeIsUp(now, random);
        if (match != null && !match.isFinished()) {
            throw new MatchNotAllowedException("Já existe uma partida em andamento");
        }
        if (playersOf(Team.RED).isEmpty() || playersOf(Team.BLUE).isEmpty()) {
            throw new MatchNotAllowedException("Cada time precisa de pelo menos 1 jogador");
        }
        match = new Match(now, duration, goalLimit);
    }

    /** Encerra a partida, mesmo com tempo restante, e troca o time perdedor com a reserva. */
    public void finishMatch(Instant now, RandomSource random) {
        Match current = currentMatch();
        if (current.isFinished()) {
            throw new MatchNotAllowedException("A partida já foi encerrada");
        }
        match = current.finished(now, rotate(current, random).orElse(null));
    }

    /** @return se a partida foi encerrada agora */
    public boolean finishMatchIfTimeIsUp(Instant now, RandomSource random) {
        if (match == null || match.isFinished() || !match.isOverAt(now)) {
            return false;
        }
        finishMatch(now, random);
        return true;
    }

    /**
     * Conta um gol para o time do jogador. Atingido o limite, a partida aguarda o anfitrião encerrá-la
     * e não aceita novos gols; ainda é possível desfazer um gol ou marcar a assistência.
     */
    public void recordGoal(int scorerNumber, Instant now) {
        Match current = matchInPlay(now);
        if (current.isGoalLimitReached()) {
            throw new MatchNotAllowedException("O limite de gols foi atingido");
        }
        Team team = teamOfStarter(scorerNumber);
        match = current.withGoal(new Goal(++lastGoalId, team, scorerNumber, null));
    }

    /** A assistência vai para o gol mais recente de um colega de time que ainda não tenha uma. */
    public void recordAssist(int assistantNumber, Instant now) {
        Match current = matchInPlay(now);
        Team team = teamOfStarter(assistantNumber);
        Goal target = current.goals().stream()
                .filter(goal -> goal.team() == team
                        && goal.scorer() != assistantNumber
                        && goal.assistant().isEmpty())
                .reduce((earlier, later) -> later)
                .orElseThrow(() -> new MatchNotAllowedException(
                        "Marque primeiro o gol do colega que recebeu a assistência"));
        match = current.changingGoal(target.id(), goal -> goal.withAssistant(assistantNumber));
    }

    public void removeGoal(int goalId, Instant now) {
        requireGoal(goalId, now);
        match = match.withoutGoal(goalId);
    }

    public void removeAssist(int goalId, Instant now) {
        requireGoal(goalId, now);
        match = match.changingGoal(goalId, goal -> goal.withAssistant(null));
    }

    public Optional<Participant> participantNumbered(int number) {
        return participants.values().stream()
                .filter(participant -> participant.number() == number)
                .findFirst();
    }

    public SessionCode code() {
        return code;
    }

    public PlayerId hostId() {
        return hostId;
    }

    public int teamSize() {
        return teamSize;
    }

    public Optional<Match> match() {
        return Optional.ofNullable(match);
    }

    public boolean isHost(PlayerId playerId) {
        return hostId.equals(playerId);
    }

    public Optional<Participant> participant(PlayerId playerId) {
        return Optional.ofNullable(participants.get(playerId));
    }

    /** Todos os participantes, por ordem de chegada. */
    public List<Participant> participants() {
        return List.copyOf(participants.values());
    }

    public List<Participant> playersOf(Team team) {
        Objects.requireNonNull(team);
        return participants.values().stream()
                .filter(participant -> participant.team().filter(team::equals).isPresent())
                .toList();
    }

    /** Reservas, na ordem da fila. */
    public List<Participant> queue() {
        return reserves.stream().map(participants::get).toList();
    }

    /**
     * Os primeiros da reserva entram no time perdedor. No empate, o perdedor é sorteado; havendo
     * reservas para dois times completos, os dois saem. Se não houver reservas para o time todo, os
     * que ficam são sorteados. Quem sai vai para o fim da reserva.
     */
    private Optional<Rotation> rotate(Match finished, RandomSource random) {
        if (reserves.isEmpty()) {
            return Optional.empty();
        }
        int red = finished.scoreOf(Team.RED);
        int blue = finished.scoreOf(Team.BLUE);
        boolean drawn = red == blue;
        Team loser = drawn
                ? Team.values()[random.nextInt(Team.values().length)]
                : red < blue ? Team.RED : Team.BLUE;

        boolean bothLeave = drawn && reserves.size() >= 2 * teamSize;
        List<PlayerId> forLoser = takeReserves(teamSize);
        List<PlayerId> forOther = bothLeave ? takeReserves(teamSize) : List.of();
        List<PlayerId> leaving = new ArrayList<>();
        leaving.addAll(makeRoom(loser, forLoser.size(), random));
        leaving.addAll(makeRoom(loser.opponent(), forOther.size(), random));

        forLoser.forEach(id -> place(id, loser));
        forOther.forEach(id -> place(id, loser.opponent()));
        leaving.forEach(this::bench);
        reserves.addAll(leaving);

        List<PlayerId> entered = new ArrayList<>(forLoser);
        entered.addAll(forOther);
        return Optional.of(new Rotation(loser, drawn, numbers(entered), numbers(leaving)));
    }

    private List<PlayerId> takeReserves(int limit) {
        List<PlayerId> first = reserves.subList(0, Math.min(limit, reserves.size()));
        List<PlayerId> taken = List.copyOf(first);
        first.clear();
        return taken;
    }

    /** Sorteia quem sai do time para caberem os que vão entrar; devolve na ordem de chegada. */
    private List<PlayerId> makeRoom(Team team, int incoming, RandomSource random) {
        List<PlayerId> staying = new ArrayList<>(
                playersOf(team).stream().map(Participant::id).toList());
        int excess = Math.max(0, staying.size() + incoming - teamSize);
        List<PlayerId> drawnOut = new ArrayList<>();
        for (int i = 0; i < excess; i++) {
            drawnOut.add(staying.remove(random.nextInt(staying.size())));
        }
        return participants.keySet().stream().filter(drawnOut::contains).toList();
    }

    private void fillVacancies(RandomSource random) {
        while (!reserves.isEmpty()) {
            Optional<Team> team = drawTeam(random);
            if (team.isEmpty()) {
                return;
            }
            place(reserves.remove(0), team.get());
        }
    }

    private Optional<Team> drawTeam(RandomSource random) {
        return TeamDraw.draw(playersOf(Team.RED).size(), playersOf(Team.BLUE).size(), teamSize, random);
    }

    private void place(PlayerId id, Team team) {
        Participant current = participants.get(id);
        participants.put(id, Participant.starter(current.number(), id, current.nickname(), team));
    }

    private void bench(PlayerId id) {
        Participant current = participants.get(id);
        participants.put(id, Participant.reserve(current.number(), id, current.nickname()));
    }

    private List<Integer> numbers(List<PlayerId> ids) {
        return ids.stream().map(id -> participants.get(id).number()).toList();
    }

    private Match currentMatch() {
        if (match == null) {
            throw new MatchNotAllowedException("A partida ainda não começou");
        }
        return match;
    }

    /** Depois do fim, o placar fica travado: ele já decidiu quem saiu. */
    private Match matchInPlay(Instant now) {
        Match current = currentMatch();
        if (current.isOverAt(now)) {
            throw new MatchNotAllowedException("A partida já terminou");
        }
        return current;
    }

    private void requireGoal(int goalId, Instant now) {
        if (matchInPlay(now).goal(goalId).isEmpty()) {
            throw new MatchNotAllowedException("Esse gol não existe mais");
        }
    }

    private Team teamOfStarter(int number) {
        Participant participant = participantNumbered(number)
                .orElseThrow(() -> new IllegalArgumentException("Jogador não encontrado na sessão"));
        return participant.team()
                .orElseThrow(() -> new MatchNotAllowedException("Quem está na reserva não pontua"));
    }

    private static int validTeamSize(int size) {
        if (size < MIN_TEAM_SIZE || size > MAX_TEAM_SIZE) {
            throw new IllegalArgumentException(
                    "Cada time tem de " + MIN_TEAM_SIZE + " a " + MAX_TEAM_SIZE + " jogadores");
        }
        return size;
    }
}
