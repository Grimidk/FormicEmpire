package com.grimidk.formicempire.classes.interfaces.menu;

import com.grimidk.formicempire.classes.constants.critter.Species;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModProfile;
import com.grimidk.formicempire.classes.constants.world.Biome;
import com.grimidk.formicempire.classes.constants.world.DisasterType;
import com.grimidk.formicempire.classes.constants.world.TimeOfDay;
import com.grimidk.formicempire.classes.constants.world.Weather;
import com.grimidk.formicempire.classes.entities.services.colony.ConvoyScene;
import com.grimidk.formicempire.classes.entities.services.world.WarBattleScene;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.diagnostics.SimulationDiagnostics;
import com.grimidk.formicempire.classes.infrasctructure.diagnostics.SimulationDiagnostics.Counter;
import com.grimidk.formicempire.classes.infrasctructure.diagnostics.SimulationDiagnostics.Scope;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.util.GameRandom;
import com.grimidk.formicempire.classes.interfaces.game.rendering.OverworldAtmosphereRenderer;
import com.grimidk.formicempire.classes.interfaces.game.rendering.ProceduralAtmosphereSprites;
import com.grimidk.formicempire.classes.interfaces.game.rendering.RouteViewVisuals;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;
import com.grimidk.formicempire.classes.interfaces.ui.util.UiResourceLoader;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class MenuChaoticPanel extends JPanel {

    private static final int SPRITE_SCALE = 2;
    private static final int LINE_JITTER_PX = 10;
    private static final float AIR_SUPPORT_FLY_CYCLE_SEC = 14.0f;
    private static final float AIR_SUPPORT_FLY_PORTION = 0.36f;
    private static final float CONVOY_SCROLL_SPEED_PX = 120f;
    private static final int MENU_DIM_ALPHA = 84;
    private static final int MENU_DIM_DARK_ALPHA = 48;
    private static final Color MENU_DIM = new Color(0, 0, 0, MENU_DIM_ALPHA);
    private static final Color MENU_DIM_DARK = new Color(0, 0, 0, MENU_DIM_DARK_ALPHA);
    private static final float FRAME_ANIM_HZ = 6f;

    private final Random liveRandom = new Random(System.nanoTime() ^ GameRandom.nextInt(Integer.MAX_VALUE));
    private final List<MenuChaoticKind> kindBag = new ArrayList<>();
    private final Map<Integer, Image> biomeTileCache = new HashMap<>();
    private final World atmosphereWorld = new World();
    private final Hex atmosphereHex = new Hex();
    private MenuChaoticWorld activeWorld;
    private Image antHillImage;
    private Image riverImage;
    private Image basicYardImage;
    private Image webYardImage;
    private int scenarioElapsedMs;
    private float animationSeconds;
    private Timer animationTimer;
    private boolean active;
    private int frameIntervalMs = MenuChaoticCatalog.ANIMATION_FRAME_MS;
    private long lastTickNanos;
    private BufferedImage cachedBackground;
    private int cachedBackgroundW;
    private int cachedBackgroundH;
    private int cachedBackgroundScenarioKey = -1;
    private Runnable framePaintListener;
    private volatile boolean atmosphereWarmed;
    private boolean prewarmStarted;

    public MenuChaoticPanel() {
        setOpaque(true);
        setBackground(AssetStyles.COLOR_ABSOLUTE_BLACK);
        loadBiomeTiles();
        loadSceneSprites();
        advanceToNextRandomScenario();
    }

    public void setActive(boolean active) {
        if (this.active == active) {
            return;
        }
        this.active = active;
        if (active) {
            startAnimation();
        } else {
            stopAnimation();
        }
    }

    public void applyVisualFrameInterval(int intervalMs) {
        frameIntervalMs = Math.max(1, intervalMs);
        if (animationTimer != null) {
            animationTimer.setDelay(frameIntervalMs);
        }
    }

    public void skipToNextScenario() {
        scenarioElapsedMs = 0;
        advanceToNextRandomScenario();
        repaint();
    }

    public void setFramePaintListener(Runnable framePaintListener) {
        this.framePaintListener = framePaintListener;
    }

    public void prewarmInBackground() {
        if (prewarmStarted) {
            return;
        }
        prewarmStarted = true;
        MenuChaoticDefinition initialDef = activeWorld != null ? activeWorld.getDefinition() : null;
        Thread worker = new Thread(() -> {
            prewarmDefinitionSprites(initialDef);
            ProceduralAtmosphereSprites.prewarm();
            atmosphereWarmed = true;
            if (active) {
                SwingUtilities.invokeLater(this::repaint);
            }
        }, "menu-showcase-prewarm");
        worker.setDaemon(true);
        worker.setPriority(Thread.MIN_PRIORITY);
        worker.start();
    }

    private static void prewarmDefinitionSprites(MenuChaoticDefinition def) {
        if (def == null) {
            return;
        }
        for (MenuChaoticAntEntry entry : def.antTemplate()) {
            if (entry == null || entry.type() == null || entry.species() == null) {
                continue;
            }
            AntModProfile profile = AntModProfile.fromCode(entry.profileCode());
            boolean winged = RouteViewVisuals.isWinged(entry.type());
            int maxWing = winged ? 2 : 1;
            for (int leg = 1; leg <= GameNumbers.ANT_LEG_FRAME_COUNT; leg++) {
                for (int jaw = 1; jaw <= 2; jaw++) {
                    for (int wing = 1; wing <= maxWing; wing++) {
                        for (int antenna = 1; antenna <= 2; antenna++) {
                            GameConstants.getAntSprite(
                                    entry.type(), entry.species(), profile, leg, jaw, wing, antenna, false);
                        }
                    }
                }
            }
            if (winged) {
                for (int jaw = 1; jaw <= 2; jaw++) {
                    for (int wing = 1; wing <= 2; wing++) {
                        for (int antenna = 1; antenna <= 2; antenna++) {
                            GameConstants.getAntSprite(
                                    entry.type(), entry.species(), profile,
                                    GameNumbers.ANT_LEG_FRAME_FLYING, jaw, wing, antenna, false);
                        }
                    }
                }
            }
        }
        for (MenuChaoticCritterEntry critter : def.critterTemplate()) {
            if (critter != null && critter.species() != null) {
                prewarmCritterSpecies(critter.species());
            }
        }
        if (def.bossCritter() != null) {
            prewarmCritterSpecies(def.bossCritter());
        }
    }

    private static void prewarmCritterSpecies(Species species) {
        int maxLegs = Math.max(1, species.getLegFrameCount());
        int maxAntennas = Math.max(1, species.getAntennaFrameCount());
        for (int leg = 1; leg <= maxLegs; leg++) {
            for (int antenna = 1; antenna <= maxAntennas; antenna++) {
                GameConstants.getCritterSprite(species, leg, antenna);
            }
        }
    }

    boolean isAtmosphereWarmedForTest() {
        return atmosphereWarmed;
    }

    MenuChaoticWorld getActiveWorldForTest() {
        return activeWorld;
    }

    void loadScenarioForDiagnostics(MenuChaoticDefinition definition) {
        if (definition == null) {
            return;
        }
        atmosphereWarmed = true;
        activeWorld = MenuChaoticWorld.fromDefinition(definition);
        scenarioElapsedMs = 0;
        configureAtmosphereForWorld(activeWorld);
        invalidateBackgroundCache();
    }

    private MenuChaoticKind nextKind() {
        if (kindBag.isEmpty()) {
            Collections.addAll(kindBag, MenuChaoticKind.values());
            Collections.shuffle(kindBag, liveRandom);
        }
        return kindBag.remove(kindBag.size() - 1);
    }

    private void advanceToNextRandomScenario() {
        MenuChaoticKind kind = nextKind();
        MenuChaoticDefinition definition = MenuChaoticCatalog.generateRandomScenario(liveRandom, kind);
        activeWorld = MenuChaoticWorld.fromDefinition(definition);
        configureAtmosphereForWorld(activeWorld);
        invalidateBackgroundCache();
    }

    private void configureAtmosphereForWorld(MenuChaoticWorld world) {
        if (world == null) {
            return;
        }
        boolean outdoor = isOutdoorAtmosphereEnabled(world);
        atmosphereWorld.setDay(liveRandom.nextInt(10000));
        atmosphereWorld.setTimeOfDay(outdoor ? world.getTimeOfDay() : GameConstants.TIME_DAY);
        Weather weather = (outdoor && world.getWeather() != null) ? world.getWeather() : GameConstants.WEATHER_CLEAR;
        atmosphereWorld.setWeather(weather);
        atmosphereHex.setQ(liveRandom.nextInt(32));
        atmosphereHex.setR(liveRandom.nextInt(32));
        atmosphereHex.setBiome(world.getPrimaryBiome());
        atmosphereHex.setLocalWeather(weather);
        DisasterType disaster = world.getDisaster();
        if (outdoor && disaster != null) {
            atmosphereHex.recordDisaster(disaster);
        } else if (!outdoor && disaster == GameConstants.DISASTER_EARTHQUAKE) {
            atmosphereHex.recordDisaster(GameConstants.DISASTER_EARTHQUAKE);
        } else {
            atmosphereHex.clearDisaster();
        }
    }

    private boolean isOutdoorAtmosphereEnabled(MenuChaoticWorld world) {
        return world != null
                && !(world.getKind() == MenuChaoticKind.CONVOY
                        && world.getConvoyBackground() == ConvoyScene.BackgroundKind.TUNNEL);
    }

    private void startAnimation() {
        if (animationTimer != null) {
            return;
        }
        lastTickNanos = System.nanoTime();
        animationTimer = new Timer(frameIntervalMs, e -> tick());
        animationTimer.setCoalesce(true);
        animationTimer.start();
    }

    private void stopAnimation() {
        if (animationTimer != null) {
            animationTimer.stop();
            animationTimer = null;
        }
        invalidateBackgroundCache();
    }

    private void invalidateBackgroundCache() {
        cachedBackground = null;
        cachedBackgroundScenarioKey = -1;
    }

    private void ensureBackgroundCache(int fieldW, int fieldH, MenuChaoticWorld world) {
        if (world.getKind() == MenuChaoticKind.CONVOY) {
            return;
        }
        int scenarioKey = world.getDefinition().id();
        if (cachedBackground != null && cachedBackgroundW == fieldW && cachedBackgroundH == fieldH
                && cachedBackgroundScenarioKey == scenarioKey) {
            return;
        }
        cachedBackground = new BufferedImage(fieldW, fieldH, BufferedImage.TYPE_INT_RGB);
        Graphics2D bg = cachedBackground.createGraphics();
        bg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        bg.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
        switch (world.getKind()) {
            case BATTLE -> paintBattleBackground(bg, fieldW, fieldH, world);
            default -> drawFullBiomeField(bg, 0, 0, fieldW, fieldH, world.getPrimaryBiome());
        }
        bg.dispose();
        cachedBackgroundW = fieldW;
        cachedBackgroundH = fieldH;
        cachedBackgroundScenarioKey = scenarioKey;
    }

    private void paintBattleBackground(Graphics2D bg, int fieldW, int fieldH, MenuChaoticWorld world) {
        MenuChaoticBattleVariant variant = world.getBattleVariant();
        if (variant == MenuChaoticBattleVariant.HEX_SIEGE || world.getSecondaryBiome() == null) {
            drawFullBiomeField(bg, 0, 0, fieldW, fieldH, world.getPrimaryBiome());
            return;
        }
        int splitX = fieldW / 2;
        drawBattlefieldBiomes(bg, 0, 0, fieldW, fieldH, splitX, world.getPrimaryBiome(), world.getSecondaryBiome());
        if (variant == MenuChaoticBattleVariant.RIVER_CROSSING) {
            drawCenterRiver(bg, 0, 0, fieldW, fieldH);
        }
    }

    private void drawSceneBackground(Graphics2D g2d, int fieldW, int fieldH, MenuChaoticWorld world) {
        if (world.getKind() == MenuChaoticKind.CONVOY) {
            boolean travelingRight = world.isConvoyTravelingRight();
            int scrollOffset = computeConvoyScrollOffset(fieldW, world, travelingRight);
            drawConvoyField(g2d, 0, 0, fieldW, fieldH, scrollOffset, world);
            return;
        }
        ensureBackgroundCache(fieldW, fieldH, world);
        if (cachedBackground != null) {
            g2d.drawImage(cachedBackground, 0, 0, null);
        }
    }

    private void tick() {
        if (!active || !isShowing() || activeWorld == null) {
            return;
        }
        try (SimulationDiagnostics.TimedSection section = SimulationDiagnostics.start(Scope.MENU_CHAOTIC_TICK)) {
            long now = System.nanoTime();
            float delta = (now - lastTickNanos) / 1_000_000_000f;
            lastTickNanos = now;
            if (delta <= 0f || delta > 0.25f) {
                delta = frameIntervalMs / 1000f;
            }
            animationSeconds += delta;
            if (animationSeconds > 10_000f) {
                animationSeconds = 0f;
            }
            scenarioElapsedMs += Math.max(1, Math.round(delta * 1000f));
            if (scenarioElapsedMs >= MenuChaoticCatalog.SCENARIO_DURATION_MS) {
                scenarioElapsedMs = 0;
                advanceToNextRandomScenario();
            }
            advanceSimulation(delta);
            repaint();
            if (framePaintListener != null) {
                framePaintListener.run();
            }
        }
    }

    void advanceSimulationForDiagnostics(float deltaSeconds, int fieldW, int fieldH) {
        if (!active || activeWorld == null) {
            return;
        }
        animationSeconds += deltaSeconds;
        advanceSimulation(deltaSeconds, fieldW, fieldH);
    }

    private void advanceSimulation(float deltaSeconds) {
        advanceSimulation(deltaSeconds, getWidth(), getHeight());
    }

    private void advanceSimulation(float deltaSeconds, int fieldW, int fieldH) {
        try (SimulationDiagnostics.TimedSection section = SimulationDiagnostics.start(Scope.MENU_CHAOTIC_UPDATE)) {
            activeWorld.update(deltaSeconds, fieldW, fieldH);
        }
    }

    @Override
    public void removeNotify() {
        stopAnimation();
        super.removeNotify();
    }

    @Override
    protected void paintComponent(Graphics g) {
        try (SimulationDiagnostics.TimedSection section = SimulationDiagnostics.start(Scope.MENU_CHAOTIC_PAINT)) {
            super.paintComponent(g);
            if (!active || activeWorld == null) {
                return;
            }
            MenuChaoticWorld world = activeWorld;
            SimulationDiagnostics.addCounter(Counter.MENU_CHAOTIC_ANTS_PAINTED, world.getAnts().size());

            int fieldW = getWidth();
            int fieldH = getHeight();
            if (fieldW <= 0 || fieldH <= 0) {
                return;
            }

            Graphics2D g2d = (Graphics2D) g.create();
            try {
                g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);

                boolean outdoor = isOutdoorAtmosphereEnabled(world);
                boolean atmosphereReady = atmosphereWarmed;
                boolean rumbleEnabled = atmosphereReady
                        && (outdoor || world.getDisaster() == GameConstants.DISASTER_EARTHQUAKE);
                Point rumble = rumbleEnabled
                        ? OverworldAtmosphereRenderer.computeViewportRumbleOffset(atmosphereHex, false)
                        : null;
                int rx = rumble != null ? rumble.x : 0;
                int ry = rumble != null ? rumble.y : 0;

                if (rx != 0 || ry != 0) {
                    drawSceneBackground(g2d, fieldW, fieldH, world);
                    g2d.translate(rx, ry);
                }

                try {
                    drawSceneBackground(g2d, fieldW, fieldH, world);
                    if (outdoor && atmosphereReady) {
                        OverworldAtmosphereRenderer.renderGroundLayer(
                                g2d, fieldW, fieldH, fieldW / 2, fieldH / 2, atmosphereWorld, atmosphereHex, false);
                    }

                    switch (world.getKind()) {
                        case OVERWORLD -> paintOverworld(g2d, world, fieldW, fieldH);
                        case COLONY -> paintColony(g2d, world, fieldW, fieldH);
                        case BATTLE -> paintBattle(g2d, world, fieldW, fieldH);
                        case HUNT -> paintHunt(g2d, world, fieldW, fieldH);
                        case INVASION -> paintInvasion(g2d, world, fieldW, fieldH);
                        case CONVOY -> paintConvoy(g2d, world, fieldW, fieldH);
                        case NUPTIAL_FLIGHT -> paintNuptialFlight(g2d, world, fieldW, fieldH);
                    }

                    if (outdoor && atmosphereReady) {
                        OverworldAtmosphereRenderer.renderOverlayLayer(
                                g2d, fieldW, fieldH, fieldW / 2, fieldH / 2, atmosphereWorld, atmosphereHex, true, true, false);
                    }
                } finally {
                    if (rx != 0 || ry != 0) {
                        g2d.translate(-rx, -ry);
                    }
                }

                TimeOfDay tod = world.getTimeOfDay();
                boolean darkFrame = outdoor && (tod == GameConstants.TIME_NIGHT
                        || tod == GameConstants.TIME_SOLAR_ECLIPSE
                        || tod == GameConstants.TIME_LUNAR_ECLIPSE);
                g2d.setColor(darkFrame ? MENU_DIM_DARK : MENU_DIM);
                g2d.fillRect(0, 0, fieldW, fieldH);
            } finally {
                g2d.dispose();
            }
        }
    }

    private float quantizedAnimSeconds() {
        return (float) Math.floor(animationSeconds * FRAME_ANIM_HZ) / FRAME_ANIM_HZ;
    }

    private void paintOverworld(Graphics2D g2d, MenuChaoticWorld world, int fieldW, int fieldH) {
        for (MenuChaoticWorld.ShowcaseCritter critter : world.getCritters()) {
            drawCritter(g2d, critter, fieldW, fieldH);
        }
        for (MenuChaoticWorld.ShowcaseAnt ant : world.getAnts()) {
            drawWanderingAnt(g2d, ant, fieldW, fieldH, false);
        }
    }

    private void paintColony(Graphics2D g2d, MenuChaoticWorld world, int fieldW, int fieldH) {
        int entranceX = Math.round(MenuChaoticWorld.colonyEntranceXNorm() * fieldW);
        int entranceY = Math.round(MenuChaoticWorld.colonyEntranceYNorm() * fieldH);
        if (world.isShowYard()) {
            drawColonyYard(g2d, world, entranceX, entranceY);
        }
        drawAntHill(g2d, entranceX, entranceY);
        drawColonyResources(g2d, world, fieldW, fieldH);
        for (MenuChaoticWorld.ShowcaseCritter critter : world.getCritters()) {
            drawCritter(g2d, critter, fieldW, fieldH);
        }
        for (MenuChaoticWorld.ShowcaseAnt ant : world.getAnts()) {
            drawWanderingAnt(g2d, ant, fieldW, fieldH, false);
        }
    }

    private void paintBattle(Graphics2D g2d, MenuChaoticWorld world, int fieldW, int fieldH) {
        if (world.getBattleVariant() == MenuChaoticBattleVariant.HEX_SIEGE) {
            drawAntHill(g2d, Math.round(fieldW * 0.84f), fieldH / 2);
        }
        int contactLineX = Math.round(fieldW * world.getContactLineRatio());
        int riverBankGap = world.getBattleVariant() == MenuChaoticBattleVariant.RIVER_CROSSING
                ? Math.max(0, tileWidth(riverImage) / 2)
                : 0;
        Rectangle field = new Rectangle(0, 0, fieldW, fieldH);
        drawBattleColumn(g2d, world.getAnts(), field, contactLineX, riverBankGap, true);
        drawBattleColumn(g2d, world.getAnts(), field, contactLineX, riverBankGap, false);
    }

    private void paintHunt(Graphics2D g2d, MenuChaoticWorld world, int fieldW, int fieldH) {
        int centerX = fieldW / 2;
        int centerY = fieldH / 2;
        drawRingHunters(g2d, world, centerX, centerY, fieldW, fieldH, false);
        drawBossCritter(g2d, world.getBossCritter(), centerX, centerY, world.getBossFacingDegrees());
        drawRingHunters(g2d, world, centerX, centerY, fieldW, fieldH, true);
    }

    private void paintInvasion(Graphics2D g2d, MenuChaoticWorld world, int fieldW, int fieldH) {
        int hillX = Math.round(MenuChaoticWorld.invasionEntranceXNorm() * fieldW);
        int hillY = Math.round(MenuChaoticWorld.invasionEntranceYNorm() * fieldH);
        drawAntHill(g2d, hillX, hillY);
        drawColonyResources(g2d, world, fieldW, fieldH);
        for (MenuChaoticWorld.ShowcaseCritter critter : world.getCritters()) {
            drawCritter(g2d, critter, fieldW, fieldH);
        }
        int bossX = Math.round(fieldW * 0.58f);
        int bossY = Math.round(fieldH * 0.52f);
        drawRingHunters(g2d, world, bossX, bossY, fieldW, fieldH, false);
        drawBossCritter(g2d, world.getBossCritter(), bossX, bossY, world.getBossFacingDegrees());
        drawRingHunters(g2d, world, bossX, bossY, fieldW, fieldH, true);
    }

    private void paintConvoy(Graphics2D g2d, MenuChaoticWorld world, int fieldW, int fieldH) {
        boolean travelingRight = world.isConvoyTravelingRight();
        float scrollPixels = animationSeconds * CONVOY_SCROLL_SPEED_PX;
        RouteViewVisuals.paintConvoyResources(g2d, world.getConvoyResources(), 0, 0, fieldW, fieldH, scrollPixels,
                travelingRight, this);
        Rectangle field = new Rectangle(0, 0, fieldW, fieldH);
        drawConvoyFormation(g2d, world.getAnts(), field, travelingRight, world.getConvoyBackground());
    }

    private void paintNuptialFlight(Graphics2D g2d, MenuChaoticWorld world, int fieldW, int fieldH) {
        drawAntHill(g2d, fieldW / 2, fieldH / 2);
        for (MenuChaoticWorld.ShowcaseCritter critter : world.getCritters()) {
            drawCritter(g2d, critter, fieldW, fieldH);
        }
        for (MenuChaoticWorld.ShowcaseAnt ant : world.getAnts()) {
            boolean flyer = RouteViewVisuals.isWinged(ant.type);
            if (!flyer) {
                drawWanderingAnt(g2d, ant, fieldW, fieldH, false);
            }
        }
        for (MenuChaoticWorld.ShowcaseAnt ant : world.getAnts()) {
            if (RouteViewVisuals.isWinged(ant.type)) {
                drawWanderingAnt(g2d, ant, fieldW, fieldH, true);
            }
        }
    }

    private void drawAntHill(Graphics2D g2d, int cx, int cy) {
        if (antHillImage == null) {
            return;
        }
        int hillW = antHillImage.getWidth(this);
        int hillH = antHillImage.getHeight(this);
        if (hillW > 0 && hillH > 0) {
            g2d.drawImage(antHillImage, cx - hillW / 2, cy - hillH / 2, this);
        }
    }

    private void drawColonyYard(Graphics2D g2d, MenuChaoticWorld world, int entranceX, int entranceY) {
        boolean useWeb = world.getPrimaryBiome() == GameConstants.BIOME_JUNGLE
                || world.getPrimaryBiome() == GameConstants.BIOME_SWAMP
                || world.getPrimaryBiome() == GameConstants.BIOME_MANGROVE
                || world.getPrimaryBiome() == GameConstants.BIOME_WETLANDS;
        Image yard = (useWeb && webYardImage != null) ? webYardImage : basicYardImage;
        if (yard == null) {
            return;
        }
        int w = yard.getWidth(this);
        int h = yard.getHeight(this);
        if (w <= 0 || h <= 0) {
            return;
        }
        int drawW = Math.min(128, Math.max(64, w / 2));
        int drawH = Math.min(128, Math.max(64, h / 2));
        g2d.drawImage(yard, entranceX + 64, entranceY - drawH - 28, drawW, drawH, this);
    }

    private void drawColonyResources(Graphics2D g2d, MenuChaoticWorld world, int fieldW, int fieldH) {
        for (MenuChaoticWorld.ShowcaseResource res : world.getColonyResources()) {
            if (res.type() == null) {
                continue;
            }
            ImageIcon icon = res.type().getIconForSourceQuantity(res.quantity());
            if (icon == null || icon.getImage() == null) {
                continue;
            }
            int cx = Math.round(res.xNorm() * fieldW);
            int cy = Math.round(res.yNorm() * fieldH);
            int size = res.sizePx();
            AffineTransform old = g2d.getTransform();
            g2d.translate(cx, cy);
            g2d.rotate(Math.toRadians(res.rotationDeg()));
            g2d.drawImage(icon.getImage(), -size / 2, -size / 2, size, size, this);
            g2d.setTransform(old);
        }
    }

    private void drawRingHunters(
            Graphics2D g2d,
            MenuChaoticWorld world,
            int centerX,
            int centerY,
            int fieldW,
            int fieldH,
            boolean airLayer) {
        int minDim = Math.max(160, Math.min(fieldW, fieldH));
        float anim = quantizedAnimSeconds();
        float infStart = Math.max(54f, Math.min(minDim * 0.14f, 84f));
        float infMax = Math.max(infStart + 44f, minDim * 0.31f);
        float artStart = infMax + 26f;
        float artMax = Math.max(artStart + 24f, minDim * 0.45f);
        float airRadius = Math.max(infStart + 36f, Math.min(minDim * 0.38f, artMax));

        for (MenuChaoticWorld.ShowcaseAnt ant : world.getAnts()) {
            boolean isAir = ant.battleLine == GameConstants.BATTLE_LINE_AIR_SUPPORT;
            if (isAir != airLayer) {
                continue;
            }
            boolean winged = RouteViewVisuals.isWinged(ant.type);
            if (isAir) {
                int airTotal = Math.max(1, ant.lineTotal);
                double basePhase = (2.0 * Math.PI * ant.lineSlot) / airTotal;
                double omega = ((ant.lineSlot & 1) == 0 ? 1.0 : -1.0) * (1.10 + (ant.lineSlot % 5) * 0.14);
                double t = basePhase + animationSeconds * omega;
                float rx = airRadius * (0.76f + 0.18f * (ant.lineSlot % 3));
                float ry = rx * 0.58f;
                double tilt = basePhase * 0.5;
                double cosTilt = Math.cos(tilt);
                double sinTilt = Math.sin(tilt);
                double lx = Math.cos(t) * rx;
                double ly = Math.sin(t) * ry;
                double wx = lx * cosTilt - ly * sinTilt;
                double wy = lx * sinTilt + ly * cosTilt;
                double lvx = -Math.sin(t) * rx * omega;
                double lvy = Math.cos(t) * ry * omega;
                double vx = lvx * cosTilt - lvy * sinTilt;
                double vy = lvx * sinTilt + lvy * cosTilt;

                int drawX = centerX + (int) Math.round(wx);
                int drawY = centerY + (int) Math.round(wy);
                int legFrame = RouteViewVisuals.resolveLegFrame(ant.type, winged, !winged, ant.wobblePhase, anim, ant.motionRate);
                int jawFrame = RouteViewVisuals.resolveJawFrame(ant.type, false, ant.wobblePhase, anim, ant.motionRate);
                int wingFrame = RouteViewVisuals.resolveWingFrame(ant.type, winged, ant.wobblePhase, anim, ant.motionRate);
                int antennaFrame = RouteViewVisuals.resolveAntennaFrame(ant.type, ant.wobblePhase, anim, ant.motionRate);
                float angle = RouteViewVisuals.movementFacingDegrees((float) vx, (float) vy);
                drawCachedAnt(g2d, ant, legFrame, jawFrame, wingFrame, antennaFrame, drawX, drawY, angle);
            } else {
                boolean art = ant.battleLine == GameConstants.BATTLE_LINE_ARTILLERY;
                float r0 = art ? artStart : infStart;
                float rMax = art ? artMax : infMax;
                int ringSlots = 16;
                int ringIndex = ant.lineSlot / ringSlots;
                int slotInRing = ant.lineSlot % ringSlots;
                int totalRings = Math.max(1, (ant.lineTotal + ringSlots - 1) / ringSlots);
                float ringStep = (rMax - r0) / Math.max(1, totalRings);
                float baseR = r0 + ringIndex * ringStep + ant.laneJitter * 12f;
                double baseAngle = ringIndex * 0.61803399 * Math.PI * 2.0 + (2.0 * Math.PI * slotInRing) / ringSlots;
                float wobble = (float) Math.sin(animationSeconds * 5.0 * ant.motionRate + ant.wobblePhase) * (art ? 1.2f : 2.4f);
                float r = baseR + wobble;
                int drawX = centerX + Math.round((float) Math.cos(baseAngle) * r);
                int drawY = centerY + Math.round((float) Math.sin(baseAngle) * r);
                float faceDegrees = (float) Math.toDegrees(Math.atan2(centerY - drawY, centerX - drawX)) + 90f;
                int legFrame = RouteViewVisuals.resolveLegFrame(ant.type, false, true, ant.wobblePhase, anim, ant.motionRate);
                int jawFrame = RouteViewVisuals.resolveJawFrame(ant.type, false, ant.wobblePhase, anim, ant.motionRate);
                int antennaFrame = RouteViewVisuals.resolveAntennaFrame(ant.type, ant.wobblePhase, anim, ant.motionRate);
                drawCachedAnt(g2d, ant, legFrame, jawFrame, 1, antennaFrame, drawX, drawY, faceDegrees);
            }
        }
    }

    private void drawBossCritter(Graphics2D g2d, Species species, int centerX, int centerY, float facingDegrees) {
        if (species == null) {
            return;
        }
        float anim = quantizedAnimSeconds();
        int legFrame = RouteViewVisuals.resolveCritterLegFrame(species, true, anim, anim, 1f);
        int antennaFrame = RouteViewVisuals.resolveCritterAntennaFrame(species, anim, anim, 1f);
        ImageIcon icon = GameConstants.getCritterSprite(species, legFrame, antennaFrame);
        if (icon == null || icon.getImage() == null) {
            return;
        }
        int iw = icon.getIconWidth();
        int ih = icon.getIconHeight();
        int drawW = iw <= 24 ? 64 : Math.max(56, Math.min(84, iw));
        int drawH = ih <= 24 ? 64 : Math.max(56, Math.min(84, ih));
        AffineTransform old = g2d.getTransform();
        g2d.translate(centerX, centerY);
        g2d.rotate(Math.toRadians(facingDegrees));
        g2d.drawImage(icon.getImage(), -drawW / 2, -drawH / 2, drawW, drawH, this);
        g2d.setTransform(old);
    }

    private void drawWanderingAnt(Graphics2D g2d, MenuChaoticWorld.ShowcaseAnt ant, int fieldW, int fieldH, boolean flying) {
        float anim = quantizedAnimSeconds();
        boolean moving = Math.abs(ant.vx) > 0.001f || Math.abs(ant.vy) > 0.001f;
        boolean winged = RouteViewVisuals.isWinged(ant.type);
        boolean isFlying = flying && winged;
        int legFrame = RouteViewVisuals.resolveLegFrame(ant.type, isFlying, moving && !isFlying, ant.wobblePhase, anim, ant.motionRate);
        int jawFrame = RouteViewVisuals.jawFrameForCarry(
                RouteViewVisuals.resolveJawFrame(ant.type, false, ant.wobblePhase, anim, ant.motionRate),
                showingCarry(ant));
        int wingFrame = RouteViewVisuals.resolveWingFrame(ant.type, winged, ant.wobblePhase, anim, ant.motionRate);
        int antennaFrame = RouteViewVisuals.resolveAntennaFrame(ant.type, ant.wobblePhase, anim, ant.motionRate);
        float angle = RouteViewVisuals.movementFacingDegrees(ant.vx, ant.vy);
        drawCachedAnt(g2d, ant, legFrame, jawFrame, wingFrame, antennaFrame, Math.round(ant.xNorm * fieldW),
                Math.round(ant.yNorm * fieldH), angle);
    }

    private void drawCritter(Graphics2D g2d, MenuChaoticWorld.ShowcaseCritter critter, int fieldW, int fieldH) {
        if (critter.species == null) {
            return;
        }
        float anim = quantizedAnimSeconds();
        boolean moving = Math.abs(critter.vx) > 0.001f || Math.abs(critter.vy) > 0.001f;
        int legFrame = RouteViewVisuals.resolveCritterLegFrame(
                critter.species, moving, critter.wobblePhase, anim, critter.motionRate);
        int antennaFrame = RouteViewVisuals.resolveCritterAntennaFrame(
                critter.species, critter.wobblePhase, anim, critter.motionRate);
        ImageIcon icon = GameConstants.getCritterSprite(critter.species, legFrame, antennaFrame);
        if (icon == null) {
            return;
        }
        Image sprite = icon.getImage();
        int w = Math.max(6, icon.getIconWidth() / SPRITE_SCALE);
        int h = Math.max(6, icon.getIconHeight() / SPRITE_SCALE);
        if (w <= 0 || h <= 0) {
            return;
        }
        int drawX = Math.round(critter.xNorm * fieldW);
        int drawY = Math.round(critter.yNorm * fieldH);
        float angle = RouteViewVisuals.movementFacingDegrees(critter.vx, critter.vy);
        AffineTransform old = g2d.getTransform();
        g2d.translate(drawX, drawY);
        g2d.rotate(Math.toRadians(angle));
        g2d.drawImage(sprite, -w / 2, -h / 2, w, h, this);
        g2d.setTransform(old);
    }

    private void drawBattleColumn(Graphics2D g2d, List<MenuChaoticWorld.ShowcaseAnt> ants, Rectangle field,
            int contactLineX, int riverBankGap, boolean attackerSide) {
        int edgePad = 4;
        int fieldRight = field.x + field.width;
        float anim = quantizedAnimSeconds();
        for (MenuChaoticWorld.ShowcaseAnt ant : ants) {
            if (ant.attackerSide != attackerSide) {
                continue;
            }
            boolean winged = RouteViewVisuals.isWinged(ant.type);
            boolean airSupport = !ant.reserve && ant.battleLine == GameConstants.BATTLE_LINE_AIR_SUPPORT;
            int legFrame = RouteViewVisuals.resolveLegFrame(ant.type, airSupport && winged, !airSupport, ant.wobblePhase,
                    anim, ant.motionRate);
            int jawFrame = RouteViewVisuals.resolveJawFrame(ant.type, ant.reserve, ant.wobblePhase, anim, ant.motionRate);
            int wingFrame = RouteViewVisuals.resolveWingFrame(ant.type, airSupport && winged, ant.wobblePhase, anim,
                    ant.motionRate);
            int antennaFrame = RouteViewVisuals.resolveAntennaFrame(ant.type, ant.wobblePhase, anim, ant.motionRate);
            ensureCachedSprite(ant, legFrame, jawFrame, wingFrame, antennaFrame);
            int w = ant.cachedDrawW > 0 ? ant.cachedDrawW : 12;
            int h = ant.cachedDrawH > 0 ? ant.cachedDrawH : 12;

            int drawY = field.y + edgePad
                    + Math.round(ant.laneY * (field.height - h - edgePad * 2f));

            int drawX;
            if (airSupport) {
                float cycle = (animationSeconds / AIR_SUPPORT_FLY_CYCLE_SEC) + ant.flyPhase;
                cycle = cycle - (float) Math.floor(cycle);
                if (cycle > AIR_SUPPORT_FLY_PORTION) {
                    continue;
                }
                float t = cycle / AIR_SUPPORT_FLY_PORTION;
                int travel = field.width + w * 2;
                if (attackerSide) {
                    drawX = field.x - w + Math.round(t * travel);
                } else {
                    drawX = fieldRight - Math.round(t * travel);
                }
            } else {
                int lineOffset = MenuChaoticWorld.battleLineOffsetPx(ant.battleLine, ant.reserve);
                if (ant.reserve) {
                    lineOffset = Math.max(WarBattleScene.ARTILLERY_LINE_OFFSET_PX,
                            lineOffset - Math.round(animationSeconds * MenuChaoticCatalog.BATTLE_RESERVE_WALK_PX_PER_SEC
                                    * ant.motionRate));
                }
                int jitter = Math.round((ant.laneJitter - 0.5f) * 2f * LINE_JITTER_PX);
                if (attackerSide) {
                    drawX = contactLineX - riverBankGap - w - edgePad - lineOffset + jitter;
                    drawX = Math.max(field.x + edgePad, drawX);
                } else {
                    drawX = contactLineX + riverBankGap + edgePad + lineOffset + jitter;
                    drawX = Math.min(fieldRight - w - edgePad, drawX);
                }
            }

            float faceAngle = RouteViewVisuals.movementFacingDegrees(attackerSide ? 1f : -1f, 0f);
            if (ant.cachedSprite == null) {
                continue;
            }
            AffineTransform old = g2d.getTransform();
            g2d.translate(drawX + w / 2.0, drawY + h / 2.0);
            g2d.rotate(Math.toRadians(faceAngle));
            g2d.drawImage(ant.cachedSprite, -w / 2, -h / 2, w, h, this);
            g2d.setTransform(old);
        }
    }

    private static boolean showingCarry(MenuChaoticWorld.ShowcaseAnt ant) {
        return ant != null && RouteViewVisuals.canHoldJawCargo(ant.type) && ant.carrying != null;
    }

    private void drawConvoyFormation(Graphics2D g2d, List<MenuChaoticWorld.ShowcaseAnt> ants, Rectangle field,
            boolean travelingRight, ConvoyScene.BackgroundKind backgroundKind) {
        if (ants.isEmpty() || field.width <= 4 || field.height <= 4) {
            return;
        }
        int centerX = field.x + field.width / 2;
        int centerY = field.y + field.height / 2;
        float radiusX = Math.min(field.width * 0.2f, 56f + ants.size() * 0.5f);
        float radiusY = Math.min(field.height * 0.34f, 44f + ants.size() * 0.38f);
        float faceAngle = RouteViewVisuals.convoyFacingDegrees(travelingRight);
        float anim = quantizedAnimSeconds();
        boolean skyConvoy = backgroundKind == ConvoyScene.BackgroundKind.SKY;
        for (MenuChaoticWorld.ShowcaseAnt ant : ants) {
            boolean winged = RouteViewVisuals.isWinged(ant.type);
            boolean flying = skyConvoy && winged;
            int legFrame = RouteViewVisuals.resolveLegFrame(ant.type, flying, !flying, ant.wobblePhase, anim, ant.motionRate);
            int jawFrame = RouteViewVisuals.jawFrameForCarry(
                    RouteViewVisuals.resolveJawFrame(ant.type, false, ant.wobblePhase, anim, ant.motionRate),
                    showingCarry(ant));
            int wingFrame = RouteViewVisuals.resolveWingFrame(ant.type, winged, ant.wobblePhase, anim, ant.motionRate);
            int antennaFrame = RouteViewVisuals.resolveAntennaFrame(ant.type, ant.wobblePhase, anim, ant.motionRate);
            int drawX = centerX + Math.round(ant.offsetX * radiusX);
            int drawY = centerY + Math.round(ant.offsetY * radiusY);
            drawCachedAnt(g2d, ant, legFrame, jawFrame, wingFrame, antennaFrame, drawX, drawY, faceAngle);
        }
    }

    private int computeConvoyScrollOffset(int fieldW, MenuChaoticWorld world, boolean travelingRight) {
        Image tile = tileForConvoy(world);
        int tileW = tileWidth(tile);
        if (tileW <= 0) {
            tileW = 64;
        }
        int raw = (int) (animationSeconds * CONVOY_SCROLL_SPEED_PX) % tileW;
        if (travelingRight) {
            return tileW - raw;
        }
        return raw;
    }

    private void drawConvoyField(Graphics2D g2d, int fieldX, int fieldY, int fieldW, int fieldH, int scrollOffset,
            MenuChaoticWorld world) {
        Image tile = tileForConvoy(world);
        tileScrollRegion(g2d, tile, fieldX, fieldY, fieldW, fieldH, scrollOffset);
    }

    private Image tileForConvoy(MenuChaoticWorld world) {
        ConvoyScene.BackgroundKind kind = world.getConvoyBackground();
        if (kind == null) {
            return tileForBiome(world.getPrimaryBiome());
        }
        return switch (kind) {
            case SEA -> iconImage(GameConstants.CONVOY_TILE_SEA);
            case SKY -> iconImage(GameConstants.CONVOY_TILE_SKY);
            case TUNNEL -> iconImage(GameConstants.CONVOY_TILE_UNDERGROUND);
            case LAND_BIOME -> tileForBiome(world.getPrimaryBiome());
        };
    }

    private static Image iconImage(ImageIcon icon) {
        return icon != null ? icon.getImage() : null;
    }

    private void drawFullBiomeField(Graphics2D g2d, int fieldX, int fieldY, int fieldW, int fieldH, Biome biome) {
        tileRegion(g2d, tileForBiome(biome), fieldX, fieldY, fieldW, fieldH);
    }

    private void drawBattlefieldBiomes(Graphics2D g2d, int fieldX, int fieldY, int fieldW, int fieldH, int splitX,
            Biome leftBiome, Biome rightBiome) {
        Image leftTile = tileForBiome(leftBiome);
        Image rightTile = tileForBiome(rightBiome);
        int tileW = tileWidth(leftTile);
        int tileH = tileHeight(leftTile);
        Shape oldClip = g2d.getClip();
        int leftW = splitX - fieldX;
        int rightW = fieldX + fieldW - splitX;
        if (leftW > 0) {
            g2d.setClip(fieldX, fieldY, leftW, fieldH);
            tileRegion(g2d, leftTile, fieldX, fieldY, fieldW, fieldH, tileW, tileH);
        }
        if (rightW > 0) {
            g2d.setClip(splitX, fieldY, rightW, fieldH);
            tileRegion(g2d, rightTile, fieldX, fieldY, fieldW, fieldH, tileW, tileH);
        }
        g2d.setClip(oldClip);
    }

    private void drawCenterRiver(Graphics2D g2d, int fieldX, int fieldY, int fieldW, int fieldH) {
        if (riverImage == null) {
            return;
        }
        int riverW = tileWidth(riverImage);
        int riverH = tileHeight(riverImage);
        if (riverW <= 0 || riverH <= 0) {
            return;
        }
        int riverX = fieldX + (fieldW - riverW) / 2;
        for (int y = fieldY; y < fieldY + fieldH; y += riverH) {
            g2d.drawImage(riverImage, riverX, y, riverW, riverH, this);
        }
    }

    private void tileRegion(Graphics2D g2d, Image tile, int originX, int originY, int regionW, int regionH) {
        int tileW = tileWidth(tile);
        int tileH = tileHeight(tile);
        tileRegion(g2d, tile, originX, originY, regionW, regionH, tileW, tileH);
    }

    private void tileRegion(Graphics2D g2d, Image tile, int originX, int originY, int regionW, int regionH, int tileW,
            int tileH) {
        if (tile == null || tileW <= 0 || tileH <= 0) {
            g2d.setColor(AssetStyles.UI_BG_SECONDARY);
            g2d.fillRect(originX, originY, regionW, regionH);
            return;
        }
        for (int y = originY; y < originY + regionH; y += tileH) {
            for (int x = originX; x < originX + regionW; x += tileW) {
                g2d.drawImage(tile, x, y, this);
            }
        }
    }

    private void tileScrollRegion(Graphics2D g2d, Image tile, int fieldX, int fieldY, int fieldW, int fieldH,
            int scrollOffset) {
        int tileW = tileWidth(tile);
        int tileH = tileHeight(tile);
        if (tile == null || tileW <= 0 || tileH <= 0) {
            g2d.setColor(AssetStyles.UI_BG_SECONDARY);
            g2d.fillRect(fieldX, fieldY, fieldW, fieldH);
            return;
        }
        int startX = fieldX - tileW + (scrollOffset % tileW);
        if (startX > fieldX) {
            startX -= tileW;
        }
        for (int y = fieldY; y < fieldY + fieldH; y += tileH) {
            for (int x = startX; x < fieldX + fieldW; x += tileW) {
                if (x + tileW < fieldX || x > fieldX + fieldW) {
                    continue;
                }
                g2d.drawImage(tile, x, y, this);
            }
        }
    }

    private void drawCachedAnt(Graphics2D g2d, MenuChaoticWorld.ShowcaseAnt ant, int legFrame, int jawFrame,
            int wingFrame, int antennaFrame, int drawX, int drawY, float angleDegrees) {
        ensureCachedSprite(ant, legFrame, jawFrame, wingFrame, antennaFrame);
        if (ant.cachedSprite == null) {
            return;
        }
        int w = ant.cachedDrawW;
        int h = ant.cachedDrawH;
        AffineTransform old = g2d.getTransform();
        g2d.translate(drawX, drawY);
        g2d.rotate(Math.toRadians(angleDegrees));
        g2d.drawImage(ant.cachedSprite, -w / 2, -h / 2, w, h, this);
        if (showingCarry(ant)) {
            RouteViewVisuals.paintJawCarryIcons(g2d, RouteViewVisuals.carryIcons(ant.carrying, ant.carryingSec), w, h,
                    this);
        }
        g2d.setTransform(old);
    }

    private void ensureCachedSprite(MenuChaoticWorld.ShowcaseAnt ant, int legFrame, int jawFrame, int wingFrame,
            int antennaFrame) {
        if (ant.cachedSprite != null && ant.cachedLegFrame == legFrame && ant.cachedJawFrame == jawFrame
                && ant.cachedWingFrame == wingFrame && ant.cachedAntennaFrame == antennaFrame) {
            return;
        }
        ImageIcon icon = GameConstants.getAntSprite(ant.type, ant.species, ant.profile, legFrame, jawFrame, wingFrame,
                antennaFrame, false);
        if (icon == null) {
            ant.cachedSprite = null;
            ant.cachedLegFrame = legFrame;
            ant.cachedJawFrame = jawFrame;
            ant.cachedWingFrame = wingFrame;
            ant.cachedAntennaFrame = antennaFrame;
            return;
        }
        ant.cachedSprite = icon.getImage();
        ant.cachedDrawW = Math.max(6, icon.getIconWidth() / SPRITE_SCALE);
        ant.cachedDrawH = Math.max(6, icon.getIconHeight() / SPRITE_SCALE);
        ant.cachedLegFrame = legFrame;
        ant.cachedJawFrame = jawFrame;
        ant.cachedWingFrame = wingFrame;
        ant.cachedAntennaFrame = antennaFrame;
    }

    private Image tileForBiome(Biome biome) {
        if (biome == null) {
            return biomeTileCache.get(GameConstants.BIOME_PLAINS.getId());
        }
        Image tile = biomeTileCache.get(biome.getId());
        if (tile != null) {
            return tile;
        }
        return biomeTileCache.get(GameConstants.BIOME_PLAINS.getId());
    }

    private int tileWidth(Image tile) {
        if (tile == null) {
            return 64;
        }
        int w = tile.getWidth(this);
        return w > 0 ? w : 64;
    }

    private int tileHeight(Image tile) {
        if (tile == null) {
            return 64;
        }
        int h = tile.getHeight(this);
        return h > 0 ? h : 64;
    }

    private void loadSceneSprites() {
        antHillImage = loadSprite("/sprites/buildings/AntHill.png", "sprites/buildings/AntHill.png");
        riverImage = loadSprite("/sprites/buildings/River.png", "sprites/buildings/River.png");
        basicYardImage = loadSprite("/sprites/buildings/BasicYard.png", "sprites/buildings/BasicYard.png");
        webYardImage = loadSprite("/sprites/buildings/WebYard.png", "sprites/buildings/WebYard.png");
    }

    private Image loadSprite(String primaryPath, String fallbackPath) {
        Image img = UiResourceLoader.loadImage(MenuChaoticPanel.class, primaryPath);
        if (img == null) {
            img = UiResourceLoader.loadImage(MenuChaoticPanel.class, fallbackPath);
        }
        return img;
    }

    private void loadBiomeTiles() {
        for (Biome b : GameConstants.getBiomes()) {
            if (b != null && b.getTile() != null) {
                biomeTileCache.put(b.getId(), b.getTile().getImage());
            }
        }
    }

    private void putBiomeTile(Biome biome, String path) {
        Image image = UiResourceLoader.loadImage(MenuChaoticPanel.class, "/" + path);
        if (image == null) {
            image = UiResourceLoader.loadImage(MenuChaoticPanel.class, path);
        }
        if (image != null) {
            biomeTileCache.put(biome.getId(), image);
        }
    }
}
