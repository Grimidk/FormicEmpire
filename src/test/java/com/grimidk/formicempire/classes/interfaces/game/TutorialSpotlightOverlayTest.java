package com.grimidk.formicempire.classes.interfaces.game;

import com.grimidk.formicempire.classes.interfaces.game.TutorialSpotlightOverlay.Mode;
import com.grimidk.formicempire.classes.interfaces.game.TutorialSpotlightOverlay.SpotlightStep;

import org.junit.jupiter.api.Test;

import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Rectangle;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TutorialSpotlightOverlayTest {

    @Test
    void tourModeComputesNonOverlappingCardNavigatesAndClosesCleanly() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JLayeredPane host = new JLayeredPane();
            host.setSize(1000, 700);

            JPanel leftTarget = new JPanel();
            leftTarget.setBounds(20, 40, 200, 140);
            host.add(leftTarget, JLayeredPane.PALETTE_LAYER);

            JPanel bottomTarget = new JPanel();
            bottomTarget.setBounds(650, 620, 320, 60);
            host.add(bottomTarget, JLayeredPane.PALETTE_LAYER);

            TutorialSpotlightOverlay overlay = new TutorialSpotlightOverlay();
            overlay.setBounds(0, 0, 1000, 700);
            host.add(overlay, JLayeredPane.MODAL_LAYER);

            AtomicBoolean closed = new AtomicBoolean(false);
            List<SpotlightStep> steps = List.of(
                    new SpotlightStep("Step One", "Colony vital overview", null, "Q", () -> leftTarget, null, null, null, null, null),
                    new SpotlightStep("Step Two", "Speed controls and menu", null, "Space", () -> bottomTarget, null, null, null, null, null)
            );

            overlay.showTour(steps, () -> closed.set(true));

            assertTrue(overlay.isSpotlightVisible());
            assertEquals(Mode.TOUR, overlay.getMode());
            assertEquals(2, overlay.getStepCount());
            assertEquals(0, overlay.getCurrentStepIndex());
            assertEquals("Step One", overlay.getCurrentStepTitle());

            Rectangle hole = overlay.computeHighlightRect();
            assertNotNull(hole);
            assertEquals(new Rectangle(14, 34, 212, 152), hole);

            Rectangle card = overlay.getCardBounds();
            assertTrue(card.width >= 280 && card.height >= 160);
            assertFalse(card.intersects(hole));

            assertTrue(overlay.nextStep());
            assertEquals(1, overlay.getCurrentStepIndex());
            assertEquals("Step Two", overlay.getCurrentStepTitle());
            Rectangle hole2 = overlay.computeHighlightRect();
            assertNotNull(hole2);
            assertFalse(overlay.getCardBounds().intersects(hole2));

            assertTrue(overlay.previousStep());
            assertEquals(0, overlay.getCurrentStepIndex());

            overlay.dismiss();
            assertFalse(overlay.isSpotlightVisible());
            assertTrue(closed.get());
        });
    }

    @Test
    void triggerQueueHandlesPrimaryActionDismissNudgeAndMultiStepPagination() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JLayeredPane host = new JLayeredPane();
            host.setSize(1000, 700);

            JPanel target = new JPanel();
            target.setBounds(40, 40, 180, 120);
            host.add(target, JLayeredPane.PALETTE_LAYER);

            TutorialSpotlightOverlay overlay = new TutorialSpotlightOverlay();
            overlay.setBounds(0, 0, 1000, 700);
            host.add(overlay, JLayeredPane.MODAL_LAYER);

            AtomicBoolean primaryRan = new AtomicBoolean(false);
            AtomicBoolean nudgeRan = new AtomicBoolean(false);
            AtomicBoolean closedRan = new AtomicBoolean(false);

            SpotlightStep actedStep = new SpotlightStep(
                    "Research",
                    "Unlocked research!",
                    null,
                    "Y",
                    () -> target,
                    "Open Research (Y)",
                    () -> primaryRan.set(true),
                    "View in Help",
                    () -> { },
                    () -> nudgeRan.set(true));

            overlay.enqueueTriggerStep(actedStep, () -> closedRan.set(true));
            assertTrue(overlay.isSpotlightVisible());
            assertEquals(Mode.TRIGGER, overlay.getMode());

            overlay.invokePrimaryAction();
            assertTrue(primaryRan.get());
            assertFalse(nudgeRan.get());
            assertFalse(overlay.isSpotlightVisible());
            assertTrue(closedRan.get());

            AtomicInteger dismissedCount = new AtomicInteger(0);
            overlay.enqueueTriggerStep(
                    new SpotlightStep("First", "Body 1", null, "", () -> target, null, null, null, null, dismissedCount::incrementAndGet),
                    null);
            overlay.enqueueTriggerStep(
                    new SpotlightStep("Second", "Body 2", null, "C", () -> target, null, null, null, null, dismissedCount::incrementAndGet),
                    null);

            assertEquals(2, overlay.getStepCount());
            assertEquals("First", overlay.getCurrentStepTitle());
            assertTrue(overlay.nextStep());
            assertEquals("Second", overlay.getCurrentStepTitle());

            overlay.dismiss();
            assertFalse(overlay.isSpotlightVisible());
            assertEquals(2, dismissedCount.get());
        });
    }

    @Test
    void dialogModeRunsOnShowHookBeforeMeasuringHighlight() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JLayeredPane host = new JLayeredPane();
            host.setSize(900, 620);

            JPanel firstTab = new JPanel();
            firstTab.setBounds(50, 60, 260, 200);
            firstTab.setVisible(true);
            host.add(firstTab, JLayeredPane.PALETTE_LAYER);

            JPanel secondTab = new JPanel();
            secondTab.setBounds(480, 90, 320, 240);
            secondTab.setVisible(false);
            host.add(secondTab, JLayeredPane.PALETTE_LAYER);

            TutorialSpotlightOverlay overlay = new TutorialSpotlightOverlay();
            overlay.setBounds(0, 0, 900, 620);
            host.add(overlay, JLayeredPane.MODAL_LAYER);

            AtomicBoolean onShowRan = new AtomicBoolean(false);
            List<SpotlightStep> dialogSteps = List.of(
                    new SpotlightStep("Page 1", "Intro", null, "Y", () -> firstTab, null, null, null, null, null, null),
                    new SpotlightStep("Page 2", "Build", null, "U", () -> secondTab, null, null, null, null, null, () -> {
                        onShowRan.set(true);
                        firstTab.setVisible(false);
                        secondTab.setVisible(true);
                    })
            );

            overlay.showDialogTutorial(dialogSteps, null);
            assertEquals(Mode.DIALOG, overlay.getMode());
            assertEquals("Page 1", overlay.getCurrentStepTitle());
            assertFalse(onShowRan.get());

            assertTrue(overlay.nextStep());
            assertTrue(onShowRan.get());
            assertEquals("Page 2", overlay.getCurrentStepTitle());
            Rectangle hole = overlay.computeHighlightRect();
            assertNotNull(hole);
            assertEquals(new Rectangle(474, 84, 332, 252), hole);
            assertFalse(overlay.getCardBounds().intersects(hole));

            overlay.dismiss();
            assertFalse(overlay.isSpotlightVisible());
        });
    }
}
