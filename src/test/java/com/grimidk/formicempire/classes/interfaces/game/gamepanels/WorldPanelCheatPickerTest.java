package com.grimidk.formicempire.classes.interfaces.game.gamepanels;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;

class WorldPanelCheatPickerTest {

    @Test
    void hexEnvironmentCheatPickerRespectsToggleAndSetsSingleWeatherAndDisaster() {
        Engine engine = new Engine();
        World world = new World();
        Hex hex = new Hex();
        hex.setBiome(GameConstants.BIOME_PLAINS);
        ArrayList<Hex> hexes = new ArrayList<>();
        hexes.add(hex);
        world.setHexes(hexes);
        world.changeActiveHex(hex);
        engine.setWorld(world);

        WorldPanel panel = new WorldPanel();
        panel.setEngine(engine);
        assertFalse(panel.getCheatEnvPanel().isVisible());
        assertFalse(panel.getCheatWeatherCombo().isFocusable());
        assertFalse(panel.getCheatWeatherCombo().isRequestFocusEnabled());
        assertFalse(panel.getCheatDisasterCombo().isFocusable());
        assertFalse(panel.getCheatDisasterCombo().isRequestFocusEnabled());

        engine.setCheatHexEnvironmentPicker(true);
        panel.updateStaticData(world);
        assertTrue(panel.getCheatEnvPanel().isVisible());

        panel.applyHexWeatherCheat(world, hex, GameConstants.WEATHER_ACID_RAIN);
        assertEquals(GameConstants.WEATHER_ACID_RAIN, hex.getLocalWeather());
        assertEquals(GameConstants.WEATHER_ACID_RAIN, world.getWeather());
        assertEquals(GameConstants.WEATHER_ACID_RAIN, panel.getCheatWeatherCombo().getSelectedItem());

        panel.applyHexDisasterCheat(world, hex, GameConstants.DISASTER_WILDFIRE);
        assertEquals(GameConstants.DISASTER_WILDFIRE, hex.getDisasterType());
        assertEquals(GameConstants.DISASTER_WILDFIRE, panel.getCheatDisasterCombo().getSelectedItem());

        panel.applyHexDisasterCheat(world, hex, GameConstants.DISASTER_TORNADO);
        assertEquals(GameConstants.DISASTER_TORNADO, hex.getDisasterType());

        panel.applyHexDisasterCheat(world, hex, null);
        assertNull(hex.getDisasterType());
        assertNull(panel.getCheatDisasterCombo().getSelectedItem());
    }
}
