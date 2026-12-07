package com.grimidk.formicempire.classes.interfaces;

import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.services.colony.ColonyStarterService;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.managers.SaveManager;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.interfaces.game.dialogs.StatsDialog;
import com.grimidk.formicempire.classes.interfaces.ui.util.DialogOverlayHost;
import com.grimidk.formicempire.classes.interfaces.ui.util.InWindowDialog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Window;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InWindowDialogAndBorderlessTest {

    @Test
    void engineDefaultsToBorderlessAndSaveManagerRoundTripsSetting(@TempDir Path tempDir) {
        SaveManager saveManager = new SaveManager(tempDir.toFile());
        Engine engine = new Engine();
        assertTrue(engine.isBorderless());

        engine.setBorderless(false);
        saveManager.saveSettings(engine);

        Engine reloadedFalse = new Engine();
        saveManager.loadSettings(reloadedFalse);
        assertFalse(reloadedFalse.isBorderless());

        reloadedFalse.setBorderless(true);
        saveManager.saveSettings(reloadedFalse);

        Engine reloadedTrue = new Engine();
        saveManager.loadSettings(reloadedTrue);
        assertTrue(reloadedTrue.isBorderless());
    }

    @Test
    void mainFrameAppliesBorderlessSettingToWindowDecorations() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Engine borderlessEngine = new Engine();
            borderlessEngine.setBorderless(true);
            MainFrame borderlessFrame = new MainFrame(borderlessEngine);
            try {
                assertTrue(borderlessFrame.isUndecorated());
            } finally {
                borderlessFrame.dispose();
            }

            Engine borderedEngine = new Engine();
            borderedEngine.setBorderless(false);
            borderedEngine.setFullScreen(false);
            MainFrame borderedFrame = new MainFrame(borderedEngine);
            try {
                assertFalse(borderedFrame.isUndecorated());
            } finally {
                borderedFrame.dispose();
            }
        });
    }

    @Test
    void inWindowDialogsStackWithinMainFrameHideBackgroundAndCreateNoOwnedOsWindows() throws Exception {
        Engine engine = new Engine();
        World world = new World();
        Dynasty dynasty = new Dynasty(1, "Solari", true, GameConstants.SPECIES_OMNI);
        Colony colony = new Colony(1, "Prime", true);
        colony.setDynasty(dynasty);
        dynasty.addColony(colony);
        dynasty.setCapital(colony);
        ColonyStarterService.shared().initializeNewColony(colony);
        engine.setWorld(world);

        SwingUtilities.invokeAndWait(() -> {
            MainFrame frame = new MainFrame(engine);
            try {
                frame.setSize(new Dimension(1000, 700));
                frame.showCard(MainFrame.CARD_GAME);

                DialogOverlayHost host = frame.getDialogOverlayHost();
                assertNotNull(host);
                assertFalse(frame.hasActiveOverlayDialog());
                assertTrue(frame.getCards().isVisible());

                InWindowDialog first = new InWindowDialog(frame, "First", Dialog.ModalityType.MODELESS);
                first.add(new JLabel("First body"), BorderLayout.CENTER);
                first.setSize(new Dimension(400, 300));
                first.setVisible(true);

                assertTrue(frame.hasActiveOverlayDialog());
                assertFalse(frame.getCards().isVisible());
                assertTrue(host.isVisible());
                assertTrue(first.isVisible());
                assertEquals(first, host.getTopDialog());
                long ownedVisibleWindows = Arrays.stream(frame.getOwnedWindows()).filter(Window::isVisible).count();
                assertEquals(0, ownedVisibleWindows);

                StatsDialog second = new StatsDialog(frame, colony, engine);
                second.setModalityType(Dialog.ModalityType.MODELESS);
                second.showDialog();

                assertEquals(second, host.getTopDialog());
                assertTrue(second.isVisible());
                assertFalse(first.isVisible());
                assertFalse(frame.getCards().isVisible());

                second.dispose();
                assertEquals(first, host.getTopDialog());
                assertTrue(first.isVisible());
                assertFalse(second.isDialogAlive());
                assertFalse(frame.getCards().isVisible());

                first.dispose();
                assertFalse(frame.hasActiveOverlayDialog());
                assertFalse(host.isVisible());
                assertTrue(frame.getCards().isVisible());
            } finally {
                if (frame.getDialogOverlayHost() != null) {
                    frame.getDialogOverlayHost().disposeAll();
                }
                frame.dispose();
            }
        });
    }

    @Test
    void borderlessFullscreenBoundsRespectTopBarAndDockInsets() {
        Rectangle screen = new Rectangle(0, 0, 1920, 1080);
        Insets insets = new Insets(32, 0, 64, 0);
        Rectangle maxBounds = new Rectangle(0, 32, 1920, 984);

        Rectangle resolved = MainFrame.resolveBorderlessFullscreenBounds(screen, insets, true, maxBounds);
        assertEquals(new Rectangle(0, 32, 1920, 984), resolved);

        Rectangle macFallback = MainFrame.resolveBorderlessFullscreenBounds(
                screen, new Insets(0, 0, 0, 0), true, new Rectangle(0, 25, 1920, 1005));
        assertEquals(new Rectangle(0, 25, 1920, 1005), macFallback);

        Rectangle fallback = MainFrame.resolveBorderlessFullscreenBounds(null);
        assertTrue(fallback.width >= 640);
        assertTrue(fallback.height >= 480);
    }

    @Test
    void engineShutdownAbortsWorldLoopsAndStopsDaemonThreadPromptly() throws Exception {
        Engine engine = new Engine();
        assertTrue(engine.isDaemon());

        World world = new World();
        engine.setWorld(world);
        int startDay = world.getDay();
        int startHour = world.getHour();

        engine.start();
        engine.resumeEngine();
        engine.shutdown();
        engine.join(1500L);

        assertFalse(engine.isAlive());
        assertTrue(engine.isKillSwitch());
        assertTrue(engine.isPaused());
        assertTrue(engine.pauseAndWaitForIdle(200L));

        int dayAfterStop = world.getDay();
        int hourAfterStop = world.getHour();
        world.runHour();
        world.runDay();
        assertEquals(dayAfterStop, world.getDay());
        assertEquals(hourAfterStop, world.getHour());
        assertTrue(startDay <= dayAfterStop);
        assertTrue(startHour >= 0);
    }
}
