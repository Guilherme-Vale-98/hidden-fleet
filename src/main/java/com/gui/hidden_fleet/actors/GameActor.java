package com.gui.hidden_fleet.actors;

import com.gui.hidden_fleet.actors.commands.*;
import com.gui.hidden_fleet.actors.events.*;
import com.gui.hidden_fleet.domain.Game;
import com.gui.hidden_fleet.domain.PlayerId;
import com.gui.hidden_fleet.domain.Result;
import com.gui.hidden_fleet.domain.ShotResult;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class GameActor {

    private final Game game;
    private final BlockingQueue<Command> mailbox = new LinkedBlockingQueue<>();
    private final EventSink eventSink;
    private Thread worker;

    public GameActor(Game game, EventSink eventSink) {
        this.game = game;
        this.eventSink = eventSink;
    }

    public void start() {
        worker = Thread.ofVirtual()
                .name("game-actor-" + game.gameId())
                .start(this::runLoop);
    }
    public boolean awaitTermination(Duration timeout) throws InterruptedException {
        return worker.join(timeout);
    }
    public void send(Command cmd) {
        mailbox.add(cmd);
    }

    public void stop() {
        mailbox.add(new StopCommand());
    }

    private void runLoop() {
        try {
            while (true) {
                Command command = mailbox.take();
                if (command instanceof StopCommand) {
                    return;
                }
                process(command);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void process(Command command) {
        try {
            switch (command) {
                case JoinCommand joined -> handleJoinCommand(joined);
                case FireCommand fired -> handleFireCommand(fired);
                case PlacementCommand placed -> handlePlacementCommand(placed);
                case StopCommand ignored -> { }
            }
        } catch (RuntimeException e) {
            handleCommandFailure(command, e);
        }
    }

    private void handleJoinCommand(JoinCommand cmd) {
        switch (game.join(cmd.playerId())) {
            case Result.Err<Void> err -> eventSink.emit(new ErrorEvent(cmd.playerId(), err.reason()));
            case Result.Ok<Void> ok -> eventSink.emit(new OpponentJoined(game.playerA()));
        }
    }

    private void handlePlacementCommand(PlacementCommand cmd) {
        switch (game.placeShips(cmd.playerId(), cmd.shipPlacements())) {
            case Result.Err<Void> err -> eventSink.emit(new PlacementRejected(cmd.playerId(), err.reason()));
            case Result.Ok<Void> ok -> {
                eventSink.emit(new PlacementAccepted(cmd.playerId()));
                if (game.state() == Game.State.IN_PROGRESS) {
                    for (PlayerId recipient : List.of(game.playerA(), game.playerB())) {
                        eventSink.emit(new GameStarted(recipient, recipient.equals(game.currentTurn())));
                    }
                }
            }
        }
    }

    private void handleFireCommand(FireCommand cmd) {
        switch (game.fire(cmd.playerId(), cmd.coordinate())) {
            case Result.Err<ShotResult> err -> eventSink.emit(new ErrorEvent(cmd.playerId(), err.reason()));
            case Result.Ok<ShotResult> ok -> {
                ShotResult shotResult = ok.value();
                for (PlayerId recipient : List.of(game.playerA(), game.playerB())) {
                    eventSink.emit(new ShotResolved(recipient, cmd.playerId(), cmd.coordinate(), shotResult));
                }
                if (game.state() == Game.State.FINISHED) {
                    for (PlayerId recipient : List.of(game.playerA(), game.playerB())) {
                        eventSink.emit(new GameOver(recipient, recipient.equals(game.winner())));
                    }
                }
            }
        }
    }

    private void handleCommandFailure(Command cmd, RuntimeException e) {
        if (cmd instanceof PlayerCommand pc) {
            eventSink.emit(new ErrorEvent(pc.playerId(), e.getMessage()));
        }
    }
}
