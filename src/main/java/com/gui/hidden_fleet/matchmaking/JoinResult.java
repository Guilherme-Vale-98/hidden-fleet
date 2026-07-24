package com.gui.hidden_fleet.matchmaking;

public sealed interface JoinResult permits  Joined, NotFound, NotJoinable, SelfJoin{
}
