package com.gui.hidden_fleet.actors.commands;

public sealed interface Command permits JoinCommand, PlacementCommand, FireCommand, StopCommand{

}
