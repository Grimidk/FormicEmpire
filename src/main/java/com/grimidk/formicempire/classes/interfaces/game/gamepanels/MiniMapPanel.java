package com.grimidk.formicempire.classes.interfaces.game.gamepanels;

import com.grimidk.formicempire.classes.constants.world.Biome;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.interfaces.game.rendering.HexMapGeometry;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MiniMapPanel extends ZeroGamePanel {
    private static final double[] UNIT_CORNER_COS = new double[6];
    private static final double[] UNIT_CORNER_SIN = new double[6];

    static {
        for (int i = 0; i < 6; i++) {
            double angleRad = Math.PI / 180.0 * (60 * i - 30);
            UNIT_CORNER_COS[i] = Math.cos(angleRad);
            UNIT_CORNER_SIN[i] = Math.sin(angleRad);
        }
    }

    private final Engine engine;
    private final Runnable openMapAction;
    private final Map<Integer, Color> biomeColorCache = new HashMap<>();
    private BufferedImage cachedBakedBaseImage;
    private int cachedBakedW = -1;
    private int cachedBakedH = -1;
    private int cachedBakedKnownCount = -1;
    private boolean cachedBakedCheatReveal = false;
    private double cachedHexRadius;
    private double cachedOriginX;
    private double cachedOriginY;
    private double cachedWorldBoxX;
    private double cachedWorldBoxY;
    private double cachedWorldBoxW;
    private double cachedWorldBoxH;
    private World explicitWorld;

    public MiniMapPanel(Engine engine, Runnable openMapAction) {
        this(engine, null, openMapAction);
    }

    public MiniMapPanel(World world) {
        this(null, world, null);
    }

    public MiniMapPanel(Engine engine, World explicitWorld, Runnable openMapAction) {
        super(null);
        this.engine = engine;
        this.explicitWorld = explicitWorld;
        this.openMapAction = openMapAction;
        initComponents();
        initLayout();
    }

    public World getWorld() {
        return explicitWorld != null ? explicitWorld : (engine != null ? engine.getWorld() : null);
    }

    public void setExplicitWorld(World explicitWorld) {
        this.explicitWorld = explicitWorld;
        invalidateMapCache();
        repaint();
    }

    @Override
    protected void initComponents() {
        setPreferredSize(new Dimension(250, 180));
        setMinimumSize(new Dimension(200, 120));
        setTitledBorder(LanguageStrings.PANEL_MINIMAP);
        if (openMapAction != null) {
            AssetStyles.markClickable(this);
            addMouseListener(new MouseAdapter() {
                private Point pressPoint;

                @Override
                public void mousePressed(MouseEvent e) {
                    if (e.getButton() != MouseEvent.BUTTON1) {
                        return;
                    }
                    pressPoint = e.getPoint();
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    if (e.getButton() != MouseEvent.BUTTON1 || pressPoint == null) {
                        return;
                    }
                    Point release = e.getPoint();
                    int dx = release.x - pressPoint.x;
                    int dy = release.y - pressPoint.y;
                    pressPoint = null;
                    if (dx * dx + dy * dy > 36) {
                        return;
                    }
                    if (getWorld() == null) {
                        return;
                    }
                    openMapAction.run();
                }
            });
        }
    }

    @Override
    protected void initLayout() {
    }

    public void invalidateMapCache() {
        cachedBakedBaseImage = null;
        cachedBakedW = -1;
        cachedBakedH = -1;
        cachedBakedKnownCount = -1;
    }

    @Override
    public void refreshTheme() {
        biomeColorCache.clear();
        invalidateMapCache();
        super.refreshTheme();
        repaint();
    }

    public void refreshMap() {
        repaint();
    }

    public void reset() {
        biomeColorCache.clear();
        invalidateMapCache();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        World world = getWorld();
        if (world == null) {
            return;
        }

        Insets insets = getInsets();
        int availW = getWidth() - insets.left - insets.right - 8;
        int availH = getHeight() - insets.top - insets.bottom - 8;
        if (availW <= 0 || availH <= 0) {
            return;
        }

        int panelW = getWidth();
        int panelH = getHeight();
        Dynasty playerDynasty = world.findPlayerDynasty();
        int knownCount = playerDynasty != null ? playerDynasty.getKnownHexCount() : 0;
        boolean cheatReveal = engine != null && engine.isCheatRevealMap();

        if (cachedBakedBaseImage == null || cachedBakedW != panelW || cachedBakedH != panelH
                || cachedBakedKnownCount != knownCount || cachedBakedCheatReveal != cheatReveal) {
            double hexRadius;
            double originX;
            double originY;
            double worldBoxX = 0;
            double worldBoxY = 0;
            double worldBoxW = 0;
            double worldBoxH = 0;

            if (world.getWorldWidth() > 0 && world.getWorldHeight() > 0) {
                int wW = world.getWorldWidth();
                int wH = world.getWorldHeight();
                double spanX = (wW + 0.5) * Math.sqrt(3.0);
                double spanY = (wH - 1) * 1.5 + 2.0;
                hexRadius = Math.min(availW / spanX, availH / spanY);
                if (hexRadius < 0.1) {
                    hexRadius = 0.1;
                }
                worldBoxW = Math.min(availW, spanX * hexRadius);
                worldBoxH = Math.min(availH, spanY * hexRadius);
                worldBoxX = insets.left + 4 + (availW - worldBoxW) / 2.0;
                worldBoxY = insets.top + 4 + (availH - worldBoxH) / 2.0;
                originX = worldBoxX + worldBoxW / 2.0 + 0.25 * Math.sqrt(3.0) * hexRadius;
                originY = worldBoxY + worldBoxH / 2.0 + 0.75 * hexRadius;
            } else {
                int rad = world.getWorldRadius();
                double span = HexMapGeometry.hexesAcross(rad);
                hexRadius = Math.min(availW / span, availH / (span * 0.866));
                if (hexRadius < 1.0) hexRadius = 1.0;
                originX = insets.left + 4 + availW / 2.0;
                originY = insets.top + 4 + availH / 2.0;
            }

            bakeBaseImage(world, panelW, panelH, originX, originY, hexRadius,
                    worldBoxX, worldBoxY, worldBoxW, worldBoxH);
        }

        if (cachedBakedBaseImage == null) {
            return;
        }

        Graphics2D g2d = (Graphics2D) g.create();
        try {
            g2d.drawImage(cachedBakedBaseImage, 0, 0, null);

            double originX = cachedOriginX;
            double originY = cachedOriginY;
            double hexRadius = cachedHexRadius;
            double worldBoxX = cachedWorldBoxX;
            double worldBoxY = cachedWorldBoxY;
            double worldBoxW = cachedWorldBoxW;
            double worldBoxH = cachedWorldBoxH;

            if (world.getWorldWidth() > 0) {
                Shape prevClip = g2d.getClip();
                int clipX = (int) Math.floor(worldBoxX);
                int clipY = (int) Math.floor(worldBoxY);
                int clipW = Math.max(1, (int) Math.ceil(worldBoxX + worldBoxW) - clipX);
                int clipH = Math.max(1, (int) Math.ceil(worldBoxY + worldBoxH) - clipY);
                g2d.clipRect(clipX, clipY, clipW, clipH);
                try {
                    if (engine != null && engine.isMapViewportActive() && engine.getMapViewportSpanCols() > 0) {
                        double spanCols = Math.min(world.getWorldWidth(), engine.getMapViewportSpanCols());
                        double centerCol = engine.getMapViewportCenterCol();
                        double viewW = spanCols * Math.sqrt(3.0) * hexRadius;
                        double viewCenterX = originX + (centerCol * Math.sqrt(3.0) * hexRadius);
                        double leftX = viewCenterX - viewW / 2.0;

                        while (leftX < worldBoxX) leftX += worldBoxW;
                        while (leftX >= worldBoxX + worldBoxW) leftX -= worldBoxW;

                        g2d.setColor(new Color(255, 255, 255, 40));
                        g2d.fillRect((int) Math.round(leftX), (int) Math.round(worldBoxY), (int) Math.round(viewW), (int) Math.round(worldBoxH));
                        g2d.setColor(new Color(255, 255, 255, 220));
                        g2d.setStroke(new BasicStroke(1.5f));
                        g2d.drawRect((int) Math.round(leftX), (int) Math.round(worldBoxY), (int) Math.round(viewW), (int) Math.round(worldBoxH));

                        if (leftX + viewW > worldBoxX + worldBoxW) {
                            double wrapW = (leftX + viewW) - (worldBoxX + worldBoxW);
                            g2d.setColor(new Color(255, 255, 255, 40));
                            g2d.fillRect((int) Math.round(worldBoxX), (int) Math.round(worldBoxY), (int) Math.round(wrapW), (int) Math.round(worldBoxH));
                            g2d.setColor(new Color(255, 255, 255, 220));
                            g2d.drawRect((int) Math.round(worldBoxX), (int) Math.round(worldBoxY), (int) Math.round(wrapW), (int) Math.round(worldBoxH));
                        }
                    } else {
                        Hex active = world.getActiveHex();
                        if (active != null && isHexDiscovered(active)) {
                            int r = active.getR();
                            int col = active.getQ() + (r >> 1);
                            double hx = originX + col * Math.sqrt(3.0) * hexRadius + ((r & 1) != 0 ? (Math.sqrt(3.0) / 2.0) * hexRadius : 0.0);
                            double hy = originY + (1.5 * r) * hexRadius;
                            int markerSize = Math.max(6, (int) Math.round(hexRadius * 3.0));
                            g2d.setColor(new Color(255, 255, 255, 50));
                            g2d.fillRect((int) Math.round(hx - markerSize / 2.0), (int) Math.round(hy - markerSize / 2.0), markerSize, markerSize);
                            g2d.setColor(AssetStyles.FONT_COLOR_ERROR);
                            g2d.setStroke(new BasicStroke(1.5f));
                            g2d.drawRect((int) Math.round(hx - markerSize / 2.0), (int) Math.round(hy - markerSize / 2.0), markerSize, markerSize);
                        }
                    }
                } finally {
                    g2d.setClip(prevClip);
                }
            }
        } finally {
            g2d.dispose();
        }
    }

    private void bakeBaseImage(World world, int panelW, int panelH, double originX, double originY,
                               double hexRadius, double worldBoxX, double worldBoxY,
                               double worldBoxW, double worldBoxH) {
        List<Hex> hexes = world.getHexes();
        if (hexes == null || hexes.isEmpty()) {
            cachedBakedBaseImage = null;
            return;
        }

        List<Hex> snapshot;
        try {
            snapshot = new ArrayList<>(hexes);
        } catch (ConcurrentModificationException ignored) {
            return;
        }

        List<Hex> validHexes = new ArrayList<>(snapshot.size());
        for (Hex hex : snapshot) {
            if (hex != null) {
                validHexes.add(hex);
            }
        }
        if (validHexes.isEmpty()) {
            cachedBakedBaseImage = null;
            return;
        }

        final boolean cheatReveal = engine != null && engine.isCheatRevealMap();
        final Dynasty player = world.isSpectatorMode() ? null : world.findPlayerDynasty();
        final boolean revealAll = explicitWorld != null
                || engine == null
                || world.isSpectatorMode()
                || cheatReveal
                || player == null;
        if (!revealAll && player.getKnownHexCount() == 0) {
            player.initKnownHexes(world);
        }

        BufferedImage baked = new BufferedImage(panelW, panelH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D bg2d = baked.createGraphics();
        try {
            bg2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            Shape prevBakeClip = bg2d.getClip();
            int boxX = (int) Math.floor(worldBoxX);
            int boxY = (int) Math.floor(worldBoxY);
            int boxW = Math.max(1, (int) Math.floor(worldBoxW));
            int boxH = Math.max(1, (int) Math.floor(worldBoxH));
            if (world.getWorldWidth() > 0) {
                bg2d.setColor(getBiomeColor(GameConstants.BIOME_DEEP_OCEAN));
                bg2d.fillRect(boxX, boxY, boxW, boxH);
                bg2d.clipRect(boxX, boxY, boxW, boxH);
            }

            double fillRadius = hexRadius < 2.5 ? hexRadius + 0.45 : hexRadius + 0.2;
            double[] fillDx = new double[6];
            double[] fillDy = new double[6];
            double[] riverDx = new double[6];
            double[] riverDy = new double[6];
            for (int i = 0; i < 6; i++) {
                fillDx[i] = fillRadius * UNIT_CORNER_COS[i];
                fillDy[i] = fillRadius * UNIT_CORNER_SIN[i];
                riverDx[i] = hexRadius * UNIT_CORNER_COS[i];
                riverDy[i] = hexRadius * UNIT_CORNER_SIN[i];
            }
            final double sqrt3 = Math.sqrt(3.0) * hexRadius;
            final double halfSqrt3 = (Math.sqrt(3.0) * 0.5) * hexRadius;
            final double rowStep = 1.5 * hexRadius;
            int[] px = new int[6];
            int[] py = new int[6];

            List<Hex> fogHexes = revealAll ? null : new ArrayList<>();
            List<Hex> riverHexes = new ArrayList<>();
            Color lastColor = null;

            for (Hex hex : validHexes) {
                if (hex.hasAnyRiver()) {
                    riverHexes.add(hex);
                }
                if (!revealAll && !player.isHexKnown(hex)) {
                    fogHexes.add(hex);
                    continue;
                }
                Color c = getBiomeColor(hex.getBiome());
                if (c == null) {
                    continue;
                }
                if (c != lastColor) {
                    bg2d.setColor(c);
                    lastColor = c;
                }
                int q = hex.getQ();
                int r = hex.getR();
                double cx = originX + sqrt3 * q + halfSqrt3 * r;
                double cy = originY + rowStep * r;
                for (int i = 0; i < 6; i++) {
                    px[i] = (int) Math.round(cx + fillDx[i]);
                    py[i] = (int) Math.round(cy + fillDy[i]);
                }
                bg2d.fillPolygon(px, py, 6);
            }

            if (fogHexes != null && !fogHexes.isEmpty()) {
                bg2d.setPaint(AssetStyles.getFogTexturePaint());
                for (Hex hex : fogHexes) {
                    int q = hex.getQ();
                    int r = hex.getR();
                    double cx = originX + sqrt3 * q + halfSqrt3 * r;
                    double cy = originY + rowStep * r;
                    for (int i = 0; i < 6; i++) {
                        px[i] = (int) Math.round(cx + fillDx[i]);
                        py[i] = (int) Math.round(cy + fillDy[i]);
                    }
                    bg2d.fillPolygon(px, py, 6);
                }
            }

            if (!riverHexes.isEmpty()) {
                bg2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                java.awt.geom.Line2D.Double riverLine = new java.awt.geom.Line2D.Double();
                if (hexRadius <= 4.0) {
                    float width = (float) Math.max(0.4, Math.min(0.9, hexRadius * 0.30));
                    bg2d.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    bg2d.setColor(new Color(0, 180, 240, 230));
                    paintMiniMapRivers(bg2d, riverHexes, revealAll, player, originX, originY, sqrt3, halfSqrt3, rowStep, riverDx, riverDy, riverLine);
                } else {
                    float outerWidth = (float) Math.max(2.2, hexRadius * 0.18);
                    float innerWidth = (float) Math.max(1.2, outerWidth * 0.50);
                    bg2d.setStroke(new BasicStroke(outerWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    bg2d.setColor(new Color(0, 50, 140, 240));
                    paintMiniMapRivers(bg2d, riverHexes, revealAll, player, originX, originY, sqrt3, halfSqrt3, rowStep, riverDx, riverDy, riverLine);
                    bg2d.setStroke(new BasicStroke(innerWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    bg2d.setColor(new Color(0, 225, 255, 255));
                    paintMiniMapRivers(bg2d, riverHexes, revealAll, player, originX, originY, sqrt3, halfSqrt3, rowStep, riverDx, riverDy, riverLine);
                }
            }
            if (world.getWorldWidth() > 0) {
                bg2d.setClip(prevBakeClip);
                bg2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
                bg2d.setColor(AssetStyles.BORDER_COLOR);
                bg2d.drawRect(boxX, boxY, Math.max(1, boxW - 1), Math.max(1, boxH - 1));
            }
        } finally {
            bg2d.dispose();
        }

        cachedBakedBaseImage = baked;
        cachedBakedW = panelW;
        cachedBakedH = panelH;
        cachedBakedKnownCount = player != null ? player.getKnownHexCount() : 0;
        cachedBakedCheatReveal = cheatReveal;
        cachedOriginX = originX;
        cachedOriginY = originY;
        cachedHexRadius = hexRadius;
        cachedWorldBoxX = worldBoxX;
        cachedWorldBoxY = worldBoxY;
        cachedWorldBoxW = worldBoxW;
        cachedWorldBoxH = worldBoxH;
    }

    private void paintMiniMapRivers(
            Graphics2D g2d,
            List<Hex> riverHexes,
            boolean revealAll,
            Dynasty player,
            double originX,
            double originY,
            double sqrt3,
            double halfSqrt3,
            double rowStep,
            double[] riverDx,
            double[] riverDy,
            java.awt.geom.Line2D.Double riverLine) {
        for (Hex hex : riverHexes) {
            int q = hex.getQ();
            int r = hex.getR();
            boolean selfKnown = revealAll || player.isHexKnown(hex);
            double cx = originX + sqrt3 * q + halfSqrt3 * r;
            double cy = originY + rowStep * r;
            for (int dir = 0; dir < 6; dir++) {
                if (!hex.hasRiverEdge(dir)) {
                    continue;
                }
                Hex neighbor = hex.getNeighbor(dir);
                if (neighbor != null && !HexMapGeometry.ownsSharedEdge(hex, neighbor)) {
                    continue;
                }
                if (!selfKnown && (neighbor == null || !player.isHexKnown(neighbor))) {
                    continue;
                }
                int nextCorner = (dir + 1) % 6;
                riverLine.setLine(
                        cx + riverDx[dir],
                        cy + riverDy[dir],
                        cx + riverDx[nextCorner],
                        cy + riverDy[nextCorner]);
                g2d.draw(riverLine);
            }
        }
    }

    private Color getBiomeColor(Biome biome) {
        if (biome == null) {
            return AssetStyles.BACKGROUND_COLOR;
        }
        Color cached = biomeColorCache.get(biome.getId());
        if (cached != null) {
            return cached;
        }
        Color mapColor = biome.getMapColor();
        if (mapColor == null) {
            return AssetStyles.BACKGROUND_COLOR;
        }
        float fade = AssetStyles.mapInactiveHexFade();
        Color faded = AssetStyles.fadeTowardBackground(mapColor, fade);
        biomeColorCache.put(biome.getId(), faded);
        return faded;
    }

    private boolean isHexDiscovered(Hex hex) {
        if (hex == null) return false;
        if (explicitWorld != null || engine == null || engine.isCheatRevealMap()) return true;
        World world = getWorld();
        if (world == null || world.isSpectatorMode()) return true;
        Dynasty playerDynasty = world.findPlayerDynasty();
        if (playerDynasty == null) return true;
        if (playerDynasty.getKnownHexCount() == 0) {
            playerDynasty.initKnownHexes(world);
        }
        return playerDynasty.isHexKnown(hex);
    }

    private static double axialX(int q, int r) {
        return Math.sqrt(3.0) * q + Math.sqrt(3.0) / 2.0 * r;
    }

    private static double axialY(int r) {
        return 1.5 * r;
    }
}
