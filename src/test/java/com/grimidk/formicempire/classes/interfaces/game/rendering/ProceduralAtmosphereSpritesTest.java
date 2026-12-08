package com.grimidk.formicempire.classes.interfaces.game.rendering;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grimidk.formicempire.classes.constants.world.Weather;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class ProceduralAtmosphereSpritesTest {

    @Test
    void cellularFireSupportsFiveWindStatesAndCoolsUpward() {
        int[] winds = { -2, -1, 0, 1, 2 };
        double[] centers = new double[winds.length];

        for (int idx = 0; idx < winds.length; idx++) {
            int wind = winds[idx];
            ProceduralAtmosphereSprites.CellularFirePatch patch =
                    ProceduralAtmosphereSprites.createFirePatch(64, 64, 0x13579BDF);
            for (int i = 0; i < 60; i++) {
                patch.step(wind);
            }
            int lowerHeat = patch.getAverageHeatInRowRange(50, 64);
            int upperHeat = patch.getAverageHeatInRowRange(26, 44);
            assertTrue(lowerHeat > upperHeat,
                    "Expected lower rows hotter than upper rows for wind " + wind);
            centers[idx] = patch.getWeightedCenterXInRowRange(34, 54);
        }

        for (int i = 0; i < centers.length - 1; i++) {
            assertTrue(centers[i] < centers[i + 1],
                    "Expected monotonic wind shift at index " + i + ": " + centers[i] + " vs " + centers[i + 1]);
        }

        ProceduralAtmosphereSprites.CellularFirePatch neutral =
                ProceduralAtmosphereSprites.createFirePatch(64, 64, 0x13579BDF);
        BufferedImage img = neutral.getImage();
        assertEquals(0, (img.getRGB(0, 0) >>> 24) & 0xFF);
        int baseRgb = img.getRGB(32, 63);
        assertEquals(255, (baseRgb >>> 24) & 0xFF);
        assertTrue(((baseRgb >>> 16) & 0xFF) >= 235);
    }

    @Test
    void spiderFissuresGrowAndAdaptForWaterBiomesAndVolcanoLava() {
        BufferedImage earlyQuake = ProceduralAtmosphereSprites.getEarthquakeCrackFrame(0, 100L, false);
        int earlyQuakePixels = countOpaquePixels(earlyQuake);
        BufferedImage lateQuake = ProceduralAtmosphereSprites.getEarthquakeCrackFrame(0, 7000L, false);
        assertEquals(128, earlyQuake.getWidth());
        assertEquals(64, earlyQuake.getHeight());
        assertTrue(countOpaquePixels(lateQuake) > earlyQuakePixels,
                "Expected earthquake fissure to grow over time");

        BufferedImage waterQuake = ProceduralAtmosphereSprites.getEarthquakeCrackFrame(0, 7000L, true);
        int blueDominant = 0;
        for (int y = 0; y < waterQuake.getHeight(); y++) {
            for (int x = 0; x < waterQuake.getWidth(); x++) {
                int argb = waterQuake.getRGB(x, y);
                if (((argb >>> 24) & 0xFF) > 0) {
                    int r = (argb >>> 16) & 0xFF;
                    int b = argb & 0xFF;
                    if (b > r) {
                        blueDominant++;
                    }
                }
            }
        }
        assertTrue(blueDominant > 50, "Expected water-biome earthquake fissure to be blue");

        BufferedImage earlyVolcano = ProceduralAtmosphereSprites.getVolcanoFissureFrame(0, 100L);
        int earlyVolcanoPixels = countOpaquePixels(earlyVolcano);
        BufferedImage lateVolcano = ProceduralAtmosphereSprites.getVolcanoFissureFrame(0, 7000L);
        assertEquals(128, lateVolcano.getWidth());
        assertEquals(128, lateVolcano.getHeight());
        assertTrue(countOpaquePixels(lateVolcano) > earlyVolcanoPixels,
                "Expected volcano spider fissure to grow over time");

        int hotLavaPixels = 0;
        for (int y = 0; y < lateVolcano.getHeight(); y++) {
            for (int x = 0; x < lateVolcano.getWidth(); x++) {
                int argb = lateVolcano.getRGB(x, y);
                if (((argb >>> 24) & 0xFF) > 0) {
                    int r = (argb >>> 16) & 0xFF;
                    int b = argb & 0xFF;
                    if (r >= 180 && r > b + 60) {
                        hotLavaPixels++;
                    }
                }
            }
        }
        assertTrue(hotLavaPixels > 20, "Expected volcano fissure branches to fill with lava");

        BufferedImage v0Cycle0 = ProceduralAtmosphereSprites.getEarthquakeCrackFrame(0, 7000L, false);
        int[] v0Cycle0Pixels = v0Cycle0.getRGB(0, 0, 128, 64, null, 0, 128);
        BufferedImage v1Cycle0 = ProceduralAtmosphereSprites.getEarthquakeCrackFrame(1, 7000L, false);
        int[] v1Cycle0Pixels = v1Cycle0.getRGB(0, 0, 128, 64, null, 0, 128);
        assertTrue(!Arrays.equals(v0Cycle0Pixels, v1Cycle0Pixels),
                "Expected distinct fissure variants to be randomized differently");

        BufferedImage v0Cycle1 = ProceduralAtmosphereSprites.getEarthquakeCrackFrame(0, 19000L, false);
        int[] v0Cycle1Pixels = v0Cycle1.getRGB(0, 0, 128, 64, null, 0, 128);
        assertTrue(!Arrays.equals(v0Cycle0Pixels, v0Cycle1Pixels),
                "Expected new fissure cycle to regenerate a randomized crack");
    }

    @Test
    void allProceduralDisasterAndCloudSpritesHaveExpectedDimensionsAndVisiblePixels() {
        BufferedImage wildfire = ProceduralAtmosphereSprites.getWildfireFrame(0, 1300L, -2);
        assertNotNull(wildfire);
        assertEquals(128, wildfire.getWidth());
        assertEquals(44, wildfire.getHeight());
        assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(wildfire));

        BufferedImage volcanoPlume = ProceduralAtmosphereSprites.getVolcanoPlumeFrame(0, 1500L, 1);
        assertNotNull(volcanoPlume);
        assertEquals(80, volcanoPlume.getWidth());
        assertEquals(72, volcanoPlume.getHeight());
        assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(volcanoPlume));

        BufferedImage meteorPlume = ProceduralAtmosphereSprites.getMeteorPlumeFrame(1500L, -1);
        assertNotNull(meteorPlume);
        assertEquals(80, meteorPlume.getWidth());
        assertEquals(84, meteorPlume.getHeight());
        assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(meteorPlume));

        for (int i = 0; i < 4; i++) {
            BufferedImage smallFire = ProceduralAtmosphereSprites.getMeteorSmallFireFrame(i, 1200L, i % 5 - 2);
            assertNotNull(smallFire);
            assertEquals(24, smallFire.getWidth());
            assertEquals(28, smallFire.getHeight());
            assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(smallFire));
        }

        BufferedImage tornado = ProceduralAtmosphereSprites.getTornadoFrame(1400L);
        assertNotNull(tornado);
        assertEquals(240, tornado.getWidth());
        assertEquals(260, tornado.getHeight());
        assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(tornado));
        assertTrue(countOpaquePixels(tornado) > 6000,
                "Expected dense cellular tornado vortex, got " + countOpaquePixels(tornado));

        BufferedImage[] square128Sprites = {
            ProceduralAtmosphereSprites.getVolcanoFissureSprite(),
            ProceduralAtmosphereSprites.getMeteorCraterSprite(),
            ProceduralAtmosphereSprites.getTsunamiWaveFrame(850L),
            ProceduralAtmosphereSprites.getLavaWaveFrame(850L),
            ProceduralAtmosphereSprites.getIceCollapseSprite(0),
            ProceduralAtmosphereSprites.getOceanFreezeSprite(0)
        };
        for (BufferedImage spr : square128Sprites) {
            assertNotNull(spr);
            assertEquals(128, spr.getWidth());
            assertEquals(128, spr.getHeight());
            assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(spr));
        }

        BufferedImage cloud0 = ProceduralAtmosphereSprites.getCloudShadowSprite(0);
        assertEquals(384, cloud0.getWidth());
        assertEquals(192, cloud0.getHeight());
        assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(cloud0));

        BufferedImage cloud1 = ProceduralAtmosphereSprites.getCloudShadowSprite(1);
        assertEquals(448, cloud1.getWidth());
        assertEquals(224, cloud1.getHeight());
        assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(cloud1));

        BufferedImage cloud2 = ProceduralAtmosphereSprites.getCloudShadowSprite(2);
        assertEquals(320, cloud2.getWidth());
        assertEquals(160, cloud2.getHeight());
        assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(cloud2));

        BufferedImage fogBank = ProceduralAtmosphereSprites.getFogBankSprite(0);
        assertEquals(320, fogBank.getWidth());
        assertEquals(160, fogBank.getHeight());
        assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(fogBank));

        BufferedImage pyroBank = ProceduralAtmosphereSprites.getPyroFogBankSprite(0);
        assertEquals(320, pyroBank.getWidth());
        assertEquals(160, pyroBank.getHeight());
        assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(pyroBank));

        for (int frame = 0; frame < 2; frame++) {
            BufferedImage frog = ProceduralAtmosphereSprites.getFrogSprite(frame);
            assertEquals(12, frog.getWidth());
            assertEquals(10, frog.getHeight());
            assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(frog));
        }
    }

    @Test
    void allProceduralWeatherEffectsRenderVisiblePixels() {
        Weather[] rainVariants = {
            GameConstants.WEATHER_RAIN,
            GameConstants.WEATHER_HEAVY_RAIN,
            GameConstants.WEATHER_THUNDER,
            GameConstants.WEATHER_ACID_RAIN,
            GameConstants.WEATHER_BLOOD
        };
        for (Weather w : rainVariants) {
            for (int wind = -2; wind <= 2; wind++) {
                BufferedImage canvas = new BufferedImage(320, 220, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = canvas.createGraphics();
                ProceduralAtmosphereSprites.renderPixelRain(g, 320, 220, 0L, w, wind);
                g.dispose();
                assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(canvas),
                        "Expected visible pixels for " + w.getNameKey() + " wind " + wind);
            }
        }

        for (boolean heavy : new boolean[] { false, true }) {
            BufferedImage canvas = new BufferedImage(320, 220, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = canvas.createGraphics();
            ProceduralAtmosphereSprites.renderPixelSnow(g, 320, 220, 1800L, heavy, 1);
            g.dispose();
            assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(canvas));
        }

        for (int dir : new int[] { -2, -1, 0, 1, 2 }) {
            BufferedImage windCanvas = new BufferedImage(320, 220, BufferedImage.TYPE_INT_ARGB);
            Graphics2D gw = windCanvas.createGraphics();
            ProceduralAtmosphereSprites.renderPixelWind(gw, 320, 220, 1400L, dir);
            gw.dispose();
            assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(windCanvas));

            BufferedImage sandCanvas = new BufferedImage(320, 220, BufferedImage.TYPE_INT_ARGB);
            Graphics2D gs = sandCanvas.createGraphics();
            ProceduralAtmosphereSprites.renderPixelSand(gs, 320, 220, 1400L, dir);
            gs.dispose();
            assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(sandCanvas));
        }

        BufferedImage frogCanvas = new BufferedImage(320, 220, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gf = frogCanvas.createGraphics();
        ProceduralAtmosphereSprites.renderPixelFrogs(gf, 320, 220, 1600L, -1);
        gf.dispose();
        assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(frogCanvas));

        BufferedImage fogCanvas = new BufferedImage(320, 220, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gfog = fogCanvas.createGraphics();
        ProceduralAtmosphereSprites.renderPixelFog(gfog, 320, 220, 2200L, 1);
        gfog.dispose();
        assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(fogCanvas));

        BufferedImage darkCloudCanvas = new BufferedImage(320, 220, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gdark = darkCloudCanvas.createGraphics();
        ProceduralAtmosphereSprites.renderPixelDarkClouds(gdark, 320, 220, 2200L, -2);
        gdark.dispose();
        assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(darkCloudCanvas));

        BufferedImage pyroCanvas = new BufferedImage(320, 220, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gpyro = pyroCanvas.createGraphics();
        ProceduralAtmosphereSprites.renderPixelPyroclasticFog(gpyro, 320, 220, 2200L, -1);
        gpyro.dispose();
        assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(pyroCanvas));

        BufferedImage ashCanvas = new BufferedImage(320, 220, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gash = ashCanvas.createGraphics();
        ProceduralAtmosphereSprites.renderPixelAsh(gash, 320, 220, 1500L, 60, 2);
        gash.dispose();
        assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(ashCanvas));

        BufferedImage heatCanvas = new BufferedImage(320, 220, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gheat = heatCanvas.createGraphics();
        ProceduralAtmosphereSprites.renderPixelHeatWave(gheat, 320, 220, 1500L);
        gheat.dispose();
        assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(heatCanvas));

        BufferedImage emberCanvas = new BufferedImage(320, 220, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gember = emberCanvas.createGraphics();
        ProceduralAtmosphereSprites.renderPixelEmbers(gember, 320, 220, 1500L, 40, 1);
        gember.dispose();
        assertTrue(OverworldAtmosphereRenderer.hasVisiblePixels(emberCanvas));
    }

    @Test
    void allProceduralAssetPoolsProduceDistinctRandomizedVariants() {
        assertImagesDiffer(
                ProceduralAtmosphereSprites.getVolcanoFissureFrame(0, 7000L),
                ProceduralAtmosphereSprites.getVolcanoFissureFrame(1, 7000L),
                "volcano fissures");
        assertImagesDiffer(
                ProceduralAtmosphereSprites.getMeteorCraterSprite(0),
                ProceduralAtmosphereSprites.getMeteorCraterSprite(1),
                "meteor craters");
        assertImagesDiffer(
                ProceduralAtmosphereSprites.getIceCollapseSprite(0),
                ProceduralAtmosphereSprites.getIceCollapseSprite(1),
                "ice collapse decals");
        assertImagesDiffer(
                ProceduralAtmosphereSprites.getOceanFreezeSprite(0),
                ProceduralAtmosphereSprites.getOceanFreezeSprite(1),
                "ocean freeze decals");
        assertImagesDiffer(
                ProceduralAtmosphereSprites.getFogBankSprite(0),
                ProceduralAtmosphereSprites.getFogBankSprite(1),
                "fog banks");
        assertImagesDiffer(
                ProceduralAtmosphereSprites.getPyroFogBankSprite(0),
                ProceduralAtmosphereSprites.getPyroFogBankSprite(1),
                "pyroclastic fog banks");
        assertImagesDiffer(
                ProceduralAtmosphereSprites.getWildfireFrame(0, 1300L, -1),
                ProceduralAtmosphereSprites.getWildfireFrame(1, 1300L, -1),
                "wildfire batches");
        assertImagesDiffer(
                ProceduralAtmosphereSprites.getMeteorPlumeFrame(0, 1500L, 1),
                ProceduralAtmosphereSprites.getMeteorPlumeFrame(1, 1500L, 1),
                "meteor smoke plumes");
    }

    @Test
    void lightningIsLightPurpleOnlyAcrossStrikeAndGlow() {
        BufferedImage canvas = new BufferedImage(900, 700, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();
        ProceduralAtmosphereSprites.renderPixelRain(g, 900, 700, 0L, GameConstants.WEATHER_THUNDER, 0);
        g.dispose();

        int purpleBoltPixels = 0;
        int yellowLightningPixels = 0;
        for (int y = 0; y < canvas.getHeight(); y++) {
            for (int x = 0; x < canvas.getWidth(); x++) {
                int argb = canvas.getRGB(x, y);
                int a = (argb >>> 24) & 0xFF;
                if (a >= 140) {
                    int r = (argb >>> 16) & 0xFF;
                    int gr = (argb >>> 8) & 0xFF;
                    int b = argb & 0xFF;
                    if (b > gr + 25 && r > gr + 15) {
                        purpleBoltPixels++;
                    }
                    if (r >= 220 && gr >= 200 && b < 140) {
                        yellowLightningPixels++;
                    }
                }
            }
        }
        assertTrue(purpleBoltPixels > 40, "Expected visible light purple lightning pixels");
        assertEquals(0, yellowLightningPixels, "Expected no yellow lightning pixels");
    }

    @Test
    void uniqueFissuresFiresAndTornadoSwarmProduceDistinctRandomizedInstances() {
        assertImagesDiffer(
                ProceduralAtmosphereSprites.getUniqueEarthquakeCrackFrame(101, 7000L, false),
                ProceduralAtmosphereSprites.getUniqueEarthquakeCrackFrame(202, 7000L, false),
                "unique earthquake fissures");
        assertImagesDiffer(
                ProceduralAtmosphereSprites.getUniqueVolcanoFissureFrame(303, 7000L),
                ProceduralAtmosphereSprites.getUniqueVolcanoFissureFrame(404, 7000L),
                "unique volcano fissures");
        assertImagesDiffer(
                ProceduralAtmosphereSprites.getUniqueWildfireFrame(505, 1300L, 1),
                ProceduralAtmosphereSprites.getUniqueWildfireFrame(606, 1300L, 1),
                "unique wildfire patches");
        assertImagesDiffer(
                ProceduralAtmosphereSprites.getUniqueVolcanoFireFrame(707, 1500L, -1),
                ProceduralAtmosphereSprites.getUniqueVolcanoFireFrame(808, 1500L, -1),
                "unique volcano fire patches");

        assertTrue(ProceduralAtmosphereSprites.getTornadoVariantCount() >= 4);
        assertImagesDiffer(
                ProceduralAtmosphereSprites.getTornadoFrame(0, 1400L),
                ProceduralAtmosphereSprites.getTornadoFrame(1, 1400L),
                "tornado swarm variants");
    }

    @Test
    void glacialCollapseAndOceanFreezeGrowAcrossFullHexTiles() {
        int seed = 0x1A2B3C4D;
        int earlyIce = countOpaquePixels(ProceduralAtmosphereSprites.getGrowingIceCollapseTile(0, 0, 192, seed, 0.15));
        int midIce = countOpaquePixels(ProceduralAtmosphereSprites.getGrowingIceCollapseTile(0, 0, 192, seed, 0.55));
        int fullIce = countOpaquePixels(ProceduralAtmosphereSprites.getGrowingIceCollapseTile(0, 0, 192, seed, 1.0));
        assertTrue(earlyIce > 0 && midIce > earlyIce && fullIce > midIce,
                "Expected glacial collapse cracks to grow: " + earlyIce + " -> " + midIce + " -> " + fullIce);

        assertImagesDiffer(
                ProceduralAtmosphereSprites.getGrowingIceCollapseTile(0, 0, 192, seed, 1.0),
                ProceduralAtmosphereSprites.getGrowingIceCollapseTile(1, 0, 192, seed, 1.0),
                "adjacent glacial collapse tiles");

        int earlyFreeze = countOpaquePixels(ProceduralAtmosphereSprites.getGrowingOceanFreezeTile(0, 0, 192, seed, 0.15));
        int midFreeze = countOpaquePixels(ProceduralAtmosphereSprites.getGrowingOceanFreezeTile(0, 0, 192, seed, 0.55));
        int fullFreeze = countOpaquePixels(ProceduralAtmosphereSprites.getGrowingOceanFreezeTile(0, 0, 192, seed, 1.0));
        assertTrue(midFreeze > earlyFreeze && fullFreeze > midFreeze,
                "Expected ocean freeze to grow: " + earlyFreeze + " -> " + midFreeze + " -> " + fullFreeze);
        assertEquals(192 * 192, fullFreeze, "Expected full tile freeze at 1.0 progress");
    }

    private static void assertImagesDiffer(BufferedImage a, BufferedImage b, String label) {
        int[] pa = a.getRGB(0, 0, a.getWidth(), a.getHeight(), null, 0, a.getWidth());
        int[] pb = b.getRGB(0, 0, b.getWidth(), b.getHeight(), null, 0, b.getWidth());
        assertTrue(!Arrays.equals(pa, pb), "Expected randomized variants to differ for " + label);
    }

    private static int countOpaquePixels(BufferedImage img) {
        int count = 0;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if (((img.getRGB(x, y) >>> 24) & 0xFF) > 0) {
                    count++;
                }
            }
        }
        return count;
    }
}
