package com.grimidk.formicempire.classes.infrasctructure.managers;

import java.awt.event.KeyEvent;

public final class CheatCodeTracker {

    public enum Result {
        IGNORED,
        MATCHED,
        CONSUME_PENDING,
        COMPLETED
    }

    private static final int[] SEQUENCE = {
        KeyEvent.VK_UP,
        KeyEvent.VK_UP,
        KeyEvent.VK_DOWN,
        KeyEvent.VK_DOWN,
        KeyEvent.VK_LEFT,
        KeyEvent.VK_RIGHT,
        KeyEvent.VK_LEFT,
        KeyEvent.VK_RIGHT,
        KeyEvent.VK_SPACE,
        KeyEvent.VK_ENTER
    };

    private int matchedCount;

    public Result onKeyPressed(int keyCode) {
        if (keyCode == SEQUENCE[matchedCount]) {
            matchedCount++;
            if (matchedCount == SEQUENCE.length) {
                matchedCount = 0;
                return Result.COMPLETED;
            }
            if (matchedCount == SEQUENCE.length - 1) {
                return Result.CONSUME_PENDING;
            }
            return Result.MATCHED;
        }
        matchedCount = nextPrefixLength(matchedCount, keyCode);
        return matchedCount > 0 ? Result.MATCHED : Result.IGNORED;
    }

    public void reset() {
        matchedCount = 0;
    }

    public int getMatchedCount() {
        return matchedCount;
    }

    private static int nextPrefixLength(int currentMatched, int nextKey) {
        for (int len = currentMatched; len >= 1; len--) {
            if (SEQUENCE[len - 1] != nextKey) {
                continue;
            }
            boolean prefixMatches = true;
            for (int i = 0; i < len - 1; i++) {
                if (SEQUENCE[i] != SEQUENCE[currentMatched - (len - 1) + i]) {
                    prefixMatches = false;
                    break;
                }
            }
            if (prefixMatches) {
                return len;
            }
        }
        return 0;
    }
}
