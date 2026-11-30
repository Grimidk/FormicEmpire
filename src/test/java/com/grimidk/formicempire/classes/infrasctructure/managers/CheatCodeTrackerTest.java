package com.grimidk.formicempire.classes.infrasctructure.managers;

import com.grimidk.formicempire.classes.infrasctructure.managers.CheatCodeTracker.Result;

import org.junit.jupiter.api.Test;

import java.awt.event.KeyEvent;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CheatCodeTrackerTest {

    @Test
    void fullKonamiSequenceWithSpaceAndEnterCompletesAndResets() {
        CheatCodeTracker tracker = new CheatCodeTracker();

        assertEquals(Result.MATCHED, tracker.onKeyPressed(KeyEvent.VK_UP));
        assertEquals(Result.MATCHED, tracker.onKeyPressed(KeyEvent.VK_UP));
        assertEquals(Result.MATCHED, tracker.onKeyPressed(KeyEvent.VK_DOWN));
        assertEquals(Result.MATCHED, tracker.onKeyPressed(KeyEvent.VK_DOWN));
        assertEquals(Result.MATCHED, tracker.onKeyPressed(KeyEvent.VK_LEFT));
        assertEquals(Result.MATCHED, tracker.onKeyPressed(KeyEvent.VK_RIGHT));
        assertEquals(Result.MATCHED, tracker.onKeyPressed(KeyEvent.VK_LEFT));
        assertEquals(Result.MATCHED, tracker.onKeyPressed(KeyEvent.VK_RIGHT));
        assertEquals(Result.CONSUME_PENDING, tracker.onKeyPressed(KeyEvent.VK_SPACE));
        assertEquals(9, tracker.getMatchedCount());
        assertEquals(Result.COMPLETED, tracker.onKeyPressed(KeyEvent.VK_ENTER));
        assertEquals(0, tracker.getMatchedCount());
    }

    @Test
    void extraLeadingUpKeysStillMatchAndComplete() {
        CheatCodeTracker tracker = new CheatCodeTracker();

        assertEquals(Result.MATCHED, tracker.onKeyPressed(KeyEvent.VK_UP));
        assertEquals(Result.MATCHED, tracker.onKeyPressed(KeyEvent.VK_UP));
        assertEquals(Result.MATCHED, tracker.onKeyPressed(KeyEvent.VK_UP));
        assertEquals(Result.MATCHED, tracker.onKeyPressed(KeyEvent.VK_DOWN));
        assertEquals(Result.MATCHED, tracker.onKeyPressed(KeyEvent.VK_DOWN));
        assertEquals(Result.MATCHED, tracker.onKeyPressed(KeyEvent.VK_LEFT));
        assertEquals(Result.MATCHED, tracker.onKeyPressed(KeyEvent.VK_RIGHT));
        assertEquals(Result.MATCHED, tracker.onKeyPressed(KeyEvent.VK_LEFT));
        assertEquals(Result.MATCHED, tracker.onKeyPressed(KeyEvent.VK_RIGHT));
        assertEquals(Result.CONSUME_PENDING, tracker.onKeyPressed(KeyEvent.VK_SPACE));
        assertEquals(Result.COMPLETED, tracker.onKeyPressed(KeyEvent.VK_ENTER));
    }

    @Test
    void wrongKeyRecoversPrefixOrResetsAndResetClearsCount() {
        CheatCodeTracker tracker = new CheatCodeTracker();

        assertEquals(Result.IGNORED, tracker.onKeyPressed(KeyEvent.VK_A));
        assertEquals(0, tracker.getMatchedCount());

        assertEquals(Result.MATCHED, tracker.onKeyPressed(KeyEvent.VK_UP));
        assertEquals(Result.MATCHED, tracker.onKeyPressed(KeyEvent.VK_UP));
        assertEquals(Result.MATCHED, tracker.onKeyPressed(KeyEvent.VK_DOWN));
        assertEquals(Result.MATCHED, tracker.onKeyPressed(KeyEvent.VK_UP));
        assertEquals(1, tracker.getMatchedCount());

        tracker.reset();
        assertEquals(0, tracker.getMatchedCount());
    }
}
