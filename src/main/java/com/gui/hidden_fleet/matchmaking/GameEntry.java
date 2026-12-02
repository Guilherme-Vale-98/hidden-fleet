package com.gui.hidden_fleet.matchmaking;

import com.gui.hidden_fleet.actors.GameActor;
import com.gui.hidden_fleet.domain.GameId;
import com.gui.hidden_fleet.domain.PlayerId;

import java.util.concurrent.atomic.AtomicBoolean;

public class GameEntry {

    private final PlayerId host;
    private final GameActor gameActor;

    private final String gameCode;

    private final AtomicBoolean claimed = new AtomicBoolean(false);

    private volatile PlayerId secondPlayer;


    public GameEntry(PlayerId host, GameActor gameActor, String gameCode ) {
        this.host = host;
        this.gameActor = gameActor;
        this.gameCode = gameCode;
    }

    public void setSecondPlayer(PlayerId secondPlayer) {
        this.secondPlayer = secondPlayer;
    }

    public PlayerId getSecondPlayer() {
        return secondPlayer;
    }



    public PlayerId getHost() {
        return host;
    }

    public GameActor getGameActor() {
        return gameActor;
    }

    public String getGameCode() {
        return gameCode;
    }
    public boolean claim() {
        return claimed.compareAndSet(false, true);
    }
}