package com.grimidk.formicempire.classes.interfaces.game.dialogs;

import com.grimidk.formicempire.classes.constants.dynasty.Rank;
import com.grimidk.formicempire.classes.constants.dynasty.DiplomaticReputation;
import com.grimidk.formicempire.classes.constants.misc.GameSpeed;
import com.grimidk.formicempire.classes.constants.world.Biome;
import com.grimidk.formicempire.classes.constants.world.DisasterType;
import com.grimidk.formicempire.classes.constants.world.TimeOfDay;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.entities.dynasty.War;
import com.grimidk.formicempire.classes.entities.world.Continent;
import com.grimidk.formicempire.classes.entities.world.FaultLine;
import com.grimidk.formicempire.classes.entities.world.GeographicFeature;
import com.grimidk.formicempire.classes.entities.services.shared.HexWaterCrossing;
import com.grimidk.formicempire.classes.entities.services.shared.SandboxCheatService;
import com.grimidk.formicempire.classes.entities.services.world.WarCreatureCombatService;
import com.grimidk.formicempire.classes.entities.services.world.WorldHistoryEvent;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.util.GameRandom;
import com.grimidk.formicempire.classes.interfaces.MainFrame;
import com.grimidk.formicempire.classes.interfaces.game.DialogTutorialCatalog;
import com.grimidk.formicempire.classes.interfaces.game.DialogTutorialCatalog.DialogTutorialPage;
import com.grimidk.formicempire.classes.interfaces.game.rendering.HexGridMesh;
import com.grimidk.formicempire.classes.interfaces.game.rendering.HexMapGeometry;
import com.grimidk.formicempire.classes.interfaces.game.rendering.HexMapOverlays;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;
import com.grimidk.formicempire.classes.interfaces.ui.DynastyColorSwatch;
import com.grimidk.formicempire.classes.interfaces.ui.plaf.FlatChevronButton;
import com.grimidk.formicempire.classes.interfaces.ui.styles.UiScrollBarStyles;
import com.grimidk.formicempire.classes.interfaces.ui.styles.UiTableStyles;
import com.grimidk.formicempire.classes.interfaces.ui.util.EdgeTriggeredKeyBindings;
import com.grimidk.formicempire.classes.interfaces.ui.util.GameControlKeyBindings;
import com.grimidk.formicempire.classes.interfaces.ui.util.UiOptionPane;
import com.grimidk.formicempire.classes.interfaces.ui.util.UiResourceLoader;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public class MapDialog extends ZeroDialog {

    private static final Dimension SPEED_ICON_SLOT_SIZE = new Dimension(32, 32);

    private final Engine engine;
    private World world;
    private final HexMapPanel mapPanel;
    private final LegendPanel legendPanel;
    private final JLabel dateTimeLabel;
    private final JButton speedDownButton;
    private final JButton speedUpButton;
    private final JLabel tickLabel;
    private final JButton playPauseButton;
    private final JButton homeButton;
    private final JButton zoomOutButton;
    private final JButton zoomInButton;
    private final JSlider zoomSlider;
    private final JPanel zoomRail;
    private final JButton layersButton;
    private final JButton modesButton;
    private final JButton conquerButton;
    private final JButton possessButton;
    private final JButton depossessButton;
    private final JButton fogCheatButton;
    private final JButton disasterCheatButton;
    private final JButton warCheatButton;
    private final JButton weatherCheatButton;
    private final JButton closeButton;
    private final Runnable onHexChange;
    private final Runnable onOpenWarDialog;
    private final Runnable onBackToMenu;
    private boolean showBorders = true;
    private boolean showRivers = true;
    private boolean showMeridian = true;
    private boolean showEquator = true;
    private boolean showBiomeIcons = true;
    private boolean showColonyRanks = true;
    private boolean showTrades = true;
    private boolean showTunnels = true;
    private boolean showDayNight = true;
    private boolean showWeather = true;
    private boolean showDisasters = true;
    private World lastLegendWorld;
    private int lastLegendYear = Integer.MIN_VALUE;
    private int lastLegendDay = Integer.MIN_VALUE;
    private int lastLegendActiveWars = -1;
    private int lastLegendHistoryCount = -1;
    private int lastLegendSortMode = -1;
    private boolean lastLegendExcludeDead = true;
    public enum MapMode {
        BIOME, HEIGHT, TECTONIC_PLATES, DYNASTIC, TIMEZONES
    }
    private MapMode mapMode = MapMode.BIOME;
    public static final Color FAULT_CONVERGENT_COLOR = new Color(175, 65, 230);
    public static final Color FAULT_DIVERGENT_COLOR = new Color(245, 215, 30);
    public static final Color FAULT_TRANSFORM_COLOR = new Color(50, 150, 255);
    public static final Color TIMEZONE_BORDER_COLOR = new Color(245, 245, 250, 200);
    public static final Color INTERNATIONAL_DATE_LINE_COLOR = new Color(255, 115, 95, 235);
    private static final Color[] TIMEZONE_COLORS = {
        new Color(70, 165, 165),
        new Color(205, 155, 70),
        new Color(85, 130, 195),
        new Color(105, 175, 105),
        new Color(195, 100, 90),
        new Color(145, 105, 185),
        new Color(165, 175, 80)
    };
    private static final Color UNCOLONIZED_DYNASTIC_LAND_COLOR = new Color(145, 145, 145);
    private static final Color UNCOLONIZED_DYNASTIC_SEA_COLOR = new Color(70, 76, 86);

    static Color resolveTimezoneColorForHex(Hex hex) {
        if (hex == null) {
            return TIMEZONE_COLORS[0];
        }
        Color base = TIMEZONE_COLORS[Math.floorMod(hex.getTimeOffset() + 12, TIMEZONE_COLORS.length)];
        if (HexWaterCrossing.isWaterBiome(hex.getBiome())) {
            return new Color(
                    Math.round(base.getRed() * 0.72f),
                    Math.round(base.getGreen() * 0.72f),
                    Math.round(base.getBlue() * 0.72f));
        }
        return base;
    }

    static Color resolveTimezoneBoundaryColor(Hex a, Hex b) {
        if (a == null || b == null || a.getTimeOffset() == b.getTimeOffset()) {
            return null;
        }
        return Math.abs(a.getTimeOffset() - b.getTimeOffset()) > 1
                ? INTERNATIONAL_DATE_LINE_COLOR
                : TIMEZONE_BORDER_COLOR;
    }

    static String formatTimezoneBandLabel(int offset) {
        if (offset == 0) {
            return "UTC";
        }
        return offset > 0 ? ("+" + offset) : String.valueOf(offset);
    }

    static Color resolveDynasticColorForHex(Hex hex) {
        if (hex != null && hex.getColony() != null && hex.getColony().getDynasty() != null) {
            Color dynColor = HexMapGeometry.dynastyPaintColor(hex.getColony().getDynasty(), null);
            if (dynColor != null) {
                return dynColor;
            }
        }
        if (hex != null && HexWaterCrossing.isWaterBiome(hex.getBiome())) {
            return UNCOLONIZED_DYNASTIC_SEA_COLOR;
        }
        return UNCOLONIZED_DYNASTIC_LAND_COLOR;
    }

    static boolean shouldIncludeDynastyInLegend(Dynasty dynasty, boolean excludeDead) {
        if (dynasty == null) {
            return false;
        }
        if (excludeDead) {
            return !dynasty.isDefeated() && (dynasty.isPlayer() || dynasty.isActiveForDiplomacy());
        }
        return true;
    }
    private static final Color[] PLATE_COLORS = {
        new Color(185, 85, 85),
        new Color(65, 145, 185),
        new Color(75, 165, 105),
        new Color(185, 145, 65),
        new Color(145, 95, 185),
        new Color(75, 175, 165),
        new Color(195, 105, 145),
        new Color(135, 165, 65),
        new Color(165, 115, 85),
        new Color(105, 125, 195),
        new Color(165, 165, 75),
        new Color(135, 95, 145),
        new Color(95, 165, 145),
        new Color(195, 135, 105),
        new Color(115, 145, 115),
        new Color(155, 105, 115)
    };
    public static final Color[] HEIGHT_COLORS = {
        new Color(110, 15, 20),
        new Color(160, 25, 25),
        new Color(200, 45, 30),
        new Color(225, 75, 30),
        new Color(240, 115, 35),
        new Color(250, 155, 40),
        new Color(252, 190, 45),
        new Color(252, 220, 60),
        new Color(254, 242, 120),
        new Color(255, 250, 190),
        new Color(255, 255, 255)
    };
    private boolean showBattles = true;
    private boolean showGeographicNames = true;
    private boolean showCapitals = true;
    private boolean showLabelContinents = true;
    private boolean showLabelIceCaps = true;
    private boolean showLabelArchipelagos = true;
    private boolean showLabelOceans = true;
    private boolean showLabelTrenches = true;
    private boolean showLabelMountains = true;
    private boolean showLabelValleys = true;
    private boolean showLabelLakes = true;
    private boolean showLabelRivers = true;
    private boolean showLabelPeninsulas = true;
    private boolean syncingZoomUi;
    private boolean holdingLeftA;
    private boolean holdingLeftArrow;
    private boolean holdingRightD;
    private boolean holdingRightArrow;
    private boolean holdingZoomInW;
    private boolean holdingZoomInArrow;
    private boolean holdingZoomOutS;
    private boolean holdingZoomOutArrow;
    private Timer navHoldTimer;
    private int navZoomHoldTicks;

    public MapDialog(JFrame owner, Engine engine, World world, Runnable onHexChange, Runnable onOpenWarDialog) {
        this((Window) owner, engine, world, onHexChange, onOpenWarDialog, null);
    }

    public MapDialog(JFrame owner, Engine engine, World world, Runnable onHexChange, Runnable onOpenWarDialog, Runnable onBackToMenu) {
        this((Window) owner, engine, world, onHexChange, onOpenWarDialog, onBackToMenu);
    }

    public MapDialog(Window owner, Engine engine, World world, Runnable onHexChange, Runnable onOpenWarDialog) {
        this(owner, engine, world, onHexChange, onOpenWarDialog, null);
    }

    public MapDialog(Window owner, Engine engine, World world, Runnable onHexChange, Runnable onOpenWarDialog, Runnable onBackToMenu) {
        super(owner, LanguageStrings.DIALOG_MAP_TITLE, owner != null ? owner.getSize() : AssetStyles.MAP_DIALOG_SIZE,
                owner instanceof JDialog ? ModalityType.DOCUMENT_MODAL : ModalityType.APPLICATION_MODAL);
        this.engine = engine;
        this.world = world;
        if (this.world != null) {
            this.world.ensureGeographicFeaturesReconstructed();
        }
        this.onHexChange = onHexChange;
        this.onOpenWarDialog = onOpenWarDialog;
        this.onBackToMenu = onBackToMenu;
        loadLayerSettingsFromEngine();

        this.mapPanel = new HexMapPanel();
        this.legendPanel = new LegendPanel();

        dateTimeLabel = new JLabel("00:00 01/01/0000");
        dateTimeLabel.setFont(AssetStyles.FONT_NORMAL);
        dateTimeLabel.setForeground(AssetStyles.FONT_COLOR);
        dateTimeLabel.setBorder(new EmptyBorder(0, 0, 0, 8));

        speedDownButton = new JButton();
        speedDownButton.setFocusable(false);
        configureIconControlButton(speedDownButton, GameConstants.ICON_SPEED_DOWN);
        speedDownButton.setToolTipText(LanguageStrings.get(LanguageStrings.UI_CONTROL_SPEED_DOWN_TT));
        speedDownButton.addActionListener(e -> changeSpeedFromMap(-1));

        speedUpButton = new JButton();
        speedUpButton.setFocusable(false);
        configureIconControlButton(speedUpButton, GameConstants.ICON_SPEED_UP);
        speedUpButton.setToolTipText(LanguageStrings.get(LanguageStrings.UI_CONTROL_SPEED_UP_TT));
        speedUpButton.addActionListener(e -> changeSpeedFromMap(1));

        tickLabel = new JLabel();
        tickLabel.setHorizontalAlignment(SwingConstants.CENTER);
        tickLabel.setVerticalAlignment(SwingConstants.CENTER);
        tickLabel.setIconTextGap(0);
        tickLabel.setText("");
        tickLabel.setPreferredSize(SPEED_ICON_SLOT_SIZE);
        tickLabel.setMinimumSize(SPEED_ICON_SLOT_SIZE);
        tickLabel.setMaximumSize(SPEED_ICON_SLOT_SIZE);

        playPauseButton = new JButton();
        playPauseButton.setFocusable(false);
        configureIconControlButton(playPauseButton, GameConstants.ICON_SPEED_PAUSE);
        playPauseButton.addActionListener(e -> togglePauseFromMap());

        homeButton = new JButton();
        homeButton.setFocusable(false);
        configureMapActionIconButton(homeButton, "/icons/ui/GoHome.png", LanguageStrings.MAP_HOME_BUTTON, LanguageStrings.MAP_HOME_BUTTON, false);
        homeButton.addActionListener(e -> travelToHomeHex());

        zoomInButton = createZoomStepButton("+", LanguageStrings.MAP_ZOOM_IN_TT, 1.0);
        zoomOutButton = createZoomStepButton("\u2212", LanguageStrings.MAP_ZOOM_OUT_TT, -1.0);

        zoomSlider = new JSlider(
                JSlider.VERTICAL,
                0,
                GameNumbers.MAP_ZOOM_STEPS.length - 1,
                GameNumbers.MAP_ZOOM_DEFAULT_STEP_INDEX);
        zoomSlider.setFocusable(false);
        zoomSlider.setPaintTicks(false);
        zoomSlider.setPaintLabels(false);
        zoomSlider.setSnapToTicks(true);
        zoomSlider.setMajorTickSpacing(1);
        AssetStyles.styleSlider(zoomSlider);
        Dimension zoomTrack = new Dimension(
                AssetStyles.MIN_CONTROL_HIT_SIZE,
                GameNumbers.MAP_ZOOM_SLIDER_TRACK_HEIGHT);
        zoomSlider.setPreferredSize(zoomTrack);
        zoomSlider.setMinimumSize(zoomTrack);
        zoomSlider.setMaximumSize(zoomTrack);
        zoomSlider.addChangeListener(e -> {
            if (syncingZoomUi || mapPanel == null) {
                return;
            }
            mapPanel.setZoomStepIndex(zoomSlider.getValue());
        });

        zoomRail = new JPanel();
        zoomRail.setOpaque(false);
        zoomRail.setLayout(new BoxLayout(zoomRail, BoxLayout.Y_AXIS));
        zoomRail.setBorder(new EmptyBorder(8, 4, 8, 8));
        zoomInButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        zoomSlider.setAlignmentX(Component.CENTER_ALIGNMENT);
        zoomOutButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        zoomRail.add(zoomInButton);
        zoomRail.add(Box.createVerticalStrut(4));
        zoomRail.add(zoomSlider);
        zoomRail.add(Box.createVerticalStrut(4));
        zoomRail.add(zoomOutButton);

        layersButton = new JButton();
        layersButton.setFocusable(false);
        layersButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        configureMapActionIconButton(layersButton, "/icons/ui/Layers.png", LanguageStrings.MAP_LAYERS, LanguageStrings.MAP_LAYERS_TT, true);
        layersButton.addActionListener(e -> showLayersMenu());
        zoomRail.add(Box.createVerticalStrut(8));
        zoomRail.add(layersButton);

        modesButton = new JButton();
        modesButton.setFocusable(false);
        modesButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        configureMapActionIconButton(modesButton, "/icons/tools/MinimapOverview.png", LanguageStrings.MAP_MODE_BUTTON, LanguageStrings.MAP_MODE_BUTTON_TT, true);
        modesButton.addActionListener(e -> showModesMenu());
        zoomRail.add(Box.createVerticalStrut(4));
        zoomRail.add(modesButton);

        fogCheatButton = new JButton();
        fogCheatButton.setFocusable(false);
        fogCheatButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        configureMapActionIconButton(fogCheatButton, "/icons/weather/Fog.png", null, LanguageStrings.MAP_FOG_CHEAT_TOOLTIP, true);
        if (fogCheatButton.getIcon() == null) {
            fogCheatButton.setText("F");
        }
        fogCheatButton.addActionListener(e -> toggleCheatFog());
        zoomRail.add(Box.createVerticalStrut(4));
        zoomRail.add(fogCheatButton);

        disasterCheatButton = new JButton();
        disasterCheatButton.setFocusable(false);
        disasterCheatButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        configureMapActionIconButton(disasterCheatButton, "/icons/disasters/Meteor.png", LanguageStrings.MAP_DISASTER_CHEAT, LanguageStrings.MAP_DISASTER_CHEAT_TT, true);
        if (disasterCheatButton.getIcon() == null) {
            disasterCheatButton.setText("D");
        }
        disasterCheatButton.addActionListener(e -> triggerRandomDisasterCheat());
        zoomRail.add(Box.createVerticalStrut(4));
        zoomRail.add(disasterCheatButton);

        warCheatButton = new JButton();
        warCheatButton.setFocusable(false);
        warCheatButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        configureMapActionIconButton(warCheatButton, "/icons/misc/MilitaryPower.png", LanguageStrings.MAP_WAR_CHEAT, LanguageStrings.MAP_WAR_CHEAT_TT, true);
        if (warCheatButton.getIcon() == null) {
            warCheatButton.setText("W");
        }
        warCheatButton.addActionListener(e -> triggerRandomWarCheat());
        zoomRail.add(Box.createVerticalStrut(4));
        zoomRail.add(warCheatButton);

        weatherCheatButton = new JButton();
        weatherCheatButton.setFocusable(false);
        weatherCheatButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        configureMapActionIconButton(weatherCheatButton, "/icons/weather/Thunder.png", LanguageStrings.MAP_WEATHER_CHEAT, LanguageStrings.MAP_WEATHER_CHEAT_TT, true);
        if (weatherCheatButton.getIcon() == null) {
            weatherCheatButton.setText("R");
        }
        weatherCheatButton.addActionListener(e -> triggerRandomWeatherCheat());
        zoomRail.add(Box.createVerticalStrut(4));
        zoomRail.add(weatherCheatButton);

        conquerButton = new JButton();
        conquerButton.setFocusable(false);
        configureMapActionIconButton(conquerButton, "/icons/ui/Conquer.png", LanguageStrings.MAP_CONQUER_COLONY, LanguageStrings.MAP_CONQUER_COLONY_TT, false);
        conquerButton.addActionListener(e -> conquerActiveHex());

        possessButton = new JButton();
        possessButton.setFocusable(false);
        configureMapActionIconButton(possessButton, "/icons/ui/Conquer.png", LanguageStrings.MAP_POSSESS_COLONY, LanguageStrings.MAP_POSSESS_COLONY_TT, false);
        possessButton.addActionListener(e -> possessSelectedHex());

        depossessButton = new JButton();
        depossessButton.setFocusable(false);
        configureMapActionIconButton(depossessButton, "/icons/ui/Layers.png", LanguageStrings.MAP_DEPOSSESS_COLONY, LanguageStrings.MAP_DEPOSSESS_COLONY_TT, false);
        depossessButton.addActionListener(e -> depossessToSpectator());
        updateConquerButton();

        closeButton = new JButton();
        closeButton.setFocusable(false);
        configureMapActionIconButton(closeButton, "/icons/ui/Close.png", LanguageStrings.UI_CLOSE, LanguageStrings.UI_CLOSE, false);
        closeButton.addActionListener(e -> handleCloseButton());

        bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4));
        bottomPanel.setBackground(AssetStyles.BACKGROUND_SECONDARY);
        bottomPanel.add(dateTimeLabel);
        bottomPanel.add(speedDownButton);
        bottomPanel.add(speedUpButton);
        bottomPanel.add(tickLabel);
        bottomPanel.add(playPauseButton);
        bottomPanel.add(homeButton);
        bottomPanel.add(conquerButton);
        bottomPanel.add(possessButton);
        bottomPanel.add(depossessButton);
        bottomPanel.add(closeButton);

        add(legendPanel, BorderLayout.WEST);
        add(mapPanel, BorderLayout.CENTER);
        add(zoomRail, BorderLayout.EAST);
        add(bottomPanel, BorderLayout.SOUTH);

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowDeactivated(WindowEvent e) {
                stopNavigationHolding();
            }

            @Override
            public void windowClosing(WindowEvent e) {
                requestClose();
            }
        });

        registerCloseKey(KeyEvent.VK_M);
        registerNavigationKeys();
        updateZoomControls();
        updateSpeedAndTimeControls();
    }

    private void registerNavigationKeys() {
        InputMap inputMap = getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        InputMap ancestorMap = getRootPane().getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        ActionMap actionMap = getRootPane().getActionMap();

        bindNavKey(inputMap, ancestorMap, actionMap, KeyEvent.VK_A, "mapPanLeft", "mapPanLeftRelease", () -> {
            holdingLeftA = true;
            if (mapPanel != null) {
                mapPanel.panContinuous(-1);
            }
            ensureNavTimer();
        }, () -> {
            holdingLeftA = false;
            checkStopNavTimer();
        });
        bindNavKey(inputMap, ancestorMap, actionMap, KeyEvent.VK_LEFT, "mapPanLeftArrow", "mapPanLeftArrowRelease", () -> {
            holdingLeftArrow = true;
            if (mapPanel != null) {
                mapPanel.panContinuous(-1);
            }
            ensureNavTimer();
        }, () -> {
            holdingLeftArrow = false;
            checkStopNavTimer();
        });
        bindNavKey(inputMap, ancestorMap, actionMap, KeyEvent.VK_D, "mapPanRight", "mapPanRightRelease", () -> {
            holdingRightD = true;
            if (mapPanel != null) {
                mapPanel.panContinuous(1);
            }
            ensureNavTimer();
        }, () -> {
            holdingRightD = false;
            checkStopNavTimer();
        });
        bindNavKey(inputMap, ancestorMap, actionMap, KeyEvent.VK_RIGHT, "mapPanRightArrow", "mapPanRightArrowRelease", () -> {
            holdingRightArrow = true;
            if (mapPanel != null) {
                mapPanel.panContinuous(1);
            }
            ensureNavTimer();
        }, () -> {
            holdingRightArrow = false;
            checkStopNavTimer();
        });
        bindNavKey(inputMap, ancestorMap, actionMap, KeyEvent.VK_W, "mapZoomIn", "mapZoomInRelease", () -> {
            holdingZoomInW = true;
            if (mapPanel != null) {
                mapPanel.zoomStep(1);
            }
            ensureNavTimer();
        }, () -> {
            holdingZoomInW = false;
            checkStopNavTimer();
        });
        bindNavKey(inputMap, ancestorMap, actionMap, KeyEvent.VK_UP, "mapZoomInArrow", "mapZoomInArrowRelease", () -> {
            holdingZoomInArrow = true;
            if (mapPanel != null) {
                mapPanel.zoomStep(1);
            }
            ensureNavTimer();
        }, () -> {
            holdingZoomInArrow = false;
            checkStopNavTimer();
        });
        bindNavKey(inputMap, ancestorMap, actionMap, KeyEvent.VK_S, "mapZoomOut", "mapZoomOutRelease", () -> {
            holdingZoomOutS = true;
            if (mapPanel != null) {
                mapPanel.zoomStep(-1);
            }
            ensureNavTimer();
        }, () -> {
            holdingZoomOutS = false;
            checkStopNavTimer();
        });
        bindNavKey(inputMap, ancestorMap, actionMap, KeyEvent.VK_DOWN, "mapZoomOutArrow", "mapZoomOutArrowRelease", () -> {
            holdingZoomOutArrow = true;
            if (mapPanel != null) {
                mapPanel.zoomStep(-1);
            }
            ensureNavTimer();
        }, () -> {
            holdingZoomOutArrow = false;
            checkStopNavTimer();
        });

        GameControlKeyBindings.register(
                inputMap,
                actionMap,
                this::togglePauseFromMap,
                () -> changeSpeedFromMap(1),
                () -> changeSpeedFromMap(-1));
    }

    private static void configureIconControlButton(JButton button, ImageIcon icon) {
        AssetStyles.styleIconButton(button);
        button.setIcon(icon);
        button.setText("");
        button.setHorizontalAlignment(SwingConstants.CENTER);
        button.setVerticalAlignment(SwingConstants.CENTER);
        button.setHorizontalTextPosition(SwingConstants.CENTER);
        button.setVerticalTextPosition(SwingConstants.CENTER);
        button.setPreferredSize(SPEED_ICON_SLOT_SIZE);
        button.setMinimumSize(SPEED_ICON_SLOT_SIZE);
        button.setMaximumSize(SPEED_ICON_SLOT_SIZE);
    }

    private void configureMapActionIconButton(
            JButton button,
            String iconPath,
            String fallbackKey,
            String tooltipKey,
            boolean compactRail) {
        if (button == null) {
            return;
        }
        Icon icon = UiResourceLoader.loadDialogIcon(getClass(), iconPath, 16);
        if (icon != null) {
            button.setIcon(icon);
            button.setText("");
        } else if (fallbackKey != null) {
            button.setText(LanguageStrings.get(fallbackKey));
        }
        if (tooltipKey != null) {
            button.setToolTipText(LanguageStrings.get(tooltipKey));
        }
        if (compactRail) {
            AssetStyles.styleCompactButton(button);
            Dimension size = AssetStyles.minControlHitSize();
            button.setPreferredSize(size);
            button.setMinimumSize(size);
            button.setMaximumSize(size);
            button.setMargin(new Insets(0, 0, 0, 0));
        } else {
            AssetStyles.styleButton(button);
            Dimension minSize = AssetStyles.minControlHitSize();
            Dimension slotSize = new Dimension(Math.max(minSize.width, 28), Math.max(minSize.height, 24));
            button.setPreferredSize(slotSize);
            button.setMinimumSize(minSize);
            button.setMargin(new Insets(2, 4, 2, 4));
        }
    }

    private boolean isSpectatorMode() {
        World w = currentWorld();
        return w != null && w.isSpectatorMode();
    }

    private boolean hasPlayerDynasty() {
        return !isSpectatorMode() && findPlayerDynasty() != null;
    }

    private void handleCloseButton() {
        requestClose();
    }

    private void togglePauseFromMap() {
        Engine eng = resolveEngine();
        if (eng == null) {
            return;
        }
        eng.togglePause();
        if (getOwner() instanceof MainFrame mf && mf.getGamePanel() != null) {
            mf.getGamePanel().onGameSpeedChanged();
            mf.getGamePanel().updateSpeedLabel();
            mf.getGamePanel().updateStatusIndicator(eng.isPaused());
        }
        updateSpeedAndTimeControls();
    }

    private void changeSpeedFromMap(int direction) {
        Engine eng = resolveEngine();
        if (eng == null) {
            return;
        }
        eng.adjustSpeedStep(direction);
        if (getOwner() instanceof MainFrame mf && mf.getGamePanel() != null) {
            mf.getGamePanel().onGameSpeedChanged();
            mf.getGamePanel().updateSpeedLabel();
            mf.getGamePanel().updateStatusIndicator(eng.isPaused());
        }
        updateSpeedAndTimeControls();
    }

    private void updateSpeedAndTimeControls() {
        World w = currentWorld();
        Engine eng = resolveEngine();
        boolean spectator = w != null && w.isSpectatorMode();
        if (homeButton != null) {
            homeButton.setVisible(!spectator);
        }
        if (closeButton != null) {
            closeButton.setToolTipText(LanguageStrings.get(spectator ? LanguageStrings.UI_BACK_TO_MENU : LanguageStrings.UI_CLOSE));
        }
        if (dateTimeLabel != null && w != null) {
            Hex activeHex = w.getActiveHex();
            int hour = activeHex != null ? w.getLocalHour(activeHex) : w.getHour();
            int day = activeHex != null ? w.getLocalDay(activeHex) : w.getDay();
            int month = activeHex != null ? w.getLocalMonth(activeHex) : w.getMonth();
            int year = activeHex != null ? w.getLocalYear(activeHex) : w.getYear();
            dateTimeLabel.setText(String.format("%02d:%02d %02d/%02d/%04d",
                    hour, w.getMinute(), day, month, year));
            if (activeHex != null && w.getWorldWidth() > 0) {
                dateTimeLabel.setToolTipText(LanguageStrings.get(LanguageStrings.STAT_TIMEZONE)
                        + ": " + GameNumbers.formatTimeZoneOffset(activeHex.getTimeOffset()));
            } else {
                dateTimeLabel.setToolTipText(null);
            }
        }
        if (tickLabel != null) {
            if (eng == null) {
                tickLabel.setIcon(null);
                tickLabel.setToolTipText(null);
            } else if (eng.isPaused()) {
                tickLabel.setIcon(GameConstants.ICON_SPEED_ZERO);
                tickLabel.setToolTipText(LanguageStrings.get(LanguageStrings.UI_CONTROL_PAUSED_TT));
            } else {
                GameSpeed speed = eng.getSpeed();
                if (speed != null && speed.getIcon() != null) {
                    tickLabel.setIcon(speed.getIcon());
                    tickLabel.setToolTipText(LanguageStrings.format(
                            LanguageStrings.UI_CONTROL_SPEED_TT, speed.getName(), speed.getDelayMs()));
                } else {
                    tickLabel.setIcon(null);
                    tickLabel.setToolTipText(eng.getSpeedLabel());
                }
            }
        }
        if (playPauseButton != null && eng != null) {
            boolean paused = eng.isPaused();
            playPauseButton.setIcon(paused ? GameConstants.ICON_SPEED_PLAY : GameConstants.ICON_SPEED_PAUSE);
            playPauseButton.setText("");
            playPauseButton.setToolTipText(LanguageStrings.get(
                    paused ? LanguageStrings.UI_CONTROL_PLAY_TT : LanguageStrings.UI_CONTROL_PAUSE_TT));
        }
    }

    private void bindNavKey(
            InputMap inputMap,
            InputMap ancestorMap,
            ActionMap actionMap,
            int keyCode,
            String pressActionId,
            String releaseActionId,
            Runnable onPress,
            Runnable onRelease) {
        EdgeTriggeredKeyBindings.bind(inputMap, ancestorMap, actionMap, keyCode, pressActionId, onPress);
        KeyStroke release = KeyStroke.getKeyStroke(keyCode, 0, true);
        if (inputMap != null) {
            inputMap.put(release, releaseActionId);
        }
        if (ancestorMap != null) {
            ancestorMap.put(release, releaseActionId);
        }
        actionMap.put(releaseActionId, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                onRelease.run();
            }
        });
    }

    private void ensureNavTimer() {
        if (navHoldTimer == null) {
            navHoldTimer = new Timer(25, e -> onNavTick());
            navHoldTimer.setRepeats(true);
        }
        if (!navHoldTimer.isRunning()) {
            navHoldTimer.start();
        }
    }

    private void stopNavigationHolding() {
        holdingLeftA = false;
        holdingLeftArrow = false;
        holdingRightD = false;
        holdingRightArrow = false;
        holdingZoomInW = false;
        holdingZoomInArrow = false;
        holdingZoomOutS = false;
        holdingZoomOutArrow = false;
        navZoomHoldTicks = 0;
        if (navHoldTimer != null && navHoldTimer.isRunning()) {
            navHoldTimer.stop();
        }
    }

    private void checkStopNavTimer() {
        if (!holdingLeftA && !holdingLeftArrow
                && !holdingRightD && !holdingRightArrow
                && !holdingZoomInW && !holdingZoomInArrow
                && !holdingZoomOutS && !holdingZoomOutArrow) {
            navZoomHoldTicks = 0;
            if (navHoldTimer != null && navHoldTimer.isRunning()) {
                navHoldTimer.stop();
            }
        }
    }

    private void onNavTick() {
        if (mapPanel == null) {
            return;
        }
        int panDir = 0;
        if (holdingLeftA || holdingLeftArrow) {
            panDir -= 1;
        }
        if (holdingRightD || holdingRightArrow) {
            panDir += 1;
        }
        if (panDir != 0) {
            mapPanel.panContinuous(panDir);
        }

        int zoomStepDir = 0;
        if (holdingZoomInW || holdingZoomInArrow) {
            zoomStepDir += 1;
        }
        if (holdingZoomOutS || holdingZoomOutArrow) {
            zoomStepDir -= 1;
        }
        if (zoomStepDir != 0) {
            navZoomHoldTicks++;
            if (navZoomHoldTicks >= 8) {
                navZoomHoldTicks = 0;
                mapPanel.zoomStep(zoomStepDir);
            }
        } else {
            navZoomHoldTicks = 0;
        }
    }

    private JButton createZoomStepButton(String label, String tooltipKey, double notches) {
        JButton button = new JButton(label);
        button.setFocusable(false);
        AssetStyles.styleCompactButton(button);
        Dimension size = AssetStyles.minControlHitSize();
        button.setPreferredSize(size);
        button.setMinimumSize(size);
        button.setMaximumSize(size);
        button.setMargin(new Insets(0, 0, 0, 0));
        applyZoomStepButtonColors(button);
        button.setToolTipText(LanguageStrings.get(tooltipKey));
        button.addActionListener(e -> mapPanel.zoomStep(notches > 0 ? 1 : -1));
        return button;
    }

    private static void applyZoomStepButtonColors(JButton button) {
        button.setForeground(AssetStyles.FONT_COLOR_BRIGHT);
    }

    public World getWorld() {
        return world;
    }

    public void bindWorld(World world) {
        this.world = world;
        updateConquerButton();
        if (mapPanel != null) {
            mapPanel.repaint();
        }
        if (legendPanel != null) {
            legendPanel.updateLegend();
        }
    }

    public void setLegendVisible(boolean visible) {
        if (legendPanel != null) {
            legendPanel.setVisible(visible);
            revalidate();
            repaint();
        }
    }

    public boolean isLegendVisible() {
        return legendPanel != null && legendPanel.isVisible();
    }

    private Engine resolveEngine() {
        if (engine != null) {
            return engine;
        }
        World current = world;
        if (current != null && current.getEngine() != null) {
            return current.getEngine();
        }
        return null;
    }

    private World currentWorld() {
        if (world != null) {
            return world;
        }
        Engine eng = resolveEngine();
        if (eng != null && eng.getWorld() != null) {
            return eng.getWorld();
        }
        return null;
    }

    private void syncWorldFromEngine() {
        World current = currentWorld();
        if (current != null) {
            this.world = current;
            this.cachedPlayerDynastyWorld = current;
            this.world.ensureGeographicFeaturesReconstructed();
            this.cachedPlayerDynasty = findPlayerDynasty();
        }
    }

    private void loadLayerSettingsFromEngine() {
        Engine eng = resolveEngine();
        if (eng == null) {
            return;
        }
        showBorders = eng.isMapLayerBorders();
        showRivers = eng.isMapLayerRivers();
        showMeridian = eng.isMapLayerMeridian();
        showEquator = eng.isMapLayerEquator();
        showBiomeIcons = eng.isMapLayerBiomeIcons();
        showCapitals = eng.isMapLayerCapitals();
        showColonyRanks = eng.isMapLayerColonyRanks();
        showTrades = eng.isMapLayerTrades();
        showTunnels = eng.isMapLayerTunnels();
        showBattles = eng.isMapLayerBattles();
        showGeographicNames = eng.isMapLayerGeographicNames();
        showLabelContinents = eng.isMapLayerLabelContinents();
        showLabelIceCaps = eng.isMapLayerLabelIceCaps();
        showLabelArchipelagos = eng.isMapLayerLabelArchipelagos();
        showLabelOceans = eng.isMapLayerLabelOceans();
        showLabelTrenches = eng.isMapLayerLabelTrenches();
        showLabelMountains = eng.isMapLayerLabelMountains();
        showLabelValleys = eng.isMapLayerLabelValleys();
        showLabelLakes = eng.isMapLayerLabelLakes();
        showLabelRivers = eng.isMapLayerLabelRivers();
        showLabelPeninsulas = eng.isMapLayerLabelPeninsulas();
        showDayNight = eng.isMapLayerDayNight();
        showWeather = eng.isMapLayerWeather();
        showDisasters = eng.isMapLayerDisasters();
    }

    private void persistLayerSettings() {
        Engine eng = resolveEngine();
        if (eng == null) {
            return;
        }
        eng.setMapLayerBorders(showBorders);
        eng.setMapLayerRivers(showRivers);
        eng.setMapLayerMeridian(showMeridian);
        eng.setMapLayerEquator(showEquator);
        eng.setMapLayerBiomeIcons(showBiomeIcons);
        eng.setMapLayerCapitals(showCapitals);
        eng.setMapLayerColonyRanks(showColonyRanks);
        eng.setMapLayerTrades(showTrades);
        eng.setMapLayerTunnels(showTunnels);
        eng.setMapLayerBattles(showBattles);
        eng.setMapLayerGeographicNames(showGeographicNames);
        eng.setMapLayerLabelContinents(showLabelContinents);
        eng.setMapLayerLabelIceCaps(showLabelIceCaps);
        eng.setMapLayerLabelArchipelagos(showLabelArchipelagos);
        eng.setMapLayerLabelOceans(showLabelOceans);
        eng.setMapLayerLabelTrenches(showLabelTrenches);
        eng.setMapLayerLabelMountains(showLabelMountains);
        eng.setMapLayerLabelValleys(showLabelValleys);
        eng.setMapLayerLabelLakes(showLabelLakes);
        eng.setMapLayerLabelRivers(showLabelRivers);
        eng.setMapLayerLabelPeninsulas(showLabelPeninsulas);
        eng.setMapLayerDayNight(showDayNight);
        eng.setMapLayerWeather(showWeather);
        eng.setMapLayerDisasters(showDisasters);
        eng.saveGlobalSettings();
    }

    private static class LayerItemEntry {
        final Layer layer;
        final String label;
        final boolean initialSelected;
        JCheckBox checkBox;

        LayerItemEntry(Layer layer, String label, boolean initialSelected) {
            this.layer = layer;
            this.label = label;
            this.initialSelected = initialSelected;
        }
    }

    private static class LayerGroupPanel {
        final JPanel panel;
        final JCheckBox groupCheckBox;
        final List<LayerItemEntry> items;

        LayerGroupPanel(JPanel panel, JCheckBox groupCheckBox, List<LayerItemEntry> items) {
            this.panel = panel;
            this.groupCheckBox = groupCheckBox;
            this.items = items;
        }

        boolean areAllSelected() {
            for (LayerItemEntry item : items) {
                if (item.checkBox != null && !item.checkBox.isSelected()) {
                    return false;
                }
            }
            return !items.isEmpty();
        }

        void updateGroupCheckState() {
            if (groupCheckBox != null) {
                groupCheckBox.setSelected(areAllSelected());
            }
        }
    }

    void showLayersMenu() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(AssetStyles.BACKGROUND_COLOR);
        panel.setBorder(BorderFactory.createCompoundBorder(
                AssetStyles.BUTTON_BORDER,
                new EmptyBorder(10, 14, 10, 14)));

        List<LayerItemEntry> dynasticItems = List.of(
                new LayerItemEntry(Layer.BORDERS, LanguageStrings.get(LanguageStrings.MAP_LAYER_BORDERS), showBorders),
                new LayerItemEntry(Layer.TRADES, LanguageStrings.get(LanguageStrings.MAP_LAYER_TRADES), showTrades),
                new LayerItemEntry(Layer.TUNNELS, LanguageStrings.get(LanguageStrings.MAP_LAYER_TUNNELS), showTunnels),
                new LayerItemEntry(Layer.CAPITALS, LanguageStrings.get(LanguageStrings.MAP_LAYER_CAPITALS), showCapitals),
                new LayerItemEntry(Layer.COLONY_RANKS, LanguageStrings.get(LanguageStrings.MAP_LAYER_COLONY_RANKS), showColonyRanks),
                new LayerItemEntry(Layer.BATTLES, LanguageStrings.get(LanguageStrings.MAP_LAYER_BATTLES), showBattles)
        );

        List<LayerItemEntry> geographicalItems = List.of(
                new LayerItemEntry(Layer.MERIDIAN, LanguageStrings.get(LanguageStrings.MAP_LAYER_MERIDIAN), showMeridian),
                new LayerItemEntry(Layer.EQUATOR, LanguageStrings.get(LanguageStrings.MAP_LAYER_EQUATOR), showEquator),
                new LayerItemEntry(Layer.RIVERS, LanguageStrings.get(LanguageStrings.MAP_LAYER_RIVERS), showRivers),
                new LayerItemEntry(Layer.BIOME_ICONS, LanguageStrings.get(LanguageStrings.MAP_LAYER_BIOME_ICONS), showBiomeIcons),
                new LayerItemEntry(Layer.DAY_NIGHT, LanguageStrings.get(LanguageStrings.MAP_LAYER_DAY_NIGHT), showDayNight),
                new LayerItemEntry(Layer.WEATHER, LanguageStrings.get(LanguageStrings.MAP_LAYER_WEATHER), showWeather),
                new LayerItemEntry(Layer.DISASTERS, LanguageStrings.get(LanguageStrings.MAP_LAYER_DISASTERS), showDisasters)
        );

        List<LayerItemEntry> labelItems = List.of(
                new LayerItemEntry(Layer.LABEL_CONTINENTS, LanguageStrings.get(LanguageStrings.MAP_LAYER_LABEL_CONTINENTS), showLabelContinents),
                new LayerItemEntry(Layer.LABEL_ICE_CAPS, LanguageStrings.get(LanguageStrings.MAP_LAYER_LABEL_ICE_CAPS), showLabelIceCaps),
                new LayerItemEntry(Layer.LABEL_ARCHIPELAGOS, LanguageStrings.get(LanguageStrings.MAP_LAYER_LABEL_ARCHIPELAGOS), showLabelArchipelagos),
                new LayerItemEntry(Layer.LABEL_OCEANS, LanguageStrings.get(LanguageStrings.MAP_LAYER_LABEL_OCEANS), showLabelOceans),
                new LayerItemEntry(Layer.LABEL_TRENCHES, LanguageStrings.get(LanguageStrings.MAP_LAYER_LABEL_TRENCHES), showLabelTrenches),
                new LayerItemEntry(Layer.LABEL_MOUNTAINS, LanguageStrings.get(LanguageStrings.MAP_LAYER_LABEL_MOUNTAINS), showLabelMountains),
                new LayerItemEntry(Layer.LABEL_VALLEYS, LanguageStrings.get(LanguageStrings.MAP_LAYER_LABEL_VALLEYS), showLabelValleys),
                new LayerItemEntry(Layer.LABEL_LAKES, LanguageStrings.get(LanguageStrings.MAP_LAYER_LABEL_LAKES), showLabelLakes),
                new LayerItemEntry(Layer.LABEL_RIVERS, LanguageStrings.get(LanguageStrings.MAP_LAYER_LABEL_RIVERS), showLabelRivers),
                new LayerItemEntry(Layer.LABEL_PENINSULAS, LanguageStrings.get(LanguageStrings.MAP_LAYER_LABEL_PENINSULAS), showLabelPeninsulas)
        );

        JCheckBox allLayersCheck = new JCheckBox(LanguageStrings.get(LanguageStrings.MAP_LAYER_ALL).toUpperCase(java.util.Locale.ROOT));
        AssetStyles.styleCheckBox(allLayersCheck);
        allLayersCheck.setFont(AssetStyles.FONT_BOLD.deriveFont(12f));
        allLayersCheck.setForeground(AssetStyles.FONT_COLOR_HEADER);

        List<LayerGroupPanel> groupPanels = new ArrayList<>();
        Runnable updateAllLayersCheckState = () -> {
            boolean allSelected = true;
            for (LayerGroupPanel lgp : groupPanels) {
                if (!lgp.areAllSelected()) {
                    allSelected = false;
                    break;
                }
            }
            allLayersCheck.setSelected(allSelected);
        };

        LayerGroupPanel dynasticPanel = createLayerGroupPanel(
                LanguageStrings.get(LanguageStrings.MAP_LAYER_GROUP_DYNASTIC),
                updateAllLayersCheckState,
                dynasticItems);
        LayerGroupPanel geoPanel = createLayerGroupPanel(
                LanguageStrings.get(LanguageStrings.MAP_LAYER_GROUP_GEOGRAPHICAL),
                updateAllLayersCheckState,
                geographicalItems);
        LayerGroupPanel labelPanel = createLayerGroupPanel(
                LanguageStrings.get(LanguageStrings.MAP_LAYER_GROUP_LABELS),
                updateAllLayersCheckState,
                labelItems);

        groupPanels.add(dynasticPanel);
        groupPanels.add(geoPanel);
        groupPanels.add(labelPanel);

        allLayersCheck.addActionListener(e -> {
            boolean target = allLayersCheck.isSelected();
            List<Layer> allLayers = new ArrayList<>();
            for (LayerGroupPanel lgp : groupPanels) {
                lgp.groupCheckBox.setSelected(target);
                for (LayerItemEntry item : lgp.items) {
                    if (item.checkBox != null) {
                        item.checkBox.setSelected(target);
                    }
                    allLayers.add(item.layer);
                }
            }
            setLayersVisible(allLayers, target);
        });

        updateAllLayersCheckState.run();

        JPanel topBar = new JPanel();
        topBar.setLayout(new BoxLayout(topBar, BoxLayout.Y_AXIS));
        topBar.setBackground(AssetStyles.BACKGROUND_COLOR);
        allLayersCheck.setAlignmentX(Component.LEFT_ALIGNMENT);
        topBar.add(allLayersCheck);
        topBar.add(Box.createVerticalStrut(6));
        JSeparator topSep = AssetStyles.createInternalSeparator();
        topSep.setAlignmentX(Component.LEFT_ALIGNMENT);
        topSep.setMaximumSize(new Dimension(Short.MAX_VALUE, 1));
        topBar.add(topSep);

        panel.add(topBar, BorderLayout.NORTH);

        JPanel columns = new JPanel(new GridLayout(1, 3, 16, 0));
        columns.setBackground(AssetStyles.BACKGROUND_COLOR);
        columns.add(dynasticPanel.panel);
        columns.add(geoPanel.panel);
        columns.add(labelPanel.panel);
        panel.add(columns, BorderLayout.CENTER);

        JPopupMenu menu = new JPopupMenu();
        menu.setBorder(BorderFactory.createEmptyBorder());
        menu.setBackground(AssetStyles.BACKGROUND_COLOR);
        menu.add(panel);
        Dimension menuSize = menu.getPreferredSize();
        if (layersButton != null && layersButton.isShowing()) {
            menu.show(layersButton, -menuSize.width - 4, 0);
        }
    }

    private LayerGroupPanel createLayerGroupPanel(String title, Runnable onAnyChange, List<LayerItemEntry> items) {
        JPanel group = new JPanel();
        group.setLayout(new BoxLayout(group, BoxLayout.Y_AXIS));
        group.setBackground(AssetStyles.BACKGROUND_COLOR);

        JCheckBox groupCheck = new JCheckBox(title.toUpperCase(java.util.Locale.ROOT));
        AssetStyles.styleCheckBox(groupCheck);
        groupCheck.setFont(AssetStyles.FONT_BOLD.deriveFont(11f));
        groupCheck.setForeground(AssetStyles.FONT_COLOR_HEADER);
        groupCheck.setAlignmentX(Component.LEFT_ALIGNMENT);
        group.add(groupCheck);
        group.add(Box.createVerticalStrut(4));

        JSeparator sep = AssetStyles.createInternalSeparator();
        sep.setAlignmentX(Component.LEFT_ALIGNMENT);
        sep.setMaximumSize(new Dimension(Short.MAX_VALUE, 1));
        group.add(sep);
        group.add(Box.createVerticalStrut(6));

        LayerGroupPanel lgp = new LayerGroupPanel(group, groupCheck, items);

        groupCheck.addActionListener(e -> {
            boolean target = groupCheck.isSelected();
            List<Layer> layers = new ArrayList<>();
            for (LayerItemEntry item : items) {
                if (item.checkBox != null) {
                    item.checkBox.setSelected(target);
                }
                layers.add(item.layer);
            }
            setLayersVisible(layers, target);
            if (onAnyChange != null) {
                onAnyChange.run();
            }
        });

        for (LayerItemEntry item : items) {
            JCheckBox box = new JCheckBox(item.label, item.initialSelected);
            item.checkBox = box;
            AssetStyles.styleCheckBox(box);
            box.setAlignmentX(Component.LEFT_ALIGNMENT);
            box.addActionListener(e -> {
                setLayerVisible(item.layer, box.isSelected());
                lgp.updateGroupCheckState();
                if (onAnyChange != null) {
                    onAnyChange.run();
                }
            });
            group.add(box);
            group.add(Box.createVerticalStrut(4));
        }

        lgp.updateGroupCheckState();
        return lgp;
    }

    private void showModesMenu() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(AssetStyles.BACKGROUND_COLOR);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AssetStyles.BORDER_COLOR, AssetStyles.BORDER_THICKNESS_BUTTON),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));

        JCheckBox biomeBox = new JCheckBox(LanguageStrings.get(LanguageStrings.MAP_MODE_BIOME), mapMode == MapMode.BIOME);
        AssetStyles.styleCheckBox(biomeBox);

        JCheckBox heightBox = new JCheckBox(LanguageStrings.get(LanguageStrings.MAP_MODE_HEIGHT), mapMode == MapMode.HEIGHT);
        AssetStyles.styleCheckBox(heightBox);

        JCheckBox tectonicBox = new JCheckBox(LanguageStrings.get(LanguageStrings.MAP_MODE_TECTONIC_PLATES), mapMode == MapMode.TECTONIC_PLATES);
        AssetStyles.styleCheckBox(tectonicBox);

        JCheckBox dynasticBox = new JCheckBox(LanguageStrings.get(LanguageStrings.MAP_MODE_DYNASTIC), mapMode == MapMode.DYNASTIC);
        AssetStyles.styleCheckBox(dynasticBox);

        JCheckBox timezoneBox = new JCheckBox(LanguageStrings.get(LanguageStrings.MAP_MODE_TIMEZONES), mapMode == MapMode.TIMEZONES);
        AssetStyles.styleCheckBox(timezoneBox);

        biomeBox.addActionListener(e -> {
            setMapMode(MapMode.BIOME);
            biomeBox.setSelected(true);
            heightBox.setSelected(false);
            tectonicBox.setSelected(false);
            dynasticBox.setSelected(false);
            timezoneBox.setSelected(false);
        });
        panel.add(biomeBox);

        panel.add(Box.createVerticalStrut(6));

        heightBox.addActionListener(e -> {
            setMapMode(MapMode.HEIGHT);
            heightBox.setSelected(true);
            biomeBox.setSelected(false);
            tectonicBox.setSelected(false);
            dynasticBox.setSelected(false);
            timezoneBox.setSelected(false);
        });
        panel.add(heightBox);

        panel.add(Box.createVerticalStrut(6));

        tectonicBox.addActionListener(e -> {
            setMapMode(MapMode.TECTONIC_PLATES);
            tectonicBox.setSelected(true);
            biomeBox.setSelected(false);
            heightBox.setSelected(false);
            dynasticBox.setSelected(false);
            timezoneBox.setSelected(false);
        });
        panel.add(tectonicBox);

        panel.add(Box.createVerticalStrut(6));

        dynasticBox.addActionListener(e -> {
            setMapMode(MapMode.DYNASTIC);
            dynasticBox.setSelected(true);
            biomeBox.setSelected(false);
            heightBox.setSelected(false);
            tectonicBox.setSelected(false);
            timezoneBox.setSelected(false);
        });
        panel.add(dynasticBox);

        panel.add(Box.createVerticalStrut(6));

        timezoneBox.addActionListener(e -> {
            setMapMode(MapMode.TIMEZONES);
            timezoneBox.setSelected(true);
            biomeBox.setSelected(false);
            heightBox.setSelected(false);
            tectonicBox.setSelected(false);
            dynasticBox.setSelected(false);
        });
        panel.add(timezoneBox);

        JPopupMenu menu = new JPopupMenu();
        menu.setBorder(BorderFactory.createEmptyBorder());
        menu.setBackground(AssetStyles.BACKGROUND_COLOR);
        menu.add(panel);
        Dimension menuSize = menu.getPreferredSize();
        if (modesButton != null && modesButton.isShowing()) {
            menu.show(modesButton, -menuSize.width - 4, 0);
        }
    }

    public MapMode getMapMode() {
        return mapMode;
    }

    public void setMapMode(MapMode mapMode) {
        if (this.mapMode != mapMode) {
            this.mapMode = mapMode;
            if (mapPanel != null) {
                mapPanel.invalidateBakedImage();
                mapPanel.repaint();
            }
            if (legendPanel != null) {
                legendPanel.updateLegend();
            }
        }
    }

    private record ResolvedHexFault(FaultLine.FaultType type, int intensity) {
    }

    private ResolvedHexFault resolveHexFault(Hex hex) {
        if (hex == null) {
            return null;
        }
        if (hex.getFaultType() != null) {
            return new ResolvedHexFault(hex.getFaultType(), hex.getFaultIntensity());
        }
        if (world != null && hex.getPlateId() > 0) {
            for (Hex neighbor : hex.getAdjacentNeighbors()) {
                if (neighbor != null && neighbor.getPlateId() > 0 && neighbor.getPlateId() != hex.getPlateId()) {
                    FaultLine.FaultType boundaryType = world.getFaultTypeBetweenPlates(hex.getPlateId(), neighbor.getPlateId());
                    if (boundaryType != null) {
                        int intensity = world.getFaultIntensityBetweenPlates(hex.getPlateId(), neighbor.getPlateId());
                        return new ResolvedHexFault(boundaryType, intensity);
                    }
                }
            }
        }
        return null;
    }

    private static String getFaultNameKey(FaultLine.FaultType type) {
        return switch (type) {
            case CONVERGENT -> LanguageStrings.UI_FAULT_CONVERGENT;
            case DIVERGENT -> LanguageStrings.UI_FAULT_DIVERGENT;
            case TRANSFORM -> LanguageStrings.UI_FAULT_TRANSFORM;
        };
    }

    private static String getFaultIconPath(FaultLine.FaultType type) {
        return switch (type) {
            case CONVERGENT -> "/icons/tools/FaultConvergent.png";
            case DIVERGENT -> "/icons/tools/FaultDivergent.png";
            case TRANSFORM -> "/icons/tools/FaultTransform.png";
        };
    }

    String getHexToolTip(MouseEvent e) {
        return (mapPanel != null) ? mapPanel.getToolTipText(e) : null;
    }

    public boolean isShowGeographicNames() {
        return showGeographicNames;
    }

    public void setShowGeographicNames(boolean showGeographicNames) {
        setLayerVisible(Layer.GEOGRAPHIC_NAMES, showGeographicNames);
    }

    public boolean isShowCapitals() {
        return showCapitals;
    }

    JButton getDisasterCheatButton() {
        return disasterCheatButton;
    }

    JButton getWeatherCheatButton() {
        return weatherCheatButton;
    }

    public void setShowCapitals(boolean showCapitals) {
        setLayerVisible(Layer.CAPITALS, showCapitals);
    }

    public boolean isShowDisasters() {
        return showDisasters;
    }

    public void setShowDisasters(boolean showDisasters) {
        setLayerVisible(Layer.DISASTERS, showDisasters);
    }

    private enum Layer {
        BORDERS, RIVERS, MERIDIAN, EQUATOR, BIOME_ICONS, COLONY_RANKS, TRADES, TUNNELS, BATTLES, GEOGRAPHIC_NAMES,
        CAPITALS, LABEL_CONTINENTS, LABEL_ICE_CAPS, LABEL_ARCHIPELAGOS, LABEL_OCEANS, LABEL_TRENCHES,
        LABEL_MOUNTAINS, LABEL_VALLEYS, LABEL_LAKES, LABEL_RIVERS, LABEL_PENINSULAS,
        DAY_NIGHT, WEATHER, DISASTERS
    }

    private boolean isOverlayLayer(Layer layer) {
        return layer == Layer.TRADES || layer == Layer.TUNNELS || layer == Layer.BATTLES
                || layer == Layer.GEOGRAPHIC_NAMES || layer == Layer.LABEL_CONTINENTS
                || layer == Layer.LABEL_ICE_CAPS || layer == Layer.LABEL_ARCHIPELAGOS
                || layer == Layer.LABEL_OCEANS || layer == Layer.LABEL_TRENCHES
                || layer == Layer.LABEL_MOUNTAINS || layer == Layer.LABEL_VALLEYS
                || layer == Layer.LABEL_LAKES || layer == Layer.LABEL_RIVERS
                || layer == Layer.LABEL_PENINSULAS || layer == Layer.DAY_NIGHT
                || layer == Layer.WEATHER || layer == Layer.DISASTERS;
    }

    private void applyLayerState(Layer layer, boolean visible) {
        switch (layer) {
            case BORDERS -> showBorders = visible;
            case RIVERS -> showRivers = visible;
            case MERIDIAN -> showMeridian = visible;
            case EQUATOR -> showEquator = visible;
            case BIOME_ICONS -> showBiomeIcons = visible;
            case CAPITALS -> showCapitals = visible;
            case COLONY_RANKS -> showColonyRanks = visible;
            case TRADES -> showTrades = visible;
            case TUNNELS -> showTunnels = visible;
            case BATTLES -> showBattles = visible;
            case DAY_NIGHT -> showDayNight = visible;
            case WEATHER -> showWeather = visible;
            case DISASTERS -> showDisasters = visible;
            case GEOGRAPHIC_NAMES -> {
                showGeographicNames = visible;
                showLabelContinents = visible;
                showLabelIceCaps = visible;
                showLabelArchipelagos = visible;
                showLabelOceans = visible;
                showLabelTrenches = visible;
                showLabelMountains = visible;
                showLabelValleys = visible;
                showLabelLakes = visible;
                showLabelRivers = visible;
                showLabelPeninsulas = visible;
            }
            case LABEL_CONTINENTS -> showLabelContinents = visible;
            case LABEL_ICE_CAPS -> showLabelIceCaps = visible;
            case LABEL_ARCHIPELAGOS -> showLabelArchipelagos = visible;
            case LABEL_OCEANS -> showLabelOceans = visible;
            case LABEL_TRENCHES -> showLabelTrenches = visible;
            case LABEL_MOUNTAINS -> showLabelMountains = visible;
            case LABEL_VALLEYS -> showLabelValleys = visible;
            case LABEL_LAKES -> showLabelLakes = visible;
            case LABEL_RIVERS -> showLabelRivers = visible;
            case LABEL_PENINSULAS -> showLabelPeninsulas = visible;
        }
    }

    private void setLayerVisible(Layer layer, boolean visible) {
        applyLayerState(layer, visible);
        boolean isOverlay = isOverlayLayer(layer);
        if (!isOverlay) {
            if (mapPanel != null) {
                mapPanel.invalidateBakedImage();
            }
        }
        persistLayerSettings();
        mapPanel.repaint();
    }

    private void setLayersVisible(Collection<Layer> layers, boolean visible) {
        boolean hasNonOverlay = false;
        for (Layer layer : layers) {
            applyLayerState(layer, visible);
            if (!isOverlayLayer(layer)) {
                hasNonOverlay = true;
            }
        }
        if (hasNonOverlay && mapPanel != null) {
            mapPanel.invalidateBakedImage();
        }
        persistLayerSettings();
        if (mapPanel != null) {
            mapPanel.repaint();
        }
    }


    private void travelToHomeHex() {
        syncWorldFromEngine();
        if (world == null) return;
        Hex homeHex = world.getSpawnHex();
        if (homeHex != null) {
            mapPanel.centerOn(homeHex);
            changeHex(homeHex, !keepMapOpenForSandbox());
        }
    }

    private boolean keepMapOpenForSandbox() {
        Engine eng = resolveEngine();
        return eng != null && eng.isEasyConquering() && hasPlayerDynasty();
    }

    private Hex selectedHex() {
        syncWorldFromEngine();
        return world != null ? world.getActiveHex() : null;
    }

    private void updateConquerButton() {
        if (conquerButton == null) {
            return;
        }
        Engine eng = resolveEngine();
        boolean sandbox = eng != null && eng.isEasyConquering() && hasPlayerDynasty();
        boolean canConquer = sandbox && SandboxCheatService.canCheatConquerHex(world, selectedHex());
        conquerButton.setVisible(sandbox);
        conquerButton.setEnabled(sandbox);
        if (sandbox) {
            conquerButton.setToolTipText(canConquer
                    ? LanguageStrings.get(LanguageStrings.MAP_CONQUER_COLONY_TT)
                    : LanguageStrings.get(LanguageStrings.MAP_CONQUER_COLONY_SELECT_TT));
        }

        if (possessButton != null) {
            boolean spectator = isSpectatorMode();
            boolean canPossess = spectator && SandboxCheatService.canPossessHex(world, selectedHex());
            possessButton.setVisible(spectator);
            possessButton.setEnabled(spectator);
            if (spectator) {
                possessButton.setToolTipText(canPossess
                        ? LanguageStrings.get(LanguageStrings.MAP_POSSESS_COLONY_TT)
                        : LanguageStrings.get(LanguageStrings.MAP_POSSESS_COLONY_SELECT_TT));
            }
        }

        if (depossessButton != null) {
            boolean canDepossess = SandboxCheatService.canDepossessToSpectator(world);
            depossessButton.setVisible(canDepossess);
            depossessButton.setEnabled(canDepossess);
            if (canDepossess) {
                depossessButton.setToolTipText(LanguageStrings.get(LanguageStrings.MAP_DEPOSSESS_COLONY_TT));
            }
        }

        if (fogCheatButton != null) {
            boolean cheatFog = eng != null && eng.isCheatFogOfWarToggle();
            fogCheatButton.setVisible(cheatFog);
            fogCheatButton.setEnabled(cheatFog);
            if (cheatFog) {
                fogCheatButton.setToolTipText(LanguageStrings.get(LanguageStrings.MAP_FOG_CHEAT_TOOLTIP));
            }
        }

        if (disasterCheatButton != null) {
            boolean cheatDisaster = eng != null && eng.isCheatRandomDisaster();
            disasterCheatButton.setVisible(cheatDisaster);
            disasterCheatButton.setEnabled(cheatDisaster);
            if (cheatDisaster) {
                disasterCheatButton.setToolTipText(LanguageStrings.get(LanguageStrings.MAP_DISASTER_CHEAT_TT));
            }
        }

        if (warCheatButton != null) {
            boolean cheatWar = eng != null && eng.isCheatRandomWar();
            warCheatButton.setVisible(cheatWar);
            warCheatButton.setEnabled(cheatWar);
            if (cheatWar) {
                warCheatButton.setToolTipText(LanguageStrings.get(LanguageStrings.MAP_WAR_CHEAT_TT));
            }
        }

        if (weatherCheatButton != null) {
            boolean cheatWeather = eng != null && eng.isCheatRandomWeather();
            weatherCheatButton.setVisible(cheatWeather);
            weatherCheatButton.setEnabled(cheatWeather);
            if (cheatWeather) {
                weatherCheatButton.setToolTipText(LanguageStrings.get(LanguageStrings.MAP_WEATHER_CHEAT_TT));
            }
        }

        if (zoomRail != null) {
            zoomRail.revalidate();
            zoomRail.repaint();
        }
        if (bottomPanel != null) {
            bottomPanel.revalidate();
            bottomPanel.repaint();
        }
    }

    private void toggleCheatFog() {
        Engine eng = resolveEngine();
        if (eng == null) return;
        eng.setCheatRevealMap(!eng.isCheatRevealMap());
        if (eng.isCheatRevealMap()) {
            eng.applySandboxTaintToActiveWorld();
        }
        updateConquerButton();
        if (mapPanel != null) {
            mapPanel.invalidateBakedImage();
            mapPanel.repaint();
        }
        if (legendPanel != null) {
            legendPanel.updateLegend();
            legendPanel.repaint();
        }
        if (onHexChange != null) {
            onHexChange.run();
        }
    }

    private void triggerRandomDisasterCheat() {
        World w = currentWorld();
        if (w == null || w.getDisasterService() == null) {
            return;
        }
        DisasterType triggered = w.getDisasterService().triggerRandomDisaster(w);
        if (triggered != null) {
            if (!isSpectatorMode()) {
                w.disableAchievements();
            }
            if (mapPanel != null) {
                mapPanel.invalidateBakedImage();
                mapPanel.repaint();
            }
            if (legendPanel != null) {
                legendPanel.updateLegend();
                legendPanel.repaint();
            }
            if (onHexChange != null) {
                onHexChange.run();
            }
        }
    }

    private void triggerRandomWarCheat() {
        World w = currentWorld();
        if (w == null) {
            return;
        }
        War started = SandboxCheatService.triggerRandomBorderWar(w);
        if (started != null) {
            if (!isSpectatorMode()) {
                w.disableAchievements();
            }
            if (mapPanel != null) {
                mapPanel.invalidateBakedImage();
                mapPanel.repaint();
            }
            if (legendPanel != null) {
                legendPanel.updateLegend();
                legendPanel.repaint();
            }
            if (onHexChange != null) {
                onHexChange.run();
            }
        }
    }

    private void triggerRandomWeatherCheat() {
        World w = currentWorld();
        if (w == null) {
            return;
        }
        int affected = w.randomizeAllWeather();
        if (affected > 0) {
            if (!isSpectatorMode()) {
                w.disableAchievements();
            }
            if (mapPanel != null) {
                mapPanel.invalidateBakedImage();
                mapPanel.repaint();
            }
            if (onHexChange != null) {
                onHexChange.run();
            }
        }
    }

    private Dynasty cachedPlayerDynasty;
    private World cachedPlayerDynastyWorld;

    private boolean isHexDiscovered(Hex hex) {
        if (hex == null) return false;
        Engine eng = resolveEngine();
        if (eng != null && eng.isCheatRevealMap()) {
            return true;
        }
        if (isSpectatorMode()) {
            return true;
        }
        World w = currentWorld();
        if (w != cachedPlayerDynastyWorld) {
            cachedPlayerDynastyWorld = w;
            cachedPlayerDynasty = findPlayerDynasty();
        } else if (cachedPlayerDynasty == null && w != null && !w.getDynastys().isEmpty()) {
            cachedPlayerDynasty = findPlayerDynasty();
        }
        Dynasty playerDynasty = cachedPlayerDynasty;
        if (playerDynasty == null) {
            return true;
        }
        if (playerDynasty.getKnownHexCount() == 0 && w != null) {
            playerDynasty.initKnownHexes(w);
        }
        return playerDynasty.isHexKnown(hex);
    }

    private void updateZoomControls() {
        if (zoomInButton == null || zoomOutButton == null || zoomSlider == null || mapPanel == null) {
            return;
        }
        zoomOutButton.setEnabled(mapPanel.canZoomOut());
        zoomInButton.setEnabled(mapPanel.canZoomIn());
        int sliderValue = mapPanel.getZoomStepIndex();
        if (zoomSlider.getValue() != sliderValue) {
            syncingZoomUi = true;
            zoomSlider.setValue(sliderValue);
            syncingZoomUi = false;
        }
        zoomSlider.setEnabled(mapPanel.canZoomIn() || mapPanel.canZoomOut());
    }

    private static int zoomToSliderValue(double zoom) {
        int bestIdx = 0;
        double bestDiff = Double.MAX_VALUE;
        for (int i = 0; i < GameNumbers.MAP_ZOOM_STEPS.length; i++) {
            double diff = Math.abs(GameNumbers.MAP_ZOOM_STEPS[i] - zoom);
            if (diff < bestDiff) {
                bestDiff = diff;
                bestIdx = i;
            }
        }
        return bestIdx;
    }

    private static double sliderValueToZoom(int sliderValue) {
        int idx = Math.max(0, Math.min(GameNumbers.MAP_ZOOM_STEPS.length - 1, sliderValue));
        return GameNumbers.MAP_ZOOM_STEPS[idx];
    }

    private void conquerActiveHex() {
        Engine eng = resolveEngine();
        syncWorldFromEngine();
        if (eng == null || !eng.isEasyConquering() || world == null || !hasPlayerDynasty()) {
            return;
        }
        Hex hex = selectedHex();
        if (!SandboxCheatService.canCheatConquerHex(world, hex)) {
            UiOptionPane.showMessageDialog(
                    this,
                    LanguageStrings.get(LanguageStrings.MAP_CONQUER_COLONY_SELECT_TT));
            return;
        }
        if (SandboxCheatService.cheatConquerHex(eng, world, hex)) {
            if (onHexChange != null) {
                onHexChange.run();
            }
            if (mapPanel != null) {
                mapPanel.invalidateBakedImage();
                mapPanel.repaint();
            }
            if (legendPanel != null) {
                legendPanel.updateLegend();
            }
            updateConquerButton();
        }
    }

    private void possessSelectedHex() {
        Engine eng = resolveEngine();
        Hex hex = selectedHex();
        if (!SandboxCheatService.canPossessHex(world, hex)) {
            UiOptionPane.showMessageDialog(
                    this,
                    LanguageStrings.get(LanguageStrings.MAP_POSSESS_COLONY_SELECT_TT));
            return;
        }
        Colony target = hex.getColony();
        Dynasty dynasty = target.getDynasty();
        int res = UiOptionPane.showConfirmDialog(
                this,
                LanguageStrings.format(LanguageStrings.MAP_POSSESS_COLONY_CONFIRM_MSG, target.getName(), dynasty.getName()),
                LanguageStrings.get(LanguageStrings.MAP_POSSESS_COLONY_CONFIRM_TITLE),
                JOptionPane.YES_NO_OPTION);
        if (res != JOptionPane.YES_OPTION) {
            return;
        }
        if (SandboxCheatService.possessHex(eng, world, hex)) {
            cachedPlayerDynasty = null;
            cachedPlayerDynastyWorld = null;
            if (getOwner() instanceof MainFrame mf && mf.getGamePanel() != null) {
                mf.getGamePanel().onSpectatorPossessed();
            } else if (onHexChange != null) {
                onHexChange.run();
            }
            dispose();
        }
    }

    private void depossessToSpectator() {
        syncWorldFromEngine();
        Engine eng = resolveEngine();
        if (!SandboxCheatService.canDepossessToSpectator(world)) {
            return;
        }
        Dynasty player = findPlayerDynasty();
        String dynastyName = player != null ? player.getName() : "";
        int res = UiOptionPane.showConfirmDialog(
                this,
                LanguageStrings.format(LanguageStrings.MAP_DEPOSSESS_COLONY_CONFIRM_MSG, dynastyName),
                LanguageStrings.get(LanguageStrings.MAP_DEPOSSESS_COLONY_CONFIRM_TITLE),
                JOptionPane.YES_NO_OPTION);
        if (res != JOptionPane.YES_OPTION) {
            return;
        }
        if (SandboxCheatService.depossessToSpectator(eng, world)) {
            cachedPlayerDynasty = null;
            cachedPlayerDynastyWorld = null;
            if (getOwner() instanceof MainFrame mf && mf.getGamePanel() != null) {
                mf.getGamePanel().onEnteredSpectatorMode();
            } else if (onHexChange != null) {
                onHexChange.run();
            }
            updateConquerButton();
            updateSpeedAndTimeControls();
            if (mapPanel != null) {
                mapPanel.invalidateBakedImage();
                mapPanel.repaint();
            }
            if (legendPanel != null) {
                legendPanel.updateLegend();
            }
        }
    }

    private void changeHex(Hex newHex, boolean closeDialog) {
        syncWorldFromEngine();
        if (newHex == null || world == null) {
            return;
        }
        world.changeActiveHex(newHex);

        if (onHexChange != null) {
            onHexChange.run();
        }
        if (mapPanel != null) {
            mapPanel.invalidateBakedImage();
            mapPanel.repaint();
        }
        if (closeDialog) {
            dispose();
        } else {
            updateConquerButton();
        }
    }

    @Override
    public void requestClose() {
        if (isSpectatorMode() && onBackToMenu != null) {
            int res = UiOptionPane.showConfirmDialog(
                    this,
                    LanguageStrings.get(LanguageStrings.UI_CONFIRM_EXIT_MSG),
                    LanguageStrings.get(LanguageStrings.UI_CONFIRM_EXIT_TITLE),
                    JOptionPane.YES_NO_OPTION);
            if (res != JOptionPane.YES_OPTION) {
                return;
            }
            dispose();
            onBackToMenu.run();
        } else {
            super.requestClose();
        }
    }

    @Override
    protected boolean shouldDelegateEscapeToGamePanel() {
        return !isSpectatorMode();
    }

    @Override
    public void dispose() {
        stopNavigationHolding();
        Engine eng = resolveEngine();
        if (eng != null) {
            eng.setMapViewport(0, 0, false);
        }
        super.dispose();
    }

    private Dynasty findPlayerDynasty() {
        return SandboxCheatService.findPlayerDynasty(currentWorld());
    }

    @Override
    public void showDialog() {
        if (getOwner() != null && getOwner().isVisible()) {
            setBounds(getOwner().getBounds());
            setPreferredSize(getOwner().getSize());
        }
        refreshDialog();
        prepareTutorialControls();
        normalizeSouthPanelButtons();
        disableFocusTraversal(this);
        if (getOwner() != null && getOwner().isVisible()) {
            setBounds(getOwner().getBounds());
        } else {
            Dimension size = getPreferredSize();
            if (size == null || size.width < AssetStyles.DEFAULT_DIALOG_SIZE.width) {
                size = AssetStyles.DEFAULT_DIALOG_SIZE;
            }
            setSize(size);
            setLocationRelativeTo(null);
        }
        if (getOwner() instanceof MainFrame mainFrame) {
            mainFrame.applyGameCursors(this);
        }
        setVisible(true);
    }

    @Override
    protected List<DialogTutorialPage> buildTutorialPages() {
        return DialogTutorialCatalog.forWorldMap(this::findPlayerDynasty, () -> mapPanel, () -> legendPanel);
    }

    @Override
    protected Engine resolveTutorialEngine() {
        return resolveEngine();
    }

    @Override
    protected void styleTutorialReplayButton(JButton button) {
        configureMapActionIconButton(
                button,
                "/icons/social/Help.png",
                LanguageStrings.UI_TUTORIAL,
                LanguageStrings.UI_TUTORIAL,
                false);
    }

    @Override
    protected void installTutorialReplayButton(JButton button) {
        if (bottomPanel == null || button == null) {
            return;
        }
        if (closeButton != null) {
            int idx = bottomPanel.getComponentZOrder(closeButton);
            if (idx >= 0) {
                bottomPanel.add(button, idx);
                return;
            }
        }
        bottomPanel.add(button);
    }

    @Override
    protected void refreshDialog() {
        syncWorldFromEngine();
        if (mapPanel != null) {
            mapPanel.repaint();
        }
        if (legendPanel != null) {
            legendPanel.updateLegend();
            recordLegendSnapshot();
        }
        updateConquerButton();
        if (zoomOutButton != null) {
            zoomOutButton.setToolTipText(LanguageStrings.get(LanguageStrings.MAP_ZOOM_OUT_TT));
        }
        if (zoomInButton != null) {
            zoomInButton.setToolTipText(LanguageStrings.get(LanguageStrings.MAP_ZOOM_IN_TT));
        }
        updateZoomControls();
        updateSpeedAndTimeControls();
    }

    public void liveUpdate() {
        syncWorldFromEngine();
        if (mapPanel != null) {
            mapPanel.repaint();
        }
        if (legendPanel != null && shouldRefreshLegendOnLiveUpdate()) {
            legendPanel.updateLegend();
            recordLegendSnapshot();
        }
        updateConquerButton();
        updateZoomControls();
        updateSpeedAndTimeControls();
    }

    public void refreshFogState() {
        syncWorldFromEngine();
        if (mapPanel != null) {
            mapPanel.invalidateBakedImage();
            mapPanel.repaint();
        }
        if (legendPanel != null) {
            legendPanel.updateLegend();
            legendPanel.repaint();
        }
        updateConquerButton();
    }

    private boolean shouldRefreshLegendOnLiveUpdate() {
        World current = currentWorld();
        if (current != lastLegendWorld) {
            return true;
        }
        if (current == null) {
            return false;
        }
        int activeWars = current.getWarService() != null ? current.getWarService().getActiveWars().size() : 0;
        int historyCount = current.getHistoryService() != null ? current.getHistoryService().getEvents().size() : 0;
        int sortMode = legendPanel != null ? legendPanel.sortMode : -1;
        boolean excludeDead = legendPanel != null && legendPanel.excludeDeadCheck.isSelected();
        return current.getYear() != lastLegendYear
                || current.getDay() != lastLegendDay
                || activeWars != lastLegendActiveWars
                || historyCount != lastLegendHistoryCount
                || sortMode != lastLegendSortMode
                || excludeDead != lastLegendExcludeDead;
    }

    private void recordLegendSnapshot() {
        World current = currentWorld();
        lastLegendWorld = current;
        if (current == null) {
            lastLegendYear = Integer.MIN_VALUE;
            lastLegendDay = Integer.MIN_VALUE;
            lastLegendActiveWars = -1;
            lastLegendHistoryCount = -1;
        } else {
            lastLegendYear = current.getYear();
            lastLegendDay = current.getDay();
            lastLegendActiveWars = current.getWarService() != null ? current.getWarService().getActiveWars().size() : 0;
            lastLegendHistoryCount = current.getHistoryService() != null ? current.getHistoryService().getEvents().size() : 0;
        }
        lastLegendSortMode = legendPanel != null ? legendPanel.sortMode : -1;
        lastLegendExcludeDead = legendPanel != null && legendPanel.excludeDeadCheck.isSelected();
    }

    public void updateTimeDisplay() {
        syncWorldFromEngine();
        updateSpeedAndTimeControls();
    }

    @Override
    public void refreshTheme() {
        super.refreshTheme();
        dateTimeLabel.setForeground(AssetStyles.FONT_COLOR);
        configureIconControlButton(speedDownButton, GameConstants.ICON_SPEED_DOWN);
        configureIconControlButton(speedUpButton, GameConstants.ICON_SPEED_UP);
        Engine eng = resolveEngine();
        configureIconControlButton(playPauseButton,
                eng != null && eng.isPaused() ? GameConstants.ICON_SPEED_PLAY : GameConstants.ICON_SPEED_PAUSE);
        configureMapActionIconButton(homeButton, "/icons/ui/GoHome.png", LanguageStrings.MAP_HOME_BUTTON, LanguageStrings.MAP_HOME_BUTTON, false);
        AssetStyles.styleCompactButton(zoomOutButton);
        AssetStyles.styleCompactButton(zoomInButton);
        applyZoomStepButtonColors(zoomOutButton);
        applyZoomStepButtonColors(zoomInButton);
        AssetStyles.styleSlider(zoomSlider);
        Dimension zoomTrack = new Dimension(
                AssetStyles.MIN_CONTROL_HIT_SIZE,
                GameNumbers.MAP_ZOOM_SLIDER_TRACK_HEIGHT);
        zoomSlider.setPreferredSize(zoomTrack);
        zoomSlider.setMinimumSize(zoomTrack);
        zoomSlider.setMaximumSize(zoomTrack);
        configureMapActionIconButton(layersButton, "/icons/ui/Layers.png", LanguageStrings.MAP_LAYERS, LanguageStrings.MAP_LAYERS_TT, true);
        configureMapActionIconButton(modesButton, "/icons/tools/MinimapOverview.png", LanguageStrings.MAP_MODE_BUTTON, LanguageStrings.MAP_MODE_BUTTON_TT, true);
        configureMapActionIconButton(conquerButton, "/icons/ui/Conquer.png", LanguageStrings.MAP_CONQUER_COLONY, LanguageStrings.MAP_CONQUER_COLONY_TT, false);
        configureMapActionIconButton(possessButton, "/icons/ui/Conquer.png", LanguageStrings.MAP_POSSESS_COLONY, LanguageStrings.MAP_POSSESS_COLONY_TT, false);
        configureMapActionIconButton(depossessButton, "/icons/ui/Layers.png", LanguageStrings.MAP_DEPOSSESS_COLONY, LanguageStrings.MAP_DEPOSSESS_COLONY_TT, false);
        configureMapActionIconButton(disasterCheatButton, "/icons/disasters/Meteor.png", LanguageStrings.MAP_DISASTER_CHEAT, LanguageStrings.MAP_DISASTER_CHEAT_TT, true);
        if (disasterCheatButton != null && disasterCheatButton.getIcon() == null) {
            disasterCheatButton.setText("D");
        }
        configureMapActionIconButton(warCheatButton, "/icons/misc/MilitaryPower.png", LanguageStrings.MAP_WAR_CHEAT, LanguageStrings.MAP_WAR_CHEAT_TT, true);
        if (warCheatButton != null && warCheatButton.getIcon() == null) {
            warCheatButton.setText("W");
        }
        configureMapActionIconButton(weatherCheatButton, "/icons/weather/Thunder.png", LanguageStrings.MAP_WEATHER_CHEAT, LanguageStrings.MAP_WEATHER_CHEAT_TT, true);
        if (weatherCheatButton != null && weatherCheatButton.getIcon() == null) {
            weatherCheatButton.setText("R");
        }
        configureMapActionIconButton(fogCheatButton, "/icons/weather/Fog.png", null, LanguageStrings.MAP_FOG_CHEAT_TOOLTIP, true);
        if (fogCheatButton != null && fogCheatButton.getIcon() == null) {
            fogCheatButton.setText("F");
        }
        configureMapActionIconButton(closeButton, "/icons/ui/Close.png", LanguageStrings.UI_CLOSE,
                isSpectatorMode() ? LanguageStrings.UI_BACK_TO_MENU : LanguageStrings.UI_CLOSE, false);
        bottomPanel.setBackground(AssetStyles.BACKGROUND_SECONDARY);
        if (mapPanel != null) {
            mapPanel.onThemeChanged();
        }
        if (legendPanel != null) {
            legendPanel.onThemeChanged();
        }
    }

    private final JPanel bottomPanel;

    private class LegendPanel extends JPanel {
        private static final int LEGEND_EXPANDED_WIDTH = 420;
        private static final int LEGEND_COLLAPSED_WIDTH = 32;
        private static final int METRICS_COLUMN_WIDTH = 52;
        private static final int SORT_POPULATION = 0;
        private static final int SORT_DIPLOMACY = 1;
        private static final int SORT_MILITARY = 2;

        private final JPanel legendBody;
        private final JPanel content;
        private final JScrollPane legendScroll;
        private final JButton sortButton;
        private final JCheckBox excludeDeadCheck;
        private final FlatChevronButton collapseControl;
        private int metricsColumnWidth = METRICS_COLUMN_WIDTH;
        private int sortMode = SORT_POPULATION;
        private boolean expanded = true;

        private final JPanel activeWarsSection;
        private final JPanel activeWarsContent;
        private final FlatChevronButton activeWarsToggle;
        private final JLabel activeWarsTitle;
        private boolean activeWarsExpanded = true;
        private String lastActiveWarsSignature = "";

        private static final int MAX_WORLD_LOG_ENTRIES = 60;
        private final JPanel worldLogsSection;
        private final JPanel worldLogsContent;
        private final JScrollPane worldLogsScroll;
        private final FlatChevronButton worldLogsToggle;
        private final JLabel worldLogsTitle;
        private boolean worldLogsExpanded = true;
        private boolean lastWorldLogsVisible = false;
        private int lastWorldLogCount = -1;
        private WorldHistoryEvent lastWorldLogHead = null;

        public LegendPanel() {
            setLayout(new BorderLayout());
            setBackground(AssetStyles.BACKGROUND_COLOR);
            setPreferredSize(new Dimension(LEGEND_EXPANDED_WIDTH, 0));
            setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, AssetStyles.BORDER_COLOR));

            collapseControl = new FlatChevronButton();
            collapseControl.setPointsLeft(true);
            collapseControl.setOpaque(true);
            collapseControl.setToolTipText(LanguageStrings.get(LanguageStrings.MAP_LEGEND_HIDE));
            collapseControl.addActionListener(e -> setExpanded(!expanded));
            collapseControl.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    collapseControl.setBackground(AssetStyles.BACKGROUND_SECONDARY);
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    collapseControl.setBackground(AssetStyles.BACKGROUND_COLOR);
                }
            });

            JPanel collapseWrap = new JPanel(new BorderLayout());
            collapseWrap.setBackground(AssetStyles.BACKGROUND_COLOR);
            collapseWrap.setPreferredSize(new Dimension(LEGEND_COLLAPSED_WIDTH, 0));
            collapseWrap.add(collapseControl, BorderLayout.NORTH);
            add(collapseWrap, BorderLayout.EAST);

            legendBody = new JPanel(new BorderLayout());
            legendBody.setBackground(AssetStyles.BACKGROUND_COLOR);

            JPanel header = new JPanel(new BorderLayout());
            header.setOpaque(false);
            header.setBorder(new EmptyBorder(10, 5, 5, 5));

            JLabel title = new JLabel(LanguageStrings.get(LanguageStrings.MAP_LEGEND_TITLE), SwingConstants.CENTER);
            title.setFont(AssetStyles.FONT_BOLD);
            title.setForeground(AssetStyles.FONT_COLOR_HEADER);
            header.add(title, BorderLayout.NORTH);

            sortButton = new JButton(LanguageStrings.get(LanguageStrings.MAP_SORT_BY_POPULATION));
            sortButton.setFocusable(false);
            AssetStyles.styleCompactButton(sortButton);
            sortButton.addActionListener(e -> {
                sortMode = (sortMode + 1) % 3;
                updateSortButtonLabel();
                updateLegend();
            });
            JPanel sortWrap = new JPanel(new BorderLayout());
            sortWrap.setOpaque(false);
            sortWrap.setBorder(new EmptyBorder(0, 4, 0, 4));
            sortWrap.add(sortButton, BorderLayout.CENTER);

            excludeDeadCheck = new JCheckBox(LanguageStrings.get(LanguageStrings.DYNASTY_EXCLUDE_DEAD), true);
            excludeDeadCheck.setToolTipText(LanguageStrings.get(LanguageStrings.DYNASTY_EXCLUDE_DEAD_TT));
            excludeDeadCheck.setFocusable(false);
            AssetStyles.styleCheckBox(excludeDeadCheck);
            excludeDeadCheck.setFont(AssetStyles.FONT_SMALL);
            excludeDeadCheck.addActionListener(e -> updateLegend());

            JPanel excludeDeadWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
            excludeDeadWrap.setOpaque(false);
            excludeDeadWrap.add(excludeDeadCheck);

            JPanel controlsPanel = new JPanel();
            controlsPanel.setLayout(new BoxLayout(controlsPanel, BoxLayout.Y_AXIS));
            controlsPanel.setOpaque(false);
            controlsPanel.add(sortWrap);
            controlsPanel.add(excludeDeadWrap);
            header.add(controlsPanel, BorderLayout.SOUTH);
            legendBody.add(header, BorderLayout.NORTH);

            activeWarsContent = new JPanel();
            activeWarsContent.setLayout(new BoxLayout(activeWarsContent, BoxLayout.Y_AXIS));
            activeWarsContent.setOpaque(false);
            activeWarsContent.setBorder(new EmptyBorder(0, 12, 4, 8));

            activeWarsToggle = new FlatChevronButton();
            activeWarsToggle.setChevronDirection(FlatChevronButton.ChevronDirection.UP);
            activeWarsToggle.setOpaque(false);
            activeWarsToggle.addActionListener(e -> setActiveWarsExpanded(!activeWarsExpanded));

            activeWarsTitle = new JLabel();
            activeWarsTitle.setFont(AssetStyles.FONT_BOLD.deriveFont(10f));
            activeWarsTitle.setForeground(AssetStyles.FONT_COLOR_HEADER);
            activeWarsTitle.setIcon(GameConstants.ICON_STAT_MILITARY_POWER);
            activeWarsTitle.setIconTextGap(4);

            JPanel activeWarsHeader = new JPanel(new BorderLayout(4, 0));
            activeWarsHeader.setOpaque(false);
            activeWarsHeader.setBorder(new EmptyBorder(0, 4, 4, 4));
            activeWarsHeader.add(activeWarsToggle, BorderLayout.WEST);
            activeWarsHeader.add(activeWarsTitle, BorderLayout.CENTER);
            activeWarsHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
            int warsHeaderH = Math.max(AssetStyles.MIN_CONTROL_HIT_SIZE + 4, activeWarsHeader.getPreferredSize().height);
            activeWarsHeader.setMaximumSize(new Dimension(Integer.MAX_VALUE, warsHeaderH));
            AssetStyles.markClickable(activeWarsHeader);
            activeWarsHeader.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    setActiveWarsExpanded(!activeWarsExpanded);
                }
            });

            activeWarsSection = new JPanel();
            activeWarsSection.setLayout(new BoxLayout(activeWarsSection, BoxLayout.Y_AXIS));
            activeWarsSection.setOpaque(false);
            activeWarsSection.setAlignmentX(Component.LEFT_ALIGNMENT);
            activeWarsSection.setVisible(false);
            activeWarsContent.setAlignmentX(Component.LEFT_ALIGNMENT);
            activeWarsSection.add(activeWarsHeader);
            activeWarsSection.add(activeWarsContent);

            worldLogsContent = new JPanel();
            worldLogsContent.setLayout(new BoxLayout(worldLogsContent, BoxLayout.Y_AXIS));
            worldLogsContent.setOpaque(false);
            worldLogsContent.setBorder(new EmptyBorder(0, 8, 4, 8));

            worldLogsScroll = new JScrollPane(worldLogsContent);
            worldLogsScroll.setBorder(null);
            worldLogsScroll.setOpaque(false);
            worldLogsScroll.getViewport().setOpaque(false);
            worldLogsScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            worldLogsScroll.getVerticalScrollBar().setUnitIncrement(16);
            UiScrollBarStyles.hide(worldLogsScroll);
            worldLogsScroll.setPreferredSize(new Dimension(0, 130));
            worldLogsScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));
            worldLogsScroll.setAlignmentX(Component.LEFT_ALIGNMENT);

            worldLogsToggle = new FlatChevronButton();
            worldLogsToggle.setChevronDirection(FlatChevronButton.ChevronDirection.UP);
            worldLogsToggle.setOpaque(false);
            worldLogsToggle.addActionListener(e -> setWorldLogsExpanded(!worldLogsExpanded));

            worldLogsTitle = new JLabel();
            worldLogsTitle.setFont(AssetStyles.FONT_BOLD.deriveFont(10f));
            worldLogsTitle.setForeground(AssetStyles.FONT_COLOR_HEADER);
            worldLogsTitle.setIcon(GameConstants.ICON_STAT_INTELLIGENCE);
            worldLogsTitle.setIconTextGap(4);

            JPanel worldLogsHeader = new JPanel(new BorderLayout(4, 0));
            worldLogsHeader.setOpaque(false);
            worldLogsHeader.setBorder(new EmptyBorder(0, 4, 4, 4));
            worldLogsHeader.add(worldLogsToggle, BorderLayout.WEST);
            worldLogsHeader.add(worldLogsTitle, BorderLayout.CENTER);
            worldLogsHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
            int logsHeaderH = Math.max(AssetStyles.MIN_CONTROL_HIT_SIZE + 4, worldLogsHeader.getPreferredSize().height);
            worldLogsHeader.setMaximumSize(new Dimension(Integer.MAX_VALUE, logsHeaderH));
            AssetStyles.markClickable(worldLogsHeader);
            worldLogsHeader.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    setWorldLogsExpanded(!worldLogsExpanded);
                }
            });

            worldLogsSection = new JPanel();
            worldLogsSection.setLayout(new BoxLayout(worldLogsSection, BoxLayout.Y_AXIS));
            worldLogsSection.setOpaque(false);
            worldLogsSection.setAlignmentX(Component.LEFT_ALIGNMENT);
            worldLogsSection.setVisible(false);
            worldLogsSection.add(worldLogsHeader);
            worldLogsSection.add(worldLogsScroll);

            JPanel columnHeader = new JPanel(new BorderLayout(4, 0));
            columnHeader.setOpaque(false);
            columnHeader.setBorder(new EmptyBorder(0, 10, 4, 8));
            JLabel dynastyHeader = new JLabel(LanguageStrings.get(LanguageStrings.STAT_DYNASTY));
            dynastyHeader.setFont(AssetStyles.FONT_BOLD.deriveFont(10f));
            dynastyHeader.setForeground(AssetStyles.FONT_COLOR);

            JPanel metricsHeader = new JPanel(new GridLayout(1, 2, 6, 0));
            metricsHeader.setOpaque(false);
            JLabel popHeader = new JLabel(LanguageStrings.get(LanguageStrings.PANEL_POPULATION), SwingConstants.RIGHT);
            popHeader.setFont(AssetStyles.FONT_BOLD.deriveFont(10f));
            popHeader.setForeground(AssetStyles.FONT_COLOR);
            popHeader.setIcon(GameConstants.ICON_STAT_POPULATION);
            popHeader.setHorizontalTextPosition(SwingConstants.LEFT);
            popHeader.setIconTextGap(2);
            JLabel militaryHeader = new JLabel(LanguageStrings.get(LanguageStrings.MAP_LEGEND_MILITARY), SwingConstants.RIGHT);
            militaryHeader.setFont(AssetStyles.FONT_BOLD.deriveFont(10f));
            militaryHeader.setForeground(AssetStyles.FONT_COLOR);
            militaryHeader.setIcon(GameConstants.ICON_STAT_MILITARY_POWER);
            militaryHeader.setHorizontalTextPosition(SwingConstants.LEFT);
            militaryHeader.setIconTextGap(2);
            metricsColumnWidth = Math.max(METRICS_COLUMN_WIDTH,
                    Math.max(popHeader.getPreferredSize().width, militaryHeader.getPreferredSize().width) + 4);
            popHeader.setPreferredSize(new Dimension(metricsColumnWidth, popHeader.getPreferredSize().height));
            militaryHeader.setPreferredSize(new Dimension(metricsColumnWidth, militaryHeader.getPreferredSize().height));
            metricsHeader.add(popHeader);
            metricsHeader.add(militaryHeader);
            metricsHeader.setPreferredSize(new Dimension(metricsColumnWidth * 2 + 6, metricsHeader.getPreferredSize().height));

            columnHeader.add(dynastyHeader, BorderLayout.CENTER);
            columnHeader.add(metricsHeader, BorderLayout.EAST);

            content = new LegendScrollContent();
            content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
            content.setBackground(AssetStyles.BACKGROUND_COLOR);
            content.setBorder(new EmptyBorder(0, 5, 5, 8));

            JPanel listPanel = new JPanel(new BorderLayout());
            listPanel.setOpaque(false);
            listPanel.add(columnHeader, BorderLayout.NORTH);

            JScrollPane scroll = new JScrollPane(content);
            scroll.setBorder(null);
            scroll.setOpaque(false);
            scroll.getViewport().setOpaque(false);
            scroll.getVerticalScrollBar().setUnitIncrement(16);
            UiScrollBarStyles.hide(scroll);
            legendScroll = scroll;
            attachLegendWheelScroll(scroll, this, legendBody, listPanel, content, header, columnHeader, activeWarsSection);
            listPanel.add(scroll, BorderLayout.CENTER);

            JPanel topSections = new JPanel();
            topSections.setLayout(new BoxLayout(topSections, BoxLayout.Y_AXIS));
            topSections.setOpaque(false);
            topSections.add(activeWarsSection);
            topSections.add(worldLogsSection);

            JPanel centerContainer = new JPanel(new BorderLayout());
            centerContainer.setOpaque(false);
            centerContainer.add(topSections, BorderLayout.NORTH);
            centerContainer.add(listPanel, BorderLayout.CENTER);
            legendBody.add(centerContainer, BorderLayout.CENTER);

            add(legendBody, BorderLayout.CENTER);
            updateLegend();
        }

        private void setActiveWarsExpanded(boolean expanded) {
            activeWarsExpanded = expanded;
            activeWarsContent.setVisible(expanded);
            activeWarsToggle.setChevronDirection(expanded
                    ? FlatChevronButton.ChevronDirection.UP
                    : FlatChevronButton.ChevronDirection.DOWN);
            activeWarsToggle.setToolTipText(LanguageStrings.get(
                    expanded ? LanguageStrings.MAP_ACTIVE_WARS_HIDE : LanguageStrings.MAP_ACTIVE_WARS_SHOW));
            activeWarsSection.revalidate();
            legendBody.revalidate();
            activeWarsSection.repaint();
        }

        private void updateActiveWarsSection() {
            List<War> allWars = world != null ? world.getWarService().getActiveWars() : List.of();
            Dynasty playerDynasty = findPlayerDynasty();
            boolean cheatReveal = resolveEngine() != null && resolveEngine().isCheatRevealMap();
            boolean maskUndiscovered = !isSpectatorMode() && !cheatReveal && playerDynasty != null;
            List<War> wars = new ArrayList<>();
            List<String> labels = new ArrayList<>();
            for (War war : allWars) {
                Dynasty dynastyA = world.findDynastyById(war.getDynastyIdA());
                Dynasty dynastyB = world.findDynastyById(war.getDynastyIdB());
                boolean knowsA = !maskUndiscovered || playerDynasty.hasDiscoveredDynasty(dynastyA, world);
                boolean knowsB = !maskUndiscovered || playerDynasty.hasDiscoveredDynasty(dynastyB, world);
                if (!knowsA && !knowsB) {
                    continue;
                }
                wars.add(war);
                String label;
                if (maskUndiscovered && (!knowsA || !knowsB)) {
                    String nameA = knowsA && dynastyA != null ? dynastyA.getName() : LanguageStrings.get(LanguageStrings.DIPLO_UNKNOWN_DYNASTY);
                    String nameB = knowsB && dynastyB != null ? dynastyB.getName() : LanguageStrings.get(LanguageStrings.DIPLO_UNKNOWN_DYNASTY);
                    label = LanguageStrings.format(LanguageStrings.MAP_ACTIVE_WAR_PAIR_FMT, nameA, nameB);
                } else {
                    label = world.getWarService().formatWarNameForDisplay(war, null);
                    if (label == null || label.isEmpty()) {
                        String nameA = dynastyA != null ? dynastyA.getName() : "?";
                        String nameB = dynastyB != null ? dynastyB.getName() : "?";
                        label = LanguageStrings.format(LanguageStrings.MAP_ACTIVE_WAR_PAIR_FMT, nameA, nameB);
                    }
                }
                labels.add(label);
            }
            activeWarsSection.setVisible(!wars.isEmpty());
            activeWarsTitle.setText(LanguageStrings.format(
                    LanguageStrings.MAP_ACTIVE_WARS_TITLE_FMT, wars.size()));
            boolean playerCanManageWars = canPlayerManageWars();
            StringBuilder sig = new StringBuilder();
            sig.append(playerCanManageWars).append('|');
            for (int i = 0; i < wars.size(); i++) {
                sig.append(wars.get(i).getId()).append(':').append(labels.get(i)).append(';');
            }
            String nextSignature = sig.toString();
            if (!nextSignature.equals(lastActiveWarsSignature)) {
                lastActiveWarsSignature = nextSignature;
                activeWarsContent.removeAll();
                for (int i = 0; i < wars.size(); i++) {
                    War war = wars.get(i);
                    JLabel warLabel = new JLabel(labels.get(i));
                    warLabel.setFont(AssetStyles.FONT_SMALL);
                    warLabel.setForeground(AssetStyles.FONT_COLOR_WARNING);
                    warLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
                    warLabel.setBorder(new EmptyBorder(0, 8, 2, 0));
                    AssetStyles.markClickable(warLabel);
                    warLabel.setToolTipText(LanguageStrings.get(LanguageStrings.WAR_ACTION_VIEW_BATTLE));
                    warLabel.addMouseListener(new MouseAdapter() {
                        @Override
                        public void mousePressed(MouseEvent e) {
                            if (SwingUtilities.isLeftMouseButton(e)) {
                                openWarBattleFromMap(war, playerCanManageWars);
                            }
                        }
                    });
                    activeWarsContent.add(warLabel);
                }
                activeWarsSection.revalidate();
            }
            activeWarsContent.setVisible(activeWarsExpanded && !wars.isEmpty());
            activeWarsToggle.setChevronDirection(activeWarsExpanded
                    ? FlatChevronButton.ChevronDirection.UP
                    : FlatChevronButton.ChevronDirection.DOWN);
            activeWarsToggle.setToolTipText(LanguageStrings.get(
                    activeWarsExpanded ? LanguageStrings.MAP_ACTIVE_WARS_HIDE : LanguageStrings.MAP_ACTIVE_WARS_SHOW));
            activeWarsSection.repaint();
        }

        private void openWarBattleFromMap(War clickedWar, boolean playerCanManageWars) {
            World w = currentWorld();
            Engine eng = resolveEngine();
            if (w == null || eng == null) {
                return;
            }
            War targetWar = null;
            if (clickedWar != null && WarCreatureCombatService.getState(clickedWar) != null) {
                targetWar = clickedWar;
            } else if (w.getWarService() != null) {
                List<War> activeBattleWars = new ArrayList<>();
                for (War candidate : w.getWarService().getActiveWars()) {
                    if (candidate != null && WarCreatureCombatService.getState(candidate) != null) {
                        activeBattleWars.add(candidate);
                    }
                }
                if (!activeBattleWars.isEmpty()) {
                    targetWar = activeBattleWars.get(GameRandom.nextInt(activeBattleWars.size()));
                }
            }
            if (targetWar == null) {
                if (playerCanManageWars && onOpenWarDialog != null) {
                    onOpenWarDialog.run();
                } else {
                    UiOptionPane.showMessageDialog(
                            MapDialog.this,
                            LanguageStrings.get(LanguageStrings.BATTLE_NOT_AVAILABLE));
                }
                return;
            }
            WarBattleDialog dialog = new WarBattleDialog(MapDialog.this, targetWar, eng);
            dialog.showDialog();
        }

        private void setWorldLogsExpanded(boolean expanded) {
            worldLogsExpanded = expanded;
            worldLogsScroll.setVisible(expanded);
            worldLogsToggle.setChevronDirection(expanded
                    ? FlatChevronButton.ChevronDirection.UP
                    : FlatChevronButton.ChevronDirection.DOWN);
            worldLogsToggle.setToolTipText(LanguageStrings.get(
                    expanded ? LanguageStrings.MAP_WORLD_LOGS_HIDE : LanguageStrings.MAP_WORLD_LOGS_SHOW));
            worldLogsSection.revalidate();
            legendBody.revalidate();
            worldLogsSection.repaint();
        }

        private void updateWorldLogsSection() {
            boolean showLogs = isSpectatorMode() && world != null && world.getHistoryService() != null;
            if (!showLogs) {
                if (lastWorldLogsVisible || lastWorldLogCount != 0) {
                    worldLogsSection.setVisible(false);
                    worldLogsContent.removeAll();
                    lastWorldLogsVisible = false;
                    lastWorldLogCount = 0;
                    lastWorldLogHead = null;
                }
                return;
            }
            List<WorldHistoryEvent> events = world.getHistoryService().getEvents();
            int eventCount = events.size();
            WorldHistoryEvent head = eventCount > 0 ? events.get(0) : null;
            if (lastWorldLogsVisible && lastWorldLogCount == eventCount && lastWorldLogHead == head) {
                worldLogsScroll.setVisible(worldLogsExpanded && eventCount > 0);
                worldLogsToggle.setChevronDirection(worldLogsExpanded
                        ? FlatChevronButton.ChevronDirection.UP
                        : FlatChevronButton.ChevronDirection.DOWN);
                worldLogsToggle.setToolTipText(LanguageStrings.get(
                        worldLogsExpanded ? LanguageStrings.MAP_WORLD_LOGS_HIDE : LanguageStrings.MAP_WORLD_LOGS_SHOW));
                return;
            }
            lastWorldLogsVisible = true;
            lastWorldLogCount = eventCount;
            lastWorldLogHead = head;
            worldLogsSection.setVisible(true);
            worldLogsTitle.setText(LanguageStrings.format(
                    LanguageStrings.MAP_WORLD_LOGS_TITLE_FMT, eventCount));
            worldLogsContent.removeAll();
            int limit = Math.min(eventCount, MAX_WORLD_LOG_ENTRIES);
            for (int i = 0; i < limit; i++) {
                WorldHistoryEvent event = events.get(i);
                String msg = event.formatMessage(world);
                if (msg == null || msg.isEmpty()) {
                    continue;
                }
                String line = "[" + event.formatDateTime() + "] " + msg;
                JLabel logLabel = new JLabel(line);
                logLabel.setFont(AssetStyles.FONT_SMALL);
                logLabel.setForeground(AssetStyles.FONT_COLOR);
                logLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
                logLabel.setBorder(new EmptyBorder(0, 4, 2, 0));
                logLabel.setToolTipText(line);
                worldLogsContent.add(logLabel);
            }
            worldLogsScroll.setVisible(worldLogsExpanded && eventCount > 0);
            worldLogsToggle.setChevronDirection(worldLogsExpanded
                    ? FlatChevronButton.ChevronDirection.UP
                    : FlatChevronButton.ChevronDirection.DOWN);
            worldLogsToggle.setToolTipText(LanguageStrings.get(
                    worldLogsExpanded ? LanguageStrings.MAP_WORLD_LOGS_HIDE : LanguageStrings.MAP_WORLD_LOGS_SHOW));
            worldLogsSection.revalidate();
            legendBody.revalidate();
            worldLogsSection.repaint();
        }

        private boolean canPlayerManageWars() {
            if (world == null || world.getDynastys() == null) {
                return false;
            }
            for (Dynasty dynasty : world.getDynastys()) {
                if (dynasty.isPlayer() && !dynasty.isDefeated()) {
                    return dynasty.isAtWar() || world.getWarService().hasWarHistoryForDynasty(dynasty.getId());
                }
            }
            return false;
        }

        private boolean isPlayerDynastyAtWar() {
            if (world == null || world.getDynastys() == null) {
                return false;
            }
            for (Dynasty dynasty : world.getDynastys()) {
                if (dynasty.isPlayer() && !dynasty.isDefeated() && dynasty.isAtWar()) {
                    return true;
                }
            }
            return false;
        }

        private void attachLegendWheelScroll(JScrollPane scroll, JComponent... targets) {
            MouseWheelListener wheelListener = this::handleLegendWheel;
            scroll.setWheelScrollingEnabled(true);
            scroll.addMouseWheelListener(wheelListener);
            scroll.getViewport().addMouseWheelListener(wheelListener);
            for (JComponent target : targets) {
                target.addMouseWheelListener(wheelListener);
            }
        }

        private void handleLegendWheel(MouseWheelEvent e) {
            if (!expanded || legendScroll == null) {
                return;
            }
            JScrollBar bar = legendScroll.getVerticalScrollBar();
            int next = bar.getValue() + e.getUnitsToScroll() * bar.getUnitIncrement();
            int max = Math.max(bar.getMinimum(), bar.getMaximum() - bar.getVisibleAmount() + 1);
            bar.setValue(Math.max(bar.getMinimum(), Math.min(max, next)));
            e.consume();
        }

        private void setExpanded(boolean expanded) {
            this.expanded = expanded;
            legendBody.setVisible(expanded);
            collapseControl.setPointsLeft(expanded);
            collapseControl.setToolTipText(LanguageStrings.get(
                    expanded ? LanguageStrings.MAP_LEGEND_HIDE : LanguageStrings.MAP_LEGEND_SHOW));
            int width = expanded ? LEGEND_EXPANDED_WIDTH : LEGEND_COLLAPSED_WIDTH;
            setPreferredSize(new Dimension(width, 0));
            setMinimumSize(new Dimension(width, 0));
            setMaximumSize(new Dimension(width, Integer.MAX_VALUE));
            revalidate();
            Container parent = getParent();
            if (parent != null) {
                parent.revalidate();
                parent.repaint();
            }
            if (mapPanel != null) {
                mapPanel.revalidate();
                mapPanel.repaint();
            }
        }

        private void updateSortButtonLabel() {
            String labelKey = switch (sortMode) {
                case SORT_DIPLOMACY -> LanguageStrings.MAP_SORT_BY_DIPLOMACY;
                case SORT_MILITARY -> LanguageStrings.MAP_SORT_BY_MILITARY;
                default -> LanguageStrings.MAP_SORT_BY_POPULATION;
            };
            String label = LanguageStrings.get(labelKey);
            sortButton.setText(label);
            sortButton.setToolTipText(label);
            AssetStyles.styleCompactButton(sortButton);
            var fm = sortButton.getFontMetrics(sortButton.getFont());
            var insets = AssetStyles.BUTTON_COMPACT_MARGIN_INSETS;
            int width = insets.left + insets.right + fm.stringWidth(label) + 4;
            int height = insets.top + insets.bottom + fm.getHeight();
            sortButton.setPreferredSize(new Dimension(width, height));
            sortButton.revalidate();
        }

        private void onThemeChanged() {
            setBackground(AssetStyles.BACKGROUND_COLOR);
            legendBody.setBackground(AssetStyles.BACKGROUND_COLOR);
            content.setBackground(AssetStyles.BACKGROUND_COLOR);
            collapseControl.setBackground(AssetStyles.BACKGROUND_COLOR);
            collapseControl.setForeground(AssetStyles.FONT_COLOR);
            collapseControl.repaint();
            AssetStyles.styleCompactButton(sortButton);
            AssetStyles.styleCheckBox(excludeDeadCheck);
            excludeDeadCheck.setFont(AssetStyles.FONT_SMALL);
            updateSortButtonLabel();
            lastWorldLogCount = -1;
            lastWorldLogHead = null;
            updateLegend();
            revalidate();
            repaint();
        }

        public void updateLegend() {
            syncWorldFromEngine();
            excludeDeadCheck.setText(LanguageStrings.get(LanguageStrings.DYNASTY_EXCLUDE_DEAD));
            excludeDeadCheck.setToolTipText(LanguageStrings.get(LanguageStrings.DYNASTY_EXCLUDE_DEAD_TT));
            updateActiveWarsSection();
            updateWorldLogsSection();
            content.removeAll();
            if (world == null) return;

            boolean excludeDead = excludeDeadCheck.isSelected();
            Map<Integer, Dynasty> activeDynastiesMap = new HashMap<>();
            for (Hex h : world.getColonizedHexes()) {
                if (h.getColony() != null && h.getColony().getDynasty() != null) {
                    Dynasty d = h.getColony().getDynasty();
                    if ((d.isPlayer() || d.isDefeated() || d.isActiveForDiplomacy())
                            && shouldIncludeDynastyInLegend(d, excludeDead)) {
                        activeDynastiesMap.put(d.getId(), d);
                    }
                }
            }
            if (world.getDynastys() != null) {
                for (Dynasty d : world.getDynastys()) {
                    if ((d.isDefeated() || world.getWarService().hasWarHistoryForDynasty(d.getId()))
                            && shouldIncludeDynastyInLegend(d, excludeDead)) {
                        activeDynastiesMap.putIfAbsent(d.getId(), d);
                    }
                }
            }

            Dynasty playerDynasty = findPlayerDynasty();
            boolean cheatReveal = resolveEngine() != null && resolveEngine().isCheatRevealMap();
            List<Dynasty> discoveredDynasties = new ArrayList<>();
            List<Dynasty> undiscoveredDynasties = new ArrayList<>();
            for (Dynasty d : activeDynastiesMap.values()) {
                boolean isDiscovered = playerDynasty == null || cheatReveal || playerDynasty.hasDiscoveredDynasty(d, world);
                if (isDiscovered) {
                    discoveredDynasties.add(d);
                } else {
                    undiscoveredDynasties.add(d);
                }
            }
            if (sortMode == SORT_DIPLOMACY && playerDynasty != null && playerDynasty.getDiplomacyService() != null) {
                Set<Dynasty> bordering = playerDynasty.getDiplomacyService().computeBorderingDynasties(world);
                Map<Dynasty, Integer> repByDynasty = new IdentityHashMap<>(Math.max(4, discoveredDynasties.size() * 2));
                for (Dynasty d : discoveredDynasties) {
                    int rep = d.isPlayer() ? Integer.MIN_VALUE
                            : playerDynasty.getDiplomacyService().getEffectiveDiplomaticReputation(
                                    d, world, bordering.contains(d));
                    repByDynasty.put(d, rep);
                }
                discoveredDynasties.sort(Comparator
                        .comparingInt((Dynasty d) -> repByDynasty.getOrDefault(d, 0))
                        .thenComparing(Dynasty::getName, String.CASE_INSENSITIVE_ORDER));
            } else if (sortMode == SORT_MILITARY) {
                discoveredDynasties.sort(Comparator
                        .comparingInt((Dynasty d) -> d.isPlayer() ? Integer.MAX_VALUE : d.getMilitaryPower())
                        .reversed()
                        .thenComparing(Dynasty::getName, String.CASE_INSENSITIVE_ORDER));
            } else {
                Map<Dynasty, Integer> popByDynasty = new IdentityHashMap<>(Math.max(4, discoveredDynasties.size() * 2));
                for (Dynasty d : discoveredDynasties) {
                    popByDynasty.put(d, d.getStatService().getTotalPopulation(d));
                }
                discoveredDynasties.sort((d1, d2) -> Integer.compare(
                        popByDynasty.getOrDefault(d2, 0),
                        popByDynasty.getOrDefault(d1, 0)));
            }
            undiscoveredDynasties.sort(Comparator.comparingInt(Dynasty::getId));
            List<Dynasty> sortedDynasties = new ArrayList<>(discoveredDynasties.size() + undiscoveredDynasties.size());
            sortedDynasties.addAll(discoveredDynasties);
            sortedDynasties.addAll(undiscoveredDynasties);

            for (Dynasty d : sortedDynasties) {
                JPanel item = new JPanel(new BorderLayout(4, 0));
                item.setOpaque(false);
                item.setAlignmentX(Component.LEFT_ALIGNMENT);
                item.setMaximumSize(new Dimension(Integer.MAX_VALUE, DynastyColorSwatch.HITBOX_SIZE + 8));

                JPanel badges = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
                badges.setOpaque(false);

                boolean isDiscovered = playerDynasty == null || cheatReveal || playerDynasty.hasDiscoveredDynasty(d, world);
                Color swatchColor = isDiscovered
                        ? HexMapGeometry.dynastyPaintColor(d, AssetStyles.COLOR_MEDIUM_GRAY)
                        : AssetStyles.COLOR_FOG;
                DynastyColorSwatch colorSwatch = new DynastyColorSwatch(swatchColor);
                badges.add(colorSwatch);

                boolean defeated = d.isDefeated();
                if (isDiscovered) {
                    if (d.getSpecies() != null && d.getSpecies().getIcon() != null) {
                        JLabel speciesBadge = new JLabel(d.getSpecies().getIcon());
                        speciesBadge.setToolTipText(d.getSpecies().getName());
                        badges.add(speciesBadge);
                    }

                    if (d.getDiet() != null && d.getDiet().getIcon() != null) {
                        JLabel dietBadge = new JLabel(d.getDiet().getIcon());
                        dietBadge.setToolTipText(d.getDiet().getName());
                        badges.add(dietBadge);
                    }

                    if (defeated && GameConstants.CLASS_DEAD.getIcon() != null) {
                        badges.add(new JLabel(GameConstants.CLASS_DEAD.getIcon()));
                    }

                    JLabel stanceIcon = null;
                    if (!defeated && !d.isPlayer() && playerDynasty != null && playerDynasty.getDiplomacyService() != null) {
                        int rep = playerDynasty.getDiplomacyService().getEffectiveDiplomaticReputation(d, world);
                        DiplomaticReputation stance = GameConstants.getDiplomaticReputationLevel(rep);
                        if (stance.getIcon() != null) {
                            stanceIcon = new JLabel(stance.getIcon());
                            stanceIcon.setToolTipText(playerDynasty.getDiplomacyService().buildStanceIconTooltip(d, world));
                            badges.add(stanceIcon);
                        }
                    }
                }

                String nameStr = d.getName();
                String clickTooltip = LanguageStrings.format(LanguageStrings.MAP_CLICK_VIEW_CAPITAL, d.getName());
                if (!isDiscovered) {
                    nameStr = LanguageStrings.get(LanguageStrings.DIPLO_UNKNOWN_DYNASTY);
                    clickTooltip = null;
                } else if (defeated) {
                    nameStr += " (" + GameConstants.CLASS_DEAD.getName() + ")";
                    clickTooltip = clickTooltip + " — " + GameConstants.CLASS_DEAD.getName();
                } else if (d.isPlayer()) {
                    nameStr += LanguageStrings.get(LanguageStrings.MAP_YOU_PLAYER);
                }

                Colony capital = d.getCapital() != null ? d.getCapital()
                        : (d.getColonies() != null && !d.getColonies().isEmpty() ? d.getColonies().get(0) : null);
                Hex capitalHex = isDiscovered && capital != null ? world.getHexOfColony(capital) : null;
                if (capitalHex != null) {
                    Runnable goToCapital = () -> {
                        if (isSpectatorMode() && mapPanel != null) {
                            mapPanel.centerOn(capitalHex);
                        }
                        changeHex(capitalHex, !keepMapOpenForSandbox());
                    };
                    colorSwatch.setClickAction(goToCapital, clickTooltip);
                } else {
                    colorSwatch.clearClickAction();
                }

                JLabel name = new JLabel(nameStr);
                name.setFont(d.isPlayer() ? AssetStyles.FONT_BOLD.deriveFont(10f) : AssetStyles.FONT_SMALL);
                name.setForeground((isDiscovered && defeated) ? AssetStyles.FONT_COLOR_ERROR : AssetStyles.FONT_COLOR);
                name.setToolTipText(isDiscovered
                        ? buildDynastyLegendInfoTooltip(d, playerDynasty)
                        : LanguageStrings.get(LanguageStrings.DIPLO_UNKNOWN_DYNASTY_ACTION_DISABLED));
                if (capitalHex != null) {
                    AssetStyles.markClickable(name);
                    name.addMouseListener(new MouseAdapter() {
                        @Override
                        public void mouseReleased(MouseEvent e) {
                            if (SwingUtilities.isLeftMouseButton(e)) {
                                if (isSpectatorMode() && mapPanel != null) {
                                    mapPanel.centerOn(capitalHex);
                                }
                                changeHex(capitalHex, !keepMapOpenForSandbox());
                            }
                        }
                    });
                }

                int pop = d.getStatService().getTotalPopulation(d);
                int military = d.getMilitaryPower();

                JPanel metricsPanel = new JPanel(new GridLayout(1, 2, 6, 0));
                metricsPanel.setOpaque(false);
                JLabel popLabel = new JLabel(isDiscovered ? AssetStyles.formatNumber(pop) : "---", SwingConstants.RIGHT);
                popLabel.setFont(AssetStyles.FONT_SMALL);
                popLabel.setForeground(AssetStyles.FONT_COLOR);
                popLabel.setPreferredSize(new Dimension(metricsColumnWidth, popLabel.getPreferredSize().height));
                JLabel militaryLabel = new JLabel(isDiscovered ? AssetStyles.formatNumber(military) : "---", SwingConstants.RIGHT);
                militaryLabel.setFont(AssetStyles.FONT_SMALL);
                militaryLabel.setForeground(AssetStyles.FONT_COLOR);
                militaryLabel.setPreferredSize(new Dimension(metricsColumnWidth, militaryLabel.getPreferredSize().height));
                if (!isDiscovered) {
                    name.setToolTipText(LanguageStrings.get(LanguageStrings.DIPLO_UNKNOWN_DYNASTY_ACTION_DISABLED));
                }
                metricsPanel.add(popLabel);
                metricsPanel.add(militaryLabel);
                metricsPanel.setPreferredSize(new Dimension(metricsColumnWidth * 2 + 6, metricsPanel.getPreferredSize().height));

                item.add(badges, BorderLayout.WEST);
                item.add(name, BorderLayout.CENTER);
                item.add(metricsPanel, BorderLayout.EAST);

                content.add(item);
                content.add(Box.createRigidArea(new Dimension(0, 2)));
            }

            content.revalidate();
            content.repaint();
        }

        private String buildDynastyLegendInfoTooltip(Dynasty dynasty, Dynasty playerDynasty) {
            StringBuilder sb = new StringBuilder("<html>");
            sb.append("<b>").append(dynasty.getName()).append("</b>");
            if (dynasty.isDefeated()) {
                sb.append(" (").append(GameConstants.CLASS_DEAD.getName()).append(")");
            }
            if (dynasty.getSpecies() != null) {
                sb.append(LanguageStrings.get(LanguageStrings.MAP_TOOLTIP_SPECIES)).append(dynasty.getSpecies().getName());
            }
            if (dynasty.getDiet() != null) {
                sb.append("<br><b>").append(LanguageStrings.get(LanguageStrings.HELP_SPECIES_DIET)).append(":</b> ").append(dynasty.getDiet().getName());
            }
            if (dynasty.getRank() != null) {
                sb.append(LanguageStrings.get(LanguageStrings.MAP_TOOLTIP_DYNASTY_RANK)).append(dynasty.getRank().getName());
            }
            sb.append(LanguageStrings.format(LanguageStrings.MAP_POPULATION_FORMAT,
                    AssetStyles.formatNumber(dynasty.getStatService().getTotalPopulation(dynasty))));
            sb.append(LanguageStrings.get(LanguageStrings.MAP_TOOLTIP_DYNASTY_MILITARY_POWER))
                    .append(AssetStyles.formatNumber(dynasty.getMilitaryPower()));
            Colony capital = dynasty.getCapital();
            if (capital != null && capital.getName() != null) {
                sb.append(LanguageStrings.format(LanguageStrings.MAP_TOOLTIP_DYNASTY_CAPITAL, capital.getName()));
            }
            if (!dynasty.isDefeated() && !dynasty.isPlayer() && playerDynasty != null
                    && playerDynasty.getDiplomacyService() != null) {
                int rep = playerDynasty.getDiplomacyService().getEffectiveDiplomaticReputation(dynasty, world);
                DiplomaticReputation stance = GameConstants.getDiplomaticReputationLevel(rep);
                sb.append("<br><b>")
                        .append(LanguageStrings.get(LanguageStrings.DIPLOMATIC_REPUTATION))
                        .append(":</b> ")
                        .append(stance.getName())
                        .append(" (")
                        .append(rep)
                        .append(")");
            }
            sb.append("</html>");
            return sb.toString();
        }

        private final class LegendScrollContent extends JPanel implements Scrollable {
            LegendScrollContent() {
                setOpaque(true);
            }

            @Override
            public Dimension getPreferredScrollableViewportSize() {
                return getPreferredSize();
            }

            @Override
            public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
                return 16;
            }

            @Override
            public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
                return Math.max(visibleRect.height - 16, 16);
            }

            @Override
            public boolean getScrollableTracksViewportWidth() {
                return true;
            }

            @Override
            public boolean getScrollableTracksViewportHeight() {
                return false;
            }
        }
    }

    private class HexMapPanel extends JPanel {
        private static final int CLICK_SLOP_PX = 6;

        private static final class BakedStepCacheEntry {
            final BufferedImage image;
            final double hexSize;
            final int minX;
            final int minY;

            BakedStepCacheEntry(BufferedImage image, double hexSize, int minX, int minY) {
                this.image = image;
                this.hexSize = hexSize;
                this.minX = minX;
                this.minY = minY;
            }
        }

        private static final class CachedLabelBox {
            final String name;
            final Font font;
            final Color textColor;
            final Color borderColor;
            final float strokeWidth;
            final int arc;
            final Rectangle rect;
            final int textX;
            final int textY;

            CachedLabelBox(String name, Font font, Color textColor, Color borderColor, float strokeWidth, int arc, Rectangle rect, int textX, int textY) {
                this.name = name;
                this.font = font;
                this.textColor = textColor;
                this.borderColor = borderColor;
                this.strokeWidth = strokeWidth;
                this.arc = arc;
                this.rect = rect;
                this.textX = textX;
                this.textY = textY;
            }
        }

        private double hexSize = 26;
        private int zoomStepIndex = GameNumbers.MAP_ZOOM_DEFAULT_STEP_INDEX;
        private double zoom = GameNumbers.MAP_ZOOM_STEPS[GameNumbers.MAP_ZOOM_DEFAULT_STEP_INDEX];
        private double panX;
        private double panY;
        private final Map<Integer, Color> biomeColorCache = new HashMap<>();
        private final Map<Integer, Color> biomeFadedColorCache = new HashMap<>();
        private final Map<Long, Hex> hexLookup = new HashMap<>();
        private final Map<Long, Image> scaledBiomeIconCache = new HashMap<>();
        private final Map<Long, Image> scaledRankIconCache = new HashMap<>();
        private final Map<Integer, Image> scaledCapitalIconCache = new HashMap<>();
        private final Map<Integer, HexGridMesh> meshStepCache = new LinkedHashMap<Integer, HexGridMesh>(4, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Integer, HexGridMesh> eldest) {
                return size() > 3;
            }
        };
        private final Map<Integer, BakedStepCacheEntry> bakedStepCache = new LinkedHashMap<Integer, BakedStepCacheEntry>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Integer, BakedStepCacheEntry> eldest) {
                return size() > 8;
            }
        };
        private World cachedBakedWorld;
        private Hex cachedBakedActiveHex;
        private MapMode cachedBakedMapMode;
        private boolean cachedBakedBorders;
        private boolean cachedBakedRivers;
        private boolean cachedBakedBiomeIcons;
        private boolean cachedBakedColonyRanks;
        private boolean cachedBakedCapitals;
        private boolean cachedBakedMeridian;
        private boolean cachedBakedEquator;
        private int cachedBakedColonyStamp;
        private boolean cachedBakedCheatReveal;
        private int cachedBakedKnownHexCount;
        private int lastColonyStampMinute = -1;
        private int cachedColonyStampValue = 0;
        private List<CachedLabelBox> cachedLabelBoxes;
        private int cachedLabelsZoomStep = -1;
        private int cachedLabelsDiscoveryStamp = -1;
        private int cachedLabelsSettingsStamp = -1;
        private HexGridMesh cachedMesh;
        private World cachedMeshWorld;
        private double cachedMeshHexSize = Double.NaN;
        private int cachedHexCount;
        private Point pressPoint;
        private Point lastDragPoint;
        private boolean dragging;

        public HexMapPanel() {
            setBackground(AssetStyles.BACKGROUND_COLOR);
            ToolTipManager.sharedInstance().registerComponent(this);
            AssetStyles.markClickable(this);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (!SwingUtilities.isLeftMouseButton(e)) {
                        return;
                    }
                    pressPoint = e.getPoint();
                    lastDragPoint = pressPoint;
                    dragging = false;
                    ToolTipManager.sharedInstance().mousePressed(e);
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    if (!SwingUtilities.isLeftMouseButton(e) || pressPoint == null) {
                        return;
                    }
                    boolean wasDragging = dragging;
                    Point click = pressPoint;
                    pressPoint = null;
                    lastDragPoint = null;
                    dragging = false;
                    if (wasDragging) {
                        return;
                    }
                    Point release = e.getPoint();
                    int dx = release.x - click.x;
                    int dy = release.y - click.y;
                    if (dx * dx + dy * dy > CLICK_SLOP_PX * CLICK_SLOP_PX) {
                        return;
                    }
                    handleMouseClick(click);
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    if (dragging) {
                        return;
                    }
                    pressPoint = null;
                    lastDragPoint = null;
                }
            });
            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseDragged(MouseEvent e) {
                    if (!SwingUtilities.isLeftMouseButton(e) || pressPoint == null) {
                        return;
                    }
                    Point now = e.getPoint();
                    if (!dragging) {
                        int dx = now.x - pressPoint.x;
                        int dy = now.y - pressPoint.y;
                        if (dx * dx + dy * dy <= CLICK_SLOP_PX * CLICK_SLOP_PX) {
                            return;
                        }
                        dragging = true;
                        lastDragPoint = pressPoint;
                    }
                    if (lastDragPoint != null) {
                        panX += now.x - lastDragPoint.x;
                        panY += now.y - lastDragPoint.y;
                        clampCamera();
                        lastDragPoint = now;
                        repaint();
                    }
                }
            });
            addMouseWheelListener(e -> {
                double rot = e.getPreciseWheelRotation();
                if (rot < 0) {
                    zoomStep(1, e.getPoint());
                } else if (rot > 0) {
                    zoomStep(-1, e.getPoint());
                }
                e.consume();
            });
            addComponentListener(new ComponentAdapter() {
                @Override
                public void componentResized(ComponentEvent e) {
                    refreshHexSize();
                    clampCamera();
                    updateZoomControls();
                    invalidateBakedImage();
                    repaint();
                }
            });
        }

        double getZoom() {
            return zoom;
        }

        int getZoomStepIndex() {
            return zoomStepIndex;
        }

        boolean canZoomIn() {
            return zoomStepIndex < GameNumbers.MAP_ZOOM_STEPS.length - 1;
        }

        boolean canZoomOut() {
            return zoomStepIndex > 0;
        }

        void zoomStep(int delta) {
            zoomStep(delta, new Point(Math.max(0, getWidth() / 2), Math.max(0, getHeight() / 2)));
        }

        void zoomStep(int delta, Point focus) {
            if (focus == null || world == null || delta == 0) {
                return;
            }
            int nextIndex = Math.max(0, Math.min(GameNumbers.MAP_ZOOM_STEPS.length - 1, zoomStepIndex + delta));
            setZoomStepIndex(nextIndex, focus);
        }

        void zoomBy(double notches) {
            if (notches > 0) {
                zoomStep(1);
            } else if (notches < 0) {
                zoomStep(-1);
            }
        }

        void zoomContinuous(double direction) {
            if (direction > 0) {
                zoomStep(1);
            } else if (direction < 0) {
                zoomStep(-1);
            }
        }

        void setZoomLevel(double targetZoom) {
            int bestIdx = 0;
            double bestDiff = Double.MAX_VALUE;
            for (int i = 0; i < GameNumbers.MAP_ZOOM_STEPS.length; i++) {
                double diff = Math.abs(GameNumbers.MAP_ZOOM_STEPS[i] - targetZoom);
                if (diff < bestDiff) {
                    bestDiff = diff;
                    bestIdx = i;
                }
            }
            setZoomStepIndex(bestIdx, new Point(Math.max(0, getWidth() / 2), Math.max(0, getHeight() / 2)));
        }

        void setZoomStepIndex(int targetIndex) {
            setZoomStepIndex(targetIndex, new Point(Math.max(0, getWidth() / 2), Math.max(0, getHeight() / 2)));
        }

        void setZoomStepIndex(int targetIndex, Point focus) {
            if (focus == null || world == null) {
                return;
            }
            double fit = fittedHexSize();
            if (!(fit > 0)) {
                return;
            }
            targetIndex = Math.max(0, Math.min(GameNumbers.MAP_ZOOM_STEPS.length - 1, targetIndex));
            if (targetIndex == zoomStepIndex && Math.abs(zoom - GameNumbers.MAP_ZOOM_STEPS[targetIndex]) < 1e-9) {
                updateZoomControls();
                return;
            }
            double oldZoom = zoom;
            zoomStepIndex = targetIndex;
            zoom = GameNumbers.MAP_ZOOM_STEPS[zoomStepIndex];
            double oldSize = fit * oldZoom;
            double newSize = fit * zoom;
            double centerX = getWidth() / 2.0;
            double centerY = getHeight() / 2.0;
            panX = HexMapGeometry.panAfterZoom(panX, focus.x - centerX, oldSize, newSize);
            panY = HexMapGeometry.panAfterZoom(panY, focus.y - centerY, oldSize, newSize);
            hexSize = newSize;
            clampCamera();
            updateZoomControls();
            repaint();
        }

        void panBy(int horizontalDirection) {
            refreshHexSize();
            double step = Math.max(50.0, hexSize * 2.0);
            if (horizontalDirection < 0) {
                panX += step;
            } else {
                panX -= step;
            }
            clampCamera();
            repaint();
        }

        void panContinuous(int horizontalDirection) {
            refreshHexSize();
            double step = Math.max(10.0, hexSize * 0.4);
            if (horizontalDirection < 0) {
                panX += step;
            } else {
                panX -= step;
            }
            clampCamera();
            repaint();
        }

        void centerOn(Hex hex) {
            if (hex == null) {
                return;
            }
            refreshHexSize();
            panX = -HexMapGeometry.flatTopCenterX(hex.getQ(), hex.getR(), hexSize);
            panY = -HexMapGeometry.flatTopCenterY(hex.getQ(), hex.getR(), hexSize);
            clampCamera();
            updateZoomControls();
            repaint();
        }

        void onThemeChanged() {
            biomeColorCache.clear();
            biomeFadedColorCache.clear();
            invalidateMeshCache();
            setBackground(AssetStyles.BACKGROUND_COLOR);
            repaint();
        }

        private static long hexKey(int q, int r) {
            return (((long) q) << 32) | (r & 0xffffffffL);
        }

        private void invalidateMeshCache() {
            meshStepCache.clear();
            cachedMesh = null;
            cachedMeshWorld = null;
            cachedMeshHexSize = Double.NaN;
            cachedHexCount = -1;
            biomeFadedColorCache.clear();
            invalidateBakedImage();
        }

        void invalidateBakedImage() {
            bakedStepCache.clear();
            cachedBakedWorld = null;
            cachedBakedActiveHex = null;
            cachedBakedMapMode = null;
            scaledBiomeIconCache.clear();
            scaledRankIconCache.clear();
            scaledCapitalIconCache.clear();
            lastColonyStampMinute = -1;
            cachedLabelBoxes = null;
        }

        private int computeColonyBakeStamp() {
            if (world == null || world.getHexes() == null) {
                return 0;
            }
            int currentMinute = world.getMinute() + world.getHour() * 60 + world.getDay() * 1440;
            if (currentMinute == lastColonyStampMinute) {
                return cachedColonyStampValue;
            }
            int hash = 1;
            for (Hex h : world.getHexes()) {
                if (h == null) {
                    continue;
                }
                hash = 31 * hash + (h.getBiome() != null ? h.getBiome().getId() : 0);
                Colony c = h.getColony();
                if (c != null) {
                    int dynId = c.getDynasty() != null ? c.getDynasty().getId() : 0;
                    int rankId = c.getRank() != null ? c.getRank().getId() : 0;
                    int cap = c.isCapital() ? 1 : 0;
                    hash = 31 * hash + h.getQ();
                    hash = 31 * hash + h.getR();
                    hash = 31 * hash + dynId;
                    hash = 31 * hash + rankId;
                    hash = 31 * hash + cap;
                }
            }
            lastColonyStampMinute = currentMinute;
            cachedColonyStampValue = hash;
            return hash;
        }

        private boolean isBakedImageValid(Hex activeHex) {
            BakedStepCacheEntry entry = bakedStepCache.get(zoomStepIndex);
            boolean cheatReveal = resolveEngine() != null && resolveEngine().isCheatRevealMap();
            return entry != null
                    && entry.image != null
                    && cachedBakedWorld == world
                    && Math.abs(entry.hexSize - hexSize) < 1e-6
                    && cachedBakedMapMode == mapMode
                    && cachedBakedBorders == showBorders
                    && cachedBakedRivers == showRivers
                    && cachedBakedBiomeIcons == showBiomeIcons
                    && cachedBakedColonyRanks == showColonyRanks
                    && cachedBakedCapitals == showCapitals
                    && cachedBakedMeridian == showMeridian
                    && cachedBakedEquator == showEquator
                    && cachedBakedColonyStamp == computeColonyBakeStamp()
                    && cachedBakedCheatReveal == cheatReveal
                    && cachedBakedKnownHexCount == computeKnownHexCount();
        }

        private int computeKnownHexCount() {
            Dynasty player = findPlayerDynasty();
            return player != null ? player.getKnownHexCount() : 0;
        }

        private boolean isHexDiscovered(Hex hex) {
            return MapDialog.this.isHexDiscovered(hex);
        }

        private HexGridMesh ensureMeshCache(List<Hex> hexes) {
            int hexCount = hexes != null ? hexes.size() : 0;
            if (cachedMeshWorld != world || cachedHexCount != hexCount) {
                meshStepCache.clear();
                cachedMeshWorld = world;
                cachedHexCount = hexCount;
            }
            HexGridMesh mesh = meshStepCache.get(zoomStepIndex);
            if (mesh != null && Math.abs(mesh.layoutSize() - hexSize) < 1e-6) {
                cachedMesh = mesh;
                cachedMeshHexSize = hexSize;
                return mesh;
            }
            if (hexLookup.isEmpty() && hexes != null) {
                for (Hex hex : hexes) {
                    if (hex != null) {
                        hexLookup.put(hexKey(hex.getQ(), hex.getR()), hex);
                    }
                }
            }
            mesh = HexGridMesh.build(
                    hexes,
                    0,
                    0,
                    hexSize,
                    (q, r) -> hexLookup.get(hexKey(q, r)));
            meshStepCache.put(zoomStepIndex, mesh);
            cachedMesh = mesh;
            cachedMeshHexSize = hexSize;
            return mesh;
        }

        private double getWorldWidthPx() {
            if (world == null) return 0;
            if (world.getWorldWidth() > 0) {
                return HexMapGeometry.rectangularWorldWidth(world.getWorldWidth(), hexSize);
            }
            return HexMapGeometry.worldWidth(world.getWorldRadius(), hexSize);
        }

        private double getWorldHeightPx() {
            if (world == null) return 0;
            if (world.getWorldHeight() > 0) {
                return HexMapGeometry.rectangularWorldHeight(world.getWorldHeight(), hexSize);
            }
            return HexMapGeometry.worldHeight(world.getWorldRadius(), hexSize);
        }

        private double fittedHexSize() {
            if (world == null) {
                return GameNumbers.MAP_HEX_FIT_MIN;
            }
            if (world.getWorldWidth() > 0 && world.getWorldHeight() > 0) {
                return HexMapGeometry.fittedRectangularHexSize(
                        world.getWorldWidth(),
                        world.getWorldHeight(),
                        getWidth(),
                        getHeight(),
                        GameNumbers.MAP_HEX_FIT_MIN,
                        GameNumbers.MAP_HEX_FIT_MAX);
            }
            return HexMapGeometry.fittedHexSize(
                    world.getWorldRadius(),
                    getWidth(),
                    getHeight(),
                    GameNumbers.MAP_HEX_FIT_MIN,
                    GameNumbers.MAP_HEX_FIT_MAX);
        }

        private void refreshHexSize() {
            if (world == null) {
                return;
            }
            int panelW = getWidth();
            int panelH = getHeight();
            if (panelW <= 0 || panelH <= 0) {
                return;
            }
            hexSize = fittedHexSize() * zoom;
        }

        private void clampCamera() {
            if (world == null) {
                panX = 0;
                panY = 0;
                return;
            }
            refreshHexSize();
            double worldW = getWorldWidthPx();
            if (worldW > 0) {
                int panelW = getWidth();
                if (panelW > 0 && worldW <= panelW) {
                    panX = 0;
                } else {
                    while (panX > worldW / 2.0) {
                        panX -= worldW;
                    }
                    while (panX < -worldW / 2.0) {
                        panX += worldW;
                    }
                }
            }
            panY = HexMapGeometry.clampPan(panY, getWorldHeightPx(), getHeight());
            updateViewportInEngine();
        }

        private void updateViewportInEngine() {
            Engine eng = resolveEngine();
            if (eng != null && world != null && world.getWorldWidth() > 0) {
                double worldW_px = getWorldWidthPx();
                if (worldW_px > 0) {
                    double spanCols = (getWidth() / worldW_px) * world.getWorldWidth();
                    double centerCol = ((-panX / worldW_px) * world.getWorldWidth());
                    eng.setMapViewport(centerCol, spanCols, isShowing());
                }
            }
        }

        private void calculateHexSize() {
            refreshHexSize();
            clampCamera();
        }

        private Hex findHexAtLocal(double relX, double relY) {
            Point axial = HexMapGeometry.flatTopAxialRound(relX, relY, hexSize);
            HexGridMesh mesh = cachedMesh;
            if (mesh != null) {
                HexGridMesh.Face face = mesh.faceAt(axial.x, axial.y);
                if (face != null && face.toPolygon().contains(relX, relY)) {
                    return face.hex;
                }
                for (int[] offset : HexMapGeometry.FLAT_TOP_NEIGHBOR_OFFSETS) {
                    HexGridMesh.Face nFace = mesh.faceAt(axial.x + offset[0], axial.y + offset[1]);
                    if (nFace != null && nFace.toPolygon().contains(relX, relY)) {
                        return nFace.hex;
                    }
                }
            }
            return null;
        }

        @Override
        public String getToolTipText(MouseEvent e) {
            syncWorldFromEngine();
            if (world == null || world.getHexes() == null) return null;

            calculateHexSize();
            Point p = e.getPoint();
            if (p == null) return null;
            Point centerOffset = getCenterOffset();

            double worldW = (world.getWorldWidth() > 0) ? getWorldWidthPx() : 0;
            double relX = p.x - centerOffset.x;
            if (worldW > 0) {
                int panelW = getWidth();
                if (panelW > 0 && worldW <= panelW) {
                    if (relX > worldW / 2.0 || relX < -worldW / 2.0) {
                        return null;
                    }
                } else {
                    while (relX > worldW / 2.0) relX -= worldW;
                    while (relX < -worldW / 2.0) relX += worldW;
                }
            }
            double relY = p.y - centerOffset.y;

            Hex hex = findHexAtLocal(relX, relY);
            if (hex == null) return null;
            if (!isHexDiscovered(hex)) {
                return "<html>" + LanguageStrings.get(LanguageStrings.MAP_TOOLTIP_FOG_OF_WAR) + "</html>";
            }

            StringBuilder sb = new StringBuilder("<html>");

            Colony c = hex.getColony();
            boolean hasColonyName = c != null && c.getName() != null;
            if (hasColonyName) {
                sb.append(LanguageStrings.get(LanguageStrings.MAP_TOOLTIP_COLONY_NAME))
                        .append(c.getName());
            }

            if (hex.getBiome() != null) {
                if (hasColonyName) {
                    sb.append("<br>");
                }
                sb.append(LanguageStrings.get(LanguageStrings.MAP_TOOLTIP_BIOME))
                        .append(hex.getBiome().getName());
                sb.append(LanguageStrings.get(LanguageStrings.MAP_TOOLTIP_HEIGHT))
                        .append(hex.getElevation());
            } else if (hasColonyName) {
                sb.append("<br>").append(LanguageStrings.get(LanguageStrings.MAP_TOOLTIP_BIOME))
                        .append(LanguageStrings.get(LanguageStrings.STAT_UNKNOWN));
                sb.append(LanguageStrings.get(LanguageStrings.MAP_TOOLTIP_HEIGHT))
                        .append(hex.getElevation());
            } else {
                sb.append(LanguageStrings.get(LanguageStrings.MAP_TOOLTIP_BIOME))
                        .append(LanguageStrings.get(LanguageStrings.STAT_UNKNOWN));
                sb.append(LanguageStrings.get(LanguageStrings.MAP_TOOLTIP_HEIGHT))
                        .append(hex.getElevation());
            }
            if (mapMode == MapMode.TECTONIC_PLATES) {
                if (hex.getPlateId() > 0) {
                    sb.append(LanguageStrings.get(LanguageStrings.MAP_TOOLTIP_PLATE))
                            .append(hex.getPlateId());
                }
                ResolvedHexFault faultInfo = resolveHexFault(hex);
                if (faultInfo != null) {
                    sb.append("<br>");
                    java.net.URL fUrl = getClass().getResource(getFaultIconPath(faultInfo.type()));
                    if (fUrl != null) {
                        sb.append("<img src='").append(fUrl).append("' width='14' height='14'> ");
                    }
                    sb.append(LanguageStrings.get(getFaultNameKey(faultInfo.type())));
                    if (faultInfo.intensity() > 0) {
                        int intens = Math.max(1, Math.min(3, faultInfo.intensity()));
                        sb.append(" (");
                        java.net.URL iUrl = getClass().getResource("/icons/tools/FaultIntensity" + intens + ".png");
                        if (iUrl != null) {
                            sb.append("<img src='").append(iUrl).append("' width='14' height='14'> ");
                        }
                        sb.append(LanguageStrings.get(LanguageStrings.UI_INTENSITY))
                                .append(" ")
                                .append(faultInfo.intensity())
                                .append(")");
                    }
                }
            }
            if (mapMode == MapMode.TIMEZONES && world.getWorldWidth() > 0) {
                sb.append(LanguageStrings.get(LanguageStrings.MAP_TOOLTIP_TIMEZONE))
                        .append(GameNumbers.formatTimeZoneOffset(hex.getTimeOffset()));
                TimeOfDay tod = world.getTimeOfDay(hex);
                sb.append(LanguageStrings.get(LanguageStrings.MAP_TOOLTIP_LOCAL_TIME))
                        .append(String.format("%02d:%02d", world.getLocalHour(hex), world.getMinute()));
                if (tod != null) {
                    sb.append(" (").append(tod.getName()).append(")");
                }
            }

            Continent cont = world.getContinentForHex(hex);
            if (cont != null && cont.getName() != null) {
                String labelKey = cont.isIceCap() ? LanguageStrings.ICE_CAP_LABEL
                        : (cont.isArchipelago() ? LanguageStrings.ARCHIPELAGO_LABEL : LanguageStrings.CONTINENT_LABEL);
                sb.append("<br>")
                        .append(LanguageStrings.get(labelKey))
                        .append(": ")
                        .append(cont.getName());
            }

            GeographicFeature gf = world.getFeatureForHex(hex);
            if (gf != null && gf.getName() != null && isFeatureLabelVisible(gf.getType())) {
                sb.append("<br>")
                        .append(LanguageStrings.get(gf.getType().getLabelKey()))
                        .append(": ")
                        .append(gf.getName());
            }
            GeographicFeature rf = world.getRiverFeatureForHex(hex);
            if (rf != null && rf.getName() != null && rf != gf && isFeatureLabelVisible(rf.getType())) {
                sb.append("<br>")
                        .append(LanguageStrings.get(rf.getType().getLabelKey()))
                        .append(": ")
                        .append(rf.getName());
            }

            if (hex.getDisasterType() != null) {
                sb.append("<br>")
                        .append(LanguageStrings.get(LanguageStrings.ALERT_DETAIL_DISASTER))
                        .append(": ")
                        .append(hex.getDisasterType().getName());
            }
            if (hex.getLocalWeather() != null) {
                sb.append("<br><b>")
                        .append(LanguageStrings.get(LanguageStrings.STAT_WEATHER))
                        .append(":</b> ")
                        .append(hex.getLocalWeather().getName());
            }

            if (c != null) {
                if (c.getRank() != null) {
                    sb.append(LanguageStrings.get(LanguageStrings.MAP_TOOLTIP_RANK)).append(c.getRank().getName());
                }

                if (c.getSpecies() != null) {
                    sb.append(LanguageStrings.get(LanguageStrings.MAP_TOOLTIP_SPECIES)).append(c.getSpecies().getName());
                } else {
                    sb.append(LanguageStrings.get(LanguageStrings.MAP_TOOLTIP_SPECIES)).append(LanguageStrings.get(LanguageStrings.STAT_UNKNOWN));
                }
                if (c.getDiet() != null) {
                    sb.append("<br><b>").append(LanguageStrings.get(LanguageStrings.HELP_SPECIES_DIET)).append(":</b> ").append(c.getDiet().getName());
                }

                sb.append(LanguageStrings.get(LanguageStrings.MAP_TOOLTIP_MILITARY_POWER))
                        .append(AssetStyles.formatNumber(c.getMilitaryPower()));

                Dynasty dynasty = c.getDynasty();
                if (dynasty != null) {
                    sb.append(LanguageStrings.get(LanguageStrings.MAP_TOOLTIP_DYNASTY)).append(dynasty.getName());
                    if (dynasty.isDefeated()) {
                        sb.append(" (").append(GameConstants.CLASS_DEAD.getName()).append(")");
                    }
                    if (dynasty.getRank() != null) {
                        sb.append(LanguageStrings.get(LanguageStrings.MAP_TOOLTIP_DYNASTY_RANK)).append(dynasty.getRank().getName());
                    }
                    sb.append(LanguageStrings.get(LanguageStrings.MAP_TOOLTIP_DYNASTY_MILITARY_POWER))
                            .append(AssetStyles.formatNumber(dynasty.getMilitaryPower()));
                    Dynasty playerDynasty = findPlayerDynasty();
                    if (!dynasty.isDefeated() && playerDynasty != null && !dynasty.isPlayer()
                            && playerDynasty.getDiplomacyService() != null) {
                        int rep = playerDynasty.getDiplomacyService().getEffectiveDiplomaticReputation(dynasty, world);
                        DiplomaticReputation stance = GameConstants.getDiplomaticReputationLevel(rep);
                        sb.append("<br><b>")
                                .append(LanguageStrings.get(LanguageStrings.DYNASTY_REPUTATION))
                                .append(":</b> ")
                                .append(stance.getName())
                                .append(" (")
                                .append(rep)
                                .append(")");
                    }
                }
            } else {
                sb.append(LanguageStrings.get(LanguageStrings.MAP_TOOLTIP_EMPTY));
            }

            sb.append("</html>");
            return sb.toString();
        }

        private void handleMouseClick(Point p) {
            syncWorldFromEngine();
            if (world == null || world.getHexes() == null || p == null) {
                return;
            }

            calculateHexSize();
            Point centerOffset = getCenterOffset();

            double worldW = (world.getWorldWidth() > 0) ? getWorldWidthPx() : 0;
            double relX = p.x - centerOffset.x;
            if (worldW > 0) {
                int panelW = getWidth();
                if (panelW > 0 && worldW <= panelW) {
                    if (relX > worldW / 2.0 || relX < -worldW / 2.0) {
                        return;
                    }
                } else {
                    while (relX > worldW / 2.0) relX -= worldW;
                    while (relX < -worldW / 2.0) relX += worldW;
                }
            }
            double relY = p.y - centerOffset.y;

            Hex hex = findHexAtLocal(relX, relY);
            if (hex != null && isHexDiscovered(hex)) {
                changeHex(hex, !keepMapOpenForSandbox());
            }
        }

        private void bakeBaseImage(HexGridMesh mesh, Hex activeHex) {
            if (mesh == null || world == null) {
                return;
            }
            int pad = (int) Math.ceil(hexSize * 2.0);
            int minX = mesh.boundsMinX() - pad;
            int maxX = mesh.boundsMaxX() + pad;
            int minY = mesh.boundsMinY() - pad;
            int maxY = mesh.boundsMaxY() + pad;
            int imgW = maxX - minX + 1;
            int imgH = maxY - minY + 1;
            if (imgW <= 0 || imgH <= 0 || (long) imgW * imgH > 2_200_000L) {
                return;
            }
            BufferedImage image;
            try {
                image = new BufferedImage(imgW, imgH, BufferedImage.TYPE_INT_ARGB);
            } catch (Throwable t) {
                return;
            }
            Graphics2D bg = image.createGraphics();
            bg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            bg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            bg.translate(-minX, -minY);

            mesh.paintFills(bg, face -> isHexDiscovered(face.hex) ? resolveFillColor(face.hex) : null);
            mesh.paintFog(bg, AssetStyles.getFogTexturePaint(), this::isHexDiscovered);
            mesh.paintDividers(
                    bg,
                    showBorders,
                    face -> resolveFillColor(face.hex),
                    AssetStyles.BORDER_COLOR,
                    face -> isHexDiscovered(face.hex));
            if (mapMode == MapMode.TECTONIC_PLATES) {
                mesh.paintFaultBoundariesWithStyles(bg, this::resolveVisibleFaultStyle);
            } else if (mapMode == MapMode.TIMEZONES) {
                mesh.paintFaultBoundariesWithStyles(bg, this::resolveVisibleTimezoneBoundaryStyle);
            }
            if (showRivers) {
                mesh.paintRivers(bg, 1.0f, edge -> isHexDiscovered(edge.faceA != null ? edge.faceA.hex : null) || isHexDiscovered(edge.faceB != null ? edge.faceB.hex : null));
            }
            if (showBiomeIcons || showColonyRanks || showCapitals) {
                for (HexGridMesh.Face face : mesh.faces()) {
                    if (isHexDiscovered(face.hex)) {
                        drawHexIcons(bg, face);
                    }
                }
            }
            if (world.getWorldWidth() > 0) {
                double worldW = getWorldWidthPx();
                double topY = -(world.getWorldHeight() * 1.5 * hexSize) / 2.0 - 0.75 * hexSize;
                double botY = +(world.getWorldHeight() * 1.5 * hexSize) / 2.0 - 0.75 * hexSize;
                float[] dash = {6f, 4f};
                BasicStroke lineStroke = new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, dash, 0f);
                if (showMeridian) {
                    bg.setColor(new Color(255, 255, 255, 130));
                    bg.setStroke(lineStroke);
                    bg.drawLine(0, (int) Math.round(topY), 0, (int) Math.round(botY));
                }
                double leftX = -worldW / 2.0;
                double rightX = worldW / 2.0;
                if (showEquator) {
                    bg.setColor(new Color(255, 255, 255, 130));
                    bg.setStroke(lineStroke);
                    double eqY = -0.75 * hexSize;
                    bg.drawLine((int) Math.round(leftX), (int) Math.round(eqY), (int) Math.round(rightX), (int) Math.round(eqY));
                }
                if (mapMode == MapMode.TIMEZONES) {
                    bg.setColor(INTERNATIONAL_DATE_LINE_COLOR);
                    bg.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, dash, 0f));
                    bg.drawLine((int) Math.round(leftX), (int) Math.round(topY), (int) Math.round(leftX), (int) Math.round(botY));
                    bg.drawLine((int) Math.round(rightX), (int) Math.round(topY), (int) Math.round(rightX), (int) Math.round(botY));
                }
            }
            bg.dispose();

            bakedStepCache.put(zoomStepIndex, new BakedStepCacheEntry(image, hexSize, minX, minY));
            cachedBakedWorld = world;
            cachedBakedActiveHex = activeHex;
            cachedBakedMapMode = mapMode;
            cachedBakedBorders = showBorders;
            cachedBakedRivers = showRivers;
            cachedBakedBiomeIcons = showBiomeIcons;
            cachedBakedColonyRanks = showColonyRanks;
            cachedBakedCapitals = showCapitals;
            cachedBakedMeridian = showMeridian;
            cachedBakedEquator = showEquator;
            cachedBakedColonyStamp = computeColonyBakeStamp();
            cachedBakedCheatReveal = resolveEngine() != null && resolveEngine().isCheatRevealMap();
            cachedBakedKnownHexCount = computeKnownHexCount();
        }

        private Image getScaledBiomeIcon(Biome biome, int size) {
            if (biome == null || biome.getIcon() == null || biome.getIcon().getImage() == null || size <= 0) {
                return null;
            }
            long key = (((long) size) << 32) | (biome.getId() & 0xffffffffL);
            Image cached = scaledBiomeIconCache.get(key);
            if (cached != null) {
                return cached;
            }
            try {
                BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
                Graphics2D ig = img.createGraphics();
                ig.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                ig.drawImage(biome.getIcon().getImage(), 0, 0, size, size, null);
                ig.dispose();
                scaledBiomeIconCache.put(key, img);
                return img;
            } catch (Throwable t) {
                return biome.getIcon().getImage();
            }
        }

        private Image getScaledRankIcon(Rank rank, int size) {
            if (rank == null || rank.getIcon() == null || rank.getIcon().getImage() == null || size <= 0) {
                return null;
            }
            long key = (((long) size) << 32) | (rank.getId() & 0xffffffffL);
            Image cached = scaledRankIconCache.get(key);
            if (cached != null) {
                return cached;
            }
            try {
                BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
                Graphics2D ig = img.createGraphics();
                ig.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                ig.drawImage(rank.getIcon().getImage(), 0, 0, size, size, null);
                ig.dispose();
                scaledRankIconCache.put(key, img);
                return img;
            } catch (Throwable t) {
                return rank.getIcon().getImage();
            }
        }

        private Image getScaledCapitalIcon(int size) {
            ImageIcon baseIcon = GameConstants.ROLE_COMMANDER != null ? GameConstants.ROLE_COMMANDER.getIcon() : null;
            if (baseIcon == null || baseIcon.getImage() == null || size <= 0) {
                return null;
            }
            Image cached = scaledCapitalIconCache.get(size);
            if (cached != null) {
                return cached;
            }
            try {
                BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
                Graphics2D ig = img.createGraphics();
                ig.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                ig.drawImage(baseIcon.getImage(), 0, 0, size, size, null);
                ig.dispose();
                scaledCapitalIconCache.put(size, img);
                return img;
            } catch (Throwable t) {
                return baseIcon.getImage();
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            syncWorldFromEngine();
            if (world == null || world.getHexes() == null) return;

            calculateHexSize();

            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            Point centerOffset = getCenterOffset();
            Hex activeHex = world.getActiveHex();
            List<Hex> hexes = world.getHexes();

            HexGridMesh mesh = ensureMeshCache(hexes);
            if (!isBakedImageValid(activeHex)) {
                boolean cheatReveal = resolveEngine() != null && resolveEngine().isCheatRevealMap();
                int knownCount = computeKnownHexCount();
                if (cachedBakedCheatReveal != cheatReveal || cachedBakedKnownHexCount != knownCount
                        || cachedBakedWorld != world || cachedBakedMapMode != mapMode
                        || cachedBakedBorders != showBorders || cachedBakedRivers != showRivers
                        || cachedBakedBiomeIcons != showBiomeIcons || cachedBakedColonyRanks != showColonyRanks
                        || cachedBakedCapitals != showCapitals || cachedBakedMeridian != showMeridian
                        || cachedBakedEquator != showEquator) {
                    bakedStepCache.clear();
                }
                bakeBaseImage(mesh, activeHex);
            }

            double worldW = (world.getWorldWidth() > 0) ? getWorldWidthPx() : 0;
            List<Double> horizontalShifts = new ArrayList<>();
            if (worldW > 0) {
                int panelW = getWidth();
                if (panelW > 0 && worldW <= panelW) {
                    horizontalShifts.add(0.0);
                } else {
                    double leftBound = centerOffset.x - worldW / 2.0;
                    int minK = (int) Math.floor(-(leftBound + worldW) / worldW);
                    int maxK = (int) Math.ceil((panelW - leftBound) / worldW);
                    for (int k = minK; k <= maxK; k++) {
                        double s = k * worldW;
                        if (leftBound + s + worldW >= 0 && leftBound + s <= panelW) {
                            horizontalShifts.add(s);
                        }
                    }
                    if (horizontalShifts.isEmpty()) {
                        horizontalShifts.add(0.0);
                    }
                }
            } else {
                horizontalShifts.add(0.0);
            }
            BakedStepCacheEntry bakedEntry = bakedStepCache.get(zoomStepIndex);
            for (double shiftX : horizontalShifts) {
                Graphics2D sg = (Graphics2D) g2d.create();
                sg.translate(centerOffset.x + shiftX, centerOffset.y);
                sg.clipRect(
                        (int) Math.floor(-(centerOffset.x + shiftX)) - 32,
                        (int) Math.floor(-centerOffset.y) - 32,
                        getWidth() + 64,
                        getHeight() + 64);
                if (bakedEntry != null && bakedEntry.image != null) {
                    sg.drawImage(bakedEntry.image, bakedEntry.minX, bakedEntry.minY, null);
                } else {
                    mesh.paintFills(sg, face -> isHexDiscovered(face.hex) ? resolveFillColor(face.hex) : null);
                    mesh.paintFog(sg, AssetStyles.getFogTexturePaint(), this::isHexDiscovered);
                    mesh.paintDividers(
                            sg,
                            showBorders,
                            face -> resolveFillColor(face.hex),
                            AssetStyles.BORDER_COLOR,
                            face -> isHexDiscovered(face.hex));
                    if (mapMode == MapMode.TECTONIC_PLATES) {
                        mesh.paintFaultBoundariesWithStyles(sg, this::resolveVisibleFaultStyle);
                    } else if (mapMode == MapMode.TIMEZONES) {
                        mesh.paintFaultBoundariesWithStyles(sg, this::resolveVisibleTimezoneBoundaryStyle);
                    }
                    if (showRivers) {
                        mesh.paintRivers(sg, 1.0f, edge -> isHexDiscovered(edge.faceA != null ? edge.faceA.hex : null) || isHexDiscovered(edge.faceB != null ? edge.faceB.hex : null));
                    }
                    if (showBiomeIcons || showColonyRanks || showCapitals) {
                        Rectangle localClip = sg.getClipBounds();
                        mesh.forEachFaceInClip(localClip, face -> {
                            if (isHexDiscovered(face.hex)) {
                                drawHexIcons(sg, face);
                            }
                        });
                    }
                    if (world.getWorldWidth() > 0) {
                        double topY = -(world.getWorldHeight() * 1.5 * hexSize) / 2.0 - 0.75 * hexSize;
                        double botY = +(world.getWorldHeight() * 1.5 * hexSize) / 2.0 - 0.75 * hexSize;
                        float[] dash = {6f, 4f};
                        BasicStroke lineStroke = new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, dash, 0f);
                        if (showMeridian) {
                            sg.setColor(new Color(255, 255, 255, 130));
                            sg.setStroke(lineStroke);
                            sg.drawLine(0, (int) Math.round(topY), 0, (int) Math.round(botY));
                        }
                        double leftX = -worldW / 2.0;
                        double rightX = worldW / 2.0;
                        if (showEquator) {
                            sg.setColor(new Color(255, 255, 255, 130));
                            sg.setStroke(lineStroke);
                            double eqY = -0.75 * hexSize;
                            sg.drawLine((int) Math.round(leftX), (int) Math.round(eqY), (int) Math.round(rightX), (int) Math.round(eqY));
                        }
                        if (mapMode == MapMode.TIMEZONES) {
                            sg.setColor(INTERNATIONAL_DATE_LINE_COLOR);
                            sg.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, dash, 0f));
                            sg.drawLine((int) Math.round(leftX), (int) Math.round(topY), (int) Math.round(leftX), (int) Math.round(botY));
                            sg.drawLine((int) Math.round(rightX), (int) Math.round(topY), (int) Math.round(rightX), (int) Math.round(botY));
                        }
                    }
                }
                if (showTunnels) {
                    HexMapOverlays.paintTunnels(sg, world, mesh, this::isHexDiscovered);
                }
                if (showTrades) {
                    HexMapOverlays.paintTrades(sg, world, mesh, this::isHexDiscovered);
                }
                if (showBattles) {
                    HexMapOverlays.paintBattles(sg, world, mesh, this::isHexDiscovered);
                }
                if (showDisasters) {
                    HexMapOverlays.paintDisasters(sg, world, mesh, this::isHexDiscovered);
                }
                Engine mapEng = resolveEngine();
                if (showDayNight) {
                    HexMapOverlays.paintDayNightFilter(sg, world, mesh, this::isHexDiscovered);
                }
                if (showWeather) {
                    boolean isPaused = mapEng != null && mapEng.isPaused();
                    HexMapOverlays.paintWeatherClouds(sg, world, mesh, this::isHexDiscovered, isPaused);
                }
                if (activeHex != null && isHexDiscovered(activeHex)) {
                    HexGridMesh.Face activeFace = mesh.faceAt(activeHex.getQ(), activeHex.getR());
                    if (activeFace != null) {
                        Color activeFill = resolveUnfadedFillColor(activeHex);
                        if (activeFill != null) {
                            sg.setColor(activeFill);
                            sg.fillPolygon(activeFace.toPolygon());
                        }
                        if (showBiomeIcons || showColonyRanks || showCapitals) {
                            drawHexIcons(sg, activeFace);
                        }
                        if (showDisasters && activeHex.getDisasterType() != null) {
                            int disasterIconSize = Math.max(12, (int) Math.round(hexSize * 0.72));
                            HexMapOverlays.paintDisasterBadge(sg, activeHex.getDisasterType(), activeFace.centerX, activeFace.centerY, disasterIconSize);
                        }
                        sg.setColor(AssetStyles.FONT_COLOR_ERROR);
                        sg.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
                        sg.drawPolygon(activeFace.toPolygon());
                    }
                }
                sg.dispose();
            }

            if (hasAnyGeographicLabelVisible()) {
                for (double shiftX : horizontalShifts) {
                    Graphics2D sg = (Graphics2D) g2d.create();
                    sg.translate(centerOffset.x + shiftX, centerOffset.y);
                    paintGeographicNames(sg, world, mesh);
                    sg.dispose();
                }
            }

            if (mapMode == MapMode.TIMEZONES && world.getWorldWidth() > 0) {
                for (double shiftX : horizontalShifts) {
                    Graphics2D sg = (Graphics2D) g2d.create();
                    sg.translate(centerOffset.x + shiftX, centerOffset.y);
                    paintTimezoneLabels(sg, world, mesh);
                    sg.dispose();
                }
            }
        }

        private boolean isFeatureLabelVisible(GeographicFeature.FeatureType type) {
            if (!showGeographicNames || type == null) return false;
            return switch (type) {
                case CONTINENT -> showLabelContinents;
                case ICE_CAP -> showLabelIceCaps;
                case OCEAN, SEA -> showLabelOceans;
                case ARCHIPELAGO -> showLabelArchipelagos;
                case TRENCH -> showLabelTrenches;
                case PENINSULA -> showLabelPeninsulas;
                case RIVER -> showLabelRivers;
                case MOUNTAIN_RANGE -> showLabelMountains;
                case VALLEY, REGION -> showLabelValleys;
                case LAKE_BASIN -> showLabelLakes;
            };
        }

        private boolean hasAnyGeographicLabelVisible() {
            return showGeographicNames && (showLabelContinents || showLabelIceCaps || showLabelArchipelagos || showLabelOceans
                    || showLabelTrenches || showLabelMountains || showLabelValleys || showLabelLakes
                    || showLabelRivers || showLabelPeninsulas);
        }

        private int getFeaturePriority(GeographicFeature.FeatureType type) {
            return switch (type) {
                case CONTINENT, ICE_CAP -> 0;
                case OCEAN, ARCHIPELAGO -> 1;
                case MOUNTAIN_RANGE, RIVER, TRENCH, SEA, REGION -> 2;
                case PENINSULA, VALLEY, LAKE_BASIN -> 3;
            };
        }

        private int computeLabelsSettingsStamp() {
            int stamp = 1;
            stamp = 31 * stamp + (showGeographicNames ? 1 : 0);
            stamp = 31 * stamp + (showLabelContinents ? 1 : 0);
            stamp = 31 * stamp + (showLabelIceCaps ? 1 : 0);
            stamp = 31 * stamp + (showLabelOceans ? 1 : 0);
            stamp = 31 * stamp + (showLabelArchipelagos ? 1 : 0);
            stamp = 31 * stamp + (showLabelTrenches ? 1 : 0);
            stamp = 31 * stamp + (showLabelMountains ? 1 : 0);
            stamp = 31 * stamp + (showLabelValleys ? 1 : 0);
            stamp = 31 * stamp + (showLabelLakes ? 1 : 0);
            stamp = 31 * stamp + (showLabelRivers ? 1 : 0);
            stamp = 31 * stamp + (showLabelPeninsulas ? 1 : 0);
            return stamp;
        }

        private void ensureLabelBoxes(Graphics2D g2, World world, HexGridMesh mesh) {
            int settingsStamp = computeLabelsSettingsStamp();
            boolean cheatReveal = resolveEngine() != null && resolveEngine().isCheatRevealMap();
            int discStamp = computeKnownHexCount() ^ (cheatReveal ? 0x55555555 : 0);
            if (cachedLabelBoxes != null && cachedLabelsZoomStep == zoomStepIndex
                    && cachedLabelsDiscoveryStamp == discStamp && cachedLabelsSettingsStamp == settingsStamp) {
                return;
            }
            cachedLabelBoxes = new ArrayList<>();
            cachedLabelsZoomStep = zoomStepIndex;
            cachedLabelsDiscoveryStamp = discStamp;
            cachedLabelsSettingsStamp = settingsStamp;

            List<GeographicFeature> features = world.getGeographicFeatures();
            if (features == null || features.isEmpty()) return;

            List<GeographicFeature> sortedFeatures = new ArrayList<>(features);
            sortedFeatures.sort((a, b) -> {
                int pA = getFeaturePriority(a.getType());
                int pB = getFeaturePriority(b.getType());
                if (pA != pB) {
                    return Integer.compare(pA, pB);
                }
                int sA = (a.getHexes() != null) ? a.getHexes().size() : 0;
                int sB = (b.getHexes() != null) ? b.getHexes().size() : 0;
                return Integer.compare(sB, sA);
            });

            Font fontBig = AssetStyles.FONT_BOLD.deriveFont(15f);
            Font fontMid = AssetStyles.FONT_BOLD.deriveFont(13f);
            Font fontNorm = AssetStyles.FONT_BOLD.deriveFont(11f);

            FontMetrics fmBig = g2.getFontMetrics(fontBig);
            FontMetrics fmMid = g2.getFontMetrics(fontMid);
            FontMetrics fmNorm = g2.getFontMetrics(fontNorm);

            List<Rectangle> placedBoxes = new ArrayList<>();

            for (GeographicFeature feature : sortedFeatures) {
                if (feature == null) continue;
                if (!isFeatureLabelVisible(feature.getType())) continue;
                if (feature.getHexes() != null && !feature.getHexes().isEmpty()) {
                    boolean anyDiscovered = false;
                    for (Hex h : feature.getHexes()) {
                        if (isHexDiscovered(h)) {
                            anyDiscovered = true;
                            break;
                        }
                    }
                    if (!anyDiscovered) continue;
                }
                String name = feature.getName();
                if (name == null || name.isEmpty()) continue;

                Font font = fontNorm;
                FontMetrics fm = fmNorm;
                int padW = 16;
                int padH = 5;
                int arc = 6;
                float strokeWidth = 1.0f;
                Color borderColor = new Color(215, 195, 100, 220);
                Color textColor = Color.WHITE;

                switch (feature.getType()) {
                    case CONTINENT -> {
                        font = fontBig;
                        fm = fmBig;
                        padW = 24;
                        padH = 8;
                        arc = 8;
                        strokeWidth = 1.8f;
                        borderColor = new Color(245, 185, 75, 235);
                        textColor = new Color(255, 248, 235);
                    }
                    case ICE_CAP -> {
                        font = fontBig;
                        fm = fmBig;
                        padW = 24;
                        padH = 8;
                        arc = 8;
                        strokeWidth = 1.8f;
                        borderColor = new Color(220, 240, 255, 240);
                        textColor = new Color(245, 250, 255);
                    }
                    case OCEAN -> {
                        font = fontMid;
                        fm = fmMid;
                        padW = 20;
                        padH = 6;
                        arc = 7;
                        strokeWidth = 1.3f;
                        borderColor = new Color(75, 160, 245, 225);
                        textColor = new Color(230, 245, 255);
                    }
                    case ARCHIPELAGO -> {
                        font = fontMid;
                        fm = fmMid;
                        padW = 20;
                        padH = 6;
                        arc = 7;
                        strokeWidth = 1.3f;
                        borderColor = new Color(90, 215, 185, 225);
                        textColor = new Color(230, 255, 250);
                    }
                    case TRENCH -> {
                        font = fontNorm;
                        fm = fmNorm;
                        padW = 16;
                        padH = 5;
                        arc = 6;
                        strokeWidth = 1.2f;
                        borderColor = new Color(85, 115, 235, 230);
                        textColor = new Color(215, 235, 255);
                    }
                    case PENINSULA -> {
                        font = fontNorm;
                        fm = fmNorm;
                        padW = 16;
                        padH = 5;
                        arc = 6;
                        strokeWidth = 1.0f;
                        borderColor = new Color(215, 195, 100, 220);
                        textColor = Color.WHITE;
                    }
                    case RIVER -> {
                        font = fontNorm;
                        fm = fmNorm;
                        padW = 16;
                        padH = 5;
                        arc = 6;
                        strokeWidth = 1.0f;
                        borderColor = new Color(70, 150, 240, 220);
                        textColor = Color.WHITE;
                    }
                    case MOUNTAIN_RANGE -> {
                        font = fontNorm;
                        fm = fmNorm;
                        padW = 16;
                        padH = 5;
                        arc = 6;
                        strokeWidth = 1.0f;
                        borderColor = new Color(230, 175, 80, 220);
                        textColor = Color.WHITE;
                    }
                    case VALLEY -> {
                        font = fontNorm;
                        fm = fmNorm;
                        padW = 16;
                        padH = 5;
                        arc = 6;
                        strokeWidth = 1.0f;
                        borderColor = new Color(90, 200, 110, 220);
                        textColor = Color.WHITE;
                    }
                    case LAKE_BASIN -> {
                        font = fontNorm;
                        fm = fmNorm;
                        padW = 16;
                        padH = 5;
                        arc = 6;
                        strokeWidth = 1.0f;
                        borderColor = new Color(80, 210, 230, 220);
                        textColor = Color.WHITE;
                    }
                    case SEA -> {
                        font = fontNorm;
                        fm = fmNorm;
                        padW = 18;
                        padH = 5;
                        arc = 6;
                        strokeWidth = 1.2f;
                        borderColor = new Color(95, 195, 240, 225);
                        textColor = new Color(230, 245, 255);
                    }
                    case REGION -> {
                        font = fontNorm;
                        fm = fmNorm;
                        padW = 18;
                        padH = 5;
                        arc = 6;
                        strokeWidth = 1.2f;
                        borderColor = new Color(235, 200, 115, 225);
                        textColor = new Color(255, 248, 225);
                    }
                }

                int tw = fm.stringWidth(name);
                int th = fm.getHeight();
                int pw = tw + padW;
                int ph = th + padH;

                List<Hex> hexes = feature.getHexes();
                Hex centroid = feature.getCentroidHex();
                if (centroid == null && (hexes == null || hexes.isEmpty())) continue;

                double cQ = feature.getCentroidQ();
                double cR = feature.getCentroidR();

                List<Hex> candidates = new ArrayList<>();
                if (centroid != null) {
                    candidates.add(centroid);
                }
                if (hexes != null) {
                    List<Hex> otherHexes = new ArrayList<>(hexes);
                    otherHexes.sort(Comparator.comparingDouble(h -> {
                        double dq = h.getQ() - cQ;
                        double dr = h.getR() - cR;
                        return dq * dq + dr * dr + dq * dr;
                    }));
                    for (Hex h : otherHexes) {
                        if (h != centroid && !candidates.contains(h)) {
                            candidates.add(h);
                            if (candidates.size() >= 12) break;
                        }
                    }
                }

                Rectangle chosenRect = null;
                HexGridMesh.Face chosenFace = null;

                for (Hex cand : candidates) {
                    HexGridMesh.Face face = mesh.faceAt(cand.getQ(), cand.getR());
                    if (face == null) continue;

                    int cx = (int) Math.round(face.centerX);
                    int cy = (int) Math.round(face.centerY);
                    int px = cx - pw / 2;
                    int py = cy - ph / 2;

                    Rectangle testRect = new Rectangle(px - 3, py - 2, pw + 6, ph + 4);
                    boolean collides = false;
                    for (Rectangle placed : placedBoxes) {
                        if (testRect.intersects(placed)) {
                            collides = true;
                            break;
                        }
                    }

                    if (!collides) {
                        chosenRect = new Rectangle(px, py, pw, ph);
                        chosenFace = face;
                        break;
                    }
                }

                if (chosenRect == null) {
                    if (getFeaturePriority(feature.getType()) == 0 && centroid != null) {
                        HexGridMesh.Face face = mesh.faceAt(centroid.getQ(), centroid.getR());
                        if (face != null) {
                            int cx = (int) Math.round(face.centerX);
                            int cy = (int) Math.round(face.centerY);
                            chosenRect = new Rectangle(cx - pw / 2, cy - ph / 2, pw, ph);
                            chosenFace = face;
                        }
                    }
                }

                if (chosenRect == null || chosenFace == null) {
                    continue;
                }

                placedBoxes.add(chosenRect);
                int textX = chosenRect.x + (chosenRect.width - tw) / 2;
                int textY = chosenRect.y + (chosenRect.height - th) / 2 + fm.getAscent();
                cachedLabelBoxes.add(new CachedLabelBox(name, font, textColor, borderColor, strokeWidth, arc, chosenRect, textX, textY));
            }
        }

        private void paintGeographicNames(Graphics2D g2, World world, HexGridMesh mesh) {
            if (world == null || mesh == null) return;
            ensureLabelBoxes(g2, world, mesh);
            if (cachedLabelBoxes == null || cachedLabelBoxes.isEmpty()) return;

            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Rectangle clip = g2.getClipBounds();
            Color bgBox = new Color(18, 22, 28, 215);

            for (CachedLabelBox box : cachedLabelBoxes) {
                if (clip != null && !clip.intersects(box.rect)) {
                    continue;
                }
                g2.setFont(box.font);
                g2.setColor(bgBox);
                g2.fillRoundRect(box.rect.x, box.rect.y, box.rect.width, box.rect.height, box.arc, box.arc);

                g2.setColor(box.borderColor);
                g2.setStroke(new BasicStroke(box.strokeWidth));
                g2.drawRoundRect(box.rect.x, box.rect.y, box.rect.width, box.rect.height, box.arc, box.arc);

                g2.setColor(box.textColor);
                g2.drawString(box.name, box.textX, box.textY);
            }
        }

        private Point getCenterOffset() {
            double vertAdjust = (world != null && world.getWorldWidth() > 0) ? (0.75 * hexSize) : 0.0;
            return new Point(
                    (int) Math.round(getWidth() / 2.0 + panX),
                    (int) Math.round(getHeight() / 2.0 + vertAdjust + panY));
        }

        private void paintTimezoneLabels(Graphics2D g2, World world, HexGridMesh mesh) {
            if (world == null || mesh == null || world.getWorldWidth() <= 0) {
                return;
            }
            Map<Integer, double[]> zoneBounds = new TreeMap<>();
            for (HexGridMesh.Face face : mesh.faces()) {
                if (face == null || face.hex == null || !isHexDiscovered(face.hex)) {
                    continue;
                }
                int offset = face.hex.getTimeOffset();
                double[] bounds = zoneBounds.get(offset);
                if (bounds == null) {
                    zoneBounds.put(offset, new double[] { face.centerX, face.centerX, face.centerY, face.centerY });
                } else {
                    bounds[0] = Math.min(bounds[0], face.centerX);
                    bounds[1] = Math.max(bounds[1], face.centerX);
                    bounds[2] = Math.min(bounds[2], face.centerY);
                    bounds[3] = Math.max(bounds[3], face.centerY);
                }
            }
            if (zoneBounds.isEmpty()) {
                return;
            }

            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Font font = AssetStyles.FONT_BOLD.deriveFont(11f);
            g2.setFont(font);
            FontMetrics fm = g2.getFontMetrics(font);
            int padW = 8;
            int padH = 4;
            int ph = fm.getHeight() + padH;
            Color bgBox = new Color(18, 22, 28, 215);
            double equatorY = -0.75 * hexSize;
            Rectangle clip = g2.getClipBounds();
            List<Rectangle> placed = new ArrayList<>();

            for (Map.Entry<Integer, double[]> entry : zoneBounds.entrySet()) {
                int offset = entry.getKey();
                double[] bounds = entry.getValue();
                double bandW = (bounds[1] - bounds[0]) + hexSize * Math.sqrt(3.0);
                double centerX = (bounds[0] + bounds[1]) * 0.5;
                double centerY = Math.max(bounds[2], Math.min(bounds[3], equatorY));

                int localHour = Math.floorMod(world.getHour() + offset, 24);
                String zoneLabel = formatTimezoneBandLabel(offset);
                String fullText = zoneLabel + " " + String.format("%02d:00", localHour);

                String chosenText = null;
                int fullW = fm.stringWidth(fullText) + padW;
                int zoneW = fm.stringWidth(zoneLabel) + padW;
                if (fullW <= bandW - 6) {
                    chosenText = fullText;
                } else if (zoneW <= bandW - 2) {
                    chosenText = zoneLabel;
                } else if (offset == 0 && fm.stringWidth("0") + padW <= bandW - 2) {
                    chosenText = "0";
                }
                if (chosenText == null) {
                    continue;
                }

                int tw = fm.stringWidth(chosenText);
                int pw = tw + padW;
                int rx = (int) Math.round(centerX - pw / 2.0);
                int ry = (int) Math.round(centerY - ph / 2.0);
                Rectangle rect = new Rectangle(rx, ry, pw, ph);
                Rectangle testRect = new Rectangle(rx - 2, ry - 2, pw + 4, ph + 4);
                boolean collides = false;
                for (Rectangle p : placed) {
                    if (testRect.intersects(p)) {
                        collides = true;
                        break;
                    }
                }
                if (collides) {
                    continue;
                }
                placed.add(testRect);
                if (clip != null && !clip.intersects(rect)) {
                    continue;
                }

                Color borderColor = (offset == 12 || offset == -12)
                        ? INTERNATIONAL_DATE_LINE_COLOR
                        : TIMEZONE_BORDER_COLOR;
                g2.setColor(bgBox);
                g2.fillRoundRect(rect.x, rect.y, rect.width, rect.height, 6, 6);
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(rect.x, rect.y, rect.width, rect.height, 6, 6);
                g2.setColor(Color.WHITE);
                g2.drawString(chosenText, rect.x + (rect.width - tw) / 2, rect.y + (rect.height - fm.getHeight()) / 2 + fm.getAscent());
            }
        }

        private HexGridMesh.FaultStyle resolveVisibleTimezoneBoundaryStyle(HexGridMesh.Edge edge) {
            if (edge == null || edge.faceA == null || edge.faceB == null) {
                return null;
            }
            boolean aVisible = isHexDiscovered(edge.faceA.hex);
            boolean bVisible = isHexDiscovered(edge.faceB.hex);
            if (!aVisible && !bVisible) {
                return null;
            }
            Color color = resolveTimezoneBoundaryColor(edge.faceA.hex, edge.faceB.hex);
            if (color == null) {
                return null;
            }
            return new HexGridMesh.FaultStyle(color, color == INTERNATIONAL_DATE_LINE_COLOR ? 2 : 1);
        }

        private HexGridMesh.FaultStyle resolveVisibleFaultStyle(HexGridMesh.Edge edge) {
            if (edge == null) {
                return null;
            }
            boolean aVisible = edge.faceA != null && isHexDiscovered(edge.faceA.hex);
            boolean bVisible = edge.faceB != null && isHexDiscovered(edge.faceB.hex);
            if (!aVisible && !bVisible) {
                return null;
            }
            return resolveFaultStyle(edge);
        }

        private HexGridMesh.FaultStyle resolveFaultStyle(HexGridMesh.Edge edge) {
            if (world == null || edge == null || edge.faceA == null || edge.faceB == null) {
                return null;
            }
            Hex hA = edge.faceA.hex;
            Hex hB = edge.faceB.hex;
            if (hA == null || hB == null) {
                return null;
            }
            int pA = hA.getPlateId();
            int pB = hB.getPlateId();
            if (pA <= 0 || pB <= 0 || pA == pB) {
                return null;
            }
            FaultLine.FaultType type = world.getFaultTypeBetweenPlates(pA, pB);
            Color color = null;
            if (type == FaultLine.FaultType.CONVERGENT) {
                color = FAULT_CONVERGENT_COLOR;
            } else if (type == FaultLine.FaultType.DIVERGENT) {
                color = FAULT_DIVERGENT_COLOR;
            } else if (type == FaultLine.FaultType.TRANSFORM) {
                color = FAULT_TRANSFORM_COLOR;
            }
            if (color == null) {
                return null;
            }
            int intensity = world.getFaultIntensityBetweenPlates(pA, pB);
            return new HexGridMesh.FaultStyle(color, intensity);
        }

        private Color resolveFaultBorderColor(HexGridMesh.Edge edge) {
            HexGridMesh.FaultStyle style = resolveFaultStyle(edge);
            return style != null ? style.color : null;
        }

        private Color resolveDynasticColor(Hex hex) {
            return resolveDynasticColorForHex(hex);
        }

        private Color resolveFillColor(Hex hex) {
            if (mapMode == MapMode.HEIGHT) {
                int elev = Math.max(0, Math.min(10, hex.getElevation()));
                Color base = HEIGHT_COLORS[elev];
                float fade = AssetStyles.mapInactiveHexFade();
                return AssetStyles.fadeTowardBackground(base, fade);
            }
            if (mapMode == MapMode.TECTONIC_PLATES) {
                int plateId = hex.getPlateId();
                if (plateId > 0) {
                    Color base = PLATE_COLORS[(plateId - 1) % PLATE_COLORS.length];
                    float fade = AssetStyles.mapInactiveHexFade();
                    return AssetStyles.fadeTowardBackground(base, fade);
                }
            }
            if (mapMode == MapMode.DYNASTIC) {
                Color base = resolveDynasticColor(hex);
                float fade = AssetStyles.mapInactiveHexFade();
                return AssetStyles.fadeTowardBackground(base, fade);
            }
            if (mapMode == MapMode.TIMEZONES) {
                Color base = resolveTimezoneColorForHex(hex);
                float fade = AssetStyles.mapInactiveHexFade();
                return AssetStyles.fadeTowardBackground(base, fade);
            }
            Biome biome = hex.getBiome();
            if (biome == null) {
                return AssetStyles.BACKGROUND_COLOR;
            }
            Color faded = biomeFadedColorCache.get(biome.getId());
            if (faded == null) {
                Color base = getBiomeColor(biome);
                float fade = AssetStyles.mapInactiveHexFade();
                faded = AssetStyles.fadeTowardBackground(base, fade);
                biomeFadedColorCache.put(biome.getId(), faded);
            }
            return faded;
        }

        private Color resolveUnfadedFillColor(Hex hex) {
            if (hex == null) {
                return null;
            }
            if (mapMode == MapMode.HEIGHT) {
                int elev = Math.max(0, Math.min(10, hex.getElevation()));
                return HEIGHT_COLORS[elev];
            }
            if (mapMode == MapMode.TECTONIC_PLATES) {
                int plateId = hex.getPlateId();
                return plateId > 0 ? PLATE_COLORS[(plateId - 1) % PLATE_COLORS.length] : null;
            }
            if (mapMode == MapMode.DYNASTIC) {
                return resolveDynasticColor(hex);
            }
            if (mapMode == MapMode.TIMEZONES) {
                return resolveTimezoneColorForHex(hex);
            }
            Biome biome = hex.getBiome();
            return biome != null ? getBiomeColor(biome) : AssetStyles.BACKGROUND_COLOR;
        }

        private void drawHexIcons(Graphics2D g2d, HexGridMesh.Face face) {
            Rectangle clip = g2d.getClipBounds();
            if (clip != null && !clip.intersects(face.centerX - hexSize, face.centerY - hexSize, hexSize * 2.0, hexSize * 2.0)) {
                return;
            }
            Hex hex = face.hex;
            int iconSize = Math.max(1, (int) Math.round(hexSize * 0.72));

            if (showBiomeIcons) {
                Biome biome = hex.getBiome();
                if (biome != null) {
                    Image icon = getScaledBiomeIcon(biome, iconSize);
                    if (icon != null) {
                        int iconX = HexMapGeometry.centeredIconOrigin(face.centerX, iconSize);
                        int iconY = HexMapGeometry.centeredIconOrigin(face.centerY, iconSize);
                        g2d.drawImage(icon, iconX, iconY, null);
                    }
                }
            }

            if (showColonyRanks && hex.getColony() != null) {
                Rank rank = hex.getColony().getRank();
                if (rank != null) {
                    Image rankImg = getScaledRankIcon(rank, iconSize);
                    if (rankImg != null) {
                        int rankX = HexMapGeometry.centeredIconOrigin(face.centerX, iconSize);
                        int rankY = HexMapGeometry.centeredIconOrigin(face.centerY - hexSize * 0.78, iconSize);
                        g2d.drawImage(rankImg, rankX, rankY, null);
                    }
                }
            }

            if (showCapitals && hex.getColony() != null && hex.getColony().isCapital()) {
                Image capImg = getScaledCapitalIcon(iconSize);
                if (capImg != null) {
                    int capX = HexMapGeometry.centeredIconOrigin(face.centerX, iconSize);
                    int capY = HexMapGeometry.centeredIconOrigin(face.centerY + hexSize * 0.78, iconSize);
                    g2d.drawImage(capImg, capX, capY, null);
                }
            }
        }

        private Polygon getHexPolygon(Hex hex, int offsetX, int offsetY) {
            return HexMapGeometry.flatTopPolygon(hex.getQ(), hex.getR(), offsetX, offsetY, hexSize);
        }

        private Color getBiomeColor(Biome biome) {
            if (biomeColorCache.containsKey(biome.getId())) {
                return biomeColorCache.get(biome.getId());
            }

            Color mapColor = biome.getMapColor();
            if (mapColor == null) {
                return AssetStyles.BACKGROUND_COLOR;
            }

            biomeColorCache.put(biome.getId(), mapColor);
            return mapColor;
        }
    }
}
