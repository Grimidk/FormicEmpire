package com.grimidk.formicempire.classes.interfaces;

import com.grimidk.formicempire.classes.constants.dynasty.PactRequestIncomingPolicy;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.services.colony.HuntCreatureCombatService;
import com.grimidk.formicempire.classes.entities.dynasty.CrossDynastyTradeProposal;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.entities.dynasty.Trade;
import com.grimidk.formicempire.classes.entities.dynasty.War;
import com.grimidk.formicempire.classes.entities.services.dynasty.DynastyRebellionService;
import com.grimidk.formicempire.classes.entities.services.world.WarCreatureCombatService;
import com.grimidk.formicempire.classes.entities.services.world.WarService;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.Savefile;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.interfaces.game.managers.AlertManager;
import com.grimidk.formicempire.classes.infrasctructure.managers.SaveManager;
import com.grimidk.formicempire.classes.infrasctructure.managers.TradeManager;
import com.grimidk.formicempire.classes.infrasctructure.managers.TriggerManager;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;
import com.grimidk.formicempire.classes.interfaces.ui.util.GameControlKeyBindings;
import com.grimidk.formicempire.classes.interfaces.ui.util.InWindowDialog;
import com.grimidk.formicempire.classes.interfaces.ui.util.UiDialogUtils;
import com.grimidk.formicempire.classes.interfaces.ui.util.UiOptionPane;
import com.grimidk.formicempire.classes.infrasctructure.assets.GameSpritePreloader;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;
import com.grimidk.formicempire.classes.infrasctructure.registries.WorldSpaces;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.i18n.ColonyLogPrefixes;
import com.grimidk.formicempire.classes.interfaces.game.TriggerTutorialCatalog;
import com.grimidk.formicempire.classes.interfaces.game.TriggerTutorialCatalog.ActionTarget;
import com.grimidk.formicempire.classes.interfaces.game.TriggerTutorialCatalog.HudTarget;
import com.grimidk.formicempire.classes.interfaces.game.TutorialSpotlightOverlay.SpotlightStep;
import com.grimidk.formicempire.classes.interfaces.game.dialogs.*;
import com.grimidk.formicempire.classes.interfaces.game.gamepanels.*;
import com.grimidk.formicempire.classes.interfaces.ui.styles.UiScrollBarStyles;


import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.util.List;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.event.AdjustmentListener;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicInteger;

public class GamePanel extends ZeroGamePanel {
    private final MainFrame frame;
    
    private JLabel statusLabel;
    private JLabel statusIndicator;
    
    private ColonyPanel colonyPanel; 
    private WorldPanel worldPanel;  
    private AlertPanel alertPanel;
    private MiniMapPanel miniMapPanel;
    private MusicPanel musicPanel;
    private ControlPanel controlPanel;
    private GameAreaPanel gameAreaPanel;
    private JScrollPane gameScrollPane;
    
    private HatchRateDialog hatchDialog;
    private RoleManagementDialog roleDialog;    
    private UpgradeDialog upgradeDialog; 
    private AbilitiesDialog abilitiesDialog;
    private CritterManagementDialog critterManagementDialog;
    private HuntBattleDialog huntBattleDialog;
    private InvasionBattleDialog invasionBattleDialog;
    private MapDialog mapDialog;
    private StatsDialog statsDialog; 
    private DynastyManagementDialog dynastyDialog;
    private WarBattleDialog warBattleDialog;
    private ConvoyDialog convoyDialog;
    private SettingsPanel.SettingsDialog settingsDialog;
    private HelpPanel.HelpDialog helpDialog;

    private AlertManager alertManager;
    private TriggerManager triggerManager; 

    private Runnable minuteTickListener;
    private Runnable hourTickListener;
    private Runnable dayTickListener;
    private Runnable monthTickListener;

    private final AtomicInteger pendingMinuteGuiSteps = new AtomicInteger(0);
    private Timer sessionVisualTimer;
    private Runnable visualFrameListener;

    private boolean overworldPanDragging;
    private Point overworldPanLastScreen;
    private Timer overworldSpringTimer;
    private Hex lastStaticActiveHex;
    private Point overworldSpringStartPos;
    private Point overworldSpringTargetPos;
    private long overworldSpringStartMs;

    private volatile boolean engineStarted = false;
    private SwingWorker<Void, Void> loadWorker;
    private KeyEventDispatcher plusSpeedKeyDispatcher;
    private int lastPeaceOfferPromptWarId = -1;

    private volatile boolean hourGuiUpdatePending;
    private volatile boolean dayGuiUpdatePending;
    private volatile boolean monthGuiUpdatePending;
    private int lastMiniMapRefreshHourKey = Integer.MIN_VALUE;
    private int lastControlPanelRefreshHourKey = Integer.MIN_VALUE;

    private static final int OVERWORLD_SPRING_DURATION_MS = 240;
    private static final int OVERWORLD_IDLE_RECENTER_MS = 1000;
    private static final int OVERWORLD_IDLE_RECENTER_POLL_MS = 200;
    private static final double OVERWORLD_CENTERED_EPS_PX = 2.5;

    private long overworldLastUserPanMs = System.currentTimeMillis();
    private Timer overworldIdleRecenterTimer;
    private AdjustmentListener overworldScrollbarPanListener;
    
    public GamePanel(MainFrame frame) {
        super(new BorderLayout()); 
        this.frame = frame;
        
        initComponents();
        initControlPanelCallbacks();
        initGameControlKeyBindings();
        initLayout();        
        updateStatusIndicator(false);
    }

    @Override
    protected void initComponents() {
        statusLabel = new JLabel(LanguageStrings.get(LanguageStrings.UI_NOT_STARTED));
        statusIndicator = new JLabel();
        
        colonyPanel = new ColonyPanel();
        colonyPanel.setEngine(frame.getEngine());
        worldPanel = new WorldPanel();
        worldPanel.setEngine(frame.getEngine());
        worldPanel.setEnvironmentChangeListener(() -> {
            if (miniMapPanel != null) {
                miniMapPanel.invalidateMapCache();
                miniMapPanel.repaint();
            }
            if (gameAreaPanel != null) {
                gameAreaPanel.repaint();
            }
            if (mapDialog != null && mapDialog.isShowing()) {
                mapDialog.refreshFogState();
            }
        });
        alertPanel = new AlertPanel();
        alertPanel.setAlertClickListener(this::handleAlertClick);
        alertPanel.setAlertActionListener(this::handleAlertAction);
        alertPanel.setAlertDismissListener(key -> {
            if (alertManager != null) {
                alertManager.dismissAlert(key);
            }
        });
        miniMapPanel = new MiniMapPanel(frame.getEngine(), this::openMapDialogFromMiniMap);
        musicPanel = new MusicPanel(frame.getEngine());
        gameAreaPanel = new GameAreaPanel();
        gameAreaPanel.setEngine(frame.getEngine());
        
        gameScrollPane = new JScrollPane(gameAreaPanel);
        gameScrollPane.setBorder(null);
        gameScrollPane.getViewport().setOpaque(false);
        gameScrollPane.setOpaque(false);
        UiScrollBarStyles.hide(gameScrollPane);
        gameScrollPane.getVerticalScrollBar().setUnitIncrement(16);
        
        gameScrollPane.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                updateGameAreaSize();
                if (engineStarted && gameAreaPanel.getCurrentDimension() == WorldSpaces.OVERWORLD) {
                    centerOverworldScroll();
                }
            }
        });
        gameScrollPane.getViewport().addChangeListener(e -> {
            if (!engineStarted || gameAreaPanel == null) {
                return;
            }
            Rectangle vr = gameScrollPane.getViewport().getViewRect();
            gameAreaPanel.setPaintViewportRect(vr);
            gameAreaPanel.repaint();
        });

        setupOverworldPanAndSpring();
        setupGameAreaWheelScroll();
        setupOverworldIdleRecenter();
    }

    private void noteOverworldUserPan() {
        overworldLastUserPanMs = System.currentTimeMillis();
    }

    private boolean isOverworldAutoRecenterEnabled() {
        Engine engine = frame.getEngine();
        return engine == null || engine.isOverworldAutoRecenter();
    }

    public void applyOverworldRecenterSetting() {
        if (!isOverworldAutoRecenterEnabled()) {
            stopOverworldSpring();
            stopOverworldIdleRecenter();
            return;
        }
        if (engineStarted) {
            startOverworldIdleRecenter();
        }
    }

    public void applyVisualFrameRateSetting() {
        Engine engine = frame.getEngine();
        int intervalMs = engine != null ? engine.getVisualFrameIntervalMs() : 1;
        if (sessionVisualTimer != null) {
            sessionVisualTimer.setDelay(intervalMs);
        }
        if (overworldSpringTimer != null) {
            overworldSpringTimer.setDelay(intervalMs);
        }
        if (convoyDialog != null && convoyDialog.isShowing()) {
            convoyDialog.applyVisualFrameRate();
        }
        if (warBattleDialog != null && warBattleDialog.isShowing()) {
            warBattleDialog.applyVisualFrameRate();
        }
    }

    public void setFramePaintListener(Runnable framePaintListener) {
        this.visualFrameListener = framePaintListener;
    }

    public void refreshAuditMenuOption() {
        if (controlPanel != null) {
            controlPanel.updateAuditMenu(frame.getEngine().isShowAuditMenu());
        }
    }

    private boolean isOverworldViewCentered() {
        if (gameScrollPane == null) {
            return true;
        }
        Point cur = gameScrollPane.getViewport().getViewPosition();
        return cur.distance(computeOverworldCenterViewPosition()) < OVERWORLD_CENTERED_EPS_PX;
    }

    private void setupOverworldIdleRecenter() {
        overworldIdleRecenterTimer = new Timer(OVERWORLD_IDLE_RECENTER_POLL_MS, e -> {
            if (frame.hasActiveOverlayDialog()) {
                return;
            }
            if (!isOverworldAutoRecenterEnabled()) {
                return;
            }
            if (!engineStarted || gameScrollPane == null || gameAreaPanel == null) {
                return;
            }
            if (gameAreaPanel.getCurrentDimension() != WorldSpaces.OVERWORLD) {
                return;
            }
            if (overworldPanDragging) {
                return;
            }
            if (overworldSpringTimer != null && overworldSpringTimer.isRunning()) {
                return;
            }
            if (System.currentTimeMillis() - overworldLastUserPanMs < OVERWORLD_IDLE_RECENTER_MS) {
                return;
            }
            if (isOverworldViewCentered()) {
                return;
            }
            startOverworldSpringToCenter();
        });
        overworldIdleRecenterTimer.setRepeats(true);
    }

    private void startOverworldIdleRecenter() {
        if (!isOverworldAutoRecenterEnabled()) {
            stopOverworldIdleRecenter();
            return;
        }
        if (overworldIdleRecenterTimer == null) {
            setupOverworldIdleRecenter();
        }
        overworldIdleRecenterTimer.start();
    }

    private void stopOverworldIdleRecenter() {
        if (overworldIdleRecenterTimer != null) {
            overworldIdleRecenterTimer.stop();
        }
    }

    private void setupOverworldScrollbarPanTracking() {
        if (overworldScrollbarPanListener != null) {
            return;
        }
        overworldScrollbarPanListener = e -> {
            if (e.getValueIsAdjusting() && engineStarted && gameAreaPanel != null
                    && gameAreaPanel.getCurrentDimension() == WorldSpaces.OVERWORLD) {
                noteOverworldUserPan();
            }
        };
        gameScrollPane.getVerticalScrollBar().addAdjustmentListener(overworldScrollbarPanListener);
        gameScrollPane.getHorizontalScrollBar().addAdjustmentListener(overworldScrollbarPanListener);
    }

    private void removeOverworldScrollbarPanTracking() {
        if (overworldScrollbarPanListener != null && gameScrollPane != null) {
            gameScrollPane.getVerticalScrollBar().removeAdjustmentListener(overworldScrollbarPanListener);
            gameScrollPane.getHorizontalScrollBar().removeAdjustmentListener(overworldScrollbarPanListener);
            overworldScrollbarPanListener = null;
        }
    }

    private void setupGameAreaWheelScroll() {
        gameScrollPane.setWheelScrollingEnabled(false);
        MouseWheelListener wheelListener = this::handleGameAreaWheel;
        gameAreaPanel.addMouseWheelListener(wheelListener);
    }

    private void handleGameAreaWheel(MouseWheelEvent e) {
        if (!engineStarted || gameAreaPanel == null || gameScrollPane == null) {
            return;
        }
        if (gameAreaPanel.getCurrentDimension() == WorldSpaces.OVERWORLD) {
            noteOverworldUserPan();
            if (e.isShiftDown()) {
                JViewport vp = gameScrollPane.getViewport();
                Point p = vp.getViewPosition();
                int increment = gameScrollPane.getHorizontalScrollBar().getUnitIncrement();
                p.x += e.getWheelRotation() * increment;
                clampOverworldViewPosition(vp, p);
                vp.setViewPosition(p);
                e.consume();
                return;
            }
        }
        JScrollBar verticalBar = gameScrollPane.getVerticalScrollBar();
        int next = verticalBar.getValue() + e.getUnitsToScroll() * verticalBar.getUnitIncrement();
        int max = Math.max(verticalBar.getMinimum(),
                verticalBar.getMaximum() - verticalBar.getVisibleAmount() + 1);
        verticalBar.setValue(Math.max(verticalBar.getMinimum(), Math.min(max, next)));
        e.consume();
    }

    private void setupOverworldPanAndSpring() {
        gameAreaPanel.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!engineStarted || gameAreaPanel.getCurrentDimension() != WorldSpaces.OVERWORLD) {
                    return;
                }
                if (SwingUtilities.isRightMouseButton(e)) {
                    return;
                }
                stopOverworldSpring();
                noteOverworldUserPan();
                overworldPanDragging = true;
                overworldPanLastScreen = e.getLocationOnScreen();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!overworldPanDragging) {
                    return;
                }
                overworldPanDragging = false;
                overworldPanLastScreen = null;
                noteOverworldUserPan();
            }
        });
        gameAreaPanel.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (!overworldPanDragging || overworldPanLastScreen == null
                        || gameAreaPanel.getCurrentDimension() != WorldSpaces.OVERWORLD) {
                    return;
                }
                noteOverworldUserPan();
                Point screen = e.getLocationOnScreen();
                int dx = screen.x - overworldPanLastScreen.x;
                int dy = screen.y - overworldPanLastScreen.y;
                overworldPanLastScreen = screen;
                JViewport vp = gameScrollPane.getViewport();
                Point p = vp.getViewPosition();
                p.x -= dx;
                p.y -= dy;
                clampOverworldViewPosition(vp, p);
                vp.setViewPosition(p);
            }
        });
    }

    private void clampOverworldViewPosition(JViewport vp, Point p) {
        Dimension ext = vp.getExtentSize();
        Dimension vs = vp.getView().getSize();
        int maxX = Math.max(0, vs.width - ext.width);
        int maxY = Math.max(0, vs.height - ext.height);
        p.x = Math.max(0, Math.min(maxX, p.x));
        p.y = Math.max(0, Math.min(maxY, p.y));
    }

    private Point computeOverworldCenterViewPosition() {
        JViewport vp = gameScrollPane.getViewport();
        Dimension ext = vp.getExtentSize();
        Dimension vs = vp.getView().getSize();
        int maxX = Math.max(0, vs.width - ext.width);
        int maxY = Math.max(0, vs.height - ext.height);

        Colony colony = getColonyFromEngine(frame.getEngine());
        if (gameAreaPanel != null && colony != null) {
            Point colonyCenter = gameAreaPanel.computeOverworldColonyCenterPanelPixels(
                    colony, ext.width, ext.height);
            Point centered = new Point(colonyCenter.x - ext.width / 2, colonyCenter.y - ext.height / 2);
            centered.x = Math.max(0, Math.min(maxX, centered.x));
            centered.y = Math.max(0, Math.min(maxY, centered.y));
            return centered;
        }

        return new Point(maxX / 2, maxY / 2);
    }

    void centerOverworldScroll() {
        if (gameScrollPane == null || gameAreaPanel == null) {
            return;
        }
        if (gameAreaPanel.getCurrentDimension() != WorldSpaces.OVERWORLD) {
            return;
        }
        stopOverworldSpring();
        SwingUtilities.invokeLater(() -> {
            JViewport vp = gameScrollPane.getViewport();
            vp.setViewPosition(computeOverworldCenterViewPosition());
            gameAreaPanel.repaint();
        });
    }

    private void stopOverworldSpring() {
        if (overworldSpringTimer != null && overworldSpringTimer.isRunning()) {
            overworldSpringTimer.stop();
        }
        overworldSpringTimer = null;
    }

    private void startOverworldSpringToCenter() {
        if (gameScrollPane == null || gameAreaPanel == null) {
            return;
        }
        if (gameAreaPanel.getCurrentDimension() != WorldSpaces.OVERWORLD) {
            return;
        }
        JViewport vp = gameScrollPane.getViewport();
        Point target = computeOverworldCenterViewPosition();
        Point start = vp.getViewPosition();
        if (start.distance(target) < 1.5) {
            vp.setViewPosition(target);
            return;
        }
        stopOverworldSpring();
        overworldSpringStartPos = new Point(start);
        overworldSpringTargetPos = new Point(target);
        overworldSpringStartMs = System.currentTimeMillis();
        int intervalMs = frame.getEngine() != null ? frame.getEngine().getVisualFrameIntervalMs() : 1;
        overworldSpringTimer = new Timer(intervalMs, e -> {
            long elapsed = System.currentTimeMillis() - overworldSpringStartMs;
            float t = Math.min(1f, elapsed / (float) OVERWORLD_SPRING_DURATION_MS);
            float ease = 1f - (1f - t) * (1f - t);
            int x = (int) (overworldSpringStartPos.x + (overworldSpringTargetPos.x - overworldSpringStartPos.x) * ease);
            int y = (int) (overworldSpringStartPos.y + (overworldSpringTargetPos.y - overworldSpringStartPos.y) * ease);
            if (t >= 1f) {
                vp.setViewPosition(overworldSpringTargetPos);
                stopOverworldSpring();
                return;
            }
            vp.setViewPosition(new Point(x, y));
            gameAreaPanel.repaint();
        });
        overworldSpringTimer.start();
    }
    
    @Override
    public void refreshTranslations() {
        updateStatusIndicator(frame.getEngine().isPaused());
        
        // Refresh subpanels
        worldPanel.refreshTranslations();
        colonyPanel.refreshTranslations();
        alertPanel.refreshTranslations();
        if (alertManager != null) {
            alertManager.checkStatus();
        }
        if (miniMapPanel != null) {
            miniMapPanel.refreshTranslations();
        }
        if (musicPanel != null) {
            musicPanel.refreshTranslations();
        }
        controlPanel.refreshTranslations();
        
        // Refresh open dialogs
        if (hatchDialog != null && hatchDialog.isShowing()) hatchDialog.refreshTranslations();
        if (roleDialog != null && roleDialog.isShowing()) roleDialog.refreshTranslations();
        if (upgradeDialog != null) {
            if (upgradeDialog.isShowing()) {
                upgradeDialog.refreshTranslations();
            } else {
                upgradeDialog.dispose();
                upgradeDialog = null;
            }
        }
        if (abilitiesDialog != null && abilitiesDialog.isShowing()) abilitiesDialog.refreshTranslations();
        if (critterManagementDialog != null && critterManagementDialog.isShowing()) critterManagementDialog.refreshTranslations();
        if (huntBattleDialog != null && huntBattleDialog.isShowing()) huntBattleDialog.refreshTranslations();
        if (invasionBattleDialog != null && invasionBattleDialog.isShowing()) invasionBattleDialog.refreshTranslations();
        if (mapDialog != null) {
            if (mapDialog.isShowing()) {
                mapDialog.refreshTranslations();
            } else {
                mapDialog.dispose();
                mapDialog = null;
            }
        }
        if (statsDialog != null && statsDialog.isShowing()) statsDialog.refreshTranslations();
        if (dynastyDialog != null) {
            if (dynastyDialog.isShowing()) {
                dynastyDialog.refreshTranslations();
            } else {
                dynastyDialog.dispose();
                dynastyDialog = null;
            }
        }
        if (warBattleDialog != null && warBattleDialog.isShowing()) warBattleDialog.refreshTranslations();
        if (convoyDialog != null && convoyDialog.isShowing()) convoyDialog.refreshTranslations();
        if (settingsDialog != null && settingsDialog.isShowing()) settingsDialog.refreshDialog();
        if (helpDialog != null && helpDialog.isShowing()) helpDialog.refreshDialog();
    }

    @Override
    public void refreshTheme() {
        super.refreshTheme();
        updateStatusIndicator(frame.getEngine().isPaused());
        worldPanel.refreshTheme();
        colonyPanel.refreshTheme();
        alertPanel.refreshTheme();
        if (miniMapPanel != null) {
            miniMapPanel.refreshTheme();
        }
        if (musicPanel != null) {
            musicPanel.refreshTheme();
        }
        controlPanel.refreshTheme();
        refreshOpenDialogThemes();
    }

    private void refreshOpenDialogThemes() {
        if (hatchDialog != null && hatchDialog.isShowing()) hatchDialog.refreshTheme();
        if (roleDialog != null && roleDialog.isShowing()) roleDialog.refreshTheme();
        if (upgradeDialog != null && upgradeDialog.isShowing()) upgradeDialog.refreshTheme();
        if (abilitiesDialog != null && abilitiesDialog.isShowing()) abilitiesDialog.refreshTheme();
        if (critterManagementDialog != null && critterManagementDialog.isShowing()) critterManagementDialog.refreshTheme();
        if (huntBattleDialog != null && huntBattleDialog.isShowing()) huntBattleDialog.refreshTheme();
        if (invasionBattleDialog != null && invasionBattleDialog.isShowing()) invasionBattleDialog.refreshTheme();
        if (mapDialog != null && mapDialog.isShowing()) mapDialog.refreshTheme();
        if (statsDialog != null && statsDialog.isShowing()) statsDialog.refreshTheme();
        if (dynastyDialog != null && dynastyDialog.isShowing()) dynastyDialog.refreshTheme();
        if (warBattleDialog != null && warBattleDialog.isShowing()) warBattleDialog.refreshTheme();
        if (convoyDialog != null && convoyDialog.isShowing()) convoyDialog.refreshTheme();
        if (settingsDialog != null && settingsDialog.isShowing()) settingsDialog.refreshTheme();
        if (helpDialog != null && helpDialog.isShowing()) helpDialog.refreshTheme();
    }
    
    private void initControlPanelCallbacks() {
        Runnable handleBackButtonCallback = this::handleBackButton;
        Runnable showHatchRateDialogCallback = this::showHatchRateDialog;        
        Runnable showResearchDialogCallback = this::showResearchDialog;
        Runnable showBuildDialogCallback = this::showBuildDialog;
        Runnable showAssimilationDialogCallback = this::showAssimilationDialog;
        Runnable showSynergyDialogCallback = this::showSynergyDialog;
        Runnable showAbilitiesDialogCallback = this::showAbilitiesDialog;
        Runnable showHuntsDialogCallback = this::showHuntsDialog;
        Runnable showMapDialogCallback = this::showMapDialog; 
        Runnable showStatsDialogCallback = this::showStatsDialog;
        Runnable showDynastyDialogCallback = this::showDynastyDialog;
        Runnable showTradeDialogCallback = this::showTradeDialog;
        Runnable showDiplomacyDialogCallback = this::showDiplomacyDialog;
        Runnable showWarDialogCallback = this::showWarDialog;
        Runnable showSettingsDialogCallback = this::showSettingsDialog;
        Runnable showHelpDialogCallback = this::showHelpDialog;
        ControlPanel.RoleManagementCallback showRoleManagementDialogCallback = this::showRoleManagementDialog;
        
        Runnable toggleViewCallback = () -> {
            if (gameAreaPanel != null) {
                gameAreaPanel.toggleDimension();
                
                updateGameAreaSize();

                if (gameAreaPanel.getCurrentDimension() == WorldSpaces.OVERWORLD) {
                    centerOverworldScroll();
                    noteOverworldUserPan();
                    SwingUtilities.invokeLater(() -> {
                        if (gameScrollPane != null && gameAreaPanel != null) {
                            gameAreaPanel.setPaintViewportRect(gameScrollPane.getViewport().getViewRect());
                            gameAreaPanel.repaint();
                        }
                    });
                } else {
                    SwingUtilities.invokeLater(() -> {
                        updateGameAreaSize();
                        if (gameScrollPane != null && gameAreaPanel != null) {
                            gameScrollPane.getVerticalScrollBar().setValue(0);
                            gameAreaPanel.setPaintViewportRect(gameScrollPane.getViewport().getViewRect());
                            gameAreaPanel.repaint();
                        }
                    });
                }
            }
        };
        
        controlPanel = new ControlPanel(frame, 
            handleBackButtonCallback, 
            showHatchRateDialogCallback, 
            showResearchDialogCallback,
            showBuildDialogCallback,
            showAssimilationDialogCallback,
            showSynergyDialogCallback,
            showRoleManagementDialogCallback,
            showAbilitiesDialogCallback,
            showHuntsDialogCallback,
            showStatsDialogCallback,
            toggleViewCallback,
            showMapDialogCallback,
            showDynastyDialogCallback,
            showTradeDialogCallback,
            showDiplomacyDialogCallback,
            showWarDialogCallback,
            showSettingsDialogCallback,
            showHelpDialogCallback,
            () -> dynastyDialog != null && dynastyDialog.isShowing(),
            () -> {
                Colony colony = getColonyFromEngine(frame.getEngine());
                return colony != null && colony.belongsToPlayerDynasty();
            });
    }

    private void initGameControlKeyBindings() {
        JRootPane root = frame.getRootPane();
        InputMap inputMap = root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = root.getActionMap();
        GameControlKeyBindings.register(
                inputMap,
                actionMap,
                () -> {
                    if (!engineStarted || controlPanel == null || frame.hasActiveOverlayDialog()) {
                        return;
                    }
                    controlPanel.togglePauseFromInput();
                },
                () -> {
                    if (!engineStarted || controlPanel == null || frame.hasActiveOverlayDialog()) {
                        return;
                    }
                    controlPanel.stepSpeedFromInput(1);
                },
                () -> {
                    if (!engineStarted || controlPanel == null || frame.hasActiveOverlayDialog()) {
                        return;
                    }
                    controlPanel.stepSpeedFromInput(-1);
                });
    }

    private void installPlusSpeedKeyDispatcher() {
        if (plusSpeedKeyDispatcher != null) {
            return;
        }
        plusSpeedKeyDispatcher = e -> {
            if (!engineStarted || controlPanel == null || frame.hasActiveOverlayDialog() || e.getID() != KeyEvent.KEY_TYPED) {
                return false;
            }
            Component source = e.getComponent();
            if (source == null) {
                return false;
            }
            Window sourceWindow = SwingUtilities.getWindowAncestor(source);
            if (sourceWindow != frame) {
                return false;
            }
            char keyChar = e.getKeyChar();
            if (keyChar == '+' || keyChar == '=') {
                controlPanel.stepSpeedFromInput(1);
                return true;
            }
            return false;
        };
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(plusSpeedKeyDispatcher);
    }

    private void uninstallPlusSpeedKeyDispatcher() {
        if (plusSpeedKeyDispatcher != null) {
            KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(plusSpeedKeyDispatcher);
            plusSpeedKeyDispatcher = null;
        }
    }
    
    private void updateGameAreaSize() {
        if (gameAreaPanel != null && gameScrollPane != null) {
            java.awt.Dimension viewportSize = gameScrollPane.getViewport().getSize();
            gameAreaPanel.refreshSize(viewportSize.width, viewportSize.height);
        }
    }

    public void onWindowGeometryChanged() {
        SwingUtilities.invokeLater(() -> {
            revalidate();
            repaint();
            if (engineStarted) {
                updateGameAreaSize();
            }
        });
    }

    @Override
    protected void initLayout() {
        add(createNorthPanel(), BorderLayout.NORTH);
        add(createCenterPanel(), BorderLayout.CENTER); 
        if (controlPanel != null) {
            add(controlPanel, BorderLayout.SOUTH);
        }
    }

    private JPanel createNorthPanel() {
        statusIndicator.setOpaque(true);
        statusIndicator.setBackground(AssetStyles.BACKGROUND_SECONDARY);
        statusIndicator.setPreferredSize(new Dimension(12, 12));
        JPanel north = new JPanel(new FlowLayout(FlowLayout.LEFT));
        north.add(statusIndicator);
        north.add(statusLabel);
        return north;
    }

   private JPanel createCenterPanel() {
        JPanel center = new JPanel(new GridBagLayout());
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.gridy = 0;
        gbc.weighty = 1.0; 
        gbc.fill = GridBagConstraints.BOTH;

        // --- Colony Panel (Left) ---
        colonyPanel.setPreferredSize(new Dimension(200, 0));
        colonyPanel.setMinimumSize(new Dimension(200, 0));
        gbc.gridx = 0;
        gbc.weightx = 0.0; 
        center.add(colonyPanel, gbc);

        // --- Game Area (Middle) ---
        gameScrollPane.setPreferredSize(new Dimension(100, 0));
        gbc.gridx = 1;
        gbc.weightx = 0.6; 
        center.add(gameScrollPane, gbc); 

        // --- Right Panel Container (World + Alert + Minimap + Music) ---
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setOpaque(false);
        rightPanel.setPreferredSize(new Dimension(230, 0));
        rightPanel.setMinimumSize(new Dimension(230, 0));
        rightPanel.add(worldPanel, BorderLayout.NORTH);

        JPanel alertAndMusic = new JPanel(new BorderLayout());
        alertAndMusic.setOpaque(false);
        alertAndMusic.add(alertPanel, BorderLayout.CENTER);

        JPanel miniMapAndMusic = new JPanel(new BorderLayout());
        miniMapAndMusic.setOpaque(false);
        miniMapAndMusic.add(miniMapPanel, BorderLayout.CENTER);
        miniMapAndMusic.add(musicPanel, BorderLayout.SOUTH);
        alertAndMusic.add(miniMapAndMusic, BorderLayout.SOUTH);
        rightPanel.add(alertAndMusic, BorderLayout.CENTER); 

        gbc.gridx = 2;
        gbc.weightx = 0.0;
        center.add(rightPanel, gbc);
        
        return center;
    }

    // --- Dialog Methods ---
    private void showHatchRateDialog() {
        Engine engine = frame.getEngine();
        Colony colony = getColonyFromEngine(engine);
        if (colony == null || !colony.belongsToPlayerDynasty()) return;
        clearUnlockNudge(ActionTarget.HATCH_RATES);
        
        if (hatchDialog != null && hatchDialog.isShowing()) {
            hatchDialog.dispose();
            return;
        }
        
        if (hatchDialog != null) {
            hatchDialog.dispose();
        }
        hatchDialog = new HatchRateDialog(frame, colony);
        hatchDialog.showDialog();
    }

    private void showRoleManagementDialog(int tabType) {
        Engine engine = frame.getEngine();
        Colony colony = getColonyFromEngine(engine);
        if (colony == null || !colony.belongsToPlayerDynasty()) return;
        clearUnlockNudge(roleActionForTab(tabType));
        
        if (roleDialog != null && roleDialog.getColony() != colony) {
            roleDialog.dispose();
            roleDialog = null;
        }

        if (roleDialog != null && roleDialog.isTabOpen(tabType)) {
            roleDialog.dispose();
            return;
        }

        if (roleDialog != null && roleDialog.isShowing()) {
            roleDialog.selectTab(tabType);
            roleDialog.requestFocus();
            return;
        }
        
        if (roleDialog != null) {
            roleDialog.dispose();
        }
        roleDialog = new RoleManagementDialog(frame, colony);
        roleDialog.showDialog(tabType);
    }

    private void showResearchDialog() {
        showUpgradeDialog(UpgradeDialog.TAB_RESEARCH);
    }
    
    private void showBuildDialog() {
        showUpgradeDialog(UpgradeDialog.TAB_BUILD);
    }

    private void showAssimilationDialog() {
        showUpgradeDialog(UpgradeDialog.TAB_ASSIMILATION);
    }

    private void showSynergyDialog() {
        showUpgradeDialog(UpgradeDialog.TAB_SYNERGY);
    }

    private void showUpgradeDialog(int tabType) {
        Engine engine = frame.getEngine();
        Colony colony = getColonyFromEngine(engine);
        if (colony == null || !colony.belongsToPlayerDynasty()) return;
        clearUnlockNudge(upgradeActionForTab(tabType));

        if (upgradeDialog != null && (!upgradeDialog.isDialogAlive() || upgradeDialog.getColony() != colony)) {
            upgradeDialog.dispose();
            upgradeDialog = null;
        }

        if (upgradeDialog != null && upgradeDialog.isTabOpen(tabType)) {
            upgradeDialog.requestClose();
            return;
        }

        if (upgradeDialog != null && upgradeDialog.isShowing()) {
            upgradeDialog.setTab(tabType);
            upgradeDialog.requestFocus();
            return;
        }

        if (upgradeDialog == null) {
            upgradeDialog = new UpgradeDialog(frame, colony, engine);
        }
        upgradeDialog.showDialog(tabType);
    }

    private void showAbilitiesDialog() {
        Engine engine = frame.getEngine();
        Colony colony = getColonyFromEngine(engine);
        if (colony == null || !colony.belongsToPlayerDynasty()) return;
        clearUnlockNudge(ActionTarget.ABILITIES);
        
        if (abilitiesDialog != null && abilitiesDialog.isShowing()) {
            abilitiesDialog.dispose();
            return;
        }
        
        if (abilitiesDialog != null) {
            abilitiesDialog.dispose();
        }
        abilitiesDialog = new AbilitiesDialog(frame, colony);
        abilitiesDialog.showDialog();
    }

    private void showHuntsDialog() {
        if (critterManagementDialog != null && critterManagementDialog.isShowing()) {
            critterManagementDialog.dispose();
            return;
        }
        showCritterManagementDialog(CritterManagementDialog.TAB_HUNTS);
    }

    private void showCritterManagementDialog(int tab) {
        Engine engine = frame.getEngine();
        Colony colony = getColonyFromEngine(engine);
        if (colony == null || !colony.belongsToPlayerDynasty()) {
            return;
        }
        if (tab == CritterManagementDialog.TAB_HUNTS) {
            clearUnlockNudge(ActionTarget.HUNTS);
        }
        if (critterManagementDialog != null && critterManagementDialog.isShowing()) {
            critterManagementDialog.selectTab(tab);
            critterManagementDialog.toFront();
            critterManagementDialog.liveUpdate();
            return;
        }
        if (critterManagementDialog != null) {
            critterManagementDialog.dispose();
        }
        critterManagementDialog = new CritterManagementDialog(
                frame, colony, engine, this::showHuntBattleDialog, this::showInvasionBattleDialog);
        critterManagementDialog.showDialog();
        critterManagementDialog.selectTab(tab);
    }

    private void handleAlertClick(String alertKey) {
        if ("INVASION".equals(alertKey) || "INVASION_OK".equals(alertKey) || "INVASION_FAIL".equals(alertKey)) {
            showCritterManagementDialog(CritterManagementDialog.TAB_INVASIONS);
            return;
        }
        if ("HUNT".equals(alertKey) || "HUNT_OK".equals(alertKey) || "HUNT_FAIL".equals(alertKey)) {
            showCritterManagementDialog(CritterManagementDialog.TAB_HUNTS);
        }
    }

    private void handleAlertAction(AlertPanel.Alert alert) {
        if (alert == null || alert.key == null) {
            return;
        }
        if (alert.key.startsWith("UNLOCK:")) {
            try {
                ActionTarget target = ActionTarget.valueOf(alert.key.substring("UNLOCK:".length()));
                if (alertManager != null) {
                    alertManager.dismissAlert(alert.key);
                }
                openActionTarget(target);
            } catch (IllegalArgumentException ignored) {
            }
            return;
        }
        if (alert.targetColonyId > 0) {
            Engine engine = frame.getEngine();
            Dynasty playerDynasty = resolvePlayerDynasty(engine);
            if (playerDynasty != null) {
                Colony current = getColonyFromEngine(engine);
                for (Colony candidate : playerDynasty.getColonies()) {
                    if (candidate != null && candidate.getId() == alert.targetColonyId) {
                        if (candidate != current) {
                            handleGoToColony(candidate);
                        }
                        break;
                    }
                }
            }
        }
        switch (alert.key) {
            case "RESEARCH" -> showResearchDialog();
            case "BUILD", "SUCC" -> showBuildDialog();
            case "HUNT", "HUNT_OK", "HUNT_FAIL" -> showCritterManagementDialog(CritterManagementDialog.TAB_HUNTS);
            case "INVASION", "INVASION_OK", "INVASION_FAIL" ->
                    showCritterManagementDialog(CritterManagementDialog.TAB_INVASIONS);
            case "WAR" -> showWarDialog();
            case "TRADE" -> showTradeDialog();
            case "REBEL", "DYN", "PROMO" -> showDynastyDialog();
            case "NUPTIAL" -> {
                Colony colony = getColonyFromEngine(frame.getEngine());
                if (colony != null && colony.hasUpgrade(GameUnlocks.ABILITY_ABILITY)) {
                    showAbilitiesDialog();
                } else {
                    showMapDialog();
                }
            }
            case "STARVE", "DEAD", "COMP" -> showRoleManagementDialog(0);
            case "DISASTER" -> {
            }
            case "DEATH", "WARN", "FAIL", "AUTO", "INFO" -> showStatsDialogTab(StatsDialog.TAB_COLONY_LOG);
            default -> {
            }
        }
    }

    private void showStatsDialogTab(int tabIndex) {
        Engine engine = frame.getEngine();
        Colony colony = getColonyFromEngine(engine);
        if (colony == null || colony.getDynasty() == null) {
            return;
        }
        if (statsDialog != null && statsDialog.isShowing()) {
            statsDialog.selectTab(tabIndex);
            statsDialog.toFront();
            statsDialog.liveUpdate();
            return;
        }
        if (statsDialog != null) {
            statsDialog.dispose();
        }
        statsDialog = new StatsDialog(frame, colony, engine);
        statsDialog.selectTab(tabIndex);
        statsDialog.showDialog();
    }

    private void showInvasionBattleDialog(Colony colony, int alertId) {
        Engine engine = frame.getEngine();
        if (colony == null || engine == null || alertId <= 0) {
            return;
        }
        if (invasionBattleDialog != null && invasionBattleDialog.isShowing()
                && invasionBattleDialog.getAlertId() == alertId) {
            invasionBattleDialog.liveUpdate();
            invasionBattleDialog.toFront();
            return;
        }
        if (invasionBattleDialog != null) {
            invasionBattleDialog.dispose();
        }
        invasionBattleDialog = new InvasionBattleDialog(frame, colony, engine, alertId);
        invasionBattleDialog.showDialog();
    }

    private void showHuntBattleDialog(Colony colony, int targetId) {
        Engine engine = frame.getEngine();
        if (colony == null || engine == null || targetId <= 0) {
            return;
        }
        if (huntBattleDialog != null && huntBattleDialog.isShowing()
                && huntBattleDialog.getTargetId() == targetId) {
            huntBattleDialog.liveUpdate();
            huntBattleDialog.toFront();
            return;
        }
        if (huntBattleDialog != null) {
            huntBattleDialog.dispose();
        }
        huntBattleDialog = new HuntBattleDialog(frame, colony, engine, targetId);
        huntBattleDialog.showDialog();
    }

    private void showMapDialog() {
        Engine engine = frame.getEngine();
        World world = engine != null ? engine.getWorld() : null;
        if (world == null) return;
        
        if (mapDialog != null && mapDialog.isShowing()) {
            mapDialog.dispose();
            return;
        }
        
        openMapDialog(world);
    }

    private void openMapDialogFromMiniMap() {
        Engine engine = frame.getEngine();
        World world = engine != null ? engine.getWorld() : null;
        if (world == null) {
            return;
        }
        if (mapDialog != null && mapDialog.isShowing()) {
            mapDialog.toFront();
            return;
        }
        openMapDialog(world);
    }

    private void openMapDialog(World world) {
        clearUnlockNudge(ActionTarget.WORLD_MAP);
        Engine engine = frame.getEngine();
        if (mapDialog != null && (mapDialog.getOwner() != frame || mapDialog.getWorld() != world)) {
            mapDialog.dispose();
            mapDialog = null;
        }
        if (mapDialog == null) {
            mapDialog = new MapDialog(frame, engine, world, this::refreshAllGUIData, this::showWarDialog, this::handleBackButtonFromMap);
        } else {
            mapDialog.bindWorld(world);
        }
        mapDialog.showDialog();
    }

    private void showStatsDialog() {
        Engine engine = frame.getEngine();
        Colony colony = getColonyFromEngine(engine);
        if (colony == null || colony.getDynasty() == null) return;

        if (statsDialog != null && statsDialog.isShowing()) {
            statsDialog.dispose();
            return;
        }

        if (statsDialog != null) {
            statsDialog.dispose();
        }
        
        statsDialog = new StatsDialog(frame, colony, engine);
        statsDialog.showDialog();
    }

    private Dynasty resolvePlayerDynasty(Engine engine) {
        if (engine == null) {
            return null;
        }
        World world = engine.getWorld();
        if (world != null) {
            Dynasty playerDynasty = world.findPlayerDynasty();
            if (playerDynasty != null) {
                return playerDynasty;
            }
        }
        Colony colony = getColonyFromEngine(engine);
        return colony != null ? colony.getDynasty() : null;
    }

    private void showDynastyDialog() {
        Engine engine = frame.getEngine();
        Dynasty playerDynasty = resolvePlayerDynasty(engine);
        if (playerDynasty == null) return;
        clearUnlockNudge(ActionTarget.DYNASTY);

        if (dynastyDialog != null && dynastyDialog.getDynasty() != playerDynasty) {
            dynastyDialog.dispose();
            dynastyDialog = null;
        }

        if (dynastyDialog != null && dynastyDialog.isTabOpen(DynastyManagementDialog.TAB_OVERVIEW)) {
            dynastyDialog.dispose();
            return;
        }

        if (dynastyDialog != null && dynastyDialog.isShowing()) {
            dynastyDialog.setTab(DynastyManagementDialog.TAB_OVERVIEW);
            dynastyDialog.requestFocus();
            return;
        }

        if (dynastyDialog != null) {
            dynastyDialog.dispose();
        }

        dynastyDialog = new DynastyManagementDialog(frame, playerDynasty, engine, this::handleGoToColony,
                this::showWarRolesFromManagement, this::showWarBattle, this::showConvoyView);
        dynastyDialog.showDialog(DynastyManagementDialog.TAB_OVERVIEW);
    }

    private void showWarDialog() {
        showDynastyWarsTab();
    }

    private void showDynastyWarsTab() {
        Engine engine = frame.getEngine();
        Dynasty playerDynasty = resolvePlayerDynasty(engine);
        if (playerDynasty == null) {
            return;
        }
        clearUnlockNudge(ActionTarget.WARS);

        if (dynastyDialog != null && dynastyDialog.getDynasty() != playerDynasty) {
            dynastyDialog.dispose();
            dynastyDialog = null;
        }

        if (dynastyDialog != null && dynastyDialog.isTabOpen(DynastyManagementDialog.TAB_WARS)) {
            dynastyDialog.dispose();
            return;
        }

        if (dynastyDialog != null && dynastyDialog.isShowing()) {
            dynastyDialog.setTab(DynastyManagementDialog.TAB_WARS);
            dynastyDialog.requestFocus();
            return;
        }

        if (dynastyDialog != null) {
            dynastyDialog.dispose();
        }

        dynastyDialog = new DynastyManagementDialog(frame, playerDynasty, engine, this::handleGoToColony,
                this::showWarRolesFromManagement, this::showWarBattle, this::showConvoyView);
        dynastyDialog.showDialog(DynastyManagementDialog.TAB_WARS);
    }

    private void showWarRolesFromManagement() {
        showRoleManagementDialog(RoleManagementDialog.TAB_WORKER);
    }

    private void showWarBattle(War war) {
        if (war == null || !war.isActive()) {
            return;
        }
        Engine engine = frame.getEngine();
        if (engine == null || engine.getWorld() == null) {
            return;
        }
        if (warBattleDialog != null && warBattleDialog.isShowing()) {
            warBattleDialog.dispose();
        }
        if (warBattleDialog != null) {
            warBattleDialog.dispose();
        }
        warBattleDialog = new WarBattleDialog(frame, war, engine);
        warBattleDialog.showDialog();
    }

    private void showConvoyView(Trade trade) {
        if (trade == null) {
            return;
        }
        Engine engine = frame.getEngine();
        if (engine == null || engine.getWorld() == null) {
            return;
        }
        if (convoyDialog != null && convoyDialog.isShowing()) {
            convoyDialog.dispose();
        }
        if (convoyDialog != null) {
            convoyDialog.dispose();
        }
        convoyDialog = new ConvoyDialog(frame, trade, engine);
        convoyDialog.showDialog();
    }

    private void showDynastyDialogTab(int tabIndex) {
        Engine engine = frame.getEngine();
        Dynasty playerDynasty = resolvePlayerDynasty(engine);
        if (playerDynasty == null) return;
        clearUnlockNudge(dynastyActionForTab(tabIndex));

        if (dynastyDialog != null && dynastyDialog.getDynasty() != playerDynasty) {
            dynastyDialog.dispose();
            dynastyDialog = null;
        }

        if (dynastyDialog != null && dynastyDialog.isTabOpen(tabIndex)) {
            dynastyDialog.requestFocus();
            return;
        }

        if (dynastyDialog != null && dynastyDialog.isShowing()) {
            dynastyDialog.setTab(tabIndex);
            dynastyDialog.requestFocus();
            return;
        }

        if (dynastyDialog != null) {
            dynastyDialog.dispose();
        }

        dynastyDialog = new DynastyManagementDialog(frame, playerDynasty, engine, this::handleGoToColony,
                this::showWarRolesFromManagement, this::showWarBattle, this::showConvoyView);
        dynastyDialog.showDialog(tabIndex);
    }

    private void showTradeDialog() {
        Engine engine = frame.getEngine();
        Dynasty playerDynasty = resolvePlayerDynasty(engine);
        if (playerDynasty == null) return;
        clearUnlockNudge(ActionTarget.TRADE);

        if (dynastyDialog != null && dynastyDialog.getDynasty() != playerDynasty) {
            dynastyDialog.dispose();
            dynastyDialog = null;
        }

        if (dynastyDialog != null && dynastyDialog.isTabOpen(DynastyManagementDialog.TAB_TRADE)) {
            dynastyDialog.dispose();
            return;
        }

        if (dynastyDialog != null && dynastyDialog.isShowing()) {
            dynastyDialog.setTab(DynastyManagementDialog.TAB_TRADE);
            dynastyDialog.requestFocus();
            return;
        }

        if (dynastyDialog != null) {
            dynastyDialog.dispose();
        }

        dynastyDialog = new DynastyManagementDialog(frame, playerDynasty, engine, this::handleGoToColony,
                this::showWarRolesFromManagement, this::showWarBattle, this::showConvoyView);
        dynastyDialog.showDialog(DynastyManagementDialog.TAB_TRADE);
    }

    private void showDiplomacyDialog() {
        Engine engine = frame.getEngine();
        Dynasty playerDynasty = resolvePlayerDynasty(engine);
        if (playerDynasty == null) {
            return;
        }
        clearUnlockNudge(ActionTarget.DIPLOMACY);

        if (dynastyDialog != null && dynastyDialog.getDynasty() != playerDynasty) {
            dynastyDialog.dispose();
            dynastyDialog = null;
        }

        if (dynastyDialog != null && dynastyDialog.isTabOpen(DynastyManagementDialog.TAB_DIPLOMACY)) {
            dynastyDialog.dispose();
            return;
        }

        if (dynastyDialog != null && dynastyDialog.isShowing()) {
            dynastyDialog.setTab(DynastyManagementDialog.TAB_DIPLOMACY);
            dynastyDialog.requestFocus();
            return;
        }

        if (dynastyDialog != null) {
            dynastyDialog.dispose();
        }

        dynastyDialog = new DynastyManagementDialog(frame, playerDynasty, engine, this::handleGoToColony,
                this::showWarRolesFromManagement, this::showWarBattle, this::showConvoyView);
        dynastyDialog.showDialog(DynastyManagementDialog.TAB_DIPLOMACY);
    }

    private void showSettingsDialog() {
        Engine engine = frame.getEngine();
        if (engine == null) return;

        if (settingsDialog != null && settingsDialog.isShowing()) {
            settingsDialog.dispose();
            return;
        }

        if (settingsDialog != null) {
            settingsDialog.dispose();
        }

        settingsDialog = new SettingsPanel.SettingsDialog(frame, engine);
        settingsDialog.showDialog();
    }

    private void showHelpDialog() {
        if (helpDialog != null && helpDialog.isShowing()) {
            helpDialog.dispose();
            return;
        }

        if (helpDialog != null) {
            helpDialog.dispose();
        }

        helpDialog = new HelpPanel.HelpDialog(frame);
        helpDialog.showDialog();
    }

    public void showHelpDialog(int tabIndex) {
        if (helpDialog != null && helpDialog.isShowing()) {
            helpDialog.selectTab(tabIndex);
            helpDialog.toFront();
            return;
        }
        if (helpDialog != null) {
            helpDialog.dispose();
        }
        helpDialog = new HelpPanel.HelpDialog(frame);
        helpDialog.selectTab(tabIndex);
        helpDialog.showDialog();
    }

    public Component resolveHudTarget(HudTarget target) {
        if (target == null) {
            return null;
        }
        return switch (target) {
            case VIEWPORT -> gameScrollPane;
            case COLONY_PANEL -> colonyPanel;
            case WORLD_PANEL -> worldPanel;
            case ALERT_PANEL -> alertPanel;
            case MINIMAP_PANEL -> miniMapPanel;
            case CONTROL_BAR -> controlPanel;
            case MENU_BUTTON -> controlPanel != null ? controlPanel.getMenuButton() : null;
        };
    }

    public void openActionTarget(ActionTarget target) {
        if (target == null || target == ActionTarget.NONE) {
            return;
        }
        clearUnlockNudge(target);
        switch (target) {
            case ROLES_WORKER -> showRoleManagementDialog(RoleManagementDialog.TAB_WORKER);
            case ROLES_SOLDIER -> showRoleManagementDialog(RoleManagementDialog.TAB_SOLDIER);
            case ROLES_MAJOR -> showRoleManagementDialog(RoleManagementDialog.TAB_MAJOR);
            case ROLES_PRINCESS -> showRoleManagementDialog(RoleManagementDialog.TAB_PRINCESS);
            case ROLES_QUEEN -> showRoleManagementDialog(RoleManagementDialog.TAB_QUEEN);
            case HATCH_RATES -> showHatchRateDialog();
            case RESEARCH -> showResearchDialog();
            case BUILD -> showBuildDialog();
            case ASSIMILATION -> showAssimilationDialog();
            case SYNERGY -> showSynergyDialog();
            case ABILITIES -> showAbilitiesDialog();
            case HUNTS -> showCritterManagementDialog(CritterManagementDialog.TAB_HUNTS);
            case DYNASTY -> showDynastyDialog();
            case TRADE -> showTradeDialog();
            case DIPLOMACY -> showDiplomacyDialog();
            case WARS -> showWarDialog();
            case WORLD_MAP -> showMapDialog();
            default -> {
            }
        }
    }

    public void markActionNew(ActionTarget target) {
        if (controlPanel != null && target != null && target != ActionTarget.NONE) {
            controlPanel.markActionNew(target);
        }
    }

    public void clearUnlockNudge(ActionTarget target) {
        if (target == null || target == ActionTarget.NONE) {
            return;
        }
        if (controlPanel != null) {
            controlPanel.clearActionNew(target);
        }
        if (alertManager != null) {
            String key = TriggerTutorialCatalog.unlockAlertKey(target);
            if (key != null) {
                alertManager.dismissAlert(key);
            }
        }
    }

    public void postUnlockAlert(ActionTarget target, String title, String message, ImageIcon icon, boolean persistent) {
        if (alertManager == null) {
            return;
        }
        String key = TriggerTutorialCatalog.unlockAlertKey(target);
        if (key == null) {
            return;
        }
        String rowText = LanguageStrings.format(
                persistent ? LanguageStrings.SPOTLIGHT_UNLOCK_NUDGE_FMT : LanguageStrings.SPOTLIGHT_UNLOCK_ALERT_FMT,
                title);
        String tooltip = message != null && !message.isBlank() ? title + ": " + message : rowText;
        alertManager.postUnlockAlert(key, rowText, tooltip, icon, persistent);
    }

    public void startTutorialSpotlightTour() {
        List<SpotlightStep> steps = List.of(
                new SpotlightStep(
                        LanguageStrings.get(LanguageStrings.SPOTLIGHT_TOUR_VIEWPORT_TITLE),
                        LanguageStrings.get(LanguageStrings.SPOTLIGHT_TOUR_VIEWPORT_BODY),
                        null,
                        "Z",
                        () -> gameScrollPane,
                        null, null, null, null, null),
                new SpotlightStep(
                        LanguageStrings.get(LanguageStrings.SPOTLIGHT_TOUR_COLONY_TITLE),
                        LanguageStrings.get(LanguageStrings.SPOTLIGHT_TOUR_COLONY_BODY),
                        GameConstants.CLASS_WORKER.getIcon(),
                        "Q - T / P",
                        () -> colonyPanel,
                        null, null, null, null, null),
                new SpotlightStep(
                        LanguageStrings.get(LanguageStrings.SPOTLIGHT_TOUR_WORLD_TITLE),
                        LanguageStrings.get(LanguageStrings.SPOTLIGHT_TOUR_WORLD_BODY),
                        GameConstants.WEATHER_CLEAR.getIcon(),
                        null,
                        () -> worldPanel,
                        null, null, null, null, null),
                new SpotlightStep(
                        LanguageStrings.get(LanguageStrings.SPOTLIGHT_TOUR_ALERTS_TITLE),
                        LanguageStrings.get(LanguageStrings.SPOTLIGHT_TOUR_ALERTS_BODY),
                        GameConstants.REPUTATION_NEUTRAL.getIcon(),
                        null,
                        () -> alertPanel,
                        null, null, null, null, null),
                new SpotlightStep(
                        LanguageStrings.get(LanguageStrings.SPOTLIGHT_TOUR_MINIMAP_TITLE),
                        LanguageStrings.get(LanguageStrings.SPOTLIGHT_TOUR_MINIMAP_BODY),
                        GameConstants.ROLE_EXPLORER.getIcon(),
                        "M",
                        () -> miniMapPanel,
                        null, null, null, null, null),
                new SpotlightStep(
                        LanguageStrings.get(LanguageStrings.SPOTLIGHT_TOUR_CONTROLS_TITLE),
                        LanguageStrings.get(LanguageStrings.SPOTLIGHT_TOUR_CONTROLS_BODY),
                        GameConstants.ICON_SPEED_PLAY,
                        "Space / + / -",
                        () -> controlPanel,
                        null, null, null, null, null),
                new SpotlightStep(
                        LanguageStrings.get(LanguageStrings.SPOTLIGHT_TOUR_MENU_TITLE),
                        LanguageStrings.get(LanguageStrings.SPOTLIGHT_TOUR_MENU_BODY),
                        GameConstants.ICON_SOCIAL_HELP,
                        "ESC / G",
                        () -> controlPanel != null ? controlPanel.getMenuButton() : null,
                        null, null, null, null, null));
        frame.startSpotlightTour(steps);
    }

    private static ActionTarget roleActionForTab(int tabType) {
        return switch (tabType) {
            case RoleManagementDialog.TAB_SOLDIER -> ActionTarget.ROLES_SOLDIER;
            case RoleManagementDialog.TAB_MAJOR -> ActionTarget.ROLES_MAJOR;
            case RoleManagementDialog.TAB_PRINCESS -> ActionTarget.ROLES_PRINCESS;
            case RoleManagementDialog.TAB_QUEEN -> ActionTarget.ROLES_QUEEN;
            default -> ActionTarget.ROLES_WORKER;
        };
    }

    private static ActionTarget upgradeActionForTab(int tabType) {
        return switch (tabType) {
            case UpgradeDialog.TAB_BUILD -> ActionTarget.BUILD;
            case UpgradeDialog.TAB_ASSIMILATION -> ActionTarget.ASSIMILATION;
            case UpgradeDialog.TAB_SYNERGY -> ActionTarget.SYNERGY;
            default -> ActionTarget.RESEARCH;
        };
    }

    private static ActionTarget dynastyActionForTab(int tabIndex) {
        return switch (tabIndex) {
            case DynastyManagementDialog.TAB_TRADE -> ActionTarget.TRADE;
            case DynastyManagementDialog.TAB_DIPLOMACY -> ActionTarget.DIPLOMACY;
            case DynastyManagementDialog.TAB_WARS -> ActionTarget.WARS;
            default -> ActionTarget.DYNASTY;
        };
    }

    public void refreshHelpDialogIfOpen() {
        if (helpDialog != null) {
            helpDialog.markDirty();
            if (helpDialog.isShowing()) {
                helpDialog.refreshFromDiscoveryChange();
            }
        }
    }

    private void handleGoToColony(Colony target) {
        Engine engine = frame.getEngine();
        if (engine == null || engine.getWorld() == null) return;
        
        World world = engine.getWorld();
        if (world.getHexes() != null) {
            for (Hex hex : world.getHexes()) {
                if (hex.getColony() == target) {
                    world.changeActiveHex(hex);
                    
                    if (gameAreaPanel != null) {
                        gameAreaPanel.setColony(target);
                        gameAreaPanel.resetView(); 
                    }
                    
                    refreshAllGUIData();
                    updateGameAreaSize();
                    centerOverworldScroll();

                    if (triggerManager != null && target != null && target.belongsToPlayerDynasty()) {
                        triggerManager.setPlayerColony(target);
                    }
                    break;
                }
            }
        }
    }
    
    private Colony getColonyFromEngine(Engine engine) {
        return engine != null && engine.getWorld() != null && engine.getWorld().getActiveHex() != null ? engine.getWorld().getActiveHex().getColony() : null;
    }
    
    public boolean isEngineStarted() { return engineStarted; }

    // --- Cleanup Methods ---
    public boolean handleEscapeKey() {
        if (frame.isSpotlightActive()) {
            frame.dismissSpotlight();
            return true;
        }
        Engine engine = frame.getEngine();
        if (engine == null || !engine.isEscapeKeyGameActions() || !engineStarted) {
            return false;
        }
        if (closeVisibleDialogs()) {
            return true;
        }
        if (controlPanel != null) {
            controlPanel.toggleGameMenu();
            return true;
        }
        return false;
    }

    private boolean closeVisibleDialogs() {
        boolean closed = false;
        if (convoyDialog != null && convoyDialog.isShowing()) {
            convoyDialog.dispose();
            convoyDialog = null;
            closed = true;
        }
        if (warBattleDialog != null && warBattleDialog.isShowing()) {
            warBattleDialog.dispose();
            warBattleDialog = null;
            closed = true;
        }
        if (closed) {
            return true;
        }
        if (hatchDialog != null && hatchDialog.isShowing()) {
            hatchDialog.dispose();
            hatchDialog = null;
            closed = true;
        }
        if (roleDialog != null && roleDialog.isShowing()) {
            roleDialog.dispose();
            roleDialog = null;
            closed = true;
        }
        if (upgradeDialog != null && upgradeDialog.isShowing()) {
            upgradeDialog.dispose();
            upgradeDialog = null;
            closed = true;
        }
        if (abilitiesDialog != null && abilitiesDialog.isShowing()) {
            abilitiesDialog.dispose();
            abilitiesDialog = null;
            closed = true;
        }
        if (mapDialog != null && mapDialog.isShowing()) {
            mapDialog.dispose();
            mapDialog = null;
            closed = true;
        }
        if (statsDialog != null && statsDialog.isShowing()) {
            statsDialog.dispose();
            statsDialog = null;
            closed = true;
        }
        if (dynastyDialog != null && dynastyDialog.isShowing()) {
            dynastyDialog.dispose();
            dynastyDialog = null;
            closed = true;
        }
        if (settingsDialog != null && settingsDialog.isShowing()) {
            settingsDialog.dispose();
            settingsDialog = null;
            closed = true;
        }
        if (helpDialog != null && helpDialog.isShowing()) {
            helpDialog.dispose();
            helpDialog = null;
            closed = true;
        }
        if (huntBattleDialog != null && huntBattleDialog.isShowing()) {
            huntBattleDialog.requestClose();
            huntBattleDialog = null;
            closed = true;
        }
        if (invasionBattleDialog != null && invasionBattleDialog.isShowing()) {
            invasionBattleDialog.requestClose();
            invasionBattleDialog = null;
            closed = true;
        }
        if (critterManagementDialog != null && critterManagementDialog.isShowing()) {
            critterManagementDialog.requestClose();
            critterManagementDialog = null;
            closed = true;
        }
        if (!closed && frame.getDialogOverlayHost() != null && frame.getDialogOverlayHost().hasActiveDialog()) {
            InWindowDialog top = frame.getDialogOverlayHost().getTopDialog();
            if (top != null) {
                top.dispose();
                closed = true;
            }
        }
        return closed;
    }

    private void disposeAllDialogs() {
        if (hatchDialog != null) { hatchDialog.dispose(); hatchDialog = null; }
        if (roleDialog != null) { roleDialog.dispose(); roleDialog = null; }
        if (upgradeDialog != null) { upgradeDialog.dispose(); upgradeDialog = null; }
        if (abilitiesDialog != null) { abilitiesDialog.dispose(); abilitiesDialog = null; }
        if (critterManagementDialog != null) { critterManagementDialog.dispose(); critterManagementDialog = null; }
        if (huntBattleDialog != null) { huntBattleDialog.dispose(); huntBattleDialog = null; }
        if (invasionBattleDialog != null) { invasionBattleDialog.dispose(); invasionBattleDialog = null; }
        if (mapDialog != null) { mapDialog.dispose(); mapDialog = null; }
        if (statsDialog != null) { statsDialog.dispose(); statsDialog = null; }
        if (dynastyDialog != null) { dynastyDialog.dispose(); dynastyDialog = null; }
        if (warBattleDialog != null) { warBattleDialog.dispose(); warBattleDialog = null; }
        if (convoyDialog != null) { convoyDialog.dispose(); convoyDialog = null; }
        if (settingsDialog != null) { settingsDialog.dispose(); settingsDialog = null; }
        if (helpDialog != null) { helpDialog.dispose(); helpDialog = null; }
        if (frame.getDialogOverlayHost() != null) {
            frame.getDialogOverlayHost().disposeAll();
        }
    }

    public void endSession() {
        cleanupSession(false);
    }

    public void endSessionForExit() {
        cleanupSession(true);
    }

    private void cleanupSession() {
        cleanupSession(false);
    }

    private void cleanupSession(boolean exitingApp) {
        Engine eng = frame.getEngine();
        if (eng != null) {
            eng.pauseAndWaitForIdle(exitingApp ? 150L : 1500L);
        }
        frame.dismissSpotlightSilently();
        if (!exitingApp && controlPanel != null) {
            controlPanel.clearAllNewBadges();
        }
        cancelLoadWorker();
        uninstallPlusSpeedKeyDispatcher();
        disposeAllDialogs();
        unregisterTickListeners();
        if (triggerManager != null) {
            triggerManager.unregisterListeners();
            triggerManager = null;
        }
        alertManager = null;
        lastPeaceOfferPromptWarId = -1;
        lastStaticActiveHex = null;

        if (!exitingApp && gameAreaPanel != null) {
            stopOverworldSpring();
            overworldPanDragging = false;
            overworldPanLastScreen = null;
            gameAreaPanel.resetView();
        }
        if (!exitingApp && colonyPanel != null) colonyPanel.reset();
        if (!exitingApp && worldPanel != null) worldPanel.reset();
        if (!exitingApp && alertPanel != null) alertPanel.updateAlerts(new ArrayList<>());
        if (!exitingApp && miniMapPanel != null) miniMapPanel.reset();

        HuntCreatureCombatService.clearAll();
        WarCreatureCombatService.clearAll();
        if (eng != null) {
            eng.pauseEngine();
            eng.flushGlossaryDiscoveries();
            eng.getGlobalStatsService().stopSessionClock();
            eng.flushGlobalStats();
            eng.setCheatRevealMap(false);
            eng.setWorld(null);
        }
        if (!exitingApp) {
            updateStatusIndicator(true);
            if (controlPanel != null) {
                controlPanel.setPlayPauseButtonText(true);
            }
        }

        this.engineStarted = false;
        frame.clearFocusPauseState();
        if (!exitingApp) {
            statusLabel.setText(LanguageStrings.get(LanguageStrings.UI_NOT_STARTED));
        }
    }

    private void handleBackButton() {
        handleBackButton(false);
    }

    private void handleBackButtonFromMap() {
        handleBackButton(true);
    }

    private void handleBackButton(boolean confirmedFromMap) {
        Engine engine = frame.getEngine();
        if (!confirmedFromMap && engine != null && engine.getWorld() != null && engine.getWorld().isSpectatorMode()
                && (mapDialog == null || !mapDialog.isShowing())) {
            int res = UiOptionPane.showConfirmDialog(
                    frame,
                    LanguageStrings.get(LanguageStrings.UI_CONFIRM_EXIT_MSG),
                    LanguageStrings.get(LanguageStrings.UI_CONFIRM_EXIT_TITLE),
                    JOptionPane.YES_NO_OPTION);
            if (res != JOptionPane.YES_OPTION) {
                return;
            }
        }
        if (engine != null) {
            engine.pauseAndWaitForIdle(1500L);
        }

        World worldToSave = null;
        int slotId = 0;
        String saveName = null;
        SaveManager sm = engine != null ? engine.getSaveManager() : null;

        try {
            if (engine != null && engine.getWorld() != null) {
                World w = engine.getWorld();
                slotId = w.getSaveSlotId();
                if (slotId > 0 && sm != null) {
                    worldToSave = w;
                    Savefile existing = sm.loadSlotMetadata(slotId);
                    saveName = (existing != null && existing.getName() != null && !existing.getName().trim().isEmpty())
                            ? existing.getName()
                            : LanguageStrings.format(LanguageStrings.SAVE_DEFAULT_NAME_FMT, slotId);
                } else if (sm != null) {
                    sm.saveWorldToSlot(w, 0);
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }

        cleanupSession();

        SaveSelectPanel saveSelectPanel = frame.getSaveSelectPanel();
        if (worldToSave != null && sm != null && engine != null) {
            World capturedWorld = worldToSave;
            int capturedSlot = slotId;
            String capturedName = saveName;
            if (saveSelectPanel != null) {
                saveSelectPanel.setSlotActionsEnabled(false);
            }
            frame.showCard(MainFrame.CARD_SAVE);
            sm.saveWorldToSlotUserAsync(capturedWorld, engine, capturedSlot, capturedName, success -> {
                if (saveSelectPanel != null) {
                    saveSelectPanel.refreshSlots();
                    saveSelectPanel.setSlotActionsEnabled(true);
                }
                if (!success) {
                    UiOptionPane.showMessageDialog(frame,
                            LanguageStrings.get(LanguageStrings.SAVE_ERROR_WRITE),
                            LanguageStrings.get(LanguageStrings.SAVE_ERROR_WRITE_TITLE),
                            JOptionPane.ERROR_MESSAGE);
                }
            });
        } else {
            frame.showCard(MainFrame.CARD_SAVE);
        }
    }
    
    public void quitToMenuWithoutSaving() {
        cleanupSession();
        frame.showCard(MainFrame.CARD_SAVE);
    }

    public void enterWithSavefile(Savefile savefile) {
        cleanupSession();
        cancelLoadWorker();
        statusLabel.setText(LanguageStrings.get(LanguageStrings.UI_STARTING));
        Engine engine = frame.getEngine();
        boolean isNewWorld = (savefile == null || savefile.getWorldHexes() == null || savefile.getWorldHexes().isEmpty());
        boolean animateGen = engine.isAnimateWorldGen() && isNewWorld;

        WorldGenVisualizerDialog visualizerDialog = animateGen ? new WorldGenVisualizerDialog(frame) : null;
        if (visualizerDialog != null) {
            engine.setWorldGenStepListener(visualizerDialog);
        }

        InWindowDialog loadingDialog;
        if (visualizerDialog != null) {
            loadingDialog = visualizerDialog;
        } else {
            loadingDialog = new InWindowDialog(frame, LanguageStrings.get(LanguageStrings.UI_DIALOG_LOADING_TITLE), true);
            loadingDialog.setUndecorated(true);
            loadingDialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);

            JPanel panel = new JPanel(new BorderLayout());
            panel.setBorder(BorderFactory.createLineBorder(AssetStyles.BORDER_COLOR, AssetStyles.BORDER_THICKNESS_EXTERNAL));
            panel.setBackground(AssetStyles.BACKGROUND_DARK);

            JLabel label = new JLabel(LanguageStrings.get(LanguageStrings.UI_LOADING_WAIT), SwingConstants.CENTER);
            label.setForeground(AssetStyles.FONT_COLOR_BRIGHT);
            label.setBorder(BorderFactory.createEmptyBorder(30, 60, 30, 60));

            panel.add(label, BorderLayout.CENTER);
            loadingDialog.add(panel);
            UiDialogUtils.prepareDialog(loadingDialog, frame);
            loadingDialog.pack();
            loadingDialog.setLocationRelativeTo(frame);
        }

        loadWorker = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                if (isCancelled()) {
                    return null;
                }
                engine.startUp(savefile);
                if (isCancelled()) {
                    return null;
                }
                World world = engine.getWorld();
                if (world != null) {
                    Colony colony = world.getActiveHex() != null ? world.getActiveHex().getColony() : null;
                    GameSpritePreloader.warmSession(colony, this::isCancelled);
                }
                return null;
            }

            @Override
            protected void done() {
                engine.setWorldGenStepListener(null);
                loadingDialog.dispose();
                if (isCancelled()) {
                    return;
                }
                try {
                    get();

                    World world = engine.getWorld();
                    boolean spectator = world != null && world.isSpectatorMode();
                    Colony colony = null;
                    if (world != null && world.getActiveHex() != null) {
                        colony = world.getActiveHex().getColony();
                    }
                    if (!spectator && (colony == null || !colony.belongsToPlayerDynasty())) {
                        cleanupSession();
                        UiOptionPane.showMessageDialog(frame,
                                LanguageStrings.get(LanguageStrings.UI_ERROR_LOADING),
                                LanguageStrings.get(LanguageStrings.UI_ERROR),
                                JOptionPane.ERROR_MESSAGE);
                        frame.showCard(MainFrame.CARD_SAVE);
                        return;
                    }

                    registerTickListeners();

                    gameAreaPanel.setColony(colony);
                    if (!spectator) {
                        alertManager = new AlertManager(colony.getDynasty(), alertPanel);

                        triggerManager = new TriggerManager(world, colony, engine);
                        if (frame instanceof TriggerManager.TriggerListener) {
                            triggerManager.addListener((TriggerManager.TriggerListener) frame);
                        }
                        triggerManager.registerListeners();
                    }

                    updateStaticWorldInfo();
                    if (!engineStarted) {
                        engineStarted = true;
                        if (!engine.isAlive()) {
                            engine.start();
                        }
                        installPlusSpeedKeyDispatcher();
                    }
                    engine.pauseEngine();
                    forceControlPanelMenuRefresh();
                    refreshAllGUIData();
                    updateGameAreaSize();
                    centerOverworldScroll();
                    noteOverworldUserPan();

                    controlPanel.setPlayPauseButtonText(engine.isPaused());
                    updateStatusIndicator(engine.isPaused());
                    paintGameAreaWhilePaused();
                    if (engine.getMusicService() != null) {
                        engine.getMusicService().enterSession();
                    }
                    if (!spectator) {
                        engine.getGlossaryDiscoveryService().syncFromWorld(world);
                        engine.flushGlossaryDiscoveries();
                        engine.getGlobalStatsService().syncFromWorld(world);
                        engine.getGlobalStatsService().startSessionClock();
                        engine.flushGlobalStats();
                    }
                    if (spectator) {
                        SwingUtilities.invokeLater(() -> openMapDialog(world));
                    } else if (isNewWorld && !engine.isSkipTutorials()) {
                        SwingUtilities.invokeLater(GamePanel.this::startTutorialSpotlightTour);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    cleanupSession();
                    UiOptionPane.showMessageDialog(frame,
                            LanguageStrings.get(LanguageStrings.UI_ERROR_LOADING),
                            LanguageStrings.get(LanguageStrings.UI_ERROR),
                            JOptionPane.ERROR_MESSAGE);
                    frame.showCard(MainFrame.CARD_SAVE);
                }
            }
        };
        loadWorker.execute();
        loadingDialog.setVisible(true);
    }

    private void cancelLoadWorker() {
        if (loadWorker != null) {
            loadWorker.cancel(true);
            loadWorker = null;
        }
    }

    private void registerTickListeners() {
        unregisterTickListeners();
        Engine engine = frame.getEngine();
        if (engine == null) return;

        pendingMinuteGuiSteps.set(0);
        minuteTickListener = () -> pendingMinuteGuiSteps.updateAndGet(v ->
                v >= GameNumbers.MAX_PENDING_MINUTE_GUI_STEPS
                        ? GameNumbers.MAX_PENDING_MINUTE_GUI_STEPS
                        : v + 1);
        hourTickListener = () -> {
            if (hourGuiUpdatePending) {
                return;
            }
            hourGuiUpdatePending = true;
            SwingUtilities.invokeLater(() -> {
                hourGuiUpdatePending = false;
                updateHourGUI();
            });
        };
        dayTickListener = () -> {
            if (dayGuiUpdatePending) {
                return;
            }
            dayGuiUpdatePending = true;
            SwingUtilities.invokeLater(() -> {
                dayGuiUpdatePending = false;
                updateDayGUI();
            });
        };
        monthTickListener = () -> {
            if (monthGuiUpdatePending) {
                return;
            }
            monthGuiUpdatePending = true;
            SwingUtilities.invokeLater(() -> {
                monthGuiUpdatePending = false;
                updateMonthGUI();
            });
        };

        engine.addTickListener(minuteTickListener);
        engine.addHourTickListener(hourTickListener);
        engine.addDayTickListener(dayTickListener);
        engine.addMonthTickListener(monthTickListener);

        if (sessionVisualTimer == null) {
            int intervalMs = engine.getVisualFrameIntervalMs();
            sessionVisualTimer = new Timer(intervalMs, e -> onSessionVisualTick());
            sessionVisualTimer.setRepeats(true);
            sessionVisualTimer.setCoalesce(true);
        } else {
            sessionVisualTimer.setDelay(engine.getVisualFrameIntervalMs());
        }
        sessionVisualTimer.start();
        setupOverworldScrollbarPanTracking();
        startOverworldIdleRecenter();

        controlPanel.updateTickLabel(engine);
        updateStatusIndicator(engine.isPaused());
    }

    private void unregisterTickListeners() {
        Engine engine = frame.getEngine();
        if (engine != null) {
            if (minuteTickListener != null) engine.removeTickListener(minuteTickListener);
            if (hourTickListener != null) engine.removeHourTickListener(hourTickListener);
            if (dayTickListener != null) engine.removeDayTickListener(dayTickListener);
            if (monthTickListener != null) engine.removeMonthTickListener(monthTickListener);
        }
        minuteTickListener = null;
        hourTickListener = null;
        dayTickListener = null;
        monthTickListener = null;
        hourGuiUpdatePending = false;
        dayGuiUpdatePending = false;
        monthGuiUpdatePending = false;
        lastMiniMapRefreshHourKey = Integer.MIN_VALUE;
        lastControlPanelRefreshHourKey = Integer.MIN_VALUE;

        if (sessionVisualTimer != null) {
            sessionVisualTimer.stop();
        }
        stopOverworldIdleRecenter();
        removeOverworldScrollbarPanTracking();
        pendingMinuteGuiSteps.set(0);
    }

    private void onSessionVisualTick() {
        if (!engineStarted) {
            return;
        }
        if (frame.hasActiveOverlayDialog()) {
            pendingMinuteGuiSteps.set(0);
            if (mapDialog != null && mapDialog.isShowing()) {
                mapDialog.updateTimeDisplay();
            }
            if (visualFrameListener != null) {
                visualFrameListener.run();
            }
            return;
        }
        Engine engine = frame.getEngine();
        if (engine != null && !engine.isPaused()) {
            drainPendingMinuteGuiSteps(false);
        }
        World world = engine != null ? engine.getWorld() : null;
        if (gameAreaPanel != null) {
            gameAreaPanel.repaint();
        }
        if (visualFrameListener != null) {
            visualFrameListener.run();
        }
    }

    public void onOverlayDialogsClosed() {
        if (!engineStarted) {
            return;
        }
        Engine engine = frame.getEngine();
        World world = engine != null ? engine.getWorld() : null;
        if (world == null) {
            return;
        }
        Colony colony = world.getActiveHex() != null ? world.getActiveHex().getColony() : null;
        gameAreaPanel.setColony(colony);
        updateStaticWorldInfo();
        worldPanel.updateMinuteData(world);
        worldPanel.updateHourData(world);
        worldPanel.updateDayData(world);
        worldPanel.updateMonthData(world);
        colonyPanel.updateMinuteData(colony);
        colonyPanel.updateHourData(colony);
        colonyPanel.updateDayData(colony);
        if (miniMapPanel != null) {
            miniMapPanel.refreshMap();
        }
        if (controlPanel != null) {
            forceControlPanelMenuRefresh();
            controlPanel.updateTickLabel(engine);
            controlPanel.setPlayPauseButtonText(engine.isPaused());
        }
        updateGameAreaSize();
        paintGameAreaWhilePaused();
    }

    private void drainPendingMinuteGuiSteps() {
        drainPendingMinuteGuiSteps(true);
    }

    private void drainPendingMinuteGuiSteps(boolean repaintAfter) {
        if (!engineStarted) {
            return;
        }
        Engine engine = frame.getEngine();
        if (engine == null || engine.isPaused()) {
            return;
        }
        int steps = pendingMinuteGuiSteps.getAndSet(0);
        if (steps <= 0) {
            return;
        }
        int runNow = Math.min(steps, GameNumbers.MAX_PHYSICS_STEPS_PER_GUI_DRAIN);
        int leftover = steps - runNow;
        if (leftover > 0) {
            pendingMinuteGuiSteps.addAndGet(leftover);
        }
        performMinuteGuiUpdate(runNow, repaintAfter);
    }

    public void updateStatusIndicator(boolean paused) {
        if (!engineStarted) {
            statusIndicator.setBackground(AssetStyles.BACKGROUND_SECONDARY);
            statusLabel.setText(LanguageStrings.get(LanguageStrings.UI_NOT_STARTED));
            return;
        }
        if (paused) {
            statusIndicator.setBackground(AssetStyles.FONT_COLOR_WARNING);
            statusLabel.setText(LanguageStrings.get(LanguageStrings.UI_PAUSED_TICK));
        } else {
            statusIndicator.setBackground(AssetStyles.FONT_COLOR_SUCCESS);
            statusLabel.setText(LanguageStrings.get(LanguageStrings.UI_RUNNING));
        }
        if (alertManager != null) {
            alertManager.setGamePaused(paused);
        }
    }

    public void updateSpeedLabel() {
        if (controlPanel != null) {
            Engine eng = frame.getEngine();
            controlPanel.updateTickLabel(eng);
            if (eng != null) {
                controlPanel.setPlayPauseButtonText(eng.isPaused());
            }
        }
    }

    public void onGameSpeedChanged() {
        pendingMinuteGuiSteps.set(0);
        applyVisualFrameRateSetting();
    }

    public void refreshAllGUIData() {
        lastMiniMapRefreshHourKey = Integer.MIN_VALUE;
        lastControlPanelRefreshHourKey = Integer.MIN_VALUE;
        if (miniMapPanel != null) {
            miniMapPanel.invalidateMapCache();
        }
        if (worldPanel != null) {
            worldPanel.refreshCheatPickerVisibility();
        }
        if (mapDialog != null) {
            mapDialog.refreshFogState();
        }
        updateMinuteGUI();
        updateHourGUI();
        updateDayGUI();
        updateMonthGUI();
    }

    public void forceControlPanelMenuRefresh() {
        lastControlPanelRefreshHourKey = Integer.MIN_VALUE;
    }

    public void onSpectatorPossessed() {
        Engine engine = frame.getEngine();
        World world = engine != null ? engine.getWorld() : null;
        if (world == null || world.isSpectatorMode()) {
            return;
        }
        Colony colony = world.getActiveHex() != null ? world.getActiveHex().getColony() : null;
        if (colony == null || !colony.belongsToPlayerDynasty()) {
            return;
        }
        alertManager = new AlertManager(colony.getDynasty(), alertPanel);
        if (triggerManager != null) {
            triggerManager.unregisterListeners();
        }
        triggerManager = new TriggerManager(world, colony, engine);
        if (frame instanceof TriggerManager.TriggerListener) {
            triggerManager.addListener((TriggerManager.TriggerListener) frame);
        }
        triggerManager.registerListeners();
        gameAreaPanel.setColony(colony);
        updateStaticWorldInfo();
        forceControlPanelMenuRefresh();
        onGameSpeedChanged();
        updateSpeedLabel();
        refreshAllGUIData();
        updateGameAreaSize();
        centerOverworldScroll();
        paintGameAreaWhilePaused();
    }

    public void onEnteredSpectatorMode() {
        Engine engine = frame.getEngine();
        World world = engine != null ? engine.getWorld() : null;
        if (world == null || !world.isSpectatorMode()) {
            return;
        }
        if (triggerManager != null) {
            triggerManager.unregisterListeners();
            triggerManager = null;
        }
        alertManager = null;
        if (alertPanel != null) {
            alertPanel.updateAlerts(new ArrayList<>());
        }
        updateStaticWorldInfo();
        forceControlPanelMenuRefresh();
        onGameSpeedChanged();
        updateSpeedLabel();
        refreshAllGUIData();
        updateGameAreaSize();
        paintGameAreaWhilePaused();
    }

    private void updateStaticWorldInfo() {
        World world = frame.getEngine().getWorld();
        if (world == null) return;
        lastStaticActiveHex = world.getActiveHex();
        worldPanel.updateStaticData(world);
        if (miniMapPanel != null) {
            miniMapPanel.refreshMap();
        }
        if (world.getActiveHex() != null && world.getActiveHex().getBiome() != null) {
            gameAreaPanel.setBackgroundBiome(world.getActiveHex().getBiome());
        }
    }

    private void paintGameAreaWhilePaused() {
        if (gameScrollPane == null || gameAreaPanel == null) {
            return;
        }
        Rectangle viewportRect = gameScrollPane.getViewport().getViewRect();
        gameAreaPanel.setPaintViewportRect(viewportRect);
        gameAreaPanel.revalidate();
        gameAreaPanel.repaint();
        if (gameAreaPanel.getWidth() > 0 && gameAreaPanel.getHeight() > 0) {
            gameAreaPanel.paintImmediately(gameAreaPanel.getVisibleRect());
        }
    }

    private void updateMinuteGUI() {
        pendingMinuteGuiSteps.set(0);
        performMinuteGuiUpdate(1, true);
    }

    private void performMinuteGuiUpdate(int physicsSteps) {
        performMinuteGuiUpdate(physicsSteps, true);
    }

    private void performMinuteGuiUpdate(int physicsSteps, boolean repaintAfter) {
        if (frame.hasActiveOverlayDialog()) {
            return;
        }
        Engine engine = frame.getEngine();
        World world = engine != null ? engine.getWorld() : null;
        boolean spectator = world != null && world.isSpectatorMode();
        Colony colony = (world != null && world.getActiveHex() != null)
                ? world.getActiveHex().getColony()
                : null;

        gameAreaPanel.setColony(colony);
        if (colony != null && gameAreaPanel.getCurrentDimension() == WorldSpaces.UNDERWORLD) {
            updateGameAreaSize();
        }
        Hex activeHex = world != null ? world.getActiveHex() : null;
        if (activeHex != lastStaticActiveHex) {
            updateStaticWorldInfo();
        }

        if (world == null) {
            return;
        }

        Rectangle viewportRect = gameScrollPane.getViewport().getViewRect();
        gameAreaPanel.setPaintViewportRect(viewportRect);

        if (colony != null) {
            int w = gameAreaPanel.getWidth();
            int h = gameAreaPanel.getHeight();
            if (w > 1 && h > 1) {
                if (gameAreaPanel.getCurrentDimension() == WorldSpaces.OVERWORLD) {
                    colony.setGameAreaDimensions(viewportRect.width, viewportRect.height);
                } else {
                    colony.setGameAreaDimensions(w, h);
                }
            }
            Rectangle lodRect = gameAreaPanel.getLodViewportRect();
            for (int i = 0; i < physicsSteps; i++) {
                colony.runPhysics(gameAreaPanel.getCurrentDimension(), lodRect);
            }
        }

        worldPanel.updateMinuteData(world);
        colonyPanel.updateMinuteData(colony);
        if (repaintAfter && gameAreaPanel != null) {
            gameAreaPanel.repaint();
        }
        if (mapDialog != null && mapDialog.isShowing()) {
            mapDialog.updateTimeDisplay();
        }
    }

    private void updateHourGUI() {
        Engine engine = frame.getEngine();
        World world = engine != null ? engine.getWorld() : null;
        Colony colony = world != null && world.getActiveHex() != null ? world.getActiveHex().getColony() : null;
        if (world == null) return;

        int hourKey = world.getDay() * 24 + world.getHour();
        boolean overlayActive = frame.hasActiveOverlayDialog();

        if (!overlayActive) {
            worldPanel.updateHourData(world);
            colonyPanel.updateHourData(colony);
        }

        boolean miniMapDue = !overlayActive
                && miniMapPanel != null
                && ((mapDialog != null && mapDialog.isShowing())
                || hourKey - lastMiniMapRefreshHourKey >= GameNumbers.GUI_HOUR_MINIMAP_REFRESH_INTERVAL
                || lastMiniMapRefreshHourKey == Integer.MIN_VALUE);
        if (miniMapDue) {
            miniMapPanel.refreshMap();
            lastMiniMapRefreshHourKey = hourKey;
        }
        if (mapDialog != null && mapDialog.isShowing()) {
            mapDialog.liveUpdate();
        }
        
        if (!overlayActive && colony != null && colony.belongsToPlayerDynasty()) {
            updateGameAreaSize();
        }

        boolean controlPanelDue = !overlayActive
                && (hourKey - lastControlPanelRefreshHourKey >= GameNumbers.GUI_HOUR_CONTROL_PANEL_REFRESH_INTERVAL
                || lastControlPanelRefreshHourKey == Integer.MIN_VALUE);

        if (statsDialog != null && statsDialog.isShowing()) {
            statsDialog.liveUpdate();
        }

        if (colony != null && colony.belongsToPlayerDynasty()) {
            if (upgradeDialog != null && upgradeDialog.isShowing()) {
                upgradeDialog.liveUpdate();
            }
            if (abilitiesDialog != null && abilitiesDialog.isShowing()) {
                abilitiesDialog.liveUpdate();
            }
            if (critterManagementDialog != null && critterManagementDialog.isShowing()) {
                critterManagementDialog.liveUpdate();
            }
            if (huntBattleDialog != null && huntBattleDialog.isShowing()) {
                huntBattleDialog.liveUpdate();
            }
            if (invasionBattleDialog != null && invasionBattleDialog.isShowing()) {
                invasionBattleDialog.liveUpdate();
            }
            if (dynastyDialog != null && dynastyDialog.isShowing()) {
                dynastyDialog.liveUpdate();
            }
            if (warBattleDialog != null && warBattleDialog.isShowing()) {
                warBattleDialog.liveUpdate();
            }
            if (convoyDialog != null && convoyDialog.isShowing()) {
                convoyDialog.liveUpdate();
            }
            if (controlPanel != null && controlPanelDue) {
                Engine eng = frame.getEngine();
                controlPanel.updateResearchMenu(colony.hasUpgrade(GameUnlocks.ABILITY_RESEARCH)
                        || (eng != null && eng.isInfiniteResearch()));
                controlPanel.updateBuildMenu(colony.hasUpgrade(GameUnlocks.ABILITY_BUILD)
                        || (eng != null && eng.isInstantBuildings()));
                controlPanel.updateAssimilationMenu(GameUnlocks.shouldShowAssimilationUi(colony.getDynasty())
                        || (eng != null && eng.isAssimilateAll()));
                controlPanel.updateSynergyMenu(colony.hasUpgrade(GameUnlocks.ABILITY_SYNERGY));
                controlPanel.updateAbilitiesMenu(colony.hasUpgrade(GameUnlocks.ABILITY_ABILITY));
                controlPanel.updateHuntsMenu(colony.belongsToPlayerDynasty());
                controlPanel.updateDynastyMenu(true);
                controlPanel.updateTradeMenu(true);
                controlPanel.updateWarsMenu(true);
                controlPanel.updateAuditMenu(frame.getEngine().isShowAuditMenu());
                lastControlPanelRefreshHourKey = hourKey;
            }
        } else if (controlPanel != null && controlPanelDue) {
                controlPanel.updateResearchMenu(false);
                controlPanel.updateBuildMenu(false);
                controlPanel.updateAssimilationMenu(false);
                controlPanel.updateSynergyMenu(false);
                controlPanel.updateAbilitiesMenu(false);
                controlPanel.updateHuntsMenu(false);
                controlPanel.updateDynastyMenu(false);
                controlPanel.updateTradeMenu(false);
                controlPanel.updateWarsMenu(false);
                controlPanel.updateAuditMenu(frame.getEngine().isShowAuditMenu());
                lastControlPanelRefreshHourKey = hourKey;
        }

        flushPlayerWarAlerts(world);
    }

    private void flushPlayerWarAlerts(World world) {
        if (world == null || alertManager == null || !engineStarted) {
            return;
        }
        alertManager.checkStatus();
    }

    private void updateDayGUI() {
        Engine engine = frame.getEngine();
        World world = engine != null ? engine.getWorld() : null;
        Colony colony = world != null && world.getActiveHex() != null ? world.getActiveHex().getColony() : null;
        if (world == null) return;

        if (!frame.hasActiveOverlayDialog()) {
            worldPanel.updateDayData(world);
            colonyPanel.updateDayData(colony);
        }

        processPendingDiplomacyNotifications(world);
        processPendingNpcWarAlerts(world);

        if (alertManager != null) {
            TradeManager tradeManager = engine != null ? engine.getTradeManager() : null;
            alertManager.checkRebellionRisk(world, tradeManager);
            alertManager.checkStatus();
        }

        if (roleDialog != null && roleDialog.isShowing()) {
            roleDialog.liveUpdate();
        }
    }

    private void processPendingDiplomacyNotifications(World world) {
        processPendingRebellionResponse(world);
        processPendingPactRequests(world);
        processPendingWarDeclarations(world);
        processPendingIntegrationVassalWarAlerts(world);
        processPendingIntegrationCompletedAlerts(world);
        processPendingWarStageResultAlerts(world);
        processPendingPeaceOffers(world);
        processPendingTradeProposals(world);
    }

    private void processPendingNpcWarAlerts(World world) {
        if (world == null || !engineStarted) {
            return;
        }
        Dynasty playerDynasty = null;
        for (Dynasty dynasty : world.getDynastys()) {
            if (dynasty.isPlayer() && !dynasty.isDefeated()) {
                playerDynasty = dynasty;
                break;
            }
        }
        if (playerDynasty == null) {
            return;
        }

        Colony alertColony = playerDynasty.getCapital();
        if (alertColony == null && !playerDynasty.getColonies().isEmpty()) {
            alertColony = playerDynasty.getColonies().get(0);
        }
        if (alertColony == null) {
            return;
        }

        Engine engine = frame.getEngine();
        boolean cheatReveal = engine != null && engine.isCheatRevealMap();
        for (Dynasty.PendingNpcWarAlert pending : playerDynasty.copyPendingNpcWarAlerts()) {
            playerDynasty.removePendingNpcWarAlert(pending.attackerId, pending.defenderId);
            Dynasty attacker = world.findDynastyById(pending.attackerId);
            Dynasty defender = world.findDynastyById(pending.defenderId);
            if (attacker == null || defender == null || attacker.isDefeated() || defender.isDefeated()) {
                continue;
            }
            boolean knowsAttacker = cheatReveal || playerDynasty.hasDiscoveredDynasty(attacker, world);
            boolean knowsDefender = cheatReveal || playerDynasty.hasDiscoveredDynasty(defender, world);
            if (!knowsAttacker && !knowsDefender) {
                continue;
            }
            String attackerName = knowsAttacker ? attacker.getName() : LanguageStrings.get(LanguageStrings.DIPLO_UNKNOWN_DYNASTY);
            String defenderName = knowsDefender ? defender.getName() : LanguageStrings.get(LanguageStrings.DIPLO_UNKNOWN_DYNASTY);
            alertColony.logEvent(ColonyLogPrefixes.WAR + " "
                    + LanguageStrings.format(
                            LanguageStrings.DIPLO_NPC_WAR_ALERT_FMT, attackerName, defenderName));
        }
    }

    private void updateMonthGUI() {
        Engine engine = frame.getEngine();
        World world = engine != null ? engine.getWorld() : null;
        if (world == null) return;
        worldPanel.updateMonthData(world);
    }

    private void processPendingRebellionResponse(World world) {
        if (world == null || !engineStarted) {
            return;
        }
        Dynasty playerDynasty = null;
        for (Dynasty dynasty : world.getDynastys()) {
            if (dynasty.isPlayer() && !dynasty.isDefeated()) {
                playerDynasty = dynasty;
                break;
            }
        }
        if (playerDynasty == null) {
            return;
        }
        int rebellionId = playerDynasty.getPendingRebellionResponseFromId();
        if (rebellionId <= 0) {
            return;
        }
        Dynasty rebellion = world.findDynastyById(rebellionId);
        if (rebellion == null || rebellion.isDefeated()) {
            playerDynasty.clearPendingRebellionResponse();
            return;
        }

        String message = LanguageStrings.format(
                LanguageStrings.REBELLION_RESPONSE_MSG_FMT,
                rebellion.getName(),
                AssetStyles.formatNumber(rebellion.getColonies().size()));
        String[] options = {
                LanguageStrings.get(LanguageStrings.REBELLION_ACTION_FIGHT),
                LanguageStrings.get(LanguageStrings.REBELLION_ACTION_INDEPENDENCE)
        };
        int choice = UiOptionPane.showOptionDialog(this, message,
                LanguageStrings.get(LanguageStrings.REBELLION_RESPONSE_TITLE),
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE,
                null, options, options[1]);

        TradeManager tradeManager = frame.getEngine() != null ? frame.getEngine().getTradeManager() : null;
        boolean fight = choice == JOptionPane.YES_OPTION || choice == 0;
        DynastyRebellionService.respondToRebellion(world, tradeManager, playerDynasty, rebellion, fight);
    }

    private void processPendingPactRequests(World world) {
        if (world == null || !engineStarted) {
            return;
        }
        Dynasty playerDynasty = null;
        for (Dynasty dynasty : world.getDynastys()) {
            if (dynasty.isPlayer() && !dynasty.isDefeated()) {
                playerDynasty = dynasty;
                break;
            }
        }
        if (playerDynasty == null || playerDynasty.getDiplomacyService() == null) {
            return;
        }

        List<Integer> pending = playerDynasty.copyPendingPactRequestFromIds();
        if (pending.isEmpty()) {
            return;
        }

        PactRequestIncomingPolicy policy = playerDynasty.getPactRequestIncomingPolicy();
        if (policy == PactRequestIncomingPolicy.AUTO_ACCEPT
                || policy == PactRequestIncomingPolicy.AUTO_DECLINE) {
            playerDynasty.getDiplomacyService().applyIncomingPactPolicyToPendingRequests(world);
            return;
        }

        int fromId = pending.get(0);
        Dynasty requester = world.findDynastyById(fromId);
        if (requester == null || requester.isDefeated()) {
            playerDynasty.removePendingPactRequest(fromId);
            return;
        }
        Engine engine = frame.getEngine();
        boolean cheatReveal = engine != null && engine.isCheatRevealMap();
        if (!cheatReveal && !playerDynasty.hasDiscoveredDynasty(requester, world)) {
            playerDynasty.removePendingPactRequest(fromId);
            return;
        }

        String message = LanguageStrings.format(
                LanguageStrings.DIPLO_PACT_REQUEST_MSG_FMT, requester.getName());
        String[] options = {
                LanguageStrings.get(LanguageStrings.DIPLO_PACT_REQUEST_ACCEPT),
                LanguageStrings.get(LanguageStrings.DIPLO_PACT_REQUEST_DECLINE)
        };
        playerDynasty.setPactRequestPromptOpen(true);
        try {
            int choice = UiOptionPane.showOptionDialog(this, message,
                    LanguageStrings.get(LanguageStrings.DIPLO_PACT_REQUEST_TITLE),
                    JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE,
                    null, options, options[0]);

            playerDynasty.removePendingPactRequest(fromId);
            if (choice == JOptionPane.YES_OPTION || choice == 0) {
                playerDynasty.getDiplomacyService().acceptNonAggressionPact(requester, world);
            } else {
                playerDynasty.getDiplomacyService().declineNonAggressionPact(requester, world);
            }
        } finally {
            playerDynasty.setPactRequestPromptOpen(false);
        }
    }

    private void processPendingPeaceOffers(World world) {
        if (world == null || !engineStarted) {
            return;
        }
        Dynasty playerDynasty = null;
        for (Dynasty dynasty : world.getDynastys()) {
            if (dynasty.isPlayer() && !dynasty.isDefeated()) {
                playerDynasty = dynasty;
                break;
            }
        }
        if (playerDynasty == null) {
            return;
        }

        WarService warService = world.getWarService();
        for (War war : warService.getWarsForDynasty(playerDynasty.getId())) {
            int offererId = war.getPendingPeaceOfferFromDynastyId();
            if (offererId <= 0) {
                continue;
            }
            if (warService.getStandingForDynasty(war, playerDynasty) != GameConstants.WAR_STANDING_LOSING) {
                continue;
            }
            if (lastPeaceOfferPromptWarId == war.getId()) {
                continue;
            }
            Dynasty offerer = world.findDynastyById(offererId);
            if (offerer == null || offerer.isDefeated()) {
                war.clearPendingPeaceOffer();
                continue;
            }
            UiOptionPane.showMessageDialog(this,
                    LanguageStrings.format(LanguageStrings.WAR_PEACE_OFFERED_MSG_FMT,
                            offerer.getName(), warService.formatWarNameForDisplay(war, playerDynasty)),
                    LanguageStrings.get(LanguageStrings.WAR_PEACE_OFFERED_TITLE),
                    JOptionPane.QUESTION_MESSAGE);
            lastPeaceOfferPromptWarId = war.getId();
            showWarDialog();
            return;
        }
    }

    private void processPendingIntegrationVassalWarAlerts(World world) {
        if (world == null || !engineStarted) {
            return;
        }
        Dynasty playerDynasty = null;
        for (Dynasty dynasty : world.getDynastys()) {
            if (dynasty.isPlayer() && !dynasty.isDefeated()) {
                playerDynasty = dynasty;
                break;
            }
        }
        if (playerDynasty == null) {
            return;
        }

        Colony alertColony = playerDynasty.getCapital();
        if (alertColony == null && !playerDynasty.getColonies().isEmpty()) {
            alertColony = playerDynasty.getColonies().get(0);
        }
        if (alertColony == null) {
            return;
        }

        for (Dynasty.PendingIntegrationVassalWarAlert pending : playerDynasty.copyPendingIntegrationVassalWarAlerts()) {
            playerDynasty.removePendingIntegrationVassalWarAlert(pending.attackerId, pending.vassalId);
            Dynasty attacker = world.findDynastyById(pending.attackerId);
            Dynasty vassal = world.findDynastyById(pending.vassalId);
            if (attacker == null || vassal == null || attacker.isDefeated() || vassal.isDefeated()) {
                continue;
            }
            String message = LanguageStrings.format(
                    LanguageStrings.DIPLO_INTEGRATION_VASSAL_WAR_ALERT_FMT,
                    attacker.getName(),
                    vassal.getName());
            alertColony.logEvent(ColonyLogPrefixes.WAR + " " + message);
            UiOptionPane.showMessageDialog(this,
                    message,
                    LanguageStrings.get(LanguageStrings.DIPLO_INTEGRATION_VASSAL_WAR_ALERT_TITLE),
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    private void processPendingWarStageResultAlerts(World world) {
        if (world == null || !engineStarted) {
            return;
        }
        Dynasty playerDynasty = null;
        for (Dynasty dynasty : world.getDynastys()) {
            if (dynasty.isPlayer() && !dynasty.isDefeated()) {
                playerDynasty = dynasty;
                break;
            }
        }
        if (playerDynasty == null) {
            return;
        }

        for (Dynasty.PendingWarStageResultAlert pending : playerDynasty.copyPendingWarStageResultAlerts()) {
            playerDynasty.removePendingWarStageResultAlert(pending);
            UiOptionPane.showMessageDialog(this,
                    pending.message,
                    pending.title,
                    JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void processPendingIntegrationCompletedAlerts(World world) {
        if (world == null || !engineStarted) {
            return;
        }
        Dynasty playerDynasty = null;
        for (Dynasty dynasty : world.getDynastys()) {
            if (dynasty.isPlayer() && !dynasty.isDefeated()) {
                playerDynasty = dynasty;
                break;
            }
        }
        if (playerDynasty == null) {
            return;
        }

        for (int targetId : playerDynasty.copyPendingIntegrationCompletedTargetIds()) {
            playerDynasty.removePendingIntegrationCompletedAlert(targetId);
            Dynasty integrated = world.findDynastyById(targetId);
            String targetName = integrated != null
                    ? integrated.getName()
                    : LanguageStrings.get(LanguageStrings.STAT_UNKNOWN);
            UiOptionPane.showMessageDialog(this,
                    LanguageStrings.format(LanguageStrings.DIPLO_INTEGRATION_COMPLETED_MSG_FMT, targetName),
                    LanguageStrings.get(LanguageStrings.DIPLO_INTEGRATION_COMPLETED_TITLE),
                    JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void processPendingWarDeclarations(World world) {
        if (world == null || !engineStarted) {
            return;
        }
        Dynasty playerDynasty = null;
        for (Dynasty dynasty : world.getDynastys()) {
            if (dynasty.isPlayer() && !dynasty.isDefeated()) {
                playerDynasty = dynasty;
                break;
            }
        }
        if (playerDynasty == null) {
            return;
        }

        while (true) {
            List<Integer> pending = playerDynasty.copyPendingWarDeclarationFromIds();
            if (pending.isEmpty()) {
                return;
            }

            int fromId = pending.get(0);
            Dynasty attacker = world.findDynastyById(fromId);
            playerDynasty.removePendingWarDeclarationFrom(fromId);
            if (attacker == null || attacker.isDefeated()) {
                continue;
            }

            UiOptionPane.showMessageDialog(this,
                    LanguageStrings.format(LanguageStrings.DIPLO_WAR_DECLARED_MSG_FMT, attacker.getName()),
                    LanguageStrings.get(LanguageStrings.DIPLO_WAR_DECLARED_TITLE),
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    private void processPendingTradeProposals(World world) {
        if (world == null || !engineStarted) {
            return;
        }
        Dynasty playerDynasty = null;
        for (Dynasty dynasty : world.getDynastys()) {
            if (dynasty.isPlayer() && !dynasty.isDefeated()) {
                playerDynasty = dynasty;
                break;
            }
        }
        if (playerDynasty == null || playerDynasty.getDiplomacyService() == null) {
            return;
        }

        List<CrossDynastyTradeProposal> pending = playerDynasty.copyPendingTradeProposals();
        if (pending.isEmpty()) {
            return;
        }

        CrossDynastyTradeProposal proposal = pending.get(0);
        Dynasty requester = world.findDynastyById(proposal.getFromDynastyId());
        if (requester == null || requester.isDefeated()) {
            playerDynasty.removePendingTradeProposal(proposal);
            return;
        }

        Colony origin = findColonyById(world, proposal.getOriginColonyId());
        Colony destination = findColonyById(world, proposal.getDestinationColonyId());
        if (origin == null || destination == null) {
            playerDynasty.removePendingTradeProposal(proposal);
            return;
        }

        String loadSummary = playerDynasty.getDiplomacyService().formatProposalLoadSummary(proposal);
        String messageKey = proposal.getKind() == CrossDynastyTradeProposal.Kind.OFFER
                ? LanguageStrings.DIPLO_TRADE_OFFER_MSG_FMT
                : LanguageStrings.DIPLO_TRADE_REQUEST_MSG_FMT;
        String message = LanguageStrings.format(messageKey,
                requester.getName(),
                origin.getName(),
                destination.getName(),
                loadSummary);
        String[] options = {
                LanguageStrings.get(LanguageStrings.DIPLO_TRADE_PROPOSAL_ACCEPT),
                LanguageStrings.get(LanguageStrings.DIPLO_TRADE_PROPOSAL_DECLINE)
        };
        int choice = UiOptionPane.showOptionDialog(this, message,
                LanguageStrings.get(LanguageStrings.DIPLO_TRADE_PROPOSAL_TITLE),
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE,
                null, options, options[0]);

        if (choice == JOptionPane.YES_OPTION || choice == 0) {
            Engine engine = frame.getEngine();
            TradeManager tradeManager = engine != null ? engine.getTradeManager() : null;
            playerDynasty.getDiplomacyService().acceptTradeProposal(requester, proposal, world, tradeManager);
        } else {
            playerDynasty.getDiplomacyService().declineTradeProposal(requester, proposal, world);
        }
    }

    private Colony findColonyById(World world, int colonyId) {
        for (Dynasty dynasty : world.getDynastys()) {
            for (Colony colony : dynasty.getColonies()) {
                if (colony.getId() == colonyId) {
                    return colony;
                }
            }
        }
        return null;
    }
}
