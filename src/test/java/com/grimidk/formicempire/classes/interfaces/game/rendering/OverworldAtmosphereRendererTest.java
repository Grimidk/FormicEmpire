package com.grimidk.formicempire.classes.interfaces.game.rendering;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grimidk.formicempire.classes.constants.world.DisasterType;
import com.grimidk.formicempire.classes.constants.world.Weather;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Point;
import java.awt.image.BufferedImage;
import javax.swing.ImageIcon;
import org.junit.jupiter.api.Test;

class OverworldAtmosphereRendererTest {

    @Test
    void renderExecutesSafelyWhenPausedAndUnpaused() {
        BufferedImage img = new BufferedImage(300, 200, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = img.createGraphics();

        World world = new World();
        Hex hex = new Hex();
        hex.setLocalWeather(GameConstants.WEATHER_RAIN);

        assertDoesNotThrow(() -> OverworldAtmosphereRenderer.render(g2d, 300, 200, world, hex, true, true, false));
        assertDoesNotThrow(() -> OverworldAtmosphereRenderer.render(g2d, 300, 200, world, hex, true, true, true));
        assertDoesNotThrow(() -> OverworldAtmosphereRenderer.render(null, 0, 0, null, null, false, false, true));

        g2d.dispose();
    }

    @Test
    void renderDrawsVisibleEffectsForEveryNonClearWeather() {
        World world = new World();
        Hex hex = new Hex();
        for (Weather weather : GameConstants.getWeathers()) {
            hex.setLocalWeather(weather);
            BufferedImage img = new BufferedImage(320, 220, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2d = img.createGraphics();
            assertDoesNotThrow(() -> OverworldAtmosphereRenderer.render(g2d, 320, 220, world, hex, false, true, false));
            g2d.dispose();
            if (weather != GameConstants.WEATHER_CLEAR) {
                assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(img),
                        "Expected visible overworld weather effect for " + weather.getNameKey());
            }
        }
    }

    @Test
    void allDisasterIconsAndEnvironmentPlaceholdersLoadWithExpectedDimensions() {
        int totalSprites = 0;
        for (DisasterType disaster : GameConstants.getDisasterTypes()) {
            ImageIcon icon = disaster.getIcon();
            assertNotNull(icon);
            assertNotEquals(GameConstants.ICON_UNKNOWN, icon);
            assertEquals(16, icon.getIconWidth());
            assertEquals(16, icon.getIconHeight());

            assertFalse(disaster.getSpritePaths().isEmpty());
            for (String path : disaster.getSpritePaths()) {
                Image sprite = OverworldAtmosphereRenderer.loadDisasterSprite(path);
                assertNotNull(sprite, "Missing sprite: " + path);
                if (disaster == GameConstants.DISASTER_EARTHQUAKE) {
                    assertEquals(128, sprite.getWidth(null));
                    assertEquals(64, sprite.getHeight(null));
                } else if (disaster == GameConstants.DISASTER_WILDFIRE) {
                    assertEquals(64, sprite.getWidth(null));
                    assertEquals(64, sprite.getHeight(null));
                } else {
                    assertEquals(128, sprite.getWidth(null));
                    assertEquals(128, sprite.getHeight(null));
                }
                totalSprites++;
            }
        }
        assertEquals(22, totalSprites);
    }

    @Test
    void hasVisiblePixelsDetectsBlankVsDrawnImages() {
        BufferedImage blank = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        assertFalse(OverworldAtmosphereRenderer.hasVisiblePixels(blank));

        Image placeholder = OverworldAtmosphereRenderer.loadDisasterSprite("/sprites/environment/DisasterWildfire.png");
        assertNotNull(placeholder);
        assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(placeholder));

        BufferedImage drawn = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = drawn.createGraphics();
        g.setColor(Color.RED);
        g.fillRect(4, 4, 2, 2);
        g.dispose();
        assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(drawn));
        assertFalse(OverworldAtmosphereRenderer.hasVisiblePixels(null));
    }

    @Test
    void renderExecutesSafelyForEveryDisasterType() {
        BufferedImage canvas = new BufferedImage(900, 700, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = canvas.createGraphics();
        World world = new World();
        Hex hex = new Hex();

        for (DisasterType disaster : GameConstants.getDisasterTypes()) {
            hex.recordDisaster(disaster);
            assertDoesNotThrow(() -> OverworldAtmosphereRenderer.render(
                    g2d, 900, 700, 175, 100, world, hex, false, false, false));
            assertDoesNotThrow(() -> OverworldAtmosphereRenderer.render(
                    g2d, 900, 700, 175, 100, world, hex, true, true, true));
        }

        g2d.dispose();
    }

    @Test
    void renderDrawsWeatherInsideScrolledSubViewportClip() {
        Weather[] targetWeathers = {
            GameConstants.WEATHER_RAIN,
            GameConstants.WEATHER_THUNDER,
            GameConstants.WEATHER_SNOW,
            GameConstants.WEATHER_SAND_STORM,
            GameConstants.WEATHER_FOG,
            GameConstants.WEATHER_HEAT
        };
        World world = new World();
        Hex hex = new Hex();
        for (Weather weather : targetWeathers) {
            hex.setLocalWeather(weather);
            BufferedImage viewportCanvas = new BufferedImage(640, 400, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2d = viewportCanvas.createGraphics();
            g2d.translate(-960, -960);
            g2d.setClip(960, 960, 640, 400);
            OverworldAtmosphereRenderer.render(g2d, 2560, 2200, 960, 960, world, hex, false, true, false);
            g2d.dispose();
            assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(viewportCanvas),
                    "Expected visible weather inside scrolled clip for " + weather.getNameKey());
        }
        assertEquals("Tornado Swarm", GameConstants.DISASTER_TORNADO.getName());
        assertEquals("Meteor Storm", GameConstants.DISASTER_METEOR.getName());
        assertEquals(GameNumbers.DISASTER_GAME_AREA_EFFECT_HOURS, GameNumbers.DISASTER_HEX_ICON_DURATION_HOURS);
        hex.recordDisaster(GameConstants.DISASTER_METEOR);
        assertEquals(GameConstants.DISASTER_METEOR, hex.getDisasterType());
        hex.clearDisaster();
        assertEquals(null, hex.getDisasterType());
        assertEquals(0, hex.getDisasterAgeHours());
    }

    @Test
    void glacialCollapseAndOceanFreezeRenderIncreasingCoverageAcrossAgeHours() {
        World world = new World();
        Hex hex = new Hex();
        for (DisasterType disaster : new DisasterType[] { GameConstants.DISASTER_ICE_COLLAPSE, GameConstants.DISASTER_OCEAN_FREEZE }) {
            hex.recordDisaster(disaster);
            hex.setDisasterAgeHours(0);
            BufferedImage earlyImg = new BufferedImage(384, 384, BufferedImage.TYPE_INT_ARGB);
            Graphics2D gEarly = earlyImg.createGraphics();
            OverworldAtmosphereRenderer.render(gEarly, 384, 384, 0, 0, world, hex, false, false, true);
            gEarly.dispose();

            hex.setDisasterAgeHours(GameNumbers.DISASTER_GAME_AREA_EFFECT_HOURS - 12);
            BufferedImage lateImg = new BufferedImage(384, 384, BufferedImage.TYPE_INT_ARGB);
            Graphics2D gLate = lateImg.createGraphics();
            OverworldAtmosphereRenderer.render(gLate, 384, 384, 0, 0, world, hex, false, false, true);
            gLate.dispose();

            int earlyCoverage = countDenseTilePixels(earlyImg);
            int lateCoverage = countDenseTilePixels(lateImg);
            assertTrue(lateCoverage > earlyCoverage,
                    "Expected growing coverage for " + disaster.getNameKey() + ": " + earlyCoverage + " vs " + lateCoverage);
        }
    }

    @Test
    void viewportRumbleAppliesToEarthquakeAndIceCollapseAndStopsWhenPausedOrOtherDisaster() {
        boolean sawQuake = false;
        boolean sawIce = false;
        for (long t = 15L; t <= 1200L; t += 37L) {
            Point q = OverworldAtmosphereRenderer.computeViewportRumbleOffset(GameConstants.DISASTER_EARTHQUAKE, t);
            assertTrue(Math.abs(q.x) <= 4 && Math.abs(q.y) <= 4);
            if (q.x != 0 || q.y != 0) {
                sawQuake = true;
            }
            Point ice = OverworldAtmosphereRenderer.computeViewportRumbleOffset(GameConstants.DISASTER_ICE_COLLAPSE, t);
            assertTrue(Math.abs(ice.x) <= 4 && Math.abs(ice.y) <= 4);
            if (ice.x != 0 || ice.y != 0) {
                sawIce = true;
            }
            assertEquals(new Point(0, 0),
                    OverworldAtmosphereRenderer.computeViewportRumbleOffset(GameConstants.DISASTER_WILDFIRE, t));
            assertEquals(new Point(0, 0),
                    OverworldAtmosphereRenderer.computeViewportRumbleOffset(GameConstants.DISASTER_TSUNAMI, t));
        }
        assertTrue(sawQuake, "Expected non-zero rumble for Earthquake");
        assertTrue(sawIce, "Expected non-zero rumble for Glacial Collapse");

        Hex hex = new Hex();
        hex.recordDisaster(GameConstants.DISASTER_EARTHQUAKE);
        assertEquals(new Point(0, 0), OverworldAtmosphereRenderer.computeViewportRumbleOffset(hex, true));

        hex.setDisasterAgeHours(GameNumbers.DISASTER_GAME_AREA_EFFECT_HOURS);
        assertEquals(new Point(0, 0), OverworldAtmosphereRenderer.computeViewportRumbleOffset(hex, false));
        assertEquals(new Point(0, 0), OverworldAtmosphereRenderer.computeViewportRumbleOffset((Hex) null, false));
    }

    @Test
    void daylightAndWeatherFiltersRespectCombinedReadabilityBudgetAndLayering() {
        Color night = GameConstants.TIME_NIGHT.getOverlayColor();
        Color eclipse = GameConstants.TIME_SOLAR_ECLIPSE.getOverlayColor();
        Color fog = GameConstants.WEATHER_FOG.getOverlayColor();
        Color pyro = GameConstants.WEATHER_PYROCLASTIC_FOG.getOverlayColor();
        Color clear = GameConstants.WEATHER_CLEAR.getOverlayColor();

        assertEquals(0, OverworldAtmosphereRenderer.computeEffectiveWeatherAlpha(night, clear));

        int fogAtNight = OverworldAtmosphereRenderer.computeEffectiveWeatherAlpha(night, fog);
        assertTrue(fogAtNight > 0 && fogAtNight < fog.getAlpha(),
                "Expected attenuated fog wash at night, got " + fogAtNight);
        double nightCombined = 1.0 - (1.0 - night.getAlpha() / 255.0) * (1.0 - fogAtNight / 255.0);
        assertTrue(nightCombined <= 0.55, "Expected combined Night+Fog opacity <= 0.55, got " + nightCombined);

        int pyroAtEclipse = OverworldAtmosphereRenderer.computeEffectiveWeatherAlpha(eclipse, pyro);
        double eclipseCombined = 1.0 - (1.0 - eclipse.getAlpha() / 255.0) * (1.0 - pyroAtEclipse / 255.0);
        assertTrue(eclipseCombined <= 0.55, "Expected combined Eclipse+Pyro opacity <= 0.55, got " + eclipseCombined);

        World world = new World();
        world.setTimeOfDay(GameConstants.TIME_NIGHT);
        Hex hex = new Hex();
        hex.setLocalWeather(GameConstants.WEATHER_THUNDER);
        hex.recordDisaster(GameConstants.DISASTER_WILDFIRE);

        BufferedImage img = new BufferedImage(360, 240, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        OverworldAtmosphereRenderer.render(g, 360, 240, 0, 0, world, hex, true, true, false);
        g.dispose();

        int brightFlameOrBolt = 0;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int argb = img.getRGB(x, y);
                int r = (argb >>> 16) & 0xFF;
                int gr = (argb >>> 8) & 0xFF;
                int b = argb & 0xFF;
                if (r > 180 && (gr > 100 || b > 180)) {
                    brightFlameOrBolt++;
                }
            }
        }
        assertTrue(brightFlameOrBolt > 20, "Expected emissive wildfire/lightning to render above night filter");
    }

    @Test
    void groundLayerContainsFissuresAndMeteorsUnderEntitiesWhileOverlayHandlesWeatherAndAirborneEffects() {
        World world = new World();
        Hex hex = new Hex();
        hex.setLocalWeather(GameConstants.WEATHER_CLEAR);

        DisasterType[] groundDisasters = {
            GameConstants.DISASTER_EARTHQUAKE,
            GameConstants.DISASTER_VOLCANO,
            GameConstants.DISASTER_METEOR,
            GameConstants.DISASTER_ICE_COLLAPSE,
            GameConstants.DISASTER_OCEAN_FREEZE
        };
        for (DisasterType d : groundDisasters) {
            hex.recordDisaster(d);
            BufferedImage groundImg = new BufferedImage(900, 700, BufferedImage.TYPE_INT_ARGB);
            Graphics2D gg = groundImg.createGraphics();
            OverworldAtmosphereRenderer.renderGroundLayer(gg, 900, 700, 100, 80, world, hex, false);
            gg.dispose();
            assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(groundImg),
                    "Expected ground layer pixels for " + d.getNameKey());
        }

        for (DisasterType nonGround : new DisasterType[] { GameConstants.DISASTER_WILDFIRE, GameConstants.DISASTER_TORNADO }) {
            hex.recordDisaster(nonGround);
            BufferedImage groundImg = new BufferedImage(900, 700, BufferedImage.TYPE_INT_ARGB);
            Graphics2D gg = groundImg.createGraphics();
            OverworldAtmosphereRenderer.renderGroundLayer(gg, 900, 700, 100, 80, world, hex, false);
            gg.dispose();
            assertFalse(OverworldAtmosphereRenderer.hasVisiblePixels(groundImg),
                    "Expected no ground layer pixels for " + nonGround.getNameKey());
        }

        hex.recordDisaster(GameConstants.DISASTER_EARTHQUAKE);
        BufferedImage quakeOverlay = new BufferedImage(900, 700, BufferedImage.TYPE_INT_ARGB);
        Graphics2D goq = quakeOverlay.createGraphics();
        OverworldAtmosphereRenderer.renderOverlayLayer(goq, 900, 700, 100, 80, world, hex, false, false, false);
        goq.dispose();
        assertFalse(OverworldAtmosphereRenderer.hasVisiblePixels(quakeOverlay),
                "Expected no overlay pixels for earthquake when daylight/weather are disabled");

        DisasterType[] overlayDisasters = {
            GameConstants.DISASTER_VOLCANO,
            GameConstants.DISASTER_WILDFIRE,
            GameConstants.DISASTER_TORNADO,
            GameConstants.DISASTER_TSUNAMI,
            GameConstants.DISASTER_METEOR
        };
        for (DisasterType d : overlayDisasters) {
            hex.recordDisaster(d);
            BufferedImage overlayImg = new BufferedImage(900, 700, BufferedImage.TYPE_INT_ARGB);
            Graphics2D go = overlayImg.createGraphics();
            OverworldAtmosphereRenderer.renderOverlayLayer(go, 900, 700, 100, 80, world, hex, false, false, false);
            go.dispose();
            assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(overlayImg),
                    "Expected overlay layer pixels for " + d.getNameKey());
        }
    }

    private static int countDenseTilePixels(BufferedImage img) {
        int count = 0;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if (((img.getRGB(x, y) >>> 24) & 0xFF) >= 150) {
                    count++;
                }
            }
        }
        return count;
    }
}

