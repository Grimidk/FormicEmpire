package com.grimidk.formicempire.classes.interfaces.game.rendering;

import com.grimidk.formicempire.classes.constants.world.Weather;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.util.GameRandom;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ProceduralAtmosphereSprites {

    private static final int FIRE_MAX_INTENSITY = 36;
    private static final int FIRE_PALETTE_SIZE = FIRE_MAX_INTENSITY + 1;

    private static final int[][] BAYER_4X4 = {
        { 0, 8, 2, 10 },
        { 12, 4, 14, 6 },
        { 3, 11, 1, 9 },
        { 15, 7, 13, 5 }
    };

    private static final int SESSION_SEED = nextRandomSeed();

    private static final int[] FIRE_PALETTE = buildFirePalette();
    private static final int[] SMOKE_FIRE_PALETTE = buildSmokeFirePalette();
    private static final int[] BLACK_SMOKE_PALETTE = buildBlackSmokePalette();
    private static final int[] TORNADO_PALETTE = buildTornadoPalette();

    private static final int WILDFIRE_BATCH_COUNT = 12;
    private static final int WILDFIRE_W = 128;
    private static final int WILDFIRE_H = 44;
    private static final long FIRE_STEP_MS = 65L;
    private static final long VOLCANO_STEP_MS = 75L;

    private static final int VOLCANO_BATCH_COUNT = 6;
    private static final int PLUME_W = 80;
    private static final int PLUME_H = 72;

    private static final int METEOR_PLUME_COUNT = 4;
    private static final int METEOR_PLUME_W = 80;
    private static final int METEOR_PLUME_H = 84;
    private static final int METEOR_SMALL_FIRE_COUNT = 8;
    private static final int METEOR_FIRE_W = 24;
    private static final int METEOR_FIRE_H = 28;

    private static final CellularFirePatch[] WILDFIRE_PATCHES = createWildfirePatches();
    private static final CellularFirePatch[] VOLCANO_PLUMES = createVolcanoPlumes();
    private static final CellularFirePatch[] METEOR_PLUMES = createMeteorPlumes();
    private static final CellularFirePatch[] METEOR_SMALL_FIRES = createMeteorSmallFires();

    private static final int TSUNAMI_SIZE = 128;
    private static final BufferedImage TSUNAMI_BUFFER = new BufferedImage(TSUNAMI_SIZE, TSUNAMI_SIZE, BufferedImage.TYPE_INT_ARGB);
    private static final int[] TSUNAMI_PIXELS = new int[TSUNAMI_SIZE * TSUNAMI_SIZE];
    private static final double TSUNAMI_AMP1 = 7.5 + (Math.floorMod(SESSION_SEED, 100) / 100.0) * 3.0;
    private static final double TSUNAMI_AMP2 = 3.2 + (Math.floorMod(SESSION_SEED >>> 8, 100) / 100.0) * 1.8;
    private static final double TSUNAMI_PHASE = Math.floorMod(SESSION_SEED >>> 16, 628) / 100.0;
    private static long lastTsunamiTick = -1L;

    private static final int LAVA_WAVE_SIZE = 128;
    private static final BufferedImage LAVA_WAVE_BUFFER = new BufferedImage(LAVA_WAVE_SIZE, LAVA_WAVE_SIZE, BufferedImage.TYPE_INT_ARGB);
    private static final int[] LAVA_WAVE_PIXELS = new int[LAVA_WAVE_SIZE * LAVA_WAVE_SIZE];
    private static final double LAVA_AMP1 = 7.5 + (Math.floorMod(SESSION_SEED >>> 5, 100) / 100.0) * 3.0;
    private static final double LAVA_AMP2 = 3.2 + (Math.floorMod(SESSION_SEED >>> 13, 100) / 100.0) * 1.8;
    private static final double LAVA_PHASE = Math.floorMod(SESSION_SEED >>> 20, 628) / 100.0;
    private static long lastLavaWaveTick = -1L;

    private static final int TORNADO_W = 240;
    private static final int TORNADO_H = 260;
    private static final CellularTornadoVortex[] TORNADO_VORTICES = {
        new CellularTornadoVortex(TORNADO_W, TORNADO_H, nextRandomSeed()),
        new CellularTornadoVortex(176, 204, nextRandomSeed()),
        new CellularTornadoVortex(212, 236, nextRandomSeed()),
        new CellularTornadoVortex(192, 220, nextRandomSeed()),
        new CellularTornadoVortex(256, 272, nextRandomSeed()),
        new CellularTornadoVortex(164, 192, nextRandomSeed())
    };

    private static final int UNIQUE_CACHE_LIMIT = 96;
    private static final int CRATER_CACHE_LIMIT = 64;
    private static final SpiderFissureField[] EARTHQUAKE_FISSURES = createSpiderFissurePool(8, 128, 64, 6, 3, false);
    private static final SpiderFissureField[] VOLCANO_FISSURES = createSpiderFissurePool(6, 128, 128, 7, 3, true);
    private static final Map<Integer, SpiderFissureField> UNIQUE_EARTHQUAKE_FISSURES = createLruMap(UNIQUE_CACHE_LIMIT);
    private static final Map<Integer, SpiderFissureField> UNIQUE_VOLCANO_FISSURES = createLruMap(UNIQUE_CACHE_LIMIT);
    private static final Map<Integer, CellularFirePatch> UNIQUE_WILDFIRE_PATCHES = createLruMap(UNIQUE_CACHE_LIMIT);
    private static final Map<Integer, CellularFirePatch> UNIQUE_VOLCANO_FIRE_PATCHES = createLruMap(UNIQUE_CACHE_LIMIT);
    private static final Map<Integer, BufferedImage> UNIQUE_METEOR_CRATERS = createLruMap(CRATER_CACHE_LIMIT);
    private static final Map<TileKey, GrowingIceCollapseTile> GROWING_ICE_COLLAPSE_TILES = createLruMap(UNIQUE_CACHE_LIMIT);
    private static final Map<TileKey, GrowingOceanFreezeTile> GROWING_OCEAN_FREEZE_TILES = createLruMap(UNIQUE_CACHE_LIMIT);

    private static final BufferedImage[] METEOR_CRATERS = {
        buildMeteorCrater(nextRandomSeed()),
        buildMeteorCrater(nextRandomSeed()),
        buildMeteorCrater(nextRandomSeed()),
        buildMeteorCrater(nextRandomSeed())
    };
    private static final BufferedImage[] ICE_COLLAPSE_DECALS = {
        buildIceCollapseDecal(nextRandomSeed()),
        buildIceCollapseDecal(nextRandomSeed()),
        buildIceCollapseDecal(nextRandomSeed()),
        buildIceCollapseDecal(nextRandomSeed()),
        buildIceCollapseDecal(nextRandomSeed()),
        buildIceCollapseDecal(nextRandomSeed())
    };
    private static final BufferedImage[] OCEAN_FREEZE_DECALS = {
        buildOceanFreezeDecal(nextRandomSeed()),
        buildOceanFreezeDecal(nextRandomSeed()),
        buildOceanFreezeDecal(nextRandomSeed()),
        buildOceanFreezeDecal(nextRandomSeed()),
        buildOceanFreezeDecal(nextRandomSeed()),
        buildOceanFreezeDecal(nextRandomSeed())
    };
    private static final BufferedImage[] CLOUD_SHADOW_SPRITES = {
        buildCloudShadowSprite(384, 192, nextRandomSeed()),
        buildCloudShadowSprite(448, 224, nextRandomSeed()),
        buildCloudShadowSprite(320, 160, nextRandomSeed()),
        buildCloudShadowSprite(352, 176, nextRandomSeed()),
        buildCloudShadowSprite(416, 208, nextRandomSeed()),
        buildCloudShadowSprite(288, 144, nextRandomSeed())
    };
    private static final BufferedImage[] FOG_BANK_SPRITES = {
        buildFogBankSprite(320, 160, nextRandomSeed(), AssetStyles.COLOR_VERY_LIGHT_GRAY, AssetStyles.COLOR_LIGHT_GRAY, 96, 56),
        buildFogBankSprite(320, 160, nextRandomSeed(), AssetStyles.COLOR_VERY_LIGHT_GRAY, AssetStyles.COLOR_LIGHT_GRAY, 88, 52),
        buildFogBankSprite(320, 160, nextRandomSeed(), AssetStyles.COLOR_VERY_LIGHT_GRAY, AssetStyles.COLOR_LIGHT_GRAY, 92, 54),
        buildFogBankSprite(320, 160, nextRandomSeed(), AssetStyles.COLOR_VERY_LIGHT_GRAY, AssetStyles.COLOR_LIGHT_GRAY, 84, 48)
    };
    private static final BufferedImage[] PYRO_FOG_BANK_SPRITES = {
        buildFogBankSprite(320, 160, nextRandomSeed(), AssetStyles.COLOR_DARK_GRAY, AssetStyles.COLOR_NEAR_BLACK, 108, 64),
        buildFogBankSprite(320, 160, nextRandomSeed(), AssetStyles.COLOR_DARK_GRAY, AssetStyles.COLOR_NEAR_BLACK, 98, 58),
        buildFogBankSprite(320, 160, nextRandomSeed(), AssetStyles.COLOR_DARK_GRAY, AssetStyles.COLOR_NEAR_BLACK, 104, 60),
        buildFogBankSprite(320, 160, nextRandomSeed(), AssetStyles.COLOR_DARK_GRAY, AssetStyles.COLOR_NEAR_BLACK, 94, 54)
    };
    private static final BufferedImage[] FROG_SPRITES = {
        buildFrogSprite(false),
        buildFrogSprite(true)
    };

    private static final Color RAIN_NORMAL_COLOR = withAlpha(AssetStyles.COLOR_LIGHTEST_BLUE, 210);
    private static final Color RAIN_HEAVY_COLOR = withAlpha(AssetStyles.COLOR_LIGHT_BLUE, 230);
    private static final Color RAIN_SPLASH_COLOR = withAlpha(AssetStyles.COLOR_LIGHTEST_BLUE, 195);
    private static final Color ACID_RAIN_COLOR = withAlpha(AssetStyles.COLOR_LIGHT_GREEN, 230);
    private static final Color ACID_SPLASH_COLOR = withAlpha(AssetStyles.COLOR_LIGHT_YELLOW, 205);
    private static final Color BLOOD_RAIN_COLOR = withAlpha(AssetStyles.COLOR_MEDIUM_RED, 230);
    private static final Color BLOOD_SPLASH_COLOR = withAlpha(AssetStyles.COLOR_DARK_RED, 205);
    private static final Color THUNDER_FLASH_COLOR = withAlpha(AssetStyles.COLOR_LIGHT_PURPLE, 52);
    private static final Color LIGHTNING_HALO_COLOR = withAlpha(AssetStyles.COLOR_LIGHT_PURPLE, 145);
    private static final Color LIGHTNING_CORE_COLOR = withAlpha(
            blendColor(AssetStyles.COLOR_LIGHT_PURPLE, AssetStyles.COLOR_ABSOLUTE_WHITE, 0.45), 250);
    private static final Color LIGHTNING_SPARK_COLOR = withAlpha(AssetStyles.COLOR_LIGHT_PURPLE, 235);

    private static final Color SNOW_LIGHT_COLOR = withAlpha(AssetStyles.COLOR_ABSOLUTE_WHITE, 230);
    private static final Color SNOW_HEAVY_COLOR = withAlpha(AssetStyles.COLOR_ABSOLUTE_WHITE, 250);
    private static final Color SNOW_FAR_COLOR = withAlpha(AssetStyles.COLOR_LIGHTEST_BLUE, 210);

    private static final Color SAND_HAZE_COLOR = withAlpha(AssetStyles.COLOR_MEDIUM_ORANGE, 18);
    private static final Color SAND_STREAK_COLOR = withAlpha(AssetStyles.COLOR_LIGHT_ORANGE, 205);
    private static final Color SAND_GRIT_COLOR = withAlpha(AssetStyles.COLOR_MEDIUM_ORANGE, 215);
    private static final Color SAND_HIGHLIGHT_COLOR = withAlpha(AssetStyles.COLOR_LIGHT_YELLOW, 190);

    private static final Color FROG_RAIN_COLOR = withAlpha(AssetStyles.COLOR_MEDIUM_GREEN, 185);

    private static final Color WIND_MAIN_COLOR = withAlpha(AssetStyles.COLOR_LIGHTEST_BLUE, 175);
    private static final Color WIND_CREST_COLOR = withAlpha(AssetStyles.COLOR_ABSOLUTE_WHITE, 215);

    private static final Color FOG_VEIL_COLOR = withAlpha(AssetStyles.COLOR_VERY_LIGHT_GRAY, 16);

    private static final Color ASH_LIGHT_COLOR = withAlpha(AssetStyles.COLOR_LIGHT_GRAY, 185);
    private static final Color ASH_MID_COLOR = withAlpha(AssetStyles.COLOR_MEDIUM_GRAY, 175);
    private static final Color ASH_DARK_COLOR = withAlpha(AssetStyles.COLOR_DARK_GRAY, 165);

    private static final Color HEAT_WASH_COLOR = withAlpha(AssetStyles.COLOR_LIGHT_YELLOW, 14);
    private static final Color HEAT_SHIMMER_COLOR = withAlpha(AssetStyles.COLOR_LIGHT_YELLOW, 185);
    private static final Color HEAT_EDGE_COLOR = withAlpha(AssetStyles.COLOR_LIGHT_ORANGE, 145);

    private static final Color EMBER_BRIGHT_COLOR = withAlpha(AssetStyles.COLOR_LIGHT_YELLOW, 225);
    private static final Color EMBER_MID_COLOR = withAlpha(AssetStyles.COLOR_LIGHT_ORANGE, 205);

    private ProceduralAtmosphereSprites() {
    }

    public static int resolveWindDirection(long timeMs) {
        long phase = Math.max(0L, timeMs) / 18000L;
        return Math.floorMod(hashInt((int) phase * 7919 + 0x3A5F + SESSION_SEED), 5) - 2;
    }

    public static int resolveWindDirection(int seed) {
        return Math.floorMod(hashInt(seed ^ SESSION_SEED), 5) - 2;
    }

    public static void prewarm() {
    }

    public static int newDisasterSeed() {
        return nextRandomSeed();
    }

    public static CellularFirePatch createFirePatch(int width, int height, int seed) {
        int margin = Math.max(4, width / 4);
        return new CellularFirePatch(width, height, margin, width - 1 - margin, seed, FIRE_PALETTE, false, 7.0, 0, null);
    }

    public static int getWildfireVariantCount() {
        return WILDFIRE_BATCH_COUNT;
    }

    public static int getEarthquakeVariantCount() {
        return EARTHQUAKE_FISSURES.length;
    }

    public static int getVolcanoFissureVariantCount() {
        return VOLCANO_FISSURES.length;
    }

    public static int getCloudShadowVariantCount() {
        return CLOUD_SHADOW_SPRITES.length;
    }

    public static int getTornadoVariantCount() {
        return TORNADO_VORTICES.length;
    }

    public static BufferedImage getUniqueWildfireFrame(int instanceSeed, long timeMs, int windDir) {
        CellularFirePatch patch;
        int key = instanceSeed;
        synchronized (UNIQUE_WILDFIRE_PATCHES) {
            patch = UNIQUE_WILDFIRE_PATCHES.get(key);
            if (patch == null) {
                int rng = hashInt(instanceSeed ^ SESSION_SEED);
                int w = 72 + Math.floorMod(rng, 73);
                int h = 28 + Math.floorMod(rng >>> 7, 23);
                int margin = 6 + Math.floorMod(rng >>> 12, Math.max(4, w / 6));
                double taper = 4.5 + (Math.floorMod(rng >>> 17, 50) / 10.0);
                int decayBias = Math.floorMod(rng >>> 22, 2);
                int[] profile = buildRandomFuelProfile(w, margin, w - 1 - margin, rng ^ 0x51F3A129);
                patch = new CellularFirePatch(
                        w,
                        h,
                        margin,
                        w - 1 - margin,
                        rng,
                        FIRE_PALETTE,
                        true,
                        taper,
                        decayBias,
                        profile);
                UNIQUE_WILDFIRE_PATCHES.put(key, patch);
            }
        }
        int rng = hashInt(instanceSeed ^ SESSION_SEED);
        long stepMs = 55L + Math.floorMod(rng >>> 24, 31);
        patch.updateToTime(timeMs, windDir, stepMs);
        return patch.getImage();
    }

    public static BufferedImage getUniqueVolcanoFireFrame(int instanceSeed, long timeMs, int windDir) {
        CellularFirePatch patch;
        int key = instanceSeed;
        synchronized (UNIQUE_VOLCANO_FIRE_PATCHES) {
            patch = UNIQUE_VOLCANO_FIRE_PATCHES.get(key);
            if (patch == null) {
                int rng = hashInt(instanceSeed ^ SESSION_SEED);
                int w = 52 + Math.floorMod(rng, 41);
                int h = 48 + Math.floorMod(rng >>> 7, 29);
                int margin = 8 + Math.floorMod(rng >>> 12, Math.max(4, w / 5));
                double taper = 5.0 + (Math.floorMod(rng >>> 17, 45) / 10.0);
                int[] palette = Math.floorMod(rng >>> 22, 4) == 0 ? FIRE_PALETTE : SMOKE_FIRE_PALETTE;
                int[] profile = buildRandomFuelProfile(w, margin, w - 1 - margin, rng ^ 0x7A93B2C1);
                patch = new CellularFirePatch(
                        w,
                        h,
                        margin,
                        w - 1 - margin,
                        rng,
                        palette,
                        false,
                        taper,
                        0,
                        profile);
                UNIQUE_VOLCANO_FIRE_PATCHES.put(key, patch);
            }
        }
        int rng = hashInt(instanceSeed ^ SESSION_SEED);
        long stepMs = 55L + Math.floorMod(rng >>> 25, 31);
        patch.updateToTime(timeMs, windDir, stepMs);
        return patch.getImage();
    }

    public static BufferedImage getUniqueEarthquakeCrackFrame(int instanceSeed, long timeMs, boolean waterBiome) {
        SpiderFissureField field;
        synchronized (UNIQUE_EARTHQUAKE_FISSURES) {
            field = UNIQUE_EARTHQUAKE_FISSURES.get(instanceSeed);
            if (field == null) {
                field = new SpiderFissureField(128, 64, instanceSeed ^ SESSION_SEED, 6, 3, false);
                UNIQUE_EARTHQUAKE_FISSURES.put(instanceSeed, field);
            }
        }
        return field.renderToTime(timeMs, waterBiome);
    }

    public static BufferedImage getUniqueVolcanoFissureFrame(int instanceSeed, long timeMs) {
        SpiderFissureField field;
        synchronized (UNIQUE_VOLCANO_FISSURES) {
            field = UNIQUE_VOLCANO_FISSURES.get(instanceSeed);
            if (field == null) {
                field = new SpiderFissureField(128, 128, instanceSeed ^ SESSION_SEED, 7, 3, true);
                UNIQUE_VOLCANO_FISSURES.put(instanceSeed, field);
            }
        }
        return field.renderToTime(timeMs, false);
    }

    public static BufferedImage getUniqueMeteorCraterSprite(int instanceSeed) {
        synchronized (UNIQUE_METEOR_CRATERS) {
            BufferedImage cached = UNIQUE_METEOR_CRATERS.get(instanceSeed);
            if (cached != null) {
                return cached;
            }
            BufferedImage built = buildMeteorCrater(instanceSeed ^ SESSION_SEED);
            UNIQUE_METEOR_CRATERS.put(instanceSeed, built);
            return built;
        }
    }

    public static BufferedImage getGrowingIceCollapseTile(int tileCol, int tileRow, int tileSize, int disasterSeed, double progress) {
        int clampedSize = Math.max(64, tileSize);
        TileKey key = new TileKey(disasterSeed ^ SESSION_SEED, tileCol, tileRow, clampedSize);
        GrowingIceCollapseTile tile;
        synchronized (GROWING_ICE_COLLAPSE_TILES) {
            tile = GROWING_ICE_COLLAPSE_TILES.get(key);
            if (tile == null) {
                tile = new GrowingIceCollapseTile(tileCol, tileRow, clampedSize, disasterSeed ^ SESSION_SEED);
                GROWING_ICE_COLLAPSE_TILES.put(key, tile);
            }
        }
        return tile.renderProgress(progress);
    }

    public static BufferedImage getGrowingOceanFreezeTile(int tileCol, int tileRow, int tileSize, int disasterSeed, double progress) {
        int clampedSize = Math.max(64, tileSize);
        TileKey key = new TileKey(disasterSeed ^ SESSION_SEED, tileCol, tileRow, clampedSize);
        GrowingOceanFreezeTile tile;
        synchronized (GROWING_OCEAN_FREEZE_TILES) {
            tile = GROWING_OCEAN_FREEZE_TILES.get(key);
            if (tile == null) {
                tile = new GrowingOceanFreezeTile(tileCol, tileRow, clampedSize, disasterSeed ^ SESSION_SEED);
                GROWING_OCEAN_FREEZE_TILES.put(key, tile);
            }
        }
        return tile.renderProgress(progress);
    }

    public static BufferedImage getWildfireFrame(int batchIndex, long timeMs, int windDir) {
        int idx = Math.floorMod(batchIndex, WILDFIRE_BATCH_COUNT);
        CellularFirePatch patch = WILDFIRE_PATCHES[idx];
        patch.updateToTime(timeMs, windDir, FIRE_STEP_MS);
        return patch.getImage();
    }

    public static BufferedImage getVolcanoPlumeFrame(int batchIndex, long timeMs, int windDir) {
        int idx = Math.floorMod(batchIndex, VOLCANO_BATCH_COUNT);
        CellularFirePatch patch = VOLCANO_PLUMES[idx];
        patch.updateToTime(timeMs, windDir, VOLCANO_STEP_MS);
        return patch.getImage();
    }

    public static BufferedImage getMeteorPlumeFrame(long timeMs, int windDir) {
        return getMeteorPlumeFrame(0, timeMs, windDir);
    }

    public static BufferedImage getMeteorPlumeFrame(int variant, long timeMs, int windDir) {
        int idx = Math.floorMod(variant, METEOR_PLUME_COUNT);
        CellularFirePatch plume = METEOR_PLUMES[idx];
        plume.updateToTime(timeMs, windDir, VOLCANO_STEP_MS);
        return plume.getImage();
    }

    public static BufferedImage getMeteorSmallFireFrame(int batchIndex, long timeMs, int windDir) {
        int idx = Math.floorMod(batchIndex, METEOR_SMALL_FIRE_COUNT);
        CellularFirePatch patch = METEOR_SMALL_FIRES[idx];
        patch.updateToTime(timeMs, windDir, FIRE_STEP_MS);
        return patch.getImage();
    }

    public static BufferedImage getEarthquakeCrackSprite(int variant) {
        return getEarthquakeCrackFrame(variant, 10000L, false);
    }

    public static BufferedImage getEarthquakeCrackFrame(int variant, long timeMs, boolean waterBiome) {
        SpiderFissureField field = EARTHQUAKE_FISSURES[Math.floorMod(variant, EARTHQUAKE_FISSURES.length)];
        return field.renderToTime(timeMs, waterBiome);
    }

    public static BufferedImage getVolcanoFissureSprite() {
        return getVolcanoFissureFrame(0, 10000L);
    }

    public static BufferedImage getVolcanoFissureFrame(int variant, long timeMs) {
        SpiderFissureField field = VOLCANO_FISSURES[Math.floorMod(variant, VOLCANO_FISSURES.length)];
        return field.renderToTime(timeMs, false);
    }

    public static BufferedImage getMeteorCraterSprite() {
        return getMeteorCraterSprite(0);
    }

    public static BufferedImage getMeteorCraterSprite(int variant) {
        return METEOR_CRATERS[Math.floorMod(variant, METEOR_CRATERS.length)];
    }

    public static BufferedImage getIceCollapseSprite(int variant) {
        return ICE_COLLAPSE_DECALS[Math.floorMod(variant, ICE_COLLAPSE_DECALS.length)];
    }

    public static BufferedImage getOceanFreezeSprite(int variant) {
        return OCEAN_FREEZE_DECALS[Math.floorMod(variant, OCEAN_FREEZE_DECALS.length)];
    }

    public static BufferedImage getCloudShadowSprite(int variant) {
        return CLOUD_SHADOW_SPRITES[Math.floorMod(variant, CLOUD_SHADOW_SPRITES.length)];
    }

    public static BufferedImage getFogBankSprite(int variant) {
        return FOG_BANK_SPRITES[Math.floorMod(variant, FOG_BANK_SPRITES.length)];
    }

    public static BufferedImage getPyroFogBankSprite(int variant) {
        return PYRO_FOG_BANK_SPRITES[Math.floorMod(variant, PYRO_FOG_BANK_SPRITES.length)];
    }

    public static BufferedImage getFrogSprite(int frame) {
        return FROG_SPRITES[Math.floorMod(frame, FROG_SPRITES.length)];
    }

    public static synchronized BufferedImage getTsunamiWaveFrame(long timeMs) {
        long tick = Math.max(0L, timeMs) / 85L;
        if (tick != lastTsunamiTick) {
            lastTsunamiTick = tick;
            renderTsunamiPixels((int) tick);
            TSUNAMI_BUFFER.setRGB(0, 0, TSUNAMI_SIZE, TSUNAMI_SIZE, TSUNAMI_PIXELS, 0, TSUNAMI_SIZE);
        }
        return TSUNAMI_BUFFER;
    }

    public static synchronized BufferedImage getLavaWaveFrame(long timeMs) {
        long tick = Math.max(0L, timeMs) / 105L;
        if (tick != lastLavaWaveTick) {
            lastLavaWaveTick = tick;
            renderLavaWavePixels((int) tick);
            LAVA_WAVE_BUFFER.setRGB(0, 0, LAVA_WAVE_SIZE, LAVA_WAVE_SIZE, LAVA_WAVE_PIXELS, 0, LAVA_WAVE_SIZE);
        }
        return LAVA_WAVE_BUFFER;
    }

    public static BufferedImage getTornadoFrame(long timeMs) {
        return getTornadoFrame(0, timeMs);
    }

    public static BufferedImage getTornadoFrame(int variant, long timeMs) {
        CellularTornadoVortex vortex = TORNADO_VORTICES[Math.floorMod(variant, TORNADO_VORTICES.length)];
        vortex.updateToTime(timeMs, 65L);
        return vortex.getImage();
    }

    private static double areaScale(int w, int h) {
        return Math.max(0.65, Math.min(32.0, (w * (double) h) / (640.0 * 480.0)));
    }

    public static void renderPixelRain(Graphics2D g, int w, int h, long timeMs, Weather weather, int windDir) {
        if (g == null || w <= 0 || h <= 0) {
            return;
        }
        Rectangle clip = g.getClipBounds();
        int minX = clip != null ? Math.max(0, clip.x - 40) : 0;
        int minY = clip != null ? Math.max(0, clip.y - 40) : 0;
        int maxX = clip != null ? Math.min(w, clip.x + clip.width + 40) : w;
        int maxY = clip != null ? Math.min(h, clip.y + clip.height + 40) : h;
        if (maxX <= minX || maxY <= minY) {
            return;
        }

        boolean heavy = weather == GameConstants.WEATHER_HEAVY_RAIN || weather == GameConstants.WEATHER_THUNDER;
        boolean acid = weather == GameConstants.WEATHER_ACID_RAIN;
        boolean blood = weather == GameConstants.WEATHER_BLOOD;

        int count = (int) Math.round((heavy ? 240 : 145) * areaScale(w, h));
        int dropLen = heavy ? 17 : 12;
        int clampedWind = Math.max(-2, Math.min(2, windDir));
        int tiltX = clampedWind * (heavy ? 3 : 2);
        double speed = heavy ? 1.45 : 1.0;

        Color dropColor = acid
                ? ACID_RAIN_COLOR
                : (blood ? BLOOD_RAIN_COLOR : (heavy ? RAIN_HEAVY_COLOR : RAIN_NORMAL_COLOR));
        Color splashColor = acid
                ? ACID_SPLASH_COLOR
                : (blood ? BLOOD_SPLASH_COLOR : RAIN_SPLASH_COLOR);

        for (int i = 0; i < count; i++) {
            int hash = hashInt(i * 7919 + 17 + SESSION_SEED);
            int seedX = Math.floorMod(hash, w);
            int seedY = Math.floorMod(hash >>> 10, h);
            int fallRate = 18 + (i % 13);
            double progress = (seedY + timeMs * 0.055 * speed * fallRate) % (h + dropLen);
            int y0 = (int) Math.round(progress);
            int x0 = Math.floorMod((int) Math.round(seedX + (progress / Math.max(1.0, h)) * tiltX * 22.0), w);
            int len = dropLen + (i & 3);
            if (x0 >= minX && x0 <= maxX && y0 >= minY && y0 <= maxY) {
                g.setColor(dropColor);
                if (tiltX == 0) {
                    g.fillRect(x0, y0, 1, len);
                } else {
                    drawPixelLine(g, x0, y0, x0 + tiltX, y0 + len);
                }
            }

            if ((i & 1) == 0) {
                int pRate = 12 + (i % 9);
                double pY = (Math.floorMod(hash >>> 14, h) + timeMs * 0.045 * speed * pRate) % h;
                int py = (int) Math.round(pY);
                int px = Math.floorMod((int) Math.round(Math.floorMod(hash >>> 5, w) + (pY / Math.max(1.0, h)) * tiltX * 18.0), w);
                if (px >= minX && px <= maxX && py >= minY && py <= maxY) {
                    g.setColor(splashColor);
                    g.fillRect(px, py, 1, (i % 4 == 0) ? 2 : 1);
                }
            }

            if ((i & 3) == 0) {
                int impactTick = (int) ((timeMs / 95L + i * 7L) % 6L);
                if (impactTick < 3) {
                    int sx = Math.floorMod(hash >>> 4, w);
                    int sy = Math.floorMod(hash >>> 15, h);
                    if (sx >= minX && sx <= maxX && sy >= minY && sy <= maxY) {
                        g.setColor(splashColor);
                        int r = impactTick + 1;
                        g.fillRect(sx - r, sy, 1, 1);
                        g.fillRect(sx + r, sy, 1, 1);
                        if (acid || impactTick == 0) {
                            g.fillRect(sx, sy - r, 1, 1);
                        }
                    }
                }
            }
        }

        if (weather == GameConstants.WEATHER_THUNDER) {
            long beat = Math.max(0L, timeMs) / 100L;
            long window = beat / 16L;
            int triggerSlot = Math.floorMod(hashInt((int) window * 3571 + 19 + SESSION_SEED), 16);
            long slotInWindow = beat % 16L;
            if (timeMs == 0L
                    || slotInWindow == triggerSlot
                    || slotInWindow == (triggerSlot + 1) % 16
                    || slotInWindow == (triggerSlot + 2) % 16) {
                g.setColor(THUNDER_FLASH_COLOR);
                if (clip != null) {
                    g.fillRect(clip.x, clip.y, clip.width, clip.height);
                } else {
                    g.fillRect(0, 0, w, h);
                }
                int sectorsX = Math.max(1, (w + 699) / 700);
                int sectorsY = Math.max(1, (h + 599) / 600);
                int cellW = Math.max(1, w / sectorsX);
                int cellH = Math.max(1, h / sectorsY);
                for (int sy = 0; sy < sectorsY; sy++) {
                    for (int sx = 0; sx < sectorsX; sx++) {
                        int boltSeed = hashInt((int) window * 997 + sx * 131 + sy * 409 + SESSION_SEED);
                        int bx0 = sx * cellW + cellW / 6 + Math.floorMod(boltSeed, Math.max(1, (cellW * 2) / 3));
                        int by0 = sy * cellH + Math.floorMod(boltSeed >>> 10, Math.max(1, cellH / 4));
                        int bx1 = Math.max(8, Math.min(w - 8, bx0 + clampedWind * 24 + (Math.floorMod(boltSeed >>> 8, 81) - 40)));
                        int boltLen = Math.min(h - by0 - 4, Math.max(60, (cellH * (68 + Math.floorMod(boltSeed >>> 16, 26))) / 100));
                        int by1 = by0 + boltLen;
                        if (Math.max(bx0, bx1) + 64 < minX || Math.min(bx0, bx1) - 64 > maxX || by1 < minY || by0 > maxY) {
                            continue;
                        }
                        drawFractalLightning(g, bx0, by0, bx1, by1, Math.max(18, cellW / 20), 4, boltSeed, true);
                        int midX = (bx0 + bx1) / 2;
                        int midY = (by0 + by1) / 2;
                        drawFractalLightning(g, midX, midY, midX + clampedWind * 24 + 28, Math.min(h - 6, midY + boltLen / 2), Math.max(12, cellW / 32), 3, boltSeed ^ 0x4A71, false);
                        drawFractalLightning(g, midX, midY + 12, midX - 32, Math.min(h - 6, midY + boltLen / 3), Math.max(10, cellW / 38), 3, boltSeed ^ 0x9E37, false);
                    }
                }
            }
        }
    }

    public static void renderPixelSnow(Graphics2D g, int w, int h, long timeMs, boolean heavy, int windDir) {
        if (g == null || w <= 0 || h <= 0) {
            return;
        }
        Rectangle clip = g.getClipBounds();
        int minX = clip != null ? Math.max(0, clip.x - 16) : 0;
        int minY = clip != null ? Math.max(0, clip.y - 16) : 0;
        int maxX = clip != null ? Math.min(w, clip.x + clip.width + 16) : w;
        int maxY = clip != null ? Math.min(h, clip.y + clip.height + 16) : h;
        if (maxX <= minX || maxY <= minY) {
            return;
        }

        int count = (int) Math.round((heavy ? 230 : 145) * areaScale(w, h));
        int clampedWind = Math.max(-2, Math.min(2, windDir));
        Color nearColor = heavy ? SNOW_HEAVY_COLOR : SNOW_LIGHT_COLOR;

        for (int i = 0; i < count; i++) {
            int hash = hashInt(i * 6133 + 91 + SESSION_SEED);
            int seedX = Math.floorMod(hash, w);
            int seedY = Math.floorMod(hash >>> 9, h);
            int layer = i % 3;
            double fallRate = 4.5 + layer * 2.5 + (i % 5);
            int y = (int) Math.round((seedY + timeMs * 0.011 * fallRate) % (h + 4));
            if (y < minY || y > maxY) {
                continue;
            }
            double windSlide = clampedWind * timeMs * (0.008 + layer * 0.004);
            double sway = Math.sin(timeMs * 0.0025 + i) * (4.0 + layer * 2.0);
            int x = Math.floorMod((int) Math.round(seedX + windSlide + sway), w);
            if (x < minX || x > maxX) {
                continue;
            }

            if (layer == 0) {
                g.setColor(SNOW_FAR_COLOR);
                g.fillRect(x, y, 1, 1);
            } else if (layer == 1) {
                g.setColor(nearColor);
                g.fillRect(x, y, 2, 2);
            } else {
                g.setColor(nearColor);
                g.fillRect(x - 1, y, 3, 1);
                g.fillRect(x, y - 1, 1, 3);
            }
        }
    }

    public static void renderPixelSand(Graphics2D g, int w, int h, long timeMs, int windDir) {
        if (g == null || w <= 0 || h <= 0) {
            return;
        }
        Rectangle clip = g.getClipBounds();
        int minX = clip != null ? Math.max(0, clip.x - 48) : 0;
        int minY = clip != null ? Math.max(0, clip.y - 24) : 0;
        int maxX = clip != null ? Math.min(w, clip.x + clip.width + 48) : w;
        int maxY = clip != null ? Math.min(h, clip.y + clip.height + 24) : h;
        if (maxX <= minX || maxY <= minY) {
            return;
        }

        g.setColor(SAND_HAZE_COLOR);
        if (clip != null) {
            g.fillRect(clip.x, clip.y, clip.width, clip.height);
        } else {
            g.fillRect(0, 0, w, h);
        }

        int dir = windDir < 0 ? -1 : 1;
        double scale = areaScale(w, h);
        int streakCount = (int) Math.round(145 * scale);
        for (int i = 0; i < streakCount; i++) {
            int hash = hashInt(i * 5381 + 43 + SESSION_SEED);
            int seedX = Math.floorMod(hash, w);
            int seedY = Math.floorMod(hash >>> 11, h);
            int length = 18 + (i % 24);
            int span = w + length * 2;
            double travel = timeMs * (0.14 + (i % 9) * 0.016);
            double rawX = dir > 0
                    ? ((seedX + travel) % span) - length
                    : span - ((seedX + travel) % span) - length;
            int x0 = (int) Math.round(rawX);
            int y0 = Math.floorMod((int) Math.round(seedY + Math.sin(timeMs * 0.004 + i) * 5.0), h);
            if (x0 < minX || x0 > maxX || y0 < minY || y0 > maxY) {
                continue;
            }
            g.setColor((i % 4 == 0) ? SAND_HIGHLIGHT_COLOR : SAND_STREAK_COLOR);
            drawPixelLine(g, x0, y0, x0 + dir * length, y0 + 2);
        }

        g.setColor(SAND_GRIT_COLOR);
        int gritCount = (int) Math.round(135 * scale);
        for (int i = 0; i < gritCount; i++) {
            int hash = hashInt(i * 8191 + 7 + SESSION_SEED);
            int seedX = Math.floorMod(hash, w);
            int seedY = Math.floorMod(hash >>> 12, h);
            int gx = Math.floorMod((int) Math.round(seedX + dir * timeMs * (0.18 + (i % 5) * 0.02)), w);
            int gy = Math.floorMod((int) Math.round(seedY + Math.cos(timeMs * 0.005 + i) * 4.0), h);
            if (gx >= minX && gx <= maxX && gy >= minY && gy <= maxY) {
                g.fillRect(gx, gy, (i & 1) == 0 ? 2 : 1, 1);
            }
        }
    }

    public static void renderPixelFrogs(Graphics2D g, int w, int h, long timeMs, int windDir) {
        if (g == null || w <= 0 || h <= 0) {
            return;
        }
        Rectangle clip = g.getClipBounds();
        int minX = clip != null ? Math.max(0, clip.x - 24) : 0;
        int minY = clip != null ? Math.max(0, clip.y - 24) : 0;
        int maxX = clip != null ? Math.min(w, clip.x + clip.width + 24) : w;
        int maxY = clip != null ? Math.min(h, clip.y + clip.height + 24) : h;
        if (maxX <= minX || maxY <= minY) {
            return;
        }

        g.setColor(FROG_RAIN_COLOR);
        int clampedWind = Math.max(-2, Math.min(2, windDir));
        int tiltX = clampedWind * 2;
        double scale = areaScale(w, h);
        int dropCount = (int) Math.round(90 * scale);
        for (int i = 0; i < dropCount; i++) {
            int hash = hashInt(i * 4219 + 31 + SESSION_SEED);
            int seedX = Math.floorMod(hash, w);
            int seedY = Math.floorMod(hash >>> 9, h);
            double progress = (seedY + timeMs * 0.048 * (16 + (i % 10))) % (h + 12);
            int y0 = (int) Math.round(progress);
            int x0 = Math.floorMod((int) Math.round(seedX + (progress / Math.max(1.0, h)) * tiltX * 20.0), w);
            if (x0 < minX || x0 > maxX || y0 < minY || y0 > maxY) {
                continue;
            }
            if (tiltX == 0) {
                g.fillRect(x0, y0, 1, 10);
            } else {
                drawPixelLine(g, x0, y0, x0 + tiltX, y0 + 10);
            }
        }

        int frogCount = (int) Math.round(28 * scale);
        for (int i = 0; i < frogCount; i++) {
            int hash = hashInt(i * 7573 + 53 + SESSION_SEED);
            int seedX = Math.floorMod(hash, w);
            int seedY = Math.floorMod(hash >>> 10, h);
            double fallRate = 10.0 + (i % 7);
            int fy = (int) Math.round((seedY + timeMs * 0.025 * fallRate) % (h + 12)) - 10;
            int fx = Math.floorMod((int) Math.round(seedX + clampedWind * timeMs * 0.012 + Math.sin(timeMs * 0.004 + i * 1.7) * 14.0), w);
            if (fx >= minX && fx <= maxX && fy >= minY && fy <= maxY) {
                int frame = (int) ((timeMs / 220L + i) & 1L);
                g.drawImage(FROG_SPRITES[frame], fx, fy, null);
            }
        }
    }

    public static void renderPixelWind(Graphics2D g, int w, int h, long timeMs, int windDir) {
        if (g == null || w <= 0 || h <= 0) {
            return;
        }
        Rectangle clip = g.getClipBounds();
        int minX = clip != null ? Math.max(0, clip.x - 56) : 0;
        int minY = clip != null ? Math.max(0, clip.y - 24) : 0;
        int maxX = clip != null ? Math.min(w, clip.x + clip.width + 56) : w;
        int maxY = clip != null ? Math.min(h, clip.y + clip.height + 24) : h;
        if (maxX <= minX || maxY <= minY) {
            return;
        }

        int dir = windDir < 0 ? -1 : 1;
        int count = (int) Math.round(58 * areaScale(w, h));

        for (int i = 0; i < count; i++) {
            int hash = hashInt(i * 4591 + 11 + SESSION_SEED);
            int seedX = Math.floorMod(hash, w);
            int seedY = Math.floorMod(hash >>> 10, h);
            int lengthPx = 22 + (i % 26);
            double travel = timeMs * (0.14 + (i % 10) * 0.012);
            int spanW = w + lengthPx;
            double rawX = dir > 0
                    ? ((seedX + travel) % spanW) - lengthPx
                    : spanW - ((seedX + travel) % spanW) - lengthPx;
            int bx = (int) Math.round(rawX);
            int by = Math.floorMod((int) Math.round(seedY + Math.sin(timeMs * 0.004 + i) * 10.0), h);
            if (bx + lengthPx < minX || bx > maxX || by < minY || by > maxY) {
                continue;
            }
            int mid = lengthPx / 2;

            for (int c = 0; c < lengthPx; c++) {
                int distMid = Math.abs(c - mid);
                int offsetY = distMid <= 2 ? -2 : (distMid <= 6 ? -1 : 0);
                int px = bx + c;
                int py = by + offsetY;
                g.setColor(distMid <= 2 ? WIND_CREST_COLOR : WIND_MAIN_COLOR);
                g.fillRect(px, py, 1, 1);
                if (i % 4 == 0 && c == mid) {
                    g.fillRect(px - dir, py - 1, 1, 1);
                    g.fillRect(px - dir * 2, py - 1, 1, 1);
                }
            }
        }
    }

    public static void renderPixelFog(Graphics2D g, int w, int h, long timeMs, int windDir) {
        if (g == null || w <= 0 || h <= 0) {
            return;
        }
        Rectangle clip = g.getClipBounds();
        g.setColor(FOG_VEIL_COLOR);
        if (clip != null) {
            g.fillRect(clip.x, clip.y, clip.width, clip.height);
        } else {
            g.fillRect(0, 0, w, h);
        }
        int bankDir = windDir == 0 ? 1 : (windDir < 0 ? -1 : 1);
        renderTiledBankLayer(g, w, h, timeMs, bankDir, FOG_BANK_SPRITES, 0.022, 0.35);
        renderTiledBankLayer(g, w, h, timeMs + 19000L, bankDir, FOG_BANK_SPRITES, 0.034, 0.25);
    }

    public static void renderPixelDarkClouds(Graphics2D g, int w, int h, long timeMs, int windDir) {
        if (g == null || w <= 0 || h <= 0) {
            return;
        }
        int bankDir = windDir == 0 ? 1 : (windDir < 0 ? -1 : 1);
        renderTiledBankLayer(g, w, h, timeMs, bankDir, PYRO_FOG_BANK_SPRITES, 0.028, 0.45);
        renderTiledBankLayer(g, w, h, timeMs + 14000L, bankDir, PYRO_FOG_BANK_SPRITES, 0.042, 0.35);
    }

    public static void renderPixelPyroclasticFog(Graphics2D g, int w, int h, long timeMs, int windDir) {
        if (g == null || w <= 0 || h <= 0) {
            return;
        }
        renderPixelDarkClouds(g, w, h, timeMs, windDir);
        renderPixelAsh(g, w, h, timeMs, (int) Math.round(90 * areaScale(w, h)), windDir);
        renderPixelEmbers(g, w, h, timeMs, (int) Math.round(45 * areaScale(w, h)), windDir);
    }

    public static void renderPixelAsh(Graphics2D g, int w, int h, long timeMs, int count, int windDir) {
        if (g == null || w <= 0 || h <= 0 || count <= 0) {
            return;
        }
        Rectangle clip = g.getClipBounds();
        int minX = clip != null ? Math.max(0, clip.x - 16) : 0;
        int minY = clip != null ? Math.max(0, clip.y - 16) : 0;
        int maxX = clip != null ? Math.min(w, clip.x + clip.width + 16) : w;
        int maxY = clip != null ? Math.min(h, clip.y + clip.height + 16) : h;
        if (maxX <= minX || maxY <= minY) {
            return;
        }

        int clampedWind = Math.max(-2, Math.min(2, windDir));
        for (int i = 0; i < count; i++) {
            int hash = hashInt(i * 6421 + 29 + SESSION_SEED);
            int seedX = Math.floorMod(hash, w);
            int seedY = Math.floorMod(hash >>> 10, h);
            double xDrift = clampedWind * timeMs * (0.022 + (i % 4) * 0.009) + Math.sin(timeMs * 0.0028 + i * 1.1) * 14.0;
            double yDrift = timeMs * (0.012 + (i % 5) * 0.004) + Math.cos(timeMs * 0.0033 + i) * 7.0;
            int ax = Math.floorMod((int) Math.round(seedX + xDrift), w);
            int ay = Math.floorMod((int) Math.round(seedY + yDrift), h);
            if (ax >= minX && ax <= maxX && ay >= minY && ay <= maxY) {
                int variant = i % 3;
                g.setColor(variant == 0 ? ASH_LIGHT_COLOR : (variant == 1 ? ASH_MID_COLOR : ASH_DARK_COLOR));
                g.fillRect(ax, ay, variant == 0 ? 2 : 1, 1);
            }
        }
    }

    public static void renderPixelHeatWave(Graphics2D g, int w, int h, long timeMs) {
        if (g == null || w <= 0 || h <= 0) {
            return;
        }
        Rectangle clip = g.getClipBounds();
        int minX = clip != null ? Math.max(0, clip.x - 16) : 0;
        int minY = clip != null ? Math.max(0, clip.y - 40) : 0;
        int maxX = clip != null ? Math.min(w, clip.x + clip.width + 16) : w;
        int maxY = clip != null ? Math.min(h, clip.y + clip.height + 40) : h;
        if (maxX <= minX || maxY <= minY) {
            return;
        }

        g.setColor(HEAT_WASH_COLOR);
        if (clip != null) {
            g.fillRect(clip.x, clip.y, clip.width, clip.height);
        } else {
            g.fillRect(0, 0, w, h);
        }

        int count = (int) Math.round(58 * areaScale(w, h));
        for (int i = 0; i < count; i++) {
            int hash = hashInt(i * 4999 + 19 + SESSION_SEED);
            int baseX = Math.floorMod(hash, w);
            int baseY = h - Math.floorMod((int) Math.round((hash >>> 9) + timeMs * 0.045), h + 32);
            if (baseX < minX || baseX > maxX || baseY < minY || baseY - 30 > maxY) {
                continue;
            }
            for (int step = 0; step < 30; step++) {
                int sx = baseX + (int) Math.round(Math.sin(timeMs * 0.007 + i + step * 0.35) * 4.0);
                int sy = baseY - step;
                if (sy >= 0 && sy < h && sx >= 0 && sx < w) {
                    g.setColor((step % 5 == 0) ? HEAT_EDGE_COLOR : HEAT_SHIMMER_COLOR);
                    g.fillRect(sx, sy, 2, 1);
                }
            }
        }
    }

    public static void renderPixelEmbers(Graphics2D g, int w, int h, long timeMs, int count, int windDir) {
        if (g == null || w <= 0 || h <= 0 || count <= 0) {
            return;
        }
        Rectangle clip = g.getClipBounds();
        int minX = clip != null ? Math.max(0, clip.x - 16) : 0;
        int minY = clip != null ? Math.max(0, clip.y - 16) : 0;
        int maxX = clip != null ? Math.min(w, clip.x + clip.width + 16) : w;
        int maxY = clip != null ? Math.min(h, clip.y + clip.height + 16) : h;
        if (maxX <= minX || maxY <= minY) {
            return;
        }

        int clampedWind = Math.max(-2, Math.min(2, windDir));
        for (int i = 0; i < count; i++) {
            int hash = hashInt(i * 5113 + 71 + SESSION_SEED);
            double windDrift = clampedWind * (timeMs * 0.015);
            int ex = Math.floorMod((int) Math.round(Math.floorMod(hash, w) + windDrift + Math.sin(timeMs * 0.004 + i) * 16.0), w);
            int ey = Math.floorMod(h - (int) Math.round(Math.floorMod(hash >>> 10, h) + timeMs * (0.055 + (i % 4) * 0.01)), h);
            if (ex >= minX && ex <= maxX && ey >= minY && ey <= maxY) {
                boolean hot = (i % 3) == 0;
                g.setColor(hot ? EMBER_BRIGHT_COLOR : EMBER_MID_COLOR);
                g.fillRect(ex, ey, hot ? 2 : 1, hot ? 2 : 1);
            }
        }
    }

    public static int scaledParticleCount(int baseCount, int w, int h) {
        return (int) Math.round(baseCount * areaScale(w, h));
    }

    public static final class CellularFirePatch {
        private final int width;
        private final int height;
        private final int baseMinX;
        private final int baseMaxX;
        private final int[] palette;
        private final boolean shortFlame;
        private final double taperFactor;
        private final int decayBias;
        private final int[] baseProfile;
        private final int[] firePixels;
        private final int[] prevFirePixels;
        private final int[] pixels;
        private final BufferedImage image;
        private int rngState;
        private long lastStepTick = -1L;

        private CellularFirePatch(
                int width,
                int height,
                int baseMinX,
                int baseMaxX,
                int seed,
                int[] palette,
                boolean shortFlame,
                double taperFactor,
                int decayBias,
                int[] baseProfile) {
            this.width = Math.max(8, width);
            this.height = Math.max(8, height);
            this.baseMinX = Math.max(0, Math.min(this.width - 1, baseMinX));
            this.baseMaxX = Math.max(this.baseMinX, Math.min(this.width - 1, baseMaxX));
            this.palette = palette;
            this.shortFlame = shortFlame;
            this.taperFactor = taperFactor;
            this.decayBias = decayBias;
            this.baseProfile = baseProfile;
            this.firePixels = new int[this.width * this.height];
            this.prevFirePixels = new int[this.width * this.height];
            this.pixels = new int[this.width * this.height];
            this.image = new BufferedImage(this.width, this.height, BufferedImage.TYPE_INT_ARGB);
            this.rngState = seed != 0 ? seed : 0x6D2B79F5;
            for (int i = 0; i < this.height; i++) {
                step(0);
            }
        }

        public int getWidth() {
            return width;
        }

        public int getHeight() {
            return height;
        }

        public synchronized BufferedImage getImage() {
            return image;
        }

        public synchronized void updateToTime(long timeMs, int windDir, long stepIntervalMs) {
            long tick = Math.max(0L, timeMs) / Math.max(1L, stepIntervalMs);
            if (lastStepTick < 0L) {
                lastStepTick = tick;
                return;
            }
            long delta = tick - lastStepTick;
            if (delta <= 0L) {
                return;
            }
            int steps = (int) Math.min(4L, delta);
            for (int i = 0; i < steps; i++) {
                step(windDir);
            }
            lastStepTick = tick;
        }

        public synchronized void step(int windDir) {
            createFireSource();
            calculateFirePropagation(windDir);
            for (int i = 0; i < firePixels.length; i++) {
                pixels[i] = palette[firePixels[i]];
            }
            image.setRGB(0, 0, width, height, pixels, 0, width);
        }

        private void createFireSource() {
            int bottomOffset = (height - 1) * width;
            double midX = (baseMinX + baseMaxX) * 0.5;
            double halfSpan = Math.max(1.0, (baseMaxX - baseMinX) * 0.5);

            for (int column = 0; column < width; column++) {
                if (column < baseMinX || column > baseMaxX) {
                    firePixels[bottomOffset + column] = 0;
                    continue;
                }
                int baseHeat;
                if (baseProfile != null && column < baseProfile.length) {
                    baseHeat = baseProfile[column];
                } else {
                    double normDist = Math.abs(column - midX) / halfSpan;
                    baseHeat = FIRE_MAX_INTENSITY - (int) Math.round(normDist * normDist * taperFactor);
                }
                int intensity = Math.max(0, Math.min(FIRE_MAX_INTENSITY, baseHeat - (nextRng() % 3)));
                firePixels[bottomOffset + column] = intensity;
            }
        }

        private void calculateFirePropagation(int windDir) {
            int clampedWind = Math.max(-2, Math.min(2, windDir));
            if (clampedWind == 0) {
                System.arraycopy(firePixels, 0, prevFirePixels, 0, firePixels.length);
                Arrays.fill(firePixels, 0, (height - 1) * width, 0);
                for (int row = 0; row < height - 1; row++) {
                    for (int column = 0; column < width; column++) {
                        int belowIntensity = prevFirePixels[column + width * (row + 1)];
                        if (belowIntensity <= 0) {
                            continue;
                        }
                        int decay = (nextRng() % 3) + decayBias + (shortFlame ? (nextRng() & 1) : 0);
                        int newIntensity = Math.max(0, belowIntensity - decay);
                        int dstCol = column + (nextRng() % 3) - 1;
                        if (dstCol >= 0 && dstCol < width) {
                            int dstIdx = dstCol + width * row;
                            if (newIntensity > firePixels[dstIdx]) {
                                firePixels[dstIdx] = newIntensity;
                            }
                        }
                    }
                }
            } else if (clampedWind > 0) {
                for (int column = width - 1; column >= 0; column--) {
                    for (int row = 0; row < height - 1; row++) {
                        updateFireIntensityPerPixel(column, row, clampedWind);
                    }
                }
            } else {
                for (int column = 0; column < width; column++) {
                    for (int row = 0; row < height - 1; row++) {
                        updateFireIntensityPerPixel(column, row, clampedWind);
                    }
                }
            }
        }

        private void updateFireIntensityPerPixel(int column, int row, int windDir) {
            int currentPixelIndex = column + width * row;
            int belowPixelIndex = currentPixelIndex + width;
            if (belowPixelIndex >= width * height) {
                return;
            }
            int belowFireIntensity = firePixels[belowPixelIndex];
            if (belowFireIntensity <= 0) {
                firePixels[currentPixelIndex] = 0;
                return;
            }

            int decay = (nextRng() % 3) + decayBias + (shortFlame ? (nextRng() & 1) : 0);
            int newFireIntensity = Math.max(0, belowFireIntensity - decay);

            int shift;
            if (windDir <= -2) {
                shift = -decay;
            } else if (windDir == -1) {
                shift = (decay > 0 && (nextRng() & 1) == 0) ? -1 : 0;
            } else if (windDir == 1) {
                shift = (decay > 0 && (nextRng() & 1) == 0) ? 1 : 0;
            } else {
                shift = decay;
            }

            int dstCol = column + shift;
            if (dstCol >= 0 && dstCol < width) {
                firePixels[dstCol + width * row] = newFireIntensity;
            }
            if (shift < 0 && (column + 1 >= width || firePixels[(column + 1) + width * (row + 1)] <= 0)) {
                firePixels[currentPixelIndex] = 0;
            } else if (shift > 0 && (column - 1 < 0 || firePixels[(column - 1) + width * (row + 1)] <= 0)) {
                firePixels[currentPixelIndex] = 0;
            }
        }

        public synchronized int getAverageHeatInRowRange(int minRowInclusive, int maxRowExclusive) {
            int start = Math.max(0, minRowInclusive);
            int end = Math.min(height, maxRowExclusive);
            if (start >= end) {
                return 0;
            }
            int sum = 0;
            int count = (end - start) * width;
            for (int y = start; y < end; y++) {
                int row = y * width;
                for (int x = 0; x < width; x++) {
                    sum += firePixels[row + x];
                }
            }
            return count > 0 ? sum / count : 0;
        }

        public synchronized double getWeightedCenterXInRowRange(int minRowInclusive, int maxRowExclusive) {
            int start = Math.max(0, minRowInclusive);
            int end = Math.min(height, maxRowExclusive);
            double weightedSum = 0.0;
            double totalWeight = 0.0;
            for (int y = start; y < end; y++) {
                int row = y * width;
                for (int x = 0; x < width; x++) {
                    int val = firePixels[row + x];
                    if (val > 0) {
                        weightedSum += x * (double) val;
                        totalWeight += val;
                    }
                }
            }
            return totalWeight > 0.0 ? weightedSum / totalWeight : (width - 1) * 0.5;
        }

        private int nextRng() {
            int x = rngState;
            x ^= x << 13;
            x ^= x >>> 17;
            x ^= x << 5;
            rngState = x != 0 ? x : 0x6D2B79F5;
            return x & 0x7FFFFFFF;
        }
    }

    private static final class CellularTornadoVortex {
        private final int width;
        private final int height;
        private final int[] cells;
        private final int[] prevCells;
        private final int[] pixels;
        private final BufferedImage image;
        private final double swayFreq;
        private final double swayAmp;
        private final double coneExponent;
        private final double phaseOffset;
        private int rngState;
        private long lastTick = -1L;

        private CellularTornadoVortex(int width, int height, int seed) {
            this.width = width;
            this.height = height;
            this.cells = new int[width * height];
            this.prevCells = new int[width * height];
            this.pixels = new int[width * height];
            this.image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            this.rngState = seed != 0 ? seed : 0x7A2E91C3;
            this.swayFreq = 3.6 + (Math.floorMod(this.rngState, 100) / 100.0) * 1.4;
            this.swayAmp = 6.0 + (Math.floorMod(this.rngState >>> 7, 100) / 100.0) * 4.0;
            this.coneExponent = 1.25 + (Math.floorMod(this.rngState >>> 14, 100) / 100.0) * 0.25;
            this.phaseOffset = Math.floorMod(this.rngState >>> 21, 628) / 100.0;
            for (int i = 0; i < height; i++) {
                step(i);
            }
        }

        private synchronized BufferedImage getImage() {
            return image;
        }

        private synchronized void updateToTime(long timeMs, long stepMs) {
            long tick = Math.max(0L, timeMs) / Math.max(1L, stepMs);
            if (tick == lastTick) {
                return;
            }
            long delta = lastTick < 0L ? 1L : Math.min(4L, tick - lastTick);
            for (long i = 0; i < delta; i++) {
                step((int) (tick - delta + 1L + i));
            }
            lastTick = tick;
        }

        private void step(int tick) {
            System.arraycopy(cells, 0, prevCells, 0, cells.length);
            Arrays.fill(cells, 0);

            int halfWBase = width / 2;
            double baseHalf = Math.max(5.0, width * 0.033);
            double maxConeHalf = width * 0.40;
            double swayReach = width * 0.075;
            for (int y = height - 1; y >= 4; y--) {
                double normY = y / (double) (height - 1);
                double coneT = 1.0 - normY;
                double centerX = halfWBase + Math.sin(normY * swayFreq - tick * 0.20 + phaseOffset) * (swayAmp + coneT * swayReach);
                double halfSpan = baseHalf + Math.pow(coneT, coneExponent) * maxConeHalf;

                if (y >= height - 16) {
                    int minX = Math.max(0, (int) Math.floor(centerX - halfSpan));
                    int maxX = Math.min(width - 1, (int) Math.ceil(centerX + halfSpan));
                    for (int x = minX; x <= maxX; x++) {
                        int val = 28 + (nextRng() % 9);
                        prevCells[y * width + x] = Math.max(prevCells[y * width + x], val);
                    }
                } else if (y >= 6) {
                    double ribPhase = normY * 11.0 + tick * 0.32 + phaseOffset;
                    for (int p = 0; p < 10; p++) {
                        double frac = ((p - 4.5) / 5.0) * 0.82 + Math.sin(ribPhase + p * 0.7) * 0.14;
                        int sx = (int) Math.round(centerX + halfSpan * frac);
                        int val = 24 + (nextRng() % 13);
                        for (int ox = 0; ox <= 1; ox++) {
                            int px = sx + ox;
                            if (px >= 1 && px < width - 1) {
                                prevCells[y * width + px] = Math.max(prevCells[y * width + px], val);
                                prevCells[(y - 1) * width + px] = Math.max(prevCells[(y - 1) * width + px], val - 2);
                            }
                        }
                    }
                }

                for (int x = 0; x < width; x++) {
                    int density = prevCells[y * width + x];
                    if (density <= 0) {
                        continue;
                    }
                    double dx = x - centerX;
                    double normDist = Math.abs(dx) / Math.max(1.0, halfSpan);
                    int decay;
                    if (normDist <= 0.80) {
                        decay = (nextRng() % 5 == 0) ? 1 : 0;
                    } else if (normDist <= 1.05) {
                        decay = 1 + (nextRng() & 1);
                    } else {
                        decay = 3 + (nextRng() % 4);
                    }
                    int nextVal = Math.max(0, density - decay);
                    if (nextVal <= 0) {
                        continue;
                    }

                    double swirlPhase = normY * 9.0 + tick * 0.34 + phaseOffset;
                    int swirlDx = (int) Math.round(Math.cos(swirlPhase) * (2.2 + coneT * 3.8)) + ((nextRng() % 3) - 1);
                    int pullIn = (normDist > 0.86) ? (dx > 0 ? -1 : 1) : 0;
                    int dstX = x + swirlDx + pullIn;
                    int dstY = y - 1 - ((nextRng() & 3) == 0 ? 1 : 0);
                    if (dstX >= 0 && dstX < width && dstY >= 0 && dstY < height) {
                        int idx = dstY * width + dstX;
                        if (nextVal > cells[idx]) {
                            cells[idx] = nextVal;
                        }
                        int trailX = dstX + (swirlDx >= 0 ? -1 : 1);
                        if (trailX >= 0 && trailX < width) {
                            int tidx = dstY * width + trailX;
                            if (nextVal - 2 > cells[tidx]) {
                                cells[tidx] = nextVal - 2;
                            }
                        }
                    }
                }
            }

            for (int i = 0; i < cells.length; i++) {
                pixels[i] = TORNADO_PALETTE[cells[i]];
            }

            int debrisColor = argb(AssetStyles.COLOR_DARK_ORANGE, 232);
            int dustColor = argb(AssetStyles.COLOR_MEDIUM_ORANGE, 218);
            int baseCenter = halfWBase + (int) Math.round(Math.sin(swayFreq - tick * 0.20 + phaseOffset) * swayAmp);
            for (int i = 0; i < 60; i++) {
                double ang = tick * 0.36 + i * (Math.PI * 2.0 / 60.0);
                int rx = baseCenter + (int) Math.round(Math.cos(ang) * (8 + (i % 8) * 5));
                int ry = height - 10 + (int) Math.round(Math.sin(ang) * 5.0) - (i % 7);
                if (rx >= 0 && rx < width - 1 && ry >= 0 && ry < height - 1) {
                    int c = (i & 1) == 0 ? debrisColor : dustColor;
                    pixels[ry * width + rx] = c;
                    if (i % 2 == 0) {
                        pixels[ry * width + rx + 1] = c;
                        pixels[(ry + 1) * width + rx] = c;
                    }
                }
            }

            image.setRGB(0, 0, width, height, pixels, 0, width);
        }

        private int nextRng() {
            int x = rngState;
            x ^= x << 13;
            x ^= x >>> 17;
            x ^= x << 5;
            rngState = x != 0 ? x : 0x7A2E91C3;
            return x & 0x7FFFFFFF;
        }
    }

    private static final class SpiderFissureField {
        private final int width;
        private final int height;
        private final int[] distMap;
        private final byte[] roleMap;
        private final int baseBranchCount;
        private final int maxDepth;
        private final boolean lavaFilled;
        private final int[] pixels;
        private final BufferedImage image;
        private int maxDist;
        private double jitterScale = 0.44;
        private int forkMask = 15;
        private long lastTick = -1L;
        private long lastCycleIndex = -1L;
        private boolean lastWaterMode = false;

        private SpiderFissureField(int width, int height, int seed, int branchCount, int maxDepth, boolean lavaFilled) {
            this.width = width;
            this.height = height;
            this.distMap = new int[width * height];
            this.roleMap = new byte[width * height];
            this.baseBranchCount = branchCount;
            this.maxDepth = maxDepth;
            this.lavaFilled = lavaFilled;
            this.pixels = new int[width * height];
            this.image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            regenerate(seed);
            renderToTime(10000L, false);
        }

        private void regenerate(int seed) {
            Arrays.fill(this.distMap, Integer.MAX_VALUE);
            Arrays.fill(this.roleMap, (byte) 0);
            int rng = seed != 0 ? seed : 0x1147A3C1;
            this.jitterScale = 0.36 + (Math.floorMod(rng >>> 5, 16) * 0.012);
            this.forkMask = (Math.floorMod(rng >>> 9, 2) == 0) ? 15 : 11;
            int branchCount = Math.max(4, baseBranchCount + (Math.floorMod(rng, 5) - 2));
            int cx = width / 2 + (Math.floorMod(rng >>> 3, 17) - 8);
            int cy = height / 2 + (Math.floorMod(rng >>> 7, 13) - 6);
            int maxObserved = 1;
            for (int b = 0; b < branchCount; b++) {
                rng = stepSeed(rng);
                double baseAngle = (b * Math.PI * 2.0 / branchCount) + (((rng & 255) / 255.0) - 0.5) * 0.65;
                int legLen = (Math.min(width, height) / 2) - 4 + Math.floorMod(rng >>> 8, Math.max(8, (width - height) / 3 + 14));
                int reached = growSpiderBranch(cx, cy, baseAngle, legLen, 0, maxDepth, rng);
                if (reached > maxObserved) {
                    maxObserved = reached;
                }
            }
            this.maxDist = Math.max(12, maxObserved);
            this.lastTick = -1L;
        }

        private int growSpiderBranch(int startX, int startY, double angle, int length, int startDist, int depthLeft, int seed) {
            int rng = seed;
            double px = startX;
            double py = startY;
            double curAngle = angle;
            int maxDistLocal = startDist;

            for (int step = 0; step < length; step++) {
                rng = stepSeed(rng);
                curAngle += (((rng & 127) / 127.0) - 0.5) * jitterScale;
                px += Math.cos(curAngle);
                py += Math.sin(curAngle);
                int ix = (int) Math.round(px);
                int iy = (int) Math.round(py);
                if (ix < 2 || ix >= width - 2 || iy < 2 || iy >= height - 2) {
                    break;
                }
                int dist = startDist + step;
                if (dist > maxDistLocal) {
                    maxDistLocal = dist;
                }

                stampCell(ix, iy, dist, (byte) 3);
                stampCell(ix + 1, iy, dist + 1, (byte) 2);
                stampCell(ix - 1, iy, dist + 1, (byte) 2);
                stampCell(ix, iy + 1, dist + 1, (byte) 2);
                stampCell(ix, iy - 1, dist + 1, (byte) 2);
                if (depthLeft >= 2) {
                    stampCell(ix + 2, iy, dist + 2, (byte) 1);
                    stampCell(ix - 2, iy, dist + 2, (byte) 1);
                    stampCell(ix, iy + 2, dist + 2, (byte) 1);
                    stampCell(ix, iy - 2, dist + 2, (byte) 1);
                }

                if (depthLeft > 0 && step >= 6 && step < length - 4 && (rng & forkMask) == 0) {
                    double forkSign = ((rng >>> 4) & 1) == 0 ? 1.0 : -1.0;
                    double childAngle = curAngle + forkSign * (0.50 + ((rng >>> 5) & 7) * 0.09);
                    int childLen = Math.max(6, (length - step) * 3 / 4);
                    int subMax = growSpiderBranch(ix, iy, childAngle, childLen, dist, depthLeft - 1, rng ^ 0x9E3779B9);
                    if (subMax > maxDistLocal) {
                        maxDistLocal = subMax;
                    }
                }
            }
            return maxDistLocal;
        }

        private void stampCell(int x, int y, int dist, byte role) {
            if (x < 0 || x >= width || y < 0 || y >= height) {
                return;
            }
            int idx = y * width + x;
            if (dist < distMap[idx]) {
                distMap[idx] = dist;
            }
            if (role > roleMap[idx]) {
                roleMap[idx] = role;
            }
        }

        private synchronized BufferedImage renderToTime(long timeMs, boolean waterBiome) {
            long cycleIndex = Math.max(0L, timeMs) / 12000L;
            if (cycleIndex != lastCycleIndex) {
                if (lastCycleIndex >= 0L) {
                    regenerate(nextRandomSeed());
                }
                lastCycleIndex = cycleIndex;
            }

            long tick = Math.max(0L, timeMs) / 95L;
            if (tick == lastTick && waterBiome == lastWaterMode) {
                return image;
            }
            lastTick = tick;
            lastWaterMode = waterBiome;

            long cycleMs = Math.floorMod(Math.max(0L, timeMs), 12000L);
            double progress = cycleMs >= 7500L
                    ? 1.0
                    : 0.35 + (cycleMs / 7500.0) * 0.65;
            int activeDist = Math.max(1, (int) Math.round(maxDist * progress));

            int coreColor;
            int wallColor;
            int rimColor;
            int tipCrustColor = argb(AssetStyles.COLOR_NEAR_BLACK, 236);
            int tipWallColor = argb(AssetStyles.COLOR_DARK_GRAY, 218);
            int lavaHotColor = argb(AssetStyles.COLOR_LIGHT_YELLOW, 255);
            int lavaMidColor = argb(AssetStyles.COLOR_LIGHT_ORANGE, 248);
            int lavaOuterColor = argb(AssetStyles.COLOR_MEDIUM_RED, 238);
            int lavaDarkColor = argb(AssetStyles.COLOR_DARK_RED, 224);

            if (waterBiome) {
                coreColor = argb(AssetStyles.COLOR_DARK_BLUE, 238);
                wallColor = argb(AssetStyles.COLOR_MEDIUM_BLUE, 222);
                rimColor = argb(AssetStyles.COLOR_LIGHTEST_BLUE, 200);
            } else {
                coreColor = argb(AssetStyles.COLOR_NEAR_BLACK, 236);
                wallColor = argb(AssetStyles.COLOR_DARK_ORANGE, 220);
                rimColor = argb(AssetStyles.COLOR_MEDIUM_ORANGE, 202);
            }

            Arrays.fill(pixels, 0);
            for (int y = 0; y < height; y++) {
                int row = y * width;
                for (int x = 0; x < width; x++) {
                    int idx = row + x;
                    byte role = roleMap[idx];
                    if (role == 0) {
                        continue;
                    }
                    int dist = distMap[idx];
                    if (dist > activeDist) {
                        continue;
                    }

                    if (lavaFilled) {
                        int behindTip = activeDist - dist;
                        if (behindTip <= 5) {
                            pixels[idx] = role >= 3 ? tipCrustColor : tipWallColor;
                        } else if (role == 1) {
                            pixels[idx] = tipCrustColor;
                        } else if (role == 2) {
                            pixels[idx] = behindTip > 14 ? lavaOuterColor : lavaDarkColor;
                        } else {
                            boolean pulse = ((dist + (int) tick) % 7) <= 2;
                            pixels[idx] = (behindTip > 14 && pulse) ? lavaHotColor : lavaMidColor;
                        }
                    } else {
                        if (role >= 3) {
                            pixels[idx] = coreColor;
                        } else if (role == 2) {
                            pixels[idx] = wallColor;
                        } else {
                            pixels[idx] = rimColor;
                        }
                    }
                }
            }

            image.setRGB(0, 0, width, height, pixels, 0, width);
            return image;
        }
    }

    private static SpiderFissureField[] createSpiderFissurePool(
            int count,
            int width,
            int height,
            int baseBranches,
            int maxDepth,
            boolean lavaFilled) {
        SpiderFissureField[] fields = new SpiderFissureField[count];
        for (int i = 0; i < count; i++) {
            fields[i] = new SpiderFissureField(width, height, nextRandomSeed(), baseBranches, maxDepth, lavaFilled);
        }
        return fields;
    }

    private static CellularFirePatch[] createWildfirePatches() {
        CellularFirePatch[] patches = new CellularFirePatch[WILDFIRE_BATCH_COUNT];
        for (int i = 0; i < WILDFIRE_BATCH_COUNT; i++) {
            int seed = nextRandomSeed();
            int margin = 8 + Math.floorMod(seed, 15);
            double taper = 5.0 + (Math.floorMod(seed >>> 6, 46) / 10.0);
            patches[i] = new CellularFirePatch(
                    WILDFIRE_W,
                    WILDFIRE_H,
                    margin,
                    WILDFIRE_W - 1 - margin,
                    seed,
                    FIRE_PALETTE,
                    true,
                    taper,
                    0,
                    null);
        }
        return patches;
    }

    private static CellularFirePatch[] createVolcanoPlumes() {
        CellularFirePatch[] plumes = new CellularFirePatch[VOLCANO_BATCH_COUNT];
        for (int i = 0; i < VOLCANO_BATCH_COUNT; i++) {
            int seed = nextRandomSeed();
            int margin = 18 + Math.floorMod(seed, 11);
            double taper = 6.0 + (Math.floorMod(seed >>> 6, 30) / 10.0);
            plumes[i] = new CellularFirePatch(
                    PLUME_W,
                    PLUME_H,
                    margin,
                    PLUME_W - 1 - margin,
                    seed,
                    SMOKE_FIRE_PALETTE,
                    false,
                    taper,
                    0,
                    null);
        }
        return plumes;
    }

    private static CellularFirePatch[] createMeteorPlumes() {
        CellularFirePatch[] plumes = new CellularFirePatch[METEOR_PLUME_COUNT];
        for (int i = 0; i < METEOR_PLUME_COUNT; i++) {
            int seed = nextRandomSeed();
            int margin = 20 + Math.floorMod(seed, 8);
            double taper = 6.0 + (Math.floorMod(seed >>> 6, 25) / 10.0);
            plumes[i] = new CellularFirePatch(
                    METEOR_PLUME_W,
                    METEOR_PLUME_H,
                    margin,
                    METEOR_PLUME_W - 1 - margin,
                    seed,
                    BLACK_SMOKE_PALETTE,
                    false,
                    taper,
                    0,
                    null);
        }
        return plumes;
    }

    private static CellularFirePatch[] createMeteorSmallFires() {
        CellularFirePatch[] fires = new CellularFirePatch[METEOR_SMALL_FIRE_COUNT];
        for (int i = 0; i < METEOR_SMALL_FIRE_COUNT; i++) {
            int seed = nextRandomSeed();
            int baseStart = 7 + Math.floorMod(seed, 3);
            double taper = 6.5 + (Math.floorMod(seed >>> 5, 25) / 10.0);
            fires[i] = new CellularFirePatch(
                    METEOR_FIRE_W,
                    METEOR_FIRE_H,
                    baseStart,
                    baseStart + 7,
                    seed,
                    FIRE_PALETTE,
                    true,
                    taper,
                    0,
                    null);
        }
        return fires;
    }

    private static int[] buildRandomFuelProfile(int width, int minX, int maxX, int seed) {
        int[] profile = new int[width];
        int rng = seed != 0 ? seed : 0x5A1C3E9B;
        int span = Math.max(1, maxX - minX);
        int peakCount = 2 + Math.floorMod(rng, 3);
        double[] peakPos = new double[peakCount];
        double[] peakHeight = new double[peakCount];
        double[] peakWidth = new double[peakCount];
        for (int p = 0; p < peakCount; p++) {
            rng = stepSeed(rng);
            peakPos[p] = minX + (p + 0.15 + ((rng & 127) / 127.0) * 0.70) * (span / (double) peakCount);
            peakHeight[p] = 28 + Math.floorMod(rng >>> 8, 9);
            peakWidth[p] = Math.max(4.0, (span / (double) peakCount) * (0.45 + Math.floorMod(rng >>> 13, 35) / 100.0));
        }
        for (int x = minX; x <= maxX; x++) {
            double best = 16.0;
            for (int p = 0; p < peakCount; p++) {
                double d = (x - peakPos[p]) / peakWidth[p];
                double val = peakHeight[p] * Math.exp(-d * d * 1.15);
                if (val > best) {
                    best = val;
                }
            }
            rng = stepSeed(rng);
            int jitter = (rng & 3) - 1;
            double edgeFade = 1.0 - Math.pow(Math.abs((x - (minX + maxX) * 0.5) / Math.max(1.0, span * 0.5)), 2.5);
            profile[x] = Math.max(0, Math.min(FIRE_MAX_INTENSITY, (int) Math.round(best * Math.max(0.35, edgeFade)) + jitter));
        }
        return profile;
    }

    private static <K, V> Map<K, V> createLruMap(int maxEntries) {
        return new LinkedHashMap<>(128, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
                return size() > maxEntries;
            }
        };
    }

    private static int[] buildFirePalette() {
        int[] palette = new int[FIRE_PALETTE_SIZE];
        palette[0] = 0x00000000;
        for (int i = 1; i <= FIRE_MAX_INTENSITY; i++) {
            if (i <= 6) {
                double u = (i - 1) / 5.0;
                palette[i] = interpolateArgb(AssetStyles.COLOR_NEAR_BLACK, AssetStyles.COLOR_DARK_RED, u, clampByte(90 + u * 135));
            } else if (i <= 13) {
                double u = (i - 6) / 7.0;
                palette[i] = interpolateArgb(AssetStyles.COLOR_DARK_RED, AssetStyles.COLOR_MEDIUM_RED, u, clampByte(225 + u * 30));
            } else if (i <= 20) {
                double u = (i - 13) / 7.0;
                if (u < 0.5) {
                    palette[i] = interpolateArgb(AssetStyles.COLOR_MEDIUM_RED, AssetStyles.COLOR_MEDIUM_ORANGE, u * 2.0, 255);
                } else {
                    palette[i] = interpolateArgb(AssetStyles.COLOR_MEDIUM_ORANGE, AssetStyles.COLOR_LIGHT_ORANGE, (u - 0.5) * 2.0, 255);
                }
            } else if (i <= 29) {
                double u = (i - 20) / 9.0;
                palette[i] = interpolateArgb(AssetStyles.COLOR_LIGHT_ORANGE, AssetStyles.COLOR_LIGHT_YELLOW, u, 255);
            } else {
                double u = (i - 29) / 7.0;
                palette[i] = interpolateArgb(AssetStyles.COLOR_LIGHT_YELLOW, AssetStyles.COLOR_ABSOLUTE_WHITE, u, 255);
            }
        }
        return palette;
    }

    private static int[] buildSmokeFirePalette() {
        int[] palette = new int[FIRE_PALETTE_SIZE];
        palette[0] = 0x00000000;
        for (int i = 1; i <= FIRE_MAX_INTENSITY; i++) {
            if (i <= 12) {
                double u = (i - 1) / 11.0;
                if (u < 0.5) {
                    palette[i] = interpolateArgb(AssetStyles.COLOR_NEAR_BLACK, AssetStyles.COLOR_DARK_GRAY, u * 2.0, clampByte(80 + u * 120));
                } else {
                    palette[i] = interpolateArgb(AssetStyles.COLOR_DARK_GRAY, AssetStyles.COLOR_MEDIUM_GRAY, (u - 0.5) * 2.0, clampByte(200 + u * 40));
                }
            } else if (i <= 18) {
                double u = (i - 12) / 6.0;
                if (u < 0.5) {
                    palette[i] = interpolateArgb(AssetStyles.COLOR_DARK_GRAY, AssetStyles.COLOR_DARK_RED, u * 2.0, 240);
                } else {
                    palette[i] = interpolateArgb(AssetStyles.COLOR_DARK_RED, AssetStyles.COLOR_MEDIUM_RED, (u - 0.5) * 2.0, 255);
                }
            } else if (i <= 25) {
                double u = (i - 18) / 7.0;
                palette[i] = interpolateArgb(AssetStyles.COLOR_MEDIUM_RED, AssetStyles.COLOR_LIGHT_ORANGE, u, 255);
            } else if (i <= 32) {
                double u = (i - 25) / 7.0;
                palette[i] = interpolateArgb(AssetStyles.COLOR_LIGHT_ORANGE, AssetStyles.COLOR_LIGHT_YELLOW, u, 255);
            } else {
                double u = (i - 32) / 4.0;
                palette[i] = interpolateArgb(AssetStyles.COLOR_LIGHT_YELLOW, AssetStyles.COLOR_ABSOLUTE_WHITE, u, 255);
            }
        }
        return palette;
    }

    private static int[] buildBlackSmokePalette() {
        int[] palette = new int[FIRE_PALETTE_SIZE];
        palette[0] = 0x00000000;
        for (int i = 1; i <= FIRE_MAX_INTENSITY; i++) {
            if (i <= 12) {
                double u = (i - 1) / 11.0;
                palette[i] = interpolateArgb(AssetStyles.COLOR_MEDIUM_GRAY, AssetStyles.COLOR_DARK_GRAY, u, clampByte(70 + u * 120));
            } else if (i <= 28) {
                double u = (i - 12) / 16.0;
                palette[i] = interpolateArgb(AssetStyles.COLOR_DARK_GRAY, AssetStyles.COLOR_NEAR_BLACK, u, clampByte(190 + u * 45));
            } else if (i <= 33) {
                double u = (i - 28) / 5.0;
                palette[i] = interpolateArgb(AssetStyles.COLOR_NEAR_BLACK, AssetStyles.COLOR_ABSOLUTE_BLACK, u, 240);
            } else {
                double u = (i - 33) / 3.0;
                palette[i] = interpolateArgb(AssetStyles.COLOR_ABSOLUTE_BLACK, AssetStyles.COLOR_DARK_RED, u * 0.7, 245);
            }
        }
        return palette;
    }

    private static int[] buildTornadoPalette() {
        int[] palette = new int[FIRE_PALETTE_SIZE];
        palette[0] = 0x00000000;
        for (int i = 1; i <= FIRE_MAX_INTENSITY; i++) {
            if (i <= 10) {
                double u = (i - 1) / 9.0;
                palette[i] = interpolateArgb(AssetStyles.COLOR_LIGHT_GRAY, AssetStyles.COLOR_MEDIUM_GRAY, u, clampByte(65 + u * 115));
            } else if (i <= 24) {
                double u = (i - 10) / 14.0;
                palette[i] = interpolateArgb(AssetStyles.COLOR_MEDIUM_GRAY, AssetStyles.COLOR_DARK_GRAY, u, clampByte(180 + u * 45));
            } else {
                double u = (i - 24) / 12.0;
                palette[i] = interpolateArgb(AssetStyles.COLOR_DARK_GRAY, AssetStyles.COLOR_NEAR_BLACK, u, clampByte(225 + u * 20));
            }
        }
        return palette;
    }

    private static void renderTsunamiPixels(int tick) {
        Arrays.fill(TSUNAMI_PIXELS, 0);
        int deepBlue = argb(AssetStyles.COLOR_DARK_BLUE, 220);
        int midBlue = argb(AssetStyles.COLOR_MEDIUM_BLUE, 232);
        int lightTeal = argb(AssetStyles.COLOR_LIGHT_BLUE, 238);
        int foamBlue = argb(AssetStyles.COLOR_LIGHTEST_BLUE, 245);
        int whiteFoam = argb(AssetStyles.COLOR_ABSOLUTE_WHITE, 250);

        double phase = tick * 0.45 + TSUNAMI_PHASE;
        for (int y = 0; y < TSUNAMI_SIZE; y++) {
            double theta1 = (2.0 * Math.PI * 2.0 * y) / TSUNAMI_SIZE + phase;
            double theta2 = (2.0 * Math.PI * 3.0 * y) / TSUNAMI_SIZE - phase * 0.7;
            int frontX = 96 + (int) Math.round(Math.sin(theta1) * TSUNAMI_AMP1 + Math.cos(theta2) * TSUNAMI_AMP2);
            int backX = 12 + (int) Math.round(Math.sin(theta2) * (TSUNAMI_AMP2 + 1.0));
            int curlOut = (Math.sin(theta1 + 0.8) > 0.25) ? 4 : 0;

            for (int x = backX; x <= Math.min(TSUNAMI_SIZE - 1, frontX + curlOut); x++) {
                int distFromFront = frontX - x;
                int distFromBack = x - backX;
                int color;
                if (distFromFront <= 4) {
                    if (distFromFront < 0 && (((x + y + tick) & 1) == 0)) {
                        continue;
                    }
                    color = whiteFoam;
                } else if (distFromFront <= 12) {
                    color = ((x + y + tick) & 3) == 0 ? whiteFoam : foamBlue;
                } else if (distFromFront <= 32) {
                    color = ((x - tick + y) & 3) == 0 ? foamBlue : lightTeal;
                } else if (distFromFront <= 60) {
                    color = midBlue;
                } else if (distFromBack <= 6 && BAYER_4X4[y & 3][x & 3] > 8) {
                    continue;
                } else {
                    color = deepBlue;
                }
                TSUNAMI_PIXELS[y * TSUNAMI_SIZE + x] = color;
            }
            if ((y + tick) % 6 == 0) {
                int sprayX = frontX + 7 + Math.floorMod(y * 7 + tick * 3 + SESSION_SEED, 9);
                if (sprayX < TSUNAMI_SIZE) {
                    TSUNAMI_PIXELS[y * TSUNAMI_SIZE + sprayX] = whiteFoam;
                }
            }
        }
    }

    private static void renderLavaWavePixels(int tick) {
        Arrays.fill(LAVA_WAVE_PIXELS, 0);
        int deepMagma = argb(AssetStyles.COLOR_DARK_RED, 224);
        int midMagma = argb(AssetStyles.COLOR_MEDIUM_RED, 236);
        int brightLava = argb(AssetStyles.COLOR_LIGHT_ORANGE, 245);
        int hotCrest = argb(AssetStyles.COLOR_LIGHT_YELLOW, 252);
        int cooledCrust = argb(AssetStyles.COLOR_NEAR_BLACK, 230);

        double phase = tick * 0.35 + LAVA_PHASE;
        for (int y = 0; y < LAVA_WAVE_SIZE; y++) {
            double theta1 = (2.0 * Math.PI * 2.0 * y) / LAVA_WAVE_SIZE + phase;
            double theta2 = (2.0 * Math.PI * 3.0 * y) / LAVA_WAVE_SIZE - phase * 0.65;
            int frontX = 96 + (int) Math.round(Math.sin(theta1) * LAVA_AMP1 + Math.cos(theta2) * LAVA_AMP2);
            int backX = 12 + (int) Math.round(Math.sin(theta2) * (LAVA_AMP2 + 1.0));
            int curlOut = (Math.sin(theta1 + 0.8) > 0.25) ? 4 : 0;

            for (int x = backX; x <= Math.min(LAVA_WAVE_SIZE - 1, frontX + curlOut); x++) {
                int distFromFront = frontX - x;
                int distFromBack = x - backX;
                int color;
                if (distFromFront <= 4) {
                    if (distFromFront < 0 && (((x + y + tick) & 1) == 0)) {
                        continue;
                    }
                    color = hotCrest;
                } else if (distFromFront <= 14) {
                    color = ((x + y + tick) & 3) == 0 ? hotCrest : brightLava;
                } else if (distFromFront <= 34) {
                    color = ((x - tick + y) % 7) == 0 ? cooledCrust : midMagma;
                } else if (distFromFront <= 60) {
                    color = ((x + y * 2) % 9) == 0 ? cooledCrust : deepMagma;
                } else if (distFromBack <= 6 && BAYER_4X4[y & 3][x & 3] > 8) {
                    continue;
                } else {
                    color = deepMagma;
                }
                LAVA_WAVE_PIXELS[y * LAVA_WAVE_SIZE + x] = color;
            }
            if ((y + tick) % 7 == 0) {
                int sparkX = frontX + 6 + Math.floorMod(y * 7 + tick * 3 + SESSION_SEED, 9);
                if (sparkX < LAVA_WAVE_SIZE) {
                    LAVA_WAVE_PIXELS[y * LAVA_WAVE_SIZE + sparkX] = hotCrest;
                }
            }
        }
    }

    private static BufferedImage buildMeteorCrater(int seed) {
        int size = 128;
        int[] pixels = new int[size * size];
        int scorch = argb(AssetStyles.COLOR_DARK_ORANGE, 148);
        int rim = argb(AssetStyles.COLOR_MEDIUM_ORANGE, 218);
        int pit = argb(AssetStyles.COLOR_NEAR_BLACK, 238);
        int glow = argb(AssetStyles.COLOR_LIGHT_ORANGE, 250);

        int rng = seed != 0 ? seed : 0x4C2E7F91;
        double cx = 64.0 + (Math.floorMod(rng, 11) - 5);
        double cy = 66.0 + (Math.floorMod(rng >>> 4, 11) - 5);
        double rx = 38.0 + Math.floorMod(rng >>> 8, 9);
        double ry = 30.0 + Math.floorMod(rng >>> 12, 9);
        double freq = 0.065 + (Math.floorMod(rng >>> 16, 15) * 0.002);

        for (int y = 14; y < 114; y++) {
            for (int x = 14; x < 114; x++) {
                double dx = (x - cx) / rx;
                double dy = (y - cy) / ry;
                double d = Math.sqrt(dx * dx + dy * dy);
                double n = fbm2D(x * freq, y * freq, rng) - 0.5;
                rng = stepSeed(rng);
                double r = d + n * 0.22;
                if (r < 0.42) {
                    pixels[y * size + x] = (rng & 31) == 0 ? glow : pit;
                } else if (r < 0.64) {
                    pixels[y * size + x] = rim;
                } else if (r < 0.96 && BAYER_4X4[y & 3][x & 3] <= (r < 0.80 ? 11 : 4)) {
                    pixels[y * size + x] = scorch;
                }
            }
        }
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, size, size, pixels, 0, size);
        return img;
    }

    private static BufferedImage buildIceCollapseDecal(int seed) {
        int size = 128;
        int[] pixels = new int[size * size];
        int abyss = argb(AssetStyles.COLOR_DARK_BLUE, 236);
        int deepWater = argb(AssetStyles.COLOR_MEDIUM_BLUE, 224);
        int iceEdge = argb(AssetStyles.COLOR_LIGHTEST_BLUE, 234);
        int iceSpark = argb(AssetStyles.COLOR_ABSOLUTE_WHITE, 246);

        int rng = seed != 0 ? seed : 0x6D19A2B3;
        double cx = 64.0 + (Math.floorMod(rng, 11) - 5);
        double cy = 64.0 + (Math.floorMod(rng >>> 4, 11) - 5);
        double rx = 34.0 + Math.floorMod(rng >>> 8, 13);
        double ry = 28.0 + Math.floorMod(rng >>> 12, 11);
        double freq = 0.075 + (Math.floorMod(rng >>> 16, 15) * 0.0025);
        double tilt = 0.72 + (Math.floorMod(rng >>> 20, 10) * 0.03);

        for (int y = 12; y < 116; y++) {
            for (int x = 12; x < 116; x++) {
                double dx = (x - cx) / rx;
                double dy = (y - cy) / ry;
                double d = Math.abs(dx) + Math.abs(dy) * tilt;
                double n = fbm2D(x * freq, y * freq, rng) - 0.5;
                rng = stepSeed(rng);
                double val = d + n * 0.24;
                if (val < 0.55) {
                    pixels[y * size + x] = abyss;
                } else if (val < 0.82) {
                    pixels[y * size + x] = deepWater;
                } else if (val < 1.02) {
                    pixels[y * size + x] = (rng & 3) == 0 ? iceSpark : iceEdge;
                }
            }
        }
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, size, size, pixels, 0, size);
        return img;
    }

    private static BufferedImage buildOceanFreezeDecal(int seed) {
        int size = 128;
        int[] pixels = new int[size * size];
        int frostTint = argb(AssetStyles.COLOR_LIGHTEST_BLUE, 168);
        int frostBright = argb(AssetStyles.COLOR_ABSOLUTE_WHITE, 232);

        int rng = seed != 0 ? seed : 0x8F2D6E19;
        int cx = 64 + (Math.floorMod(rng, 11) - 5);
        int cy = 64 + (Math.floorMod(rng >>> 4, 11) - 5);
        double rx = 46.0 + Math.floorMod(rng >>> 8, 12);
        double ry = 46.0 + Math.floorMod(rng >>> 12, 12);
        double noiseFreq = 0.06 + (Math.floorMod(rng >>> 16, 10) * 0.003);

        for (int y = 6; y < size - 6; y++) {
            for (int x = 6; x < size - 6; x++) {
                double dx = (x - cx) / rx;
                double dy = (y - cy) / ry;
                double n = (fbm2D(x * noiseFreq, y * noiseFreq, rng) - 0.5) * 0.20;
                double d = Math.sqrt(dx * dx + dy * dy) + n;
                if (d < 0.92 && BAYER_4X4[y & 3][x & 3] <= (d < 0.55 ? 10 : 5)) {
                    pixels[y * size + x] = frostTint;
                }
            }
        }

        int armCount = 5 + Math.floorMod(rng >>> 5, 4);
        double rotOffset = (Math.floorMod(rng >>> 10, 628) / 100.0);
        int maxRadius = 40 + Math.floorMod(rng >>> 15, 14);
        int branchSpacing = 8 + Math.floorMod(rng >>> 19, 5);
        double armStep = (Math.PI * 2.0) / armCount;

        for (int arm = 0; arm < armCount; arm++) {
            double ang = arm * armStep + rotOffset;
            for (int r = 0; r < maxRadius; r++) {
                int px = cx + (int) Math.round(Math.cos(ang) * r);
                int py = cy + (int) Math.round(Math.sin(ang) * r);
                if (px >= 1 && px < size - 1 && py >= 1 && py < size - 1) {
                    pixels[py * size + px] = frostBright;
                    if (r >= branchSpacing && r % branchSpacing == 0) {
                        for (int sign = -1; sign <= 1; sign += 2) {
                            double subAng = ang + sign * (0.60 + (arm % 3) * 0.08);
                            int subLen = Math.max(6, 14 - r / 5);
                            for (int sr = 1; sr <= subLen; sr++) {
                                int sx = px + (int) Math.round(Math.cos(subAng) * sr);
                                int sy = py + (int) Math.round(Math.sin(subAng) * sr);
                                if (sx >= 0 && sx < size && sy >= 0 && sy < size) {
                                    pixels[sy * size + sx] = frostBright;
                                }
                            }
                        }
                    }
                }
            }
        }
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, size, size, pixels, 0, size);
        return img;
    }

    private static BufferedImage buildCloudShadowSprite(int w, int h, int seed) {
        int[] pixels = new int[w * h];
        int solidShadow = argb(AssetStyles.COLOR_DARK_BLUE, 255);
        int midShadow = argb(AssetStyles.COLOR_DARK_BLUE, 210);
        int softEdge = argb(AssetStyles.COLOR_DARK_BLUE, 140);

        int rng = seed != 0 ? seed : 0xA137F2C9;
        int lobeCount = 5 + Math.floorMod(rng, 4);
        double[] lx = new double[lobeCount];
        double[] ly = new double[lobeCount];
        double[] lrx = new double[lobeCount];
        double[] lry = new double[lobeCount];
        for (int i = 0; i < lobeCount; i++) {
            rng = stepSeed(rng);
            double span = 0.22 + (i / (double) Math.max(1, lobeCount - 1)) * 0.56;
            lx[i] = span + (((rng & 63) / 63.0) - 0.5) * 0.08;
            ly[i] = 0.42 + (((rng >>> 6) & 63) / 63.0) * 0.22;
            lrx[i] = 0.14 + (((rng >>> 12) & 63) / 63.0) * 0.09;
            lry[i] = 0.20 + (((rng >>> 18) & 63) / 63.0) * 0.13;
        }
        double noiseScaleX = 6.0 + (Math.floorMod(rng >>> 3, 25) * 0.12);
        double noiseScaleY = 4.2 + (Math.floorMod(rng >>> 9, 20) * 0.10);

        for (int y = 0; y < h; y++) {
            double ny = y / (double) h;
            for (int x = 0; x < w; x++) {
                double nx = x / (double) w;
                double maxDensity = 0.0;
                for (int i = 0; i < lobeCount; i++) {
                    double dx = (nx - lx[i]) / lrx[i];
                    double dy = (ny - ly[i]) / lry[i];
                    double density = 1.0 - Math.sqrt(dx * dx + dy * dy);
                    if (density > maxDensity) {
                        maxDensity = density;
                    }
                }
                double noise = fbm2D(nx * noiseScaleX, ny * noiseScaleY, seed) - 0.5;
                double field = maxDensity + noise * 0.24;
                if (field > 0.28) {
                    pixels[y * w + x] = solidShadow;
                } else if (field > 0.15) {
                    pixels[y * w + x] = midShadow;
                } else if (field > 0.05) {
                    pixels[y * w + x] = softEdge;
                }
            }
        }
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, w, h, pixels, 0, w);
        return img;
    }

    private static BufferedImage buildFogBankSprite(
            int w,
            int h,
            int seed,
            Color coreColor,
            Color rimColor,
            int coreAlpha,
            int rimAlpha) {
        int[] pixels = new int[w * h];
        int coreArgb = argb(coreColor, coreAlpha);
        int midArgb = argb(rimColor, (coreAlpha + rimAlpha) / 2);
        int rimArgb = argb(rimColor, rimAlpha);
        int rng = seed != 0 ? seed : 0xD182F41B;
        double eccX = 0.78 + (Math.floorMod(rng, 20) * 0.01);
        double eccY = 1.05 + (Math.floorMod(rng >>> 6, 20) * 0.01);
        double noiseScaleX = 5.5 + (Math.floorMod(rng >>> 12, 25) * 0.1);
        double noiseScaleY = 3.8 + (Math.floorMod(rng >>> 18, 20) * 0.1);

        for (int y = 0; y < h; y++) {
            double ny = (y / (double) h) * 2.0 - 1.0;
            for (int x = 0; x < w; x++) {
                double nx = (x / (double) w) * 2.0 - 1.0;
                double radial = Math.sqrt(nx * nx * eccX + ny * ny * eccY);
                double env = Math.max(0.0, 1.0 - radial);
                double noise = fbm2D((x / (double) w) * noiseScaleX, (y / (double) h) * noiseScaleY, rng);
                double field = env * 0.72 + noise * 0.42 - 0.22;
                if (field > 0.40) {
                    pixels[y * w + x] = coreArgb;
                } else if (field > 0.26) {
                    pixels[y * w + x] = midArgb;
                } else if (field > 0.14) {
                    pixels[y * w + x] = rimArgb;
                }
            }
        }
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, w, h, pixels, 0, w);
        return img;
    }

    private static BufferedImage buildFrogSprite(boolean extendedLegs) {
        String[] rows = extendedLegs
                ? new String[] {
                    "...OO..OO...",
                    "..OEYOOYEO..",
                    "..OGGGGGGO..",
                    ".OGGLLLLGGO.",
                    ".OGGGGGGGGO.",
                    "OOGGBBBBGGGO",
                    "O..OBBBBO..O",
                    "O.O.OOOO.O.O",
                    ".O........O.",
                    "............"
                }
                : new String[] {
                    "...OO..OO...",
                    "..OEYOOYEO..",
                    "..OGGGGGGO..",
                    ".OGGLLLLGGO.",
                    ".OGGGGGGGGO.",
                    ".OGGBBBBGGO.",
                    "OOGGOOOOGGOO",
                    "O..O....O..O",
                    ".OO......OO.",
                    "............"
                };
        int h = rows.length;
        int w = rows[0].length();
        int outline = argb(AssetStyles.COLOR_DARK_TEAL, 240);
        int body = argb(AssetStyles.COLOR_MEDIUM_GREEN, 240);
        int highlight = argb(AssetStyles.COLOR_LIGHT_GREEN, 240);
        int belly = argb(AssetStyles.COLOR_LIGHT_YELLOW, 240);
        int pupil = argb(AssetStyles.COLOR_NEAR_BLACK, 245);

        int[] pixels = new int[w * h];
        for (int y = 0; y < h; y++) {
            String row = rows[y];
            for (int x = 0; x < w; x++) {
                char ch = row.charAt(x);
                if (ch == 'O') {
                    pixels[y * w + x] = outline;
                } else if (ch == 'G') {
                    pixels[y * w + x] = body;
                } else if (ch == 'L') {
                    pixels[y * w + x] = highlight;
                } else if (ch == 'B' || ch == 'Y') {
                    pixels[y * w + x] = belly;
                } else if (ch == 'E') {
                    pixels[y * w + x] = pupil;
                }
            }
        }
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, w, h, pixels, 0, w);
        return img;
    }

    private static void renderTiledBankLayer(
            Graphics2D g,
            int w,
            int h,
            long timeMs,
            int windDir,
            BufferedImage[] banks,
            double speed,
            double yRatio) {
        int bw = banks[0].getWidth();
        int bh = banks[0].getHeight();
        int stepX = Math.max(224, (bw * 9) / 10);
        int stepY = Math.max(128, (bh * 85) / 100);
        int cols = (w / stepX) + 3;
        int rows = (h / stepY) + 3;
        double drift = windDir * (timeMs * speed);
        int totalW = cols * stepX;

        Rectangle clip = g.getClipBounds();
        int clipMinX = clip != null ? clip.x - bw : -bw;
        int clipMinY = clip != null ? clip.y - bh : -bh;
        int clipMaxX = clip != null ? clip.x + clip.width : w;
        int clipMaxY = clip != null ? clip.y + clip.height : h;

        for (int r = 0; r < rows; r++) {
            int rowShift = (r & 1) == 0 ? 0 : stepX / 2;
            int by = (int) Math.round(r * stepY + h * (yRatio - 0.35));
            if (by < clipMinY || by > clipMaxY) {
                continue;
            }
            for (int c = 0; c < cols; c++) {
                int bx = Math.floorMod((int) Math.round(c * stepX + rowShift + drift), totalW) - bw;
                if (bx < clipMinX || bx > clipMaxX) {
                    continue;
                }
                BufferedImage bank = banks[Math.floorMod(r * 7 + c * 3, banks.length)];
                g.drawImage(bank, bx, by, null);
            }
        }
    }

    private static void drawFractalLightning(
            Graphics2D g,
            int x1,
            int y1,
            int x2,
            int y2,
            int displace,
            int depth,
            int seed,
            boolean withHalo) {
        if (depth <= 0 || displace <= 1) {
            if (withHalo) {
                g.setColor(LIGHTNING_HALO_COLOR);
                drawPixelLine(g, x1 - 1, y1, x2 - 1, y2);
                drawPixelLine(g, x1 + 2, y1, x2 + 2, y2);
            }
            g.setColor(withHalo ? LIGHTNING_CORE_COLOR : LIGHTNING_SPARK_COLOR);
            drawPixelLine(g, x1, y1, x2, y2);
            drawPixelLine(g, x1 + 1, y1, x2 + 1, y2);
            return;
        }
        int s1 = stepSeed(seed);
        int s2 = stepSeed(s1);
        int range = displace * 2 + 1;
        int offset = Math.floorMod(s1, range) - displace;
        int midX = (x1 + x2) / 2 + offset;
        int midY = (y1 + y2) / 2;
        drawFractalLightning(g, x1, y1, midX, midY, displace / 2, depth - 1, s1, withHalo);
        drawFractalLightning(g, midX, midY, x2, y2, displace / 2, depth - 1, s2, withHalo);
    }

    private static void drawPixelLine(Graphics2D g, int x0, int y0, int x1, int y1) {
        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int err = dx - dy;
        int x = x0;
        int y = y0;
        while (true) {
            g.fillRect(x, y, 1, 1);
            if (x == x1 && y == y1) {
                break;
            }
            int e2 = err * 2;
            if (e2 > -dy) {
                err -= dy;
                x += sx;
            }
            if (e2 < dx) {
                err += dx;
                y += sy;
            }
        }
    }

    private static double fbm2D(double x, double y, int seed) {
        double value = 0.0;
        double amplitude = 0.5;
        double freq = 1.0;
        for (int oct = 0; oct < 3; oct++) {
            value += amplitude * valueNoise2D(x * freq, y * freq, seed + oct * 1013);
            freq *= 2.0;
            amplitude *= 0.5;
        }
        return value;
    }

    private static double valueNoise2D(double x, double y, int seed) {
        int xi = (int) Math.floor(x);
        int yi = (int) Math.floor(y);
        double fx = x - xi;
        double fy = y - yi;
        double u = fx * fx * (3.0 - 2.0 * fx);
        double v = fy * fy * (3.0 - 2.0 * fy);

        double n00 = hashUnit(xi, yi, seed);
        double n10 = hashUnit(xi + 1, yi, seed);
        double n01 = hashUnit(xi, yi + 1, seed);
        double n11 = hashUnit(xi + 1, yi + 1, seed);

        double nx0 = n00 + (n10 - n00) * u;
        double nx1 = n01 + (n11 - n01) * u;
        return nx0 + (nx1 - nx0) * v;
    }

    private static double hashUnit(int x, int y, int seed) {
        int h = hashInt(x * 374761393 + y * 668265263 + seed * 1442695041);
        return (h & 0xFFFF) / 65535.0;
    }

    private static int nextRandomSeed() {
        int s = GameRandom.nextInt(Integer.MAX_VALUE);
        return s != 0 ? s : 0x5A39B71D;
    }

    private static int hashInt(int s) {
        int x = s ^ (s >>> 16);
        x *= 0x7FEB352D;
        x ^= x >>> 15;
        x *= 0x846CA68B;
        x ^= x >>> 16;
        return x;
    }

    private static int stepSeed(int s) {
        int x = s != 0 ? s : 0x5A39B71D;
        x ^= x << 13;
        x ^= x >>> 17;
        x ^= x << 5;
        return x;
    }

    private static Color blendColor(Color a, Color b, double t) {
        double u = Math.max(0.0, Math.min(1.0, t));
        int r = clampByte(a.getRed() + (b.getRed() - a.getRed()) * u);
        int g = clampByte(a.getGreen() + (b.getGreen() - a.getGreen()) * u);
        int bl = clampByte(a.getBlue() + (b.getBlue() - a.getBlue()) * u);
        return new Color(r, g, bl);
    }

    private static Color withAlpha(Color base, int alpha) {
        return new Color(base.getRed(), base.getGreen(), base.getBlue(), clampByte(alpha));
    }

    private static int argb(Color color, int alpha) {
        return (clampByte(alpha) << 24)
                | (color.getRed() << 16)
                | (color.getGreen() << 8)
                | color.getBlue();
    }

    private static int interpolateArgb(Color c0, Color c1, double t, int alpha) {
        double u = Math.max(0.0, Math.min(1.0, t));
        int r = clampByte(c0.getRed() + (c1.getRed() - c0.getRed()) * u);
        int g = clampByte(c0.getGreen() + (c1.getGreen() - c0.getGreen()) * u);
        int b = clampByte(c0.getBlue() + (c1.getBlue() - c0.getBlue()) * u);
        return (clampByte(alpha) << 24) | (r << 16) | (g << 8) | b;
    }

    private static int clampByte(double value) {
        int iv = (int) Math.round(value);
        return Math.max(0, Math.min(255, iv));
    }

    private record TileKey(int seed, int col, int row, int tileSize) {
    }

    private static final class GrowingIceCollapseTile {
        private final int size;
        private final float[] crackOrder;
        private final byte[] crackRole;
        private final int[] pixels;
        private final BufferedImage image;
        private int lastStep = -1;

        private GrowingIceCollapseTile(int tileCol, int tileRow, int size, int seed) {
            this.size = size;
            this.crackOrder = new float[size * size];
            this.crackRole = new byte[size * size];
            this.pixels = new int[size * size];
            this.image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Arrays.fill(this.crackOrder, 1.0f);

            int baseX = tileCol * size;
            int baseY = tileRow * size;
            int seed2 = seed ^ 0x4B1D9E27;
            int seedMacro = seed ^ 0x73C1A85F;

            for (int y = 0; y < size; y++) {
                double wy = baseY + y;
                int rowOffset = y * size;
                for (int x = 0; x < size; x++) {
                    double wx = baseX + x;
                    double n1 = valueNoise2D(wx * 0.016, wy * 0.016, seed);
                    double r1 = Math.abs(n1 * 2.0 - 1.0);
                    double n2 = valueNoise2D(wx * 0.036 + 17.3, wy * 0.036 - 9.1, seed2);
                    double r2 = Math.abs(n2 * 2.0 - 1.0);
                    double ridge = Math.min(r1, r2 * 0.92 + 0.04);

                    if (ridge < 0.20) {
                        double macro = valueNoise2D(wx * 0.0022, wy * 0.0022, seedMacro);
                        float order = (float) Math.max(0.03, Math.min(0.98, 0.08 + macro * 0.42 + (ridge / 0.20) * 0.48));
                        byte role = ridge < 0.055 ? (byte) 3 : (ridge < 0.125 ? (byte) 2 : (byte) 1);
                        int idx = rowOffset + x;
                        this.crackOrder[idx] = order;
                        this.crackRole[idx] = role;
                    }
                }
            }

            int cellRng = hashInt(tileCol * 73856093 ^ tileRow * 19349663 ^ seed);
            int hubs = 2 + Math.floorMod(cellRng, 2);
            for (int h = 0; h < hubs; h++) {
                cellRng = stepSeed(cellRng);
                int hx = 24 + Math.floorMod(cellRng, Math.max(16, size - 48));
                int hy = 24 + Math.floorMod(cellRng >>> 8, Math.max(16, size - 48));
                int arms = 4 + Math.floorMod(cellRng >>> 14, 3);
                double baseMacro = valueNoise2D((baseX + hx) * 0.0022, (baseY + hy) * 0.0022, seedMacro);
                float hubOrder = h == 0 ? 0.04f : (float) (0.07 + baseMacro * 0.25);
                for (int a = 0; a < arms; a++) {
                    cellRng = stepSeed(cellRng);
                    double angle = (a * Math.PI * 2.0 / arms) + (((cellRng & 255) / 255.0) - 0.5) * 0.7;
                    growIceCrackBranch(hx, hy, angle, size / 2 + 12, hubOrder, 2, cellRng);
                }
            }
        }

        private void growIceCrackBranch(int sx, int sy, double angle, int len, float baseOrder, int depth, int seed) {
            int rng = seed;
            double px = sx;
            double py = sy;
            double curAngle = angle;
            for (int step = 0; step < len; step++) {
                rng = stepSeed(rng);
                curAngle += (((rng & 127) / 127.0) - 0.5) * 0.42;
                px += Math.cos(curAngle);
                py += Math.sin(curAngle);
                int ix = (int) Math.round(px);
                int iy = (int) Math.round(py);
                if (ix < 0 || ix >= size || iy < 0 || iy >= size) {
                    break;
                }
                float order = Math.min(0.98f, baseOrder + (step / (float) Math.max(1, len)) * 0.55f);
                stampCrack(ix, iy, order, (byte) 3);
                stampCrack(ix + 1, iy, order + 0.03f, (byte) 2);
                stampCrack(ix - 1, iy, order + 0.03f, (byte) 2);
                stampCrack(ix, iy + 1, order + 0.05f, (byte) 1);
                stampCrack(ix, iy - 1, order + 0.05f, (byte) 1);
                if (depth > 0 && step >= 8 && step < len - 6 && (rng & 15) == 0) {
                    double sign = ((rng >>> 4) & 1) == 0 ? 1.0 : -1.0;
                    growIceCrackBranch(ix, iy, curAngle + sign * 0.65, len / 2, order, depth - 1, rng ^ 0x9E3779B9);
                }
            }
        }

        private void stampCrack(int x, int y, float order, byte role) {
            if (x < 0 || x >= size || y < 0 || y >= size) {
                return;
            }
            int idx = y * size + x;
            if (order < crackOrder[idx]) {
                crackOrder[idx] = order;
            }
            if (role > crackRole[idx]) {
                crackRole[idx] = role;
            }
        }

        private synchronized BufferedImage renderProgress(double progress) {
            int step = Math.max(0, Math.min(28, (int) Math.round(progress * 28.0)));
            if (step == lastStep) {
                return image;
            }
            lastStep = step;
            float effective = Math.max(0.05f, Math.min(1.0f, step / 28.0f));
            int chasmColor = argb(AssetStyles.COLOR_DARK_BLUE, 232);
            int wallColor = argb(AssetStyles.COLOR_MEDIUM_BLUE, 208);
            int rimColor = argb(AssetStyles.COLOR_LIGHTEST_BLUE, 224);
            int sparkColor = argb(AssetStyles.COLOR_ABSOLUTE_WHITE, 236);

            Arrays.fill(pixels, 0);
            for (int i = 0; i < pixels.length; i++) {
                byte role = crackRole[i];
                if (role == 0) {
                    continue;
                }
                float order = crackOrder[i];
                if (order > effective) {
                    continue;
                }
                float age = effective - order;
                if (age < 0.07f && role == 1) {
                    pixels[i] = sparkColor;
                } else if (role >= 3 || (role == 2 && age > 0.28f)) {
                    pixels[i] = chasmColor;
                } else if (role == 2) {
                    pixels[i] = wallColor;
                } else {
                    pixels[i] = rimColor;
                }
            }
            image.setRGB(0, 0, size, size, pixels, 0, size);
            return image;
        }
    }

    private static final class GrowingOceanFreezeTile {
        private final float[] freezeOrder;
        private final boolean[] veinRidge;
        private final int[] pixels;
        private final BufferedImage image;
        private int lastStep = -1;

        private GrowingOceanFreezeTile(int tileCol, int tileRow, int size, int seed) {
            this.freezeOrder = new float[size * size];
            this.veinRidge = new boolean[size * size];
            this.pixels = new int[size * size];
            this.image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);

            int baseX = tileCol * size;
            int baseY = tileRow * size;
            int seedPlates = seed ^ 0x3C6EF372;
            int seedVein = seed ^ 0x9E3779B9;

            for (int y = 0; y < size; y++) {
                double wy = baseY + y;
                int rowOffset = y * size;
                for (int x = 0; x < size; x++) {
                    double wx = baseX + x;
                    double macro = valueNoise2D(wx * 0.0024, wy * 0.0024, seed);
                    double plates = valueNoise2D(wx * 0.018, wy * 0.018, seedPlates);
                    double ridgeNoise = valueNoise2D(wx * 0.034 + 11.7, wy * 0.034 - 5.3, seedVein);
                    double vein = 1.0 - Math.abs(ridgeNoise * 2.0 - 1.0);
                    double raw = macro * 0.20 + plates * 0.56 + (1.0 - vein) * 0.24;
                    float order = (float) Math.max(0.02, Math.min(0.985, (raw - 0.16) / 0.68));
                    int idx = rowOffset + x;
                    this.freezeOrder[idx] = order;
                    this.veinRidge[idx] = vein > 0.86;
                }
            }
        }

        private synchronized BufferedImage renderProgress(double progress) {
            int step = Math.max(0, Math.min(28, (int) Math.round(progress * 28.0)));
            if (step == lastStep) {
                return image;
            }
            lastStep = step;
            float effective = Math.max(0.0f, Math.min(1.0f, step / 28.0f));
            int frontColor = argb(AssetStyles.COLOR_ABSOLUTE_WHITE, 218);
            int crustColor = argb(AssetStyles.COLOR_LIGHT_BLUE, 168);
            int sheetColor = argb(AssetStyles.COLOR_LIGHTEST_BLUE, 198);
            int ridgeColor = argb(AssetStyles.COLOR_ABSOLUTE_WHITE, 192);

            Arrays.fill(pixels, 0);
            for (int i = 0; i < pixels.length; i++) {
                float order = freezeOrder[i];
                if (order > effective) {
                    continue;
                }
                float depth = effective - order;
                if (depth < 0.065f) {
                    pixels[i] = frontColor;
                } else if (depth < 0.19f) {
                    pixels[i] = crustColor;
                } else {
                    pixels[i] = veinRidge[i] ? ridgeColor : sheetColor;
                }
            }
            image.setRGB(0, 0, image.getWidth(), image.getHeight(), pixels, 0, image.getWidth());
            return image;
        }
    }
}
