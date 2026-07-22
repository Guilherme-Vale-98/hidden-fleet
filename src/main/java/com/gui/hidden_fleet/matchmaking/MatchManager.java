package com.gui.hidden_fleet.matchmaking;

import com.gui.hidden_fleet.actors.GameActor;
import com.gui.hidden_fleet.actors.commands.Command;
import com.gui.hidden_fleet.actors.events.EventSinkFactory;
import com.gui.hidden_fleet.domain.Game;
import com.gui.hidden_fleet.domain.GameId;
import com.gui.hidden_fleet.domain.PlayerId;

import java.util.concurrent.ConcurrentHashMap;

public class MatchManager {
    private final ConcurrentHashMap<GameId, GameEntry> gameIdToGameEntry = new ConcurrentHashMap<>();
    private final EventSinkFactory eventSinkFactory;

    private final ConcurrentHashMap<String, GameId> codeToGameId = new ConcurrentHashMap<>();

    private final GameCodeGenerator gameCodeGenerator;
    public MatchManager(EventSinkFactory eventSinkFactory, GameCodeGenerator gameCodeGenerator){
        this.eventSinkFactory  = eventSinkFactory;
        this.gameCodeGenerator = gameCodeGenerator;
    }

    public GameHandle create(PlayerId playerA){
        Game game = new Game(GameId.random(),playerA);
        GameActor gameActor = new GameActor(game, eventSinkFactory.create(game.gameId()));
        gameActor.start();
        String gameCode;
        do {
          gameCode = gameCodeGenerator.generate();
        } while (codeToGameId.putIfAbsent(gameCode, game.gameId()) != null);

        gameIdToGameEntry.put(game.gameId(), new GameEntry(playerA, gameActor, gameCode));
        return new GameHandle(game.gameId(), gameCode);
    }

    public void route(GameId gameId, Command cmd){
        GameEntry entry = gameIdToGameEntry.get(gameId);
        if (entry == null) return;
        entry.getGameActor().send(cmd);
    }

    public void dispose(GameId gameId){
        GameEntry entry = gameIdToGameEntry.remove(gameId);
        if (entry == null) return;
        entry.getGameActor().stop();
        codeToGameId.remove(entry.getGameCode());
    }

}
