package com.praporvito.thebrokenscriptremaked.world;

public class MoonPhaseManager {
    public static boolean isCorrupted(long day) {
        return day >= 4;
    }

    public static int getCustomMoonPhase(long day) {
        if (day < 4) {
            return (int) (day % 8);
        } else {
            long daysPassed = day - 4;
            int phaseIndex = (int) (daysPassed / 5);
            if (phaseIndex >= 4) {
                return 7; // 8-я фаза навсегда
            }
            return 4 + phaseIndex;
        }
    }

    public static boolean isEternalNight(long day) {
        if (day < 4) return false;
        long daysPassed = day - 4;
        return (daysPassed / 5) >= 4;
    }

    public static final long TBS_NIGHT_START = 13000L;
    public static final long TBS_NIGHT_LENGTH = 10000L;
}