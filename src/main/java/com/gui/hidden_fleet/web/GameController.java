package com.gui.hidden_fleet.web;

import com.gui.hidden_fleet.actors.commands.FireCommand;
import com.gui.hidden_fleet.actors.commands.PlacementCommand;
import com.gui.hidden_fleet.domain.Coordinate;
import com.gui.hidden_fleet.domain.PlayerId;
import com.gui.hidden_fleet.domain.ShipPlacement;
import com.gui.hidden_fleet.matchmaking.*;
import com.gui.hidden_fleet.web.dto.*;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.List;

@Controller
public class GameController {
    private final MatchManager matchManager;
    private final WireTranslator translator;

    GameController(MatchManager matchManager, WireTranslator translator) {
        this.matchManager = matchManager;
        this.translator = translator;
    }

    @MessageMapping("/game.fire")
    public void routeFireCommand(FirePayload firePayload, Principal principal) {
        PlayerId playerId = PlayerId.of(principal.getName());
        Coordinate coordinate = translator.toCoordinate(firePayload);
        matchManager.gameOf(playerId).ifPresent(gameId ->
                matchManager.route(gameId, new FireCommand(playerId, coordinate)));
    }

    @MessageMapping("/game.place")
    public void routePlaceCommand(PlacePayload placePayload, Principal principal){
        PlayerId playerId = PlayerId.of(principal.getName());
        List<ShipPlacement> placements = translator.toPlacements(placePayload);
        matchManager.gameOf(playerId).ifPresent(gameId ->
                matchManager.route(gameId, new PlacementCommand(playerId, placements)));
    }
    @MessageMapping("/game.create")
    @SendToUser(Destinations.GAME_QUEUE)
    public Envelope create(Principal principal) {
        PlayerId player = PlayerId.of(principal.getName());
        GameHandle handle = matchManager.create(player);
        return new Envelope("gameCreated", new GameCreatedDto(handle.code()));
    }

    @MessageMapping("/game.join")
    @SendToUser(Destinations.GAME_QUEUE)
    public Envelope join(JoinPayload joinPayload, Principal principal){
        PlayerId player = PlayerId.of(principal.getName());
        return switch (matchManager.join(player, joinPayload.code())) {
            case Joined j       -> new Envelope("joined", new GameRefDto(j.gameId().toString()));
            case NotFound n     -> new Envelope("error", new ErrorDto("No game with that code"));
            case NotJoinable nj -> new Envelope("error", new ErrorDto("That game is already full"));
            case SelfJoin s     -> new Envelope("error", new ErrorDto("You can't join your own game"));
        };
    }

    @MessageMapping("/game.quickmatch")
    @SendToUser(Destinations.GAME_QUEUE)
    public Envelope quickMatch(Principal principal){
        PlayerId player = PlayerId.of(principal.getName());
        return switch (matchManager.quickMatch(player)){
            case Paired p -> new Envelope("paired", new GameRefDto(p.gameId().toString()));
            case Waiting w -> new Envelope("waiting", new GameRefDto(w.gameId().toString()));
        };
    }

    @MessageExceptionHandler(IllegalArgumentException.class)
    @SendToUser(Destinations.GAME_QUEUE)
    public Envelope onInvalidInput(IllegalArgumentException ex) {
        return new Envelope("error", new ErrorDto(ex.getMessage()));
    }

}
