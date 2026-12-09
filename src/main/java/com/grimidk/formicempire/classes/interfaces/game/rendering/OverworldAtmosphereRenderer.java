package com.grimidk.formicempire.classes.interfaces.game.rendering;

import com.grimidk.formicempire.classes.constants.world.DisasterType;
import com.grimidk.formicempire.classes.constants.world.TimeOfDay;
import com.grimidk.formicempire.classes.constants.world.Weather;
import com.grimidk.formicempire.classes.entities.services.colony.ColonySpatialLayout;
import com.grimidk.formicempire.classes.entities.services.shared.HexWaterCrossing;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.assets.GameSpritePreloader;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.swing.ImageIcon;

public final class OverworldAtmosphereRenderer {

    private static final Color TSUNAMI_FILTER_COLOR = withAlpha(AssetStyles.COLOR_LIGHT_BLUE, 72);
    private static final Color TSUNAMI_SHIMMER_COLOR = withAlpha(AssetStyles.COLOR_LIGHTEST_BLUE, 120);
    private static final Color LAVA_FILTER_COLOR = withAlpha(AssetStyles.COLOR_LIGHT_ORANGE, 68);
    private static final Color LAVA_SHIMMER_COLOR = withAlpha(AssetStyles.COLOR_LIGHT_YELLOW, 125);
    private static final Color METEOR_WASH_COLOR = withAlpha(AssetStyles.COLOR_MEDIUM_RED, 34);
    private static final Color FIRE_WASH_COLOR = withAlpha(AssetStyles.COLOR_LIGHT_ORANGE, 36);
    private static final Color ICE_COLLAPSE_WASH_COLOR = withAlpha(AssetStyles.COLOR_LIGHTEST_BLUE, 75);
    private static final Color OCEAN_FREEZE_WASH_COLOR = withAlpha(AssetStyles.COLOR_LIGHTEST_BLUE, 80);

    private static final double MAX_COMBINED_FILTER_OPACITY = 0.54;
    private static final int MAX_BASE_WEATHER_ALPHA = 56;
    private static final AlphaComposite[] CLOUD_COMPOSITES = buildCloudComposites();
    private static final AlphaComposite[] FADE_COMPOSITES = buildFadeComposites();

    private static final int[][] METEOR_SMALL_FIRE_OFFSETS = {
        { -16, 22 },
        { 96, 18 },
        { 6, 86 },
        { 84, 82 }
    };

    private static Image helpPlaceholderSprite;
    private static final Map<String, Image> disasterSprites = new ConcurrentHashMap<>();
    private static final Map<Image, Boolean> visiblePixelsCache = new ConcurrentHashMap<>();
    private static long accumulatedAnimTimeMs = 0L;
    private static long lastRealTimeMs = 0L;
    private static int lastDisasterEpoch = -1;
    private static int lastDisasterHexId = 0;
    private static int lastDisasterId = -1;
    private static long disasterVisualStartMs = 0L;
    private static int disasterInstanceSeed = ProceduralAtmosphereSprites.newDisasterSeed();
    private static final int GROWING_TILE_SIZE = 192;

    private OverworldAtmosphereRenderer() {
    }

