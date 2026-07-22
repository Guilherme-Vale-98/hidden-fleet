package com.gui.hidden_fleet.matchmaking;

import java.security.SecureRandom;

public class GameCodeGenerator {
    private static final String ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final int GROUP_SIZE = 4;
    private static final int GROUPS = 2;

    private final SecureRandom random = new SecureRandom();
    public String generate(){
        StringBuilder sb = new StringBuilder(GROUPS * GROUP_SIZE + (GROUPS - 1));
        for (int g = 0; g < GROUPS; g++) {
            if (g > 0) {
                sb.append('-');
            }
            for (int i = 0; i < GROUP_SIZE; i++) {
                sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
            }
        }
        return sb.toString();
    }
}
