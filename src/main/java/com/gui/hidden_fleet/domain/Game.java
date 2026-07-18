package com.gui.hidden_fleet.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class Game {

    public enum State { WAITING_FOR_OPPONENT, PLACING_SHIPS, IN_PROGRESS, FINISHED }

    /** One entry in the ordered shot history: who fired, where, and the outcome. */
    public record FiredShot(PlayerId shooter, Coordinate target, ShotResult result) {}

    private final GameId gameId;
    private final PlayerId playerA;
    private PlayerId playerB;
    private final Board boardA = new Board();
    private final Board boardB = new Board();
    private final List<FiredShot> history = new ArrayList<>();

    private State state = State.WAITING_FOR_OPPONENT;
    private PlayerId currentTurn;
    private PlayerId winner;

    public Game(GameId gameId, PlayerId playerA) {
        this.gameId = gameId;
        this.playerA = playerA;
    }

    public void join(PlayerId playerB) {
        if (state != State.WAITING_FOR_OPPONENT) {
            throw new IllegalStateException("Game is not open to join");
        }
        this.playerB = playerB;
        this.state = State.PLACING_SHIPS;
    }

    public void placeShips(PlayerId playerId, List<ShipPlacement> placements) {
        if (state != State.PLACING_SHIPS) {
            throw new IllegalStateException("Not in placement phase");
        }
        boardOf(playerId).placeFleet(placements);
        if (boardA.isFleetPlaced() && boardB.isFleetPlaced()) {
            state = State.IN_PROGRESS;
            currentTurn = playerA;
        }
    }

    public ShotResult fire(PlayerId playerId, Coordinate target) {
        if (state != State.IN_PROGRESS) {
            throw new IllegalStateException("Game is not in progress");
        }
        if (!playerId.equals(currentTurn)) {
            throw new IllegalStateException("Not your turn");
        }
        Board opponentBoard = boardOf(opponentOf(playerId));
        ShotResult result = opponentBoard.receiveShot(target);
        history.add(new FiredShot(playerId, target, result));
        if (opponentBoard.allShipsSunk()) {
            state = State.FINISHED;
            winner = playerId;
        } else {
            currentTurn = opponentOf(playerId);
        }
        return result;
    }

    /**
     * The view a given player is allowed to see. Built only from that player's own
     * board and their own fired shots, so an opponent's un-hit ships are structurally
     * unreachable — there is no code path that copies them into this view.
     */
    public PlayerView viewFor(PlayerId playerId) {
        Board own = boardOf(playerId);
        var ownShipCells = own.ships().stream()
                .flatMap(s -> s.cells().stream())
                .collect(Collectors.toSet());
        Map<Coordinate, ShotResult.Outcome> myShotsOnEnemy = new LinkedHashMap<>();
        for (FiredShot shot : history) {
            if (shot.shooter().equals(playerId)) {
                myShotsOnEnemy.put(shot.target(), shot.result().outcome());
            }
        }
        return new PlayerView(
                gameId, state, currentTurn, winner,
                ownShipCells,
                own.shotsReceived(),
                myShotsOnEnemy);
    }

    private Board boardOf(PlayerId playerId) {
        if (playerId.equals(playerA)) return boardA;
        if (playerId.equals(playerB)) return boardB;
        throw new IllegalArgumentException("Unknown player: " + playerId);
    }

    private PlayerId opponentOf(PlayerId playerId) {
        return playerId.equals(playerA) ? playerB : playerA;
    }

    public GameId gameId() { return gameId; }
    public State state() { return state; }
    public PlayerId currentTurn() { return currentTurn; }
    public PlayerId winner() { return winner; }
    public PlayerId playerA() { return playerA; }
    public PlayerId playerB() { return playerB; }
    public List<FiredShot> history() { return List.copyOf(history); }
}
