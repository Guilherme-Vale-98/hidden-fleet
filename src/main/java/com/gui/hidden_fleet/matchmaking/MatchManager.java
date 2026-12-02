package com.gui.hidden_fleet.matchmaking;

import com.gui.hidden_fleet.actors.GameActor;
import com.gui.hidden_fleet.actors.commands.Command;
import com.gui.hidden_fleet.actors.commands.JoinCommand;
import com.gui.hidden_fleet.actors.events.EventSinkFactory;
import com.gui.hidden_fleet.domain.Game;
import com.gui.hidden_fleet.domain.GameId;
import com.gui.hidden_fleet.domain.PlayerId;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public class MatchManager {
    private final ConcurrentHashMap<GameId, GameEntry> gameIdToGameEntry = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<PlayerId,GameId> playerIdToGameIdMap = new ConcurrentHashMap<>();
    private final EventSinkFactory eventSinkFactory;
    private AtomicReference<Waiter> waitingSlot = new AtomicReference<>();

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
        playerIdToGameIdMap.put(playerA, game.gameId());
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
        playerIdToGameIdMap.remove(entry.getHost(), gameId);
        if (entry.getSecondPlayer() != null) {
            playerIdToGameIdMap.remove(entry.getSecondPlayer(), gameId);
        }
    }

    public JoinResult join(PlayerId joiner, String code){
        GameId gameId = codeToGameId.get(code);
        if(gameId == null)  return new NotFound();

        GameEntry entry = gameIdToGameEntry.get(gameId);
        if(entry == null) return new NotFound();

        if (entry.getHost().equals(joiner)) return new SelfJoin();

        if (!entry.claim()) return new NotJoinable();

        route(gameId, new JoinCommand(joiner));
        playerIdToGameIdMap.put(joiner, gameId);
        entry.setSecondPlayer(joiner);
        return new Joined(gameId);
    }

    public void markWaitingStale(){
        Waiter curr = waitingSlot.get();
        if(curr != null){
            curr.stale().set(true);
        }
    }

    public Optional<GameId> gameOf(PlayerId playerId){
        return Optional.ofNullable(playerIdToGameIdMap.get(playerId));
    }

    public QuickMatchResult quickMatch(PlayerId player){
        while(true){
            Waiter curr = waitingSlot.get();
            if(curr != null){
                if(curr.waiter().equals(player)){
                    return  new Waiting(curr.gameId());
                }
                if(waitingSlot.compareAndSet(curr, null)){
                    if(curr.stale().get()){
                        dispose(curr.gameId());
                        continue;
                    }
                    GameEntry entry = gameIdToGameEntry.get(curr.gameId());
                    if(entry != null && entry.claim()){
                        route(curr.gameId(), new JoinCommand(player));
                        playerIdToGameIdMap.put(player, curr.gameId() );
                        entry.setSecondPlayer(player);
                        return new Paired(curr.gameId());
                    }
                }
            }else{
               GameHandle mine = create(player);
               if(waitingSlot.compareAndSet(null, new Waiter(player, mine.gameId(), new AtomicBoolean(false)))){
                   return  new Waiting(mine.gameId());
               }
               dispose(mine.gameId());
            }

        }
    }

}
