package com.grimidk.formicempire.classes.interfaces;

import com.grimidk.formicempire.classes.constants.world.Biome;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.managers.SaveManager;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.interfaces.game.dialogs.GeneratedMapPreviewDialog;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SaveSelectPanelTest {

    @Test
    void resolveStarterBiomeIdHandlesRandomAndSpecificSelection() {
        Set<Integer> validIds = GameConstants.getStartingBiomes().stream()
                .map(Biome::getId)
                .collect(Collectors.toSet());
        assertFalse(validIds.isEmpty());

        for (int i = 0; i < 20; i++) {
            int randomId = SaveSelectPanel.resolveStarterBiomeId(null);
            assertTrue(validIds.contains(randomId));
        }

        assertEquals(GameConstants.BIOME_DESERT.getId(),
                SaveSelectPanel.resolveStarterBiomeId(GameConstants.BIOME_DESERT));
    }

    @Test
    void pickRandomDynastyBaseNameReturnsValidNonBlankName() {
        for (int i = 0; i < 10; i++) {
            String picked = SaveSelectPanel.pickRandomDynastyBaseName("Solari");
            assertNotNull(picked);
            assertFalse(picked.isBlank());
        }
    }

    @Test
    void visibleSlotsViewportHeightFitsThreeSlotsLessThanTenSlots() {
        int threeSlots = SaveSelectPanel.computeVisibleSlotsViewportHeight(44, 3);
        int tenSlots = SaveSelectPanel.computeVisibleSlotsViewportHeight(44, SaveManager.MAX_SAVE_SLOTS);
        assertTrue(threeSlots > 0);
        assertTrue(tenSlots > threeSlots);
    }

    @Test
    void computeWheelDeltaSupportsPreciseTrackpadAndDiscreteWheel() {
        assertEquals(9.0, SaveSelectPanel.computeWheelDelta(0.25, 0), 0.001);
        assertEquals(36.0, SaveSelectPanel.computeWheelDelta(0.0, 1), 0.001);
        assertEquals(-36.0, SaveSelectPanel.computeWheelDelta(-1.0, -1), 0.001);
    }

    @Test
    void stepSmoothScrollInterpolatesClampsAndSnaps() {
        double stepped = SaveSelectPanel.stepSmoothScroll(0.0, 100.0, 600);
        assertTrue(stepped > 0.0 && stepped < 100.0);

        double clamped = SaveSelectPanel.stepSmoothScroll(590.0, 900.0, 600);
        assertTrue(clamped > 590.0 && clamped <= 600.0);

        double snapped = SaveSelectPanel.stepSmoothScroll(99.5, 100.0, 600);
        assertEquals(100.0, snapped, 0.001);

        assertEquals(0.0, SaveSelectPanel.stepSmoothScroll(20.0, 100.0, 0), 0.001);
    }

    @Test
    void scrollIndicatorFlagsReflectTopMiddleBottomAndEmpty() {
        assertFalse(SaveSelectPanel.canScrollUp(0, 600));
        assertTrue(SaveSelectPanel.canScrollDown(0, 600));

        assertTrue(SaveSelectPanel.canScrollUp(120, 600));
        assertTrue(SaveSelectPanel.canScrollDown(120, 600));

        assertTrue(SaveSelectPanel.canScrollUp(600, 600));
        assertFalse(SaveSelectPanel.canScrollDown(600, 600));

        assertFalse(SaveSelectPanel.canScrollUp(0, 0));
        assertFalse(SaveSelectPanel.canScrollDown(0, 0));
    }

    @Test
    void worldGenConfigResolveClampsFixedAndBoundsRandomizedValues() {
        GeneratedMapPreviewDialog.WorldGenConfig def = GeneratedMapPreviewDialog.WorldGenConfig.defaultConfig();
        assertEquals(64, def.worldHeight());

        GeneratedMapPreviewDialog.WorldGenConfig clamped = GeneratedMapPreviewDialog.WorldGenConfig.clamped(
                new GeneratedMapPreviewDialog.WorldGenConfig(32, 99, -5, 80, -3, 25));
        assertEquals(32, clamped.worldHeight());
        assertEquals(10, clamped.continents());
        assertEquals(-1, clamped.islands());
        assertEquals(60, clamped.landSharePct());
        assertEquals(0, clamped.iceCapPct());
        assertEquals(16, clamped.plates());

        for (int i = 0; i < 20; i++) {
            GeneratedMapPreviewDialog.WorldGenConfig randomized = GeneratedMapPreviewDialog.WorldGenConfig.randomize(64);
            assertEquals(64, randomized.worldHeight());
            assertTrue(randomized.continents() >= 1 && randomized.continents() <= 10);
            assertTrue(randomized.islands() >= 0 && randomized.islands() <= 50);
            assertTrue(randomized.landSharePct() >= 10 && randomized.landSharePct() <= 60);
            assertTrue(randomized.iceCapPct() >= 0 && randomized.iceCapPct() <= 50);
            assertTrue(randomized.plates() >= 2 && randomized.plates() <= 16);
        }

        World preview = GeneratedMapPreviewDialog.WorldGenConfig.generatePreviewWorld(
                new GeneratedMapPreviewDialog.WorldGenConfig(32, 2, 4, 30, 0, 4),
                "PreviewSample");
        assertEquals(64, preview.getWorldWidth());
        assertEquals(32, preview.getWorldHeight());
        assertEquals(64 * 32, preview.getHexes().size());
        assertTrue(preview.getDynastys().isEmpty());
    }
}