    private static AlphaComposite[] buildCloudComposites() {
        AlphaComposite[] arr = new AlphaComposite[40];
        for (int i = 0; i < arr.length; i++) {
            float alpha = (i + 1) * 0.01f;
            arr[i] = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha);
        }
        return arr;
    }

    private static AlphaComposite resolveCloudComposite(float alpha) {
        int idx = Math.max(0, Math.min(CLOUD_COMPOSITES.length - 1, Math.round(alpha * 100f) - 1));
        return CLOUD_COMPOSITES[idx];
    }

    private static AlphaComposite[] buildFadeComposites() {
        AlphaComposite[] arr = new AlphaComposite[16];
        for (int i = 0; i < arr.length; i++) {
            float alpha = Math.max(0.02f, (i + 1) / (float) arr.length);
            arr[i] = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha);
        }
        return arr;
    }

    public static Image getHelpPlaceholderSprite() {
        if (helpPlaceholderSprite == null) {
            try {
                URL url = OverworldAtmosphereRenderer.class.getResource("/icons/social/Help.png");
                if (url != null) {
                    helpPlaceholderSprite = new ImageIcon(url).getImage();
                    GameSpritePreloader.ensureLoaded(helpPlaceholderSprite);
                }
            } catch (Throwable ignore) {
            }
        }
        return helpPlaceholderSprite;
    }

    private static synchronized long advanceTime(boolean isPaused) {
        long now = System.currentTimeMillis();
        if (lastRealTimeMs == 0L) {
            lastRealTimeMs = now;
        }
        long delta = now - lastRealTimeMs;
        lastRealTimeMs = now;
        if (!isPaused && delta > 0 && delta < 500) {
            accumulatedAnimTimeMs += delta;
        }
        return accumulatedAnimTimeMs;
    }

    private static synchronized int resolveDisasterInstanceSeed(Hex activeHex, DisasterType disaster, long timeMs) {
        int epoch = Hex.getDisasterEpoch();
        int hexId = System.identityHashCode(activeHex);
        int disasterId = disaster != null ? disaster.getId() : -1;
        if (epoch != lastDisasterEpoch || hexId != lastDisasterHexId || disasterId != lastDisasterId) {
            lastDisasterEpoch = epoch;
            lastDisasterHexId = hexId;
            lastDisasterId = disasterId;
            disasterVisualStartMs = timeMs;
            disasterInstanceSeed = ProceduralAtmosphereSprites.newDisasterSeed();
        }
        return disasterInstanceSeed;
    }

    private static synchronized long getDisasterVisualStartMs() {
        return disasterVisualStartMs;
    }

    private static int resolveWindDirection(World world, Hex activeHex) {
        int day = world != null ? world.getDay() : 0;
        int q = activeHex != null ? activeHex.getQ() : 0;
        int r = activeHex != null ? activeHex.getR() : 0;
        int hexId = activeHex != null ? System.identityHashCode(activeHex) : 0;
        int seed = day * 7919 ^ q * 73856093 ^ r * 19349663 ^ hexId;
        return ProceduralAtmosphereSprites.resolveWindDirection(seed);
    }

    public static Point computeViewportRumbleOffset(Hex activeHex, boolean isPaused) {
        if (isPaused || activeHex == null || activeHex.getDisasterType() == null
                || activeHex.getDisasterAgeHours() >= GameNumbers.DISASTER_GAME_AREA_EFFECT_HOURS) {
            return new Point(0, 0);
        }
        long timeMs = advanceTime(false);
        return computeViewportRumbleOffset(activeHex.getDisasterType(), timeMs);
    }

    static Point computeViewportRumbleOffset(DisasterType disaster, long timeMs) {
        if (disaster == GameConstants.DISASTER_EARTHQUAKE) {
            double burst = 0.45 + 0.55 * Math.pow(0.5 + 0.5 * Math.sin(timeMs * 0.0021), 2.0);
            int rx = (int) Math.round((Math.sin(timeMs * 0.043) * 2.6 + Math.sin(timeMs * 0.091) * 1.4) * burst);
            int ry = (int) Math.round((Math.cos(timeMs * 0.037) * 2.0 + Math.sin(timeMs * 0.079) * 1.0) * burst);
            return new Point(rx, ry);
        }
        if (disaster == GameConstants.DISASTER_ICE_COLLAPSE) {
            double pulse = 0.25 + 0.75 * Math.pow(0.5 + 0.5 * Math.sin(timeMs * 0.0014), 3.0);
            int rx = (int) Math.round((Math.sin(timeMs * 0.031) * 2.2 + Math.cos(timeMs * 0.067) * 1.0) * pulse);
            int ry = (int) Math.round((Math.sin(timeMs * 0.029) * 2.4 + Math.cos(timeMs * 0.059) * 0.8) * pulse);
            return new Point(rx, ry);
        }
        return new Point(0, 0);
    }

    static int computeEffectiveWeatherAlpha(Color dayColor, Color weatherColor) {
        if (weatherColor == null || weatherColor.getAlpha() <= 0) {
            return 0;
        }
        int baseWeather = Math.min(weatherColor.getAlpha(), MAX_BASE_WEATHER_ALPHA);
        if (dayColor == null || dayColor.getAlpha() <= 0) {
            return baseWeather;
        }
        double dayOpacity = Math.min(0.95, dayColor.getAlpha() / 255.0);
        double darkScale = Math.max(0.28, 1.0 - 0.60 * Math.min(1.0, dayColor.getAlpha() / 120.0));
        double desiredWeather = (baseWeather / 255.0) * darkScale;
        double maxWeather = Math.max(0.0, (MAX_COMBINED_FILTER_OPACITY - dayOpacity) / Math.max(0.01, 1.0 - dayOpacity));
        return Math.max(0, Math.min(255, (int) Math.round(Math.min(desiredWeather, maxWeather) * 255.0)));
    }

    public static void render(Graphics2D g2d, int viewWidth, int viewHeight, World world, Hex activeHex, boolean daylightEnabled, boolean weatherEnabled) {
        render(g2d, viewWidth, viewHeight, world, activeHex, daylightEnabled, weatherEnabled, false);
    }

    public static void render(Graphics2D g2d, int viewWidth, int viewHeight, World world, Hex activeHex, boolean daylightEnabled, boolean weatherEnabled, boolean isPaused) {
        int defaultAnchorX = Math.max(0, (viewWidth - ColonySpatialLayout.ANCHOR_WIDTH) / 2);
        int defaultAnchorY = Math.max(0, (viewHeight - ColonySpatialLayout.ANCHOR_HEIGHT) / 2);
        render(g2d, viewWidth, viewHeight, defaultAnchorX, defaultAnchorY, world, activeHex, daylightEnabled, weatherEnabled, isPaused);
    }

    public static void render(
            Graphics2D g2d,
            int viewWidth,
            int viewHeight,
            int anchorOffsetX,
            int anchorOffsetY,
            World world,
            Hex activeHex,
            boolean daylightEnabled,
            boolean weatherEnabled,
            boolean isPaused) {
        if (g2d == null || viewWidth <= 0 || viewHeight <= 0 || world == null) {
            return;
        }
        renderGroundLayer(g2d, viewWidth, viewHeight, anchorOffsetX, anchorOffsetY, world, activeHex, isPaused);
        renderOverlayLayer(g2d, viewWidth, viewHeight, anchorOffsetX, anchorOffsetY, world, activeHex, daylightEnabled, weatherEnabled, isPaused);
    }

    public static void renderGroundLayer(
            Graphics2D g2d,
            int viewWidth,
            int viewHeight,
            int anchorOffsetX,
            int anchorOffsetY,
            World world,
            Hex activeHex,
            boolean isPaused) {
        if (g2d == null || viewWidth <= 0 || viewHeight <= 0 || world == null) {
            return;
        }
        if (activeHex == null || activeHex.getDisasterType() == null
                || activeHex.getDisasterAgeHours() >= GameNumbers.DISASTER_GAME_AREA_EFFECT_HOURS) {
            return;
        }
        long timeMs = advanceTime(isPaused);
        int windDir = resolveWindDirection(world, activeHex);
        DisasterType disaster = activeHex.getDisasterType();
        boolean waterBiome = HexWaterCrossing.isWaterHex(activeHex);
        int dSeed = resolveDisasterInstanceSeed(activeHex, disaster, timeMs);
        long dStartMs = getDisasterVisualStartMs();
        renderGroundDisasterLayer(
                g2d,
                viewWidth,
                viewHeight,
                anchorOffsetX,
                anchorOffsetY,
                timeMs,
                disaster,
                waterBiome,
                activeHex.getDisasterAgeHours(),
                dSeed,
                dStartMs,
                windDir);
    }

    public static void renderOverlayLayer(
            Graphics2D g2d,
            int viewWidth,
            int viewHeight,
            int anchorOffsetX,
            int anchorOffsetY,
            World world,
            Hex activeHex,
            boolean daylightEnabled,
            boolean weatherEnabled,
            boolean isPaused) {
        if (g2d == null || viewWidth <= 0 || viewHeight <= 0 || world == null) {
            return;
        }

        Weather weather = activeHex != null && activeHex.getLocalWeather() != null
                ? activeHex.getLocalWeather()
                : world.getWeather();
        TimeOfDay tod = (activeHex != null) ? world.getTimeOfDay(activeHex) : world.getTimeOfDay();

        long timeMs = advanceTime(isPaused);
        int windDir = resolveWindDirection(world, activeHex);

        if (daylightEnabled || weatherEnabled) {
            renderCloudShadows(g2d, viewWidth, viewHeight, timeMs, weather, tod, daylightEnabled, windDir);
            renderEnvironmentalFilters(g2d, viewWidth, viewHeight, tod, weather, daylightEnabled, weatherEnabled);
        }

        if (weatherEnabled && weather != null) {
            renderPrecipitation(g2d, viewWidth, viewHeight, timeMs, weather, windDir);
        }

        if (activeHex != null && activeHex.getDisasterType() != null
                && activeHex.getDisasterAgeHours() < GameNumbers.DISASTER_GAME_AREA_EFFECT_HOURS) {
            DisasterType disaster = activeHex.getDisasterType();
            int dSeed = resolveDisasterInstanceSeed(activeHex, disaster, timeMs);
            renderAboveLightingDisasterLayer(
                    g2d,
                    viewWidth,
                    viewHeight,
                    timeMs,
                    disaster,
                    dSeed,
                    windDir);
        }
    }

    public static boolean hasVisiblePixels(Image image) {
        if (image == null) {
            return false;
        }
        Boolean cached = visiblePixelsCache.get(image);
        if (cached != null) {
            return cached;
        }
        GameSpritePreloader.ensureLoaded(image);
        int iw = image.getWidth(null);
        int ih = image.getHeight(null);
        if (iw <= 0 || ih <= 0) {
            return false;
        }
        BufferedImage buf = new BufferedImage(iw, ih, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = buf.createGraphics();
        try {
            g.drawImage(image, 0, 0, null);
        } finally {
            g.dispose();
        }
        boolean visible = false;
        for (int y = 0; y < ih && !visible; y++) {
            for (int x = 0; x < iw; x++) {
                if (((buf.getRGB(x, y) >>> 24) & 0xFF) != 0) {
                    visible = true;
                    break;
                }
            }
        }
        visiblePixelsCache.put(image, visible);
        return visible;
    }

    static Image loadDisasterSprite(String path) {
        if (path == null) {
            return null;
        }
        Image cached = disasterSprites.get(path);
        if (cached != null) {
            return cached;
        }
        URL url = OverworldAtmosphereRenderer.class.getResource(path);
        if (url == null) {
            return null;
        }
        Image img = new ImageIcon(url).getImage();
        if (img == null) {
            return null;
        }
        GameSpritePreloader.ensureLoaded(img);
        disasterSprites.put(path, img);
        return img;
    }

    private static void drawPixelSpriteClipped(Graphics2D g, BufferedImage img, int x, int y, Rectangle clip) {
        if (img == null) {
            return;
        }
        if (clip != null) {
            int iw = img.getWidth();
            int ih = img.getHeight();
            if (x + iw < clip.x || x > clip.x + clip.width || y + ih < clip.y || y > clip.y + clip.height) {
                return;
            }
        }
        g.drawImage(img, x, y, null);
    }

    private static int cellSeed(int r, int c, int salt) {
        int h = r * 73856093 ^ c * 19349663 ^ salt * 83492791;
        h ^= h >>> 16;
        h *= 0x7FEB352D;
        h ^= h >>> 15;
        return h;
    }

    private static void renderSweepingWave(
            Graphics2D g,
            int w,
            int h,
            long timeMs,
            BufferedImage wave,
            double speedPxPerMs,
            Color trailingFilter,
            Color edgeShimmer,
            Rectangle clip) {
        int waveW = wave.getWidth();
        int waveH = wave.getHeight();
        int totalTravel = w + waveW * 2;
        long sweepMs = Math.max(1000L, Math.round(totalTravel / Math.max(0.01, speedPxPerMs)));
        long fadeMs = 2600L;
        long cycleMs = sweepMs + fadeMs;
        long elapsed = Math.floorMod(Math.max(0L, timeMs), cycleMs);

        int clipMinX = clip != null ? Math.max(0, clip.x) : 0;
        int clipMinY = clip != null ? Math.max(0, clip.y) : 0;
        int clipMaxX = clip != null ? Math.min(w, clip.x + clip.width) : w;
        int clipMaxY = clip != null ? Math.min(h, clip.y + clip.height) : h;

        if (elapsed < sweepMs) {
            int waveX = -waveW + (int) Math.round(elapsed * speedPxPerMs);
            int filterRight = Math.max(0, Math.min(w, waveX + (waveW * 3) / 4));
            if (filterRight > clipMinX) {
                int drawMaxX = Math.min(clipMaxX, filterRight);
                g.setColor(trailingFilter);
                g.fillRect(clipMinX, clipMinY, Math.max(0, drawMaxX - clipMinX), Math.max(0, clipMaxY - clipMinY));
                g.setColor(edgeShimmer);
                int shimmerCount = ProceduralAtmosphereSprites.scaledParticleCount(65, w, h);
                for (int i = 0; i < shimmerCount; i++) {
                    int sx = Math.floorMod((int) Math.round((i * 173) + timeMs * 0.04), filterRight);
                    int sy = Math.floorMod((i * 97), h);
                    if (sx >= clipMinX && sx <= drawMaxX && sy >= clipMinY && sy <= clipMaxY) {
                        g.fillRect(sx, sy, (i & 1) == 0 ? 2 : 1, 1);
                    }
                }
            }
            if (waveX + waveW >= clipMinX && waveX <= clipMaxX) {
                for (int wy = 0; wy < h; wy += waveH) {
                    if (wy + waveH >= clipMinY && wy <= clipMaxY) {
                        g.drawImage(wave, waveX, wy, null);
                    }
                }
            }
        } else {
            double remaining = 1.0 - ((elapsed - sweepMs) / (double) fadeMs);
            int idx = Math.max(0, Math.min(FADE_COMPOSITES.length - 1, (int) Math.round(remaining * (FADE_COMPOSITES.length - 1))));
            Composite prev = g.getComposite();
            g.setComposite(FADE_COMPOSITES[idx]);
            g.setColor(trailingFilter);
            g.fillRect(clipMinX, clipMinY, Math.max(0, clipMaxX - clipMinX), Math.max(0, clipMaxY - clipMinY));
            g.setComposite(prev);
        }
    }

    private static boolean intersectsClip(int x, int y, int w, int h, Rectangle clip) {
        if (clip == null) {
            return true;
        }
        return x + w >= clip.x && x <= clip.x + clip.width && y + h >= clip.y && y <= clip.y + clip.height;
    }

    private static void renderGroundDisasterLayer(
            Graphics2D g2d,
            int w,
            int h,
            int anchorX,
            int anchorY,
            long timeMs,
            DisasterType disaster,
            boolean waterBiome,
            int disasterAgeHours,
            int disasterSeed,
            long disasterStartMs,
            int windDir) {
        if (disaster != GameConstants.DISASTER_EARTHQUAKE
                && disaster != GameConstants.DISASTER_VOLCANO
                && disaster != GameConstants.DISASTER_METEOR
                && disaster != GameConstants.DISASTER_ICE_COLLAPSE
                && disaster != GameConstants.DISASTER_OCEAN_FREEZE) {
            return;
        }
        Graphics2D g = (Graphics2D) g2d.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

            Rectangle clip = g.getClipBounds();

            if (disaster == GameConstants.DISASTER_EARTHQUAKE) {
                int stepX = 340;
                int stepY = 240;
                int cols = Math.max(1, (w + stepX - 1) / stepX);
                int rows = Math.max(1, (h + stepY - 1) / stepY);
                for (int r = 0; r < rows; r++) {
                    for (int c = 0; c < cols; c++) {
                        int hash = cellSeed(r, c, disasterSeed ^ 0x11B3);
                        int fx = c * stepX + 16 + Math.floorMod(hash, Math.max(1, stepX - 160));
                        int fy = r * stepY + 16 + Math.floorMod(hash >>> 8, Math.max(1, stepY - 96));
                        if (!intersectsClip(fx, fy, 128, 64, clip)) {
                            continue;
                        }
                        long staggerMs = Math.floorMod(hash >>> 16, 4500);
                        BufferedImage crack = ProceduralAtmosphereSprites.getUniqueEarthquakeCrackFrame(
                                hash,
                                timeMs + staggerMs,
                                waterBiome);
                        drawPixelSpriteClipped(g, crack, fx, fy, clip);
                    }
                }
            } else if (disaster == GameConstants.DISASTER_VOLCANO) {
                int stepX = 260;
                int stepY = 220;
                int cols = Math.max(1, (w + stepX - 1) / stepX);
                int rows = Math.max(1, (h + stepY - 1) / stepY);
                for (int r = 0; r < rows; r++) {
                    for (int c = 0; c < cols; c++) {
                        if (((r + c) & 1) != 0) {
                            continue;
                        }
                        int cellX = c * stepX;
                        int cellY = r * stepY;
                        if (!intersectsClip(cellX, cellY, stepX, stepY, clip)) {
                            continue;
                        }
                        int hash = cellSeed(r, c, disasterSeed ^ 0x37F5);
                        int vx = cellX + 16 + Math.floorMod(hash, Math.max(1, stepX - 160));
                        int vy = cellY + 16 + Math.floorMod(hash >>> 8, Math.max(1, stepY - 160));
                        long staggerMs = Math.floorMod(hash >>> 16, 4500);
                        BufferedImage fissure = ProceduralAtmosphereSprites.getUniqueVolcanoFissureFrame(hash, timeMs + staggerMs);
                        drawPixelSpriteClipped(g, fissure, vx, vy, clip);
                    }
                }
            } else if (disaster == GameConstants.DISASTER_METEOR) {
                int stepX = 640;
                int stepY = 520;
                int cols = Math.max(1, (w + stepX - 1) / stepX);
                int rows = Math.max(1, (h + stepY - 1) / stepY);
                for (int r = 0; r < rows; r++) {
                    for (int c = 0; c < cols; c++) {
                        int idx = r * cols + c;
                        int hash = cellSeed(r, c, disasterSeed ^ 0x23A9);
                        int mx = (r == rows / 2 && c == cols / 2)
                                ? anchorX + ColonySpatialLayout.ANCHOR_WIDTH / 2 + 48
                                : c * stepX + 80 + Math.floorMod(hash, Math.max(1, stepX - 240));
                        int my = (r == rows / 2 && c == cols / 2)
                                ? anchorY + 120
                                : r * stepY + 80 + Math.floorMod(hash >>> 8, Math.max(1, stepY - 220));
                        if (!intersectsClip(mx - 24, my - 80, 176, 220, clip)) {
                            continue;
                        }
                        BufferedImage crater = ProceduralAtmosphereSprites.getUniqueMeteorCraterSprite(hash);
                        BufferedImage plume = ProceduralAtmosphereSprites.getMeteorPlumeFrame(idx, timeMs, windDir);
                        drawPixelSpriteClipped(g, crater, mx, my, clip);
                        for (int f = 0; f < METEOR_SMALL_FIRE_OFFSETS.length; f++) {
                            BufferedImage smallFire = ProceduralAtmosphereSprites.getMeteorSmallFireFrame(idx * 4 + f, timeMs, windDir);
                            drawPixelSpriteClipped(g, smallFire, mx + METEOR_SMALL_FIRE_OFFSETS[f][0], my + METEOR_SMALL_FIRE_OFFSETS[f][1], clip);
                        }
                        drawPixelSpriteClipped(g, plume, mx + (crater.getWidth() - plume.getWidth()) / 2, my - plume.getHeight() / 2 + 12, clip);
                    }
                }
            } else if (disaster == GameConstants.DISASTER_ICE_COLLAPSE) {
                double progress = resolveGrowingDisasterProgress(disasterAgeHours, timeMs, disasterStartMs);
                int fadeIdx = Math.max(2, Math.min(FADE_COMPOSITES.length - 1, (int) Math.round(progress * (FADE_COMPOSITES.length - 1))));
                Composite prevComp = g.getComposite();
                g.setComposite(FADE_COMPOSITES[fadeIdx]);
                g.setColor(ICE_COLLAPSE_WASH_COLOR);
                if (clip != null) {
                    g.fillRect(clip.x, clip.y, clip.width, clip.height);
                } else {
                    g.fillRect(0, 0, w, h);
                }
                g.setComposite(prevComp);

                int cols = Math.max(1, (w + GROWING_TILE_SIZE - 1) / GROWING_TILE_SIZE);
                int rows = Math.max(1, (h + GROWING_TILE_SIZE - 1) / GROWING_TILE_SIZE);
                for (int r = 0; r < rows; r++) {
                    for (int c = 0; c < cols; c++) {
                        int tx = c * GROWING_TILE_SIZE;
                        int ty = r * GROWING_TILE_SIZE;
                        if (!intersectsClip(tx, ty, GROWING_TILE_SIZE, GROWING_TILE_SIZE, clip)) {
                            continue;
                        }
                        BufferedImage tile = ProceduralAtmosphereSprites.getGrowingIceCollapseTile(
                                c, r, GROWING_TILE_SIZE, disasterSeed, progress);
                        g.drawImage(tile, tx, ty, null);
                    }
                }
            } else {
                double progress = resolveGrowingDisasterProgress(disasterAgeHours, timeMs, disasterStartMs);
                int fadeIdx = Math.max(2, Math.min(FADE_COMPOSITES.length - 1, (int) Math.round(progress * (FADE_COMPOSITES.length - 1))));
                Composite prevComp = g.getComposite();
                g.setComposite(FADE_COMPOSITES[fadeIdx]);
                g.setColor(OCEAN_FREEZE_WASH_COLOR);
                if (clip != null) {
                    g.fillRect(clip.x, clip.y, clip.width, clip.height);
                } else {
                    g.fillRect(0, 0, w, h);
                }
                g.setComposite(prevComp);

                int cols = Math.max(1, (w + GROWING_TILE_SIZE - 1) / GROWING_TILE_SIZE);
                int rows = Math.max(1, (h + GROWING_TILE_SIZE - 1) / GROWING_TILE_SIZE);
                for (int r = 0; r < rows; r++) {
                    for (int c = 0; c < cols; c++) {
                        int tx = c * GROWING_TILE_SIZE;
                        int ty = r * GROWING_TILE_SIZE;
                        if (!intersectsClip(tx, ty, GROWING_TILE_SIZE, GROWING_TILE_SIZE, clip)) {
                            continue;
                        }
                        BufferedImage tile = ProceduralAtmosphereSprites.getGrowingOceanFreezeTile(
                                c, r, GROWING_TILE_SIZE, disasterSeed, progress);
                        g.drawImage(tile, tx, ty, null);
                    }
                }
            }
        } finally {
            g.dispose();
        }
    }

    private static void renderAboveLightingDisasterLayer(
            Graphics2D g2d,
            int w,
            int h,
            long timeMs,
            DisasterType disaster,
            int disasterSeed,
            int windDir) {
        if (disaster != GameConstants.DISASTER_WILDFIRE
                && disaster != GameConstants.DISASTER_VOLCANO
                && disaster != GameConstants.DISASTER_METEOR
                && disaster != GameConstants.DISASTER_TORNADO
                && disaster != GameConstants.DISASTER_TSUNAMI) {
            return;
        }
        Graphics2D g = (Graphics2D) g2d.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

            Rectangle clip = g.getClipBounds();

            if (disaster == GameConstants.DISASTER_TSUNAMI) {
                BufferedImage wave = ProceduralAtmosphereSprites.getTsunamiWaveFrame(timeMs);
                renderSweepingWave(g, w, h, timeMs, wave, 0.16, TSUNAMI_FILTER_COLOR, TSUNAMI_SHIMMER_COLOR, clip);
            } else if (disaster == GameConstants.DISASTER_TORNADO) {
                int tornadoCount = Math.max(4, Math.min(10, 4 + (int) ((w * (long) h) / 1_400_000L)));
                int variants = ProceduralAtmosphereSprites.getTornadoVariantCount();
                int gridCols = Math.max(2, (int) Math.ceil(Math.sqrt(tornadoCount)));
                int gridRows = Math.max(2, (tornadoCount + gridCols - 1) / gridCols);
                for (int i = 0; i < tornadoCount; i++) {
                    int tSeed = cellSeed(i, tornadoCount, disasterSeed ^ 0x4E21);
                    int sectorCol = i % gridCols;
                    int sectorRow = i / gridCols;
                    double baseX = (sectorCol + 0.5) / gridCols;
                    double baseY = (sectorRow + 0.5) / gridRows;
                    double speedX = 0.00055 + Math.floorMod(tSeed, 60) * 0.000012;
                    double speedY = 0.00072 + Math.floorMod(tSeed >>> 7, 60) * 0.000013;
                    double phaseX = Math.floorMod(tSeed >>> 14, 628) / 100.0;
                    double phaseY = Math.floorMod(tSeed >>> 21, 628) / 100.0;
                    double normX = Math.max(0.02, Math.min(0.98, baseX + Math.sin(timeMs * speedX + phaseX) * 0.34));
                    double normY = Math.max(0.02, Math.min(0.98, baseY + Math.cos(timeMs * speedY + phaseY) * 0.32));
                    int estX = (int) Math.round(normX * Math.max(0, w - 256));
                    int estY = (int) Math.round(normY * Math.max(0, h - 272));
                    if (!intersectsClip(estX - 16, estY - 16, 288, 304, clip)) {
                        continue;
                    }
                    BufferedImage frame = ProceduralAtmosphereSprites.getTornadoFrame(i % variants, timeMs + i * 275L);
                    int fw = frame.getWidth();
                    int fh = frame.getHeight();
                    int tx = (int) Math.round(normX * Math.max(0, w - fw));
                    int ty = (int) Math.round(normY * Math.max(0, h - fh));
                    drawPixelSpriteClipped(g, frame, tx, ty, clip);
                }
            } else if (disaster == GameConstants.DISASTER_METEOR) {
                g.setColor(METEOR_WASH_COLOR);
                if (clip != null) {
                    g.fillRect(clip.x, clip.y, clip.width, clip.height);
                } else {
                    g.fillRect(0, 0, w, h);
                }
                ProceduralAtmosphereSprites.renderPixelEmbers(
                        g, w, h, timeMs, ProceduralAtmosphereSprites.scaledParticleCount(45, w, h), windDir);
            } else if (disaster == GameConstants.DISASTER_VOLCANO) {
                ProceduralAtmosphereSprites.renderPixelDarkClouds(g, w, h, timeMs, windDir);
                BufferedImage lavaWave = ProceduralAtmosphereSprites.getLavaWaveFrame(timeMs);
                renderSweepingWave(g, w, h, timeMs, lavaWave, 0.042, LAVA_FILTER_COLOR, LAVA_SHIMMER_COLOR, clip);
                int stepX = 260;
                int stepY = 220;
                int cols = Math.max(1, (w + stepX - 1) / stepX);
                int rows = Math.max(1, (h + stepY - 1) / stepY);
                for (int r = 0; r < rows; r++) {
                    for (int c = 0; c < cols; c++) {
                        if (((r + c) & 1) == 0) {
                            continue;
                        }
                        int cellX = c * stepX;
                        int cellY = r * stepY;
                        if (!intersectsClip(cellX, cellY, stepX, stepY, clip)) {
                            continue;
                        }
                        int hash = cellSeed(r, c, disasterSeed ^ 0x37F5);
                        BufferedImage plume = ProceduralAtmosphereSprites.getUniqueVolcanoFireFrame(hash, timeMs, windDir);
                        int px = cellX + 16 + Math.floorMod(hash, Math.max(1, stepX - 32 - plume.getWidth()));
                        int py = cellY + 16 + Math.floorMod(hash >>> 8, Math.max(1, stepY - 32 - plume.getHeight()));
                        drawPixelSpriteClipped(g, plume, px, py, clip);
                    }
                }
                ProceduralAtmosphereSprites.renderPixelAsh(
                        g, w, h, timeMs, ProceduralAtmosphereSprites.scaledParticleCount(75, w, h), windDir);
                ProceduralAtmosphereSprites.renderPixelEmbers(
                        g, w, h, timeMs, ProceduralAtmosphereSprites.scaledParticleCount(45, w, h), windDir);
            } else {
                g.setColor(FIRE_WASH_COLOR);
                if (clip != null) {
                    g.fillRect(clip.x, clip.y, clip.width, clip.height);
                } else {
                    g.fillRect(0, 0, w, h);
                }
                int stepX = 188;
                int stepY = 112;
                int cols = Math.max(1, (w + stepX - 1) / stepX);
                int rows = Math.max(1, (h + stepY - 1) / stepY);
                for (int r = 0; r < rows; r++) {
                    for (int c = 0; c < cols; c++) {
                        int cellX = c * stepX;
                        int cellY = r * stepY;
                        if (!intersectsClip(cellX, cellY, stepX, stepY, clip)) {
                            continue;
                        }
                        int hash = cellSeed(r, c, disasterSeed ^ 0x53D1);
                        BufferedImage flame = ProceduralAtmosphereSprites.getUniqueWildfireFrame(hash, timeMs, windDir);
                        int fx = cellX + 8 + Math.floorMod(hash, Math.max(1, stepX - 16 - flame.getWidth()));
                        int fy = cellY + 8 + Math.floorMod(hash >>> 8, Math.max(1, stepY - 16 - flame.getHeight()));
                        drawPixelSpriteClipped(g, flame, fx, fy, clip);
                    }
                }
                ProceduralAtmosphereSprites.renderPixelAsh(
                        g, w, h, timeMs, ProceduralAtmosphereSprites.scaledParticleCount(85, w, h), windDir);
                ProceduralAtmosphereSprites.renderPixelEmbers(
                        g, w, h, timeMs, ProceduralAtmosphereSprites.scaledParticleCount(55, w, h), windDir);
            }
        } finally {
            g.dispose();
        }
    }

    private static double resolveGrowingDisasterProgress(int disasterAgeHours, long timeMs, long disasterStartMs) {
        int duration = Math.max(1, GameNumbers.DISASTER_GAME_AREA_EFFECT_HOURS - 12);
        double hourProgress = Math.min(1.0, Math.max(0, disasterAgeHours) / (double) duration);
        double animProgress = Math.min(1.0, 0.12 + (Math.max(0L, timeMs - disasterStartMs) / 24000.0) * 0.88);
        return Math.max(0.12, Math.max(hourProgress, animProgress));
    }

    private static void renderEnvironmentalFilters(
            Graphics2D g2d,
            int w,
            int h,
            TimeOfDay tod,
            Weather weather,
            boolean daylightEnabled,
            boolean weatherEnabled) {
        Color dayColor = daylightEnabled && tod != null ? tod.getOverlayColor() : null;
        Color rawWeatherColor = weatherEnabled && weather != null ? weather.getOverlayColor() : null;
        int weatherAlpha = computeEffectiveWeatherAlpha(dayColor, rawWeatherColor);
        boolean hasDay = dayColor != null && dayColor.getAlpha() > 0;
        boolean hasWeather = rawWeatherColor != null && weatherAlpha > 0;
        if (!hasDay && !hasWeather) {
            return;
        }
        Rectangle clip = g2d.getClipBounds();
        int fx = clip != null ? Math.max(0, clip.x) : 0;
        int fy = clip != null ? Math.max(0, clip.y) : 0;
        int fw = clip != null ? Math.min(w, clip.x + clip.width) - fx : w;
        int fh = clip != null ? Math.min(h, clip.y + clip.height) - fy : h;
        if (fw <= 0 || fh <= 0) {
            return;
        }
        if (hasDay) {
            g2d.setColor(dayColor);
            g2d.fillRect(fx, fy, fw, fh);
        }
        if (hasWeather) {
            Color tuned = weatherAlpha == rawWeatherColor.getAlpha()
                    ? rawWeatherColor
                    : withAlpha(rawWeatherColor, weatherAlpha);
            g2d.setColor(tuned);
            g2d.fillRect(fx, fy, fw, fh);
        }
    }

    private static float resolveCloudDaylightScale(boolean daylightEnabled, TimeOfDay tod) {
        if (!daylightEnabled || tod == null) {
            return 1.0f;
        }
        if (tod == GameConstants.TIME_SOLAR_ECLIPSE) {
            return 0.0f;
        }
        if (tod == GameConstants.TIME_NIGHT || tod == GameConstants.TIME_LUNAR_ECLIPSE) {
            return 0.25f;
        }
        if (tod == GameConstants.TIME_DAWN || tod == GameConstants.TIME_DUSK) {
            return 0.70f;
        }
        return 1.0f;
    }

    private static void renderCloudShadows(
            Graphics2D g2d,
            int w,
            int h,
            long timeMs,
            Weather weather,
            TimeOfDay tod,
            boolean daylightEnabled,
            int windDir) {
        float daylightScale = resolveCloudDaylightScale(daylightEnabled, tod);
        if (daylightScale <= 0.0f) {
            return;
        }
        Graphics2D g = (Graphics2D) g2d.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

            boolean isHeat = weather == GameConstants.WEATHER_HEAT;
            boolean isStormy = weather == GameConstants.WEATHER_THUNDER
                    || weather == GameConstants.WEATHER_HEAVY_RAIN
                    || weather == GameConstants.WEATHER_BLOOD
                    || weather == GameConstants.WEATHER_PYROCLASTIC_FOG;
            boolean isMediumCloud = isRain(weather)
                    || isSnow(weather)
                    || weather == GameConstants.WEATHER_FOG
                    || weather == GameConstants.WEATHER_FROG;

            float base1 = isHeat ? 0.05f : (isStormy ? 0.35f : (isMediumCloud ? 0.25f : 0.14f));
            float base2 = isHeat ? 0.0375f : (isStormy ? 0.2625f : (isMediumCloud ? 0.1875f : 0.105f));
            AlphaComposite comp1 = resolveCloudComposite(base1 * daylightScale);
            AlphaComposite comp2 = resolveCloudComposite(base2 * daylightScale);

            int cloudDir = windDir == 0 ? 1 : (windDir < 0 ? -1 : 1);
            int variantCount = ProceduralAtmosphereSprites.getCloudShadowVariantCount();
            Rectangle clip = g.getClipBounds();

            BufferedImage sample = ProceduralAtmosphereSprites.getCloudShadowSprite(1);
            int maxCloudW = sample.getWidth() + 48;
            int maxCloudH = sample.getHeight() + 32;

            Composite original = g.getComposite();
            g.setComposite(comp1);

            int cols1 = Math.max(2, (w + 420) / 420);
            int rows1 = Math.max(2, (h + 260) / 260);
            int spanW1 = Math.max(w + maxCloudW, cols1 * (maxCloudW + 96));
            int spanH1 = Math.max(h + maxCloudH, rows1 * (maxCloudH + 72));
            double driftX1 = cloudDir * (timeMs * 0.014);
            double driftY1 = timeMs * 0.004;

            for (int r = 0; r < rows1; r++) {
                for (int c = 0; c < cols1; c++) {
                    int idx = r * cols1 + c;
                    BufferedImage spr = ProceduralAtmosphereSprites.getCloudShadowSprite(idx % variantCount);
                    int x = Math.floorMod((int) Math.round(c * (spanW1 / (double) cols1) + (r & 1) * 180 + driftX1), spanW1) - spr.getWidth();
                    int y = Math.floorMod((int) Math.round(r * (spanH1 / (double) rows1) + c * 53 + driftY1), spanH1) - spr.getHeight();
                    drawPixelSpriteClipped(g, spr, x, y, clip);
                }
            }

            g.setComposite(comp2);
            int cols2 = Math.max(2, (w + 360) / 360);
            int rows2 = Math.max(2, (h + 230) / 230);
            int spanW2 = Math.max(w + maxCloudW, cols2 * (maxCloudW + 80));
            int spanH2 = Math.max(h + maxCloudH, rows2 * (maxCloudH + 64));
            double driftX2 = cloudDir * (timeMs * 0.022 + 240.0);
            double driftY2 = timeMs * 0.006 + 90.0;

            for (int r = 0; r < rows2; r++) {
                for (int c = 0; c < cols2; c++) {
                    int idx = r * cols2 + c + 2;
                    BufferedImage spr = ProceduralAtmosphereSprites.getCloudShadowSprite(idx % variantCount);
                    int x = Math.floorMod((int) Math.round(c * (spanW2 / (double) cols2) + (r & 1) * 140 + driftX2), spanW2) - spr.getWidth();
                    int y = Math.floorMod((int) Math.round(r * (spanH2 / (double) rows2) + c * 79 + driftY2), spanH2) - spr.getHeight();
                    drawPixelSpriteClipped(g, spr, x, y, clip);
                }
            }

            g.setComposite(original);
        } finally {
            g.dispose();
        }
    }

    private static void renderPrecipitation(Graphics2D g2d, int w, int h, long timeMs, Weather weather, int windDir) {
        Graphics2D g = (Graphics2D) g2d.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

            if (isRain(weather)) {
                ProceduralAtmosphereSprites.renderPixelRain(g, w, h, timeMs, weather, windDir);
            } else if (isSnow(weather)) {
                ProceduralAtmosphereSprites.renderPixelSnow(g, w, h, timeMs, weather == GameConstants.WEATHER_HEAVY_SNOW, windDir);
            } else if (weather == GameConstants.WEATHER_SAND_STORM) {
                ProceduralAtmosphereSprites.renderPixelSand(g, w, h, timeMs, windDir);
            } else if (weather == GameConstants.WEATHER_FROG) {
                ProceduralAtmosphereSprites.renderPixelFrogs(g, w, h, timeMs, windDir);
            } else if (weather == GameConstants.WEATHER_WIND) {
                ProceduralAtmosphereSprites.renderPixelWind(g, w, h, timeMs, windDir);
            } else if (weather == GameConstants.WEATHER_FOG) {
                ProceduralAtmosphereSprites.renderPixelFog(g, w, h, timeMs, windDir);
            } else if (weather == GameConstants.WEATHER_PYROCLASTIC_FOG) {
                ProceduralAtmosphereSprites.renderPixelPyroclasticFog(g, w, h, timeMs, windDir);
            } else if (weather == GameConstants.WEATHER_HEAT) {
                ProceduralAtmosphereSprites.renderPixelHeatWave(g, w, h, timeMs);
            }
        } finally {
            g.dispose();
        }
    }

    private static Color withAlpha(Color base, int alpha) {
        return new Color(base.getRed(), base.getGreen(), base.getBlue(), Math.max(0, Math.min(255, alpha)));
    }

    public static boolean isRain(Weather weather) {
        return weather == GameConstants.WEATHER_RAIN
                || weather == GameConstants.WEATHER_HEAVY_RAIN
                || weather == GameConstants.WEATHER_THUNDER
                || weather == GameConstants.WEATHER_ACID_RAIN
                || weather == GameConstants.WEATHER_BLOOD;
    }

    public static boolean isSnow(Weather weather) {
        return weather == GameConstants.WEATHER_SNOW
                || weather == GameConstants.WEATHER_HEAVY_SNOW;
    }
}
