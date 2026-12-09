package com.grimidk.formicempire.classes.interfaces;

import com.grimidk.formicempire.classes.constants.critter.ant.SpeciesDiet;
import com.grimidk.formicempire.classes.constants.dynasty.DynastyTitle;
import com.grimidk.formicempire.classes.constants.world.Biome;
import com.grimidk.formicempire.classes.infrasctructure.Savefile;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.managers.SaveManager;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.util.GameRandom;
import com.grimidk.formicempire.classes.interfaces.menu.MenuHeaderPanel;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;
import com.grimidk.formicempire.classes.interfaces.ui.plaf.FlatChevronButton;
import com.grimidk.formicempire.classes.interfaces.ui.styles.UiScrollBarStyles;
import com.grimidk.formicempire.classes.interfaces.ui.util.DiceRollResource;
import com.grimidk.formicempire.classes.interfaces.ui.util.UiOptionPane;
import com.grimidk.formicempire.classes.infrasctructure.maps.SavedMapData;
import com.grimidk.formicempire.classes.infrasctructure.maps.SavedMapService;
import com.grimidk.formicempire.classes.interfaces.game.dialogs.GeneratedMapPreviewDialog;
import com.grimidk.formicempire.classes.interfaces.game.dialogs.SavedMapSelectionDialog;
import com.grimidk.formicempire.classes.interfaces.game.dialogs.WorldBuilderDialog;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.AncestorEvent;
import javax.swing.event.AncestorListener;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public class SaveSelectPanel extends JPanel {
    private static final Dimension CREATE_SAVE_FIELD_SIZE = new Dimension(460, 32);
    private static final Dimension CREATE_SAVE_PANEL_SIZE = new Dimension(640, 448);
    private static final Dimension SLOT_LABEL_SIZE = new Dimension(AssetStyles.MENU_BUTTON_WIDTH, 28);
    private static final int SLOT_ACTION_GAP = 8;
    private static final int VISIBLE_SLOT_COUNT = 3;
    private static final double SCROLL_PIXELS_PER_NOTCH = 36.0;
    private static final int SMOOTH_SCROLL_TIMER_MS = 16;
    private static final double SMOOTH_SCROLL_LERP = 0.35;
    private static final double SMOOTH_SCROLL_SNAP_EPSILON = 0.75;

    private final MainFrame frame;
    private final SaveManager saveManager;

    private final JButton[] slotButtons = new JButton[SaveManager.MAX_SAVE_SLOTS];
    private final JButton[] deleteButtons = new JButton[SaveManager.MAX_SAVE_SLOTS];
    private final JLabel[] slotLabels = new JLabel[SaveManager.MAX_SAVE_SLOTS];
    private final JPanel[] actionRows = new JPanel[SaveManager.MAX_SAVE_SLOTS];
    private final JPanel slotsContainer = new JPanel(new GridBagLayout());
    private final JScrollPane slotsScrollPane = new JScrollPane(slotsContainer);
    private final FlatChevronButton scrollUpIndicator = new FlatChevronButton();
    private final FlatChevronButton scrollDownIndicator = new FlatChevronButton();
    private final JPanel scrollUpHolder = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
    private final JPanel scrollDownHolder = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
    private final Timer smoothScrollTimer;
    private final MenuHeaderPanel menuHeader = new MenuHeaderPanel();
    private final JButton backButton;
    
    private final Savefile[] cachedSaves = new Savefile[SaveManager.MAX_SAVE_SLOTS];
    private boolean slotActionsEnabled = true;
    private double currentScrollY = 0.0;
    private double targetScrollY = 0.0;

    public SaveSelectPanel(MainFrame frame) {
        this.frame = frame;
        this.saveManager = frame.getEngine().getSaveManager();
        this.smoothScrollTimer = new Timer(SMOOTH_SCROLL_TIMER_MS, e -> onSmoothScrollTick());
        this.smoothScrollTimer.setCoalesce(true);
        setOpaque(false);
        setLayout(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.insets = new Insets(8, 8, 8, 8);
        c.anchor = GridBagConstraints.CENTER;
        c.fill = GridBagConstraints.NONE;

        c.gridy = 0;
        menuHeader.setOnClick(frame::skipMenuBackgroundSimulation);
        add(menuHeader, c);

        GridBagConstraints sc = new GridBagConstraints();
        sc.gridx = 0;
        sc.anchor = GridBagConstraints.CENTER;
        sc.fill = GridBagConstraints.NONE;
        int slotRow = 0;
        for (int i = 0; i < SaveManager.MAX_SAVE_SLOTS; i++) {
            int slotId = i + 1;
            slotLabels[i] = new JLabel(LanguageStrings.get(LanguageStrings.SAVE_EMPTY_SLOT));
            slotLabels[i].setFont(AssetStyles.FONT_NORMAL);
            slotLabels[i].setForeground(AssetStyles.FONT_COLOR);
            slotLabels[i].setHorizontalAlignment(SwingConstants.CENTER);
            slotLabels[i].setPreferredSize(SLOT_LABEL_SIZE);
            slotLabels[i].setMinimumSize(SLOT_LABEL_SIZE);
            slotLabels[i].setMaximumSize(SLOT_LABEL_SIZE);

            slotButtons[i] = new JButton(LanguageStrings.get(LanguageStrings.UI_CREATE));
            deleteButtons[i] = new JButton(LanguageStrings.get(LanguageStrings.UI_DELETE));
            AssetStyles.styleMenuButton(slotButtons[i]);
            AssetStyles.styleMenuButton(deleteButtons[i]);
            sizePairedMenuButton(slotButtons[i]);
            sizePairedMenuButton(deleteButtons[i]);
            deleteButtons[i].setEnabled(false);

            setupNavigation(slotButtons[i]);
            setupNavigation(deleteButtons[i]);

            int idx = i;
            slotButtons[i].addActionListener(e -> onCreateOrLoad(slotId, idx));
            deleteButtons[i].addActionListener(e -> onDelete(slotId, idx));
            FocusAdapter slotFocusScroll = new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    scrollSlotIntoView(idx);
                }
            };
            slotButtons[i].addFocusListener(slotFocusScroll);
            deleteButtons[i].addFocusListener(slotFocusScroll);

            sc.gridy = slotRow++;
            sc.insets = new Insets(i == 0 ? 8 : 16, 8, 4, 8);
            slotsContainer.add(slotLabels[i], sc);

            JPanel actions = new JPanel(new GridLayout(1, 2, SLOT_ACTION_GAP, 0));
            actions.setOpaque(false);
            Dimension actionsSize = new Dimension(
                    AssetStyles.MENU_BUTTON_WIDTH,
                    slotButtons[i].getPreferredSize().height);
            actions.setPreferredSize(actionsSize);
            actions.setMinimumSize(actionsSize);
            actions.setMaximumSize(actionsSize);
            actions.add(slotButtons[i]);
            actions.add(deleteButtons[i]);
            actionRows[i] = actions;

            sc.gridy = slotRow++;
            sc.insets = new Insets(4, 8, 8, 8);
            slotsContainer.add(actions, sc);
        }

        scrollUpIndicator.setChevronDirection(FlatChevronButton.ChevronDirection.UP);
        scrollDownIndicator.setChevronDirection(FlatChevronButton.ChevronDirection.DOWN);
        scrollUpIndicator.addActionListener(e -> nudgeSmoothScroll(-slotScrollStep()));
        scrollDownIndicator.addActionListener(e -> nudgeSmoothScroll(slotScrollStep()));
        scrollUpHolder.add(scrollUpIndicator);
        scrollDownHolder.add(scrollDownIndicator);
        configureScrollIndicators();

        configureScrollPaneAppearance();
        slotsScrollPane.getViewport().addChangeListener(e -> updateScrollIndicators());
        MouseWheelListener wheelScroller = e -> {
            double deltaY = computeWheelDelta(e.getPreciseWheelRotation(), e.getWheelRotation());
            if (nudgeSmoothScroll(deltaY)) {
                e.consume();
            }
        };
        slotsScrollPane.addMouseWheelListener(wheelScroller);
        addMouseWheelListener(wheelScroller);

        c.gridy = 1;
        c.insets = new Insets(4, 8, 2, 8);
        add(scrollUpHolder, c);

        c.gridy = 2;
        c.insets = new Insets(0, 8, 0, 8);
        add(slotsScrollPane, c);

        c.gridy = 3;
        c.insets = new Insets(2, 8, 4, 8);
        add(scrollDownHolder, c);

        backButton = new JButton(LanguageStrings.get(LanguageStrings.UI_BACK));
        AssetStyles.styleMenuButton(backButton);
        setupNavigation(backButton);
        backButton.addActionListener(e -> {
            frame.showCard(MainFrame.CARD_INIT);
        });

        c.gridy = 4;
        c.insets = new Insets(10, 8, 8, 8);
        add(backButton, c);

        addAncestorListener(new AncestorListener() {
            @Override
            public void ancestorAdded(AncestorEvent event) {
                if (!isShowing()) {
                    return;
                }
                smoothScrollTimer.stop();
                currentScrollY = 0.0;
                targetScrollY = 0.0;
                slotsScrollPane.getViewport().setViewPosition(new Point(0, 0));
                if (slotButtons[0] != null) {
                    slotButtons[0].requestFocusInWindow();
                }
                SwingUtilities.invokeLater(SaveSelectPanel.this::updateScrollIndicators);
            }

            @Override
            public void ancestorRemoved(AncestorEvent event) {
                smoothScrollTimer.stop();
            }

            @Override
            public void ancestorMoved(AncestorEvent event) {}
        });
    }

    private void configureScrollIndicators() {
        Color bg = AssetStyles.BACKGROUND_COLOR;
        Color menuBg = AssetStyles.colorFromRgba(
                bg.getRed(), bg.getGreen(), bg.getBlue(), AssetStyles.MENU_BUTTON_ALPHA);
        Dimension holderSize = new Dimension(
                AssetStyles.MENU_BUTTON_WIDTH,
                AssetStyles.minControlHitSize().height);

        scrollUpHolder.setOpaque(false);
        scrollUpHolder.setPreferredSize(holderSize);
        scrollUpHolder.setMinimumSize(holderSize);
        scrollUpHolder.setMaximumSize(holderSize);

        scrollDownHolder.setOpaque(false);
        scrollDownHolder.setPreferredSize(holderSize);
        scrollDownHolder.setMinimumSize(holderSize);
        scrollDownHolder.setMaximumSize(holderSize);

        scrollUpIndicator.setOpaque(false);
        scrollUpIndicator.setContentAreaFilled(true);
        scrollUpIndicator.setBackground(menuBg);

        scrollDownIndicator.setOpaque(false);
        scrollDownIndicator.setContentAreaFilled(true);
        scrollDownIndicator.setBackground(menuBg);
    }

    private void configureScrollPaneAppearance() {
        slotsContainer.setOpaque(false);
        slotsScrollPane.setOpaque(false);
        slotsScrollPane.getViewport().setOpaque(false);
        slotsScrollPane.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        slotsScrollPane.setBorder(null);
        slotsScrollPane.setViewportBorder(null);
        slotsScrollPane.getVerticalScrollBar().setUnitIncrement((int) SCROLL_PIXELS_PER_NOTCH);
        UiScrollBarStyles.hide(slotsScrollPane);
        Dimension viewportSize = computeVisibleSlotsViewportSize(slotButtons[0].getPreferredSize().height);
        slotsScrollPane.setPreferredSize(viewportSize);
        slotsScrollPane.setMinimumSize(viewportSize);
        slotsScrollPane.setMaximumSize(viewportSize);
    }

    static int computeVisibleSlotsViewportHeight(int buttonHeight, int visibleSlots) {
        if (visibleSlots <= 0) {
            return 0;
        }
        int rowHeight = SLOT_LABEL_SIZE.height + buttonHeight;
        return 24 + (visibleSlots - 1) * 32 + visibleSlots * rowHeight;
    }

    private static Dimension computeVisibleSlotsViewportSize(int buttonHeight) {
        return new Dimension(
                AssetStyles.MENU_BUTTON_WIDTH + 16,
                computeVisibleSlotsViewportHeight(buttonHeight, VISIBLE_SLOT_COUNT));
    }

    private double slotScrollStep() {
        return 32.0 + SLOT_LABEL_SIZE.height + slotButtons[0].getPreferredSize().height;
    }

    static double computeWheelDelta(double preciseWheelRotation, int wheelRotation) {
        double rot = (Double.isFinite(preciseWheelRotation) && preciseWheelRotation != 0.0)
                ? preciseWheelRotation
                : wheelRotation;
        return rot * SCROLL_PIXELS_PER_NOTCH;
    }

    static double stepSmoothScroll(double currentY, double targetY, int maxY) {
        if (maxY <= 0) {
            return 0.0;
        }
        double clampedTarget = Math.max(0.0, Math.min(maxY, targetY));
        double diff = clampedTarget - currentY;
        if (Math.abs(diff) <= SMOOTH_SCROLL_SNAP_EPSILON) {
            return clampedTarget;
        }
        return currentY + diff * SMOOTH_SCROLL_LERP;
    }

    static boolean canScrollUp(int viewY, int maxY) {
        return maxY > 0 && viewY > 0;
    }

    static boolean canScrollDown(int viewY, int maxY) {
        return maxY > 0 && viewY < maxY;
    }

    private int getMaxScrollY() {
        JViewport viewport = slotsScrollPane.getViewport();
        if (viewport == null) {
            return 0;
        }
        return Math.max(0, viewport.getViewSize().height - viewport.getExtentSize().height);
    }

    private boolean nudgeSmoothScroll(double deltaY) {
        int maxY = getMaxScrollY();
        if (maxY <= 0 || deltaY == 0.0) {
            return false;
        }
        if (!smoothScrollTimer.isRunning()) {
            currentScrollY = slotsScrollPane.getViewport().getViewPosition().y;
            targetScrollY = currentScrollY;
        }
        targetScrollY = Math.max(0.0, Math.min(maxY, targetScrollY + deltaY));
        if (!smoothScrollTimer.isRunning()) {
            smoothScrollTimer.start();
        }
        return true;
    }

    private void onSmoothScrollTick() {
        JViewport viewport = slotsScrollPane.getViewport();
        if (viewport == null) {
            smoothScrollTimer.stop();
            return;
        }
        int maxY = getMaxScrollY();
        if (maxY <= 0) {
            currentScrollY = 0.0;
            targetScrollY = 0.0;
            smoothScrollTimer.stop();
            updateScrollIndicators();
            return;
        }
        targetScrollY = Math.max(0.0, Math.min(maxY, targetScrollY));
        currentScrollY = stepSmoothScroll(currentScrollY, targetScrollY, maxY);
        int nextY = (int) Math.round(currentScrollY);
        Point pos = viewport.getViewPosition();
        if (pos.y != nextY) {
            viewport.setViewPosition(new Point(pos.x, nextY));
        }
        if (Math.abs(targetScrollY - currentScrollY) <= SMOOTH_SCROLL_SNAP_EPSILON) {
            currentScrollY = targetScrollY;
            int finalY = (int) Math.round(targetScrollY);
            if (viewport.getViewPosition().y != finalY) {
                viewport.setViewPosition(new Point(pos.x, finalY));
            }
            smoothScrollTimer.stop();
        }
    }

    private void updateScrollIndicators() {
        int maxY = getMaxScrollY();
        int viewY = slotsScrollPane.getViewport().getViewPosition().y;
        scrollUpIndicator.setVisible(canScrollUp(viewY, maxY));
        scrollDownIndicator.setVisible(canScrollDown(viewY, maxY));
    }

    private void scrollSlotIntoView(int idx) {
        if (idx < 0 || idx >= SaveManager.MAX_SAVE_SLOTS) {
            return;
        }
        smoothScrollTimer.stop();
        Rectangle labelBounds = slotLabels[idx].getBounds();
        Rectangle actionsBounds = actionRows[idx].getBounds();
        Rectangle combined = labelBounds.union(actionsBounds);
        if (combined.height > 0) {
            combined.y = Math.max(0, combined.y - 8);
            combined.height += 16;
            slotsContainer.scrollRectToVisible(combined);
            int viewY = slotsScrollPane.getViewport().getViewPosition().y;
            currentScrollY = viewY;
            targetScrollY = viewY;
            updateScrollIndicators();
        }
    }

    private static void sizePairedMenuButton(JButton button) {
        Dimension full = button.getPreferredSize();
        int width = (AssetStyles.MENU_BUTTON_WIDTH - SLOT_ACTION_GAP) / 2;
        Dimension size = new Dimension(width, full.height);
        button.setPreferredSize(size);
        button.setMinimumSize(size);
        button.setMaximumSize(size);
    }
    
    public void refreshTranslations() {
        applySlotLabels();
        backButton.setText(LanguageStrings.get(LanguageStrings.UI_BACK));
    }

    public void refreshTheme() {
        AssetStyles.applyThemeToContainer(this);
        for (int i = 0; i < SaveManager.MAX_SAVE_SLOTS; i++) {
            sizePairedMenuButton(slotButtons[i]);
            sizePairedMenuButton(deleteButtons[i]);
            Dimension actionsSize = new Dimension(
                    AssetStyles.MENU_BUTTON_WIDTH,
                    slotButtons[i].getPreferredSize().height);
            actionRows[i].setPreferredSize(actionsSize);
            actionRows[i].setMinimumSize(actionsSize);
            actionRows[i].setMaximumSize(actionsSize);
        }
        configureScrollIndicators();
        configureScrollPaneAppearance();
        updateScrollIndicators();
        revalidate();
        repaint();
    }
    
    private void setupNavigation(JButton button) {
        button.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("ENTER"), "pressed");
        button.getActionMap().put("pressed", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                button.doClick();
            }
        });

        Set<AWTKeyStroke> forwardKeys = new HashSet<>(button.getFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS));
        forwardKeys.add(KeyStroke.getKeyStroke("DOWN"));
        forwardKeys.add(KeyStroke.getKeyStroke("RIGHT"));
        button.setFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, forwardKeys);

        Set<AWTKeyStroke> backwardKeys = new HashSet<>(button.getFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS));
        backwardKeys.add(KeyStroke.getKeyStroke("UP"));
        backwardKeys.add(KeyStroke.getKeyStroke("LEFT"));
        button.setFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS, backwardKeys);
    }

    public void refreshSlots() {
        for (int i = 0; i < SaveManager.MAX_SAVE_SLOTS; i++) {
            cachedSaves[i] = saveManager.loadSlotMetadata(i + 1);
        }
        applySlotLabels();
    }

    public void setSlotActionsEnabled(boolean enabled) {
        slotActionsEnabled = enabled;
        for (int i = 0; i < SaveManager.MAX_SAVE_SLOTS; i++) {
            slotButtons[i].setEnabled(enabled);
            deleteButtons[i].setEnabled(enabled && cachedSaves[i] != null);
        }
    }

    private void applySlotLabels() {
        for (int i = 0; i < SaveManager.MAX_SAVE_SLOTS; i++) {
            int slotId = i + 1;
            Savefile s = cachedSaves[i];

            if (s == null) {
                slotLabels[i].setText(LanguageStrings.get(LanguageStrings.SAVE_EMPTY_SLOT));
                slotButtons[i].setText(LanguageStrings.get(LanguageStrings.UI_CREATE));
                deleteButtons[i].setText(LanguageStrings.get(LanguageStrings.UI_DELETE));
                deleteButtons[i].setEnabled(false);
            } else {
                int totalDays = (s.getDay() - 1) + ((s.getMonth() - 1) * 30) + (s.getYear() * 12 * 30);
                String displayName;
                if (s.isSpectatorMode()) {
                    String raw = s.getName() != null ? s.getName().trim() : "";
                    if (raw.isEmpty() || "Spectator".equalsIgnoreCase(raw)) {
                        displayName = LanguageStrings.get(LanguageStrings.SAVE_SPECTATOR_MODE);
                    } else {
                        displayName = raw + " (" + LanguageStrings.get(LanguageStrings.SAVE_SPECTATOR_MODE) + ")";
                    }
                } else {
                    displayName = LanguageStrings.formatSaveSlotDisplayName(
                            s.getName(), s.resolvePlayerDynastyTitleId(), slotId);
                }
                if (!s.allowsAchievements()) {
                    displayName = LanguageStrings.get(LanguageStrings.SETTINGS_SANDBOX_STAR_PREFIX) + displayName;
                }
                slotLabels[i].setText(LanguageStrings.format(LanguageStrings.SAVE_DAYS_FORMAT, displayName, totalDays));
                slotLabels[i].setToolTipText(s.getVersion() != null && !s.getVersion().isEmpty() ? s.getVersion() : null);
                slotButtons[i].setText(LanguageStrings.get(LanguageStrings.UI_LOAD));
                deleteButtons[i].setText(LanguageStrings.get(LanguageStrings.UI_DELETE));
                deleteButtons[i].setEnabled(slotActionsEnabled);
            }
            slotButtons[i].setEnabled(slotActionsEnabled);
        }
    }

    private boolean confirmAchievementTaintIfNeeded(boolean creatingNewSave, Savefile existing) {
        if (!frame.getEngine().hasAchievementTaintingSandbox()) {
            return true;
        }
        if (existing != null && !existing.allowsAchievements()) {
            return true;
        }
        if (!creatingNewSave && existing == null) {
            return true;
        }
        int result = UiOptionPane.showConfirmDialog(
                frame,
                LanguageStrings.get(creatingNewSave
                        ? LanguageStrings.SAVE_ACHIEVEMENTS_WARN_CREATE
                        : LanguageStrings.SAVE_ACHIEVEMENTS_WARN_LOAD),
                LanguageStrings.get(LanguageStrings.SAVE_ACHIEVEMENTS_WARN_TITLE),
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE);
        return result == JOptionPane.OK_OPTION;
    }

    private void taintSavefileIfSandboxActive(Savefile save) {
        if (save == null || !frame.getEngine().hasAchievementTaintingSandbox()) {
            return;
        }
        if (!save.allowsAchievements()) {
            return;
        }
        save.disableAchievements();
        saveManager.saveUserSlotAsync(save, ignored -> SwingUtilities.invokeLater(this::refreshSlots));
    }

    private void onCreateOrLoad(int slotId, int idx) {
        Savefile existing = cachedSaves[idx];
        
        if (existing == null) {
            if (!confirmAchievementTaintIfNeeded(true, null)) {
                return;
            }
            NewSaveRequest request = promptNewSave();
            if (request == null) {
                return;
            }

            SavedMapData chosenMapData = request.selectedMapData();
            if (request.worldMode() == WorldCreationMode.GENERATE_NEW) {
                World acceptedWorld = request.acceptedPreviewWorld();
                if (acceptedWorld == null) {
                    return;
                }
                chosenMapData = SavedMapService.createSavedMapData(acceptedWorld, request.baseName());
                if (frame.getEngine().isAutoSaveGeneratedMaps()) {
                    final SavedMapData mapToSave = chosenMapData;
                    final String mapBaseName = request.baseName();
                    CompletableFuture.runAsync(() -> {
                        try {
                            SavedMapService.saveGeneratedMapData(mapToSave, mapBaseName);
                        } catch (IOException ex) {
                            ex.printStackTrace();
                        }
                    });
                }
            } else if (request.worldMode() == WorldCreationMode.WORLD_DESIGNER) {
                WorldBuilderDialog builder = new WorldBuilderDialog(frame, frame.getEngine(), request.baseName(), true);
                builder.setVisible(true);
                chosenMapData = builder.getCompletedMapData();
                if (chosenMapData == null) {
                    return;
                }
            }

            Savefile save = new Savefile(slotId, request.baseName());
            save.setPlayerDynastyTitleId(request.titleId());
            save.setStarterBiomeId(request.starterBiomeId());
            save.setStarterDietId(request.starterDietId());
            save.setSpectatorMode(request.spectatorMode());
            save.setVersion(SaveManager.getAppVersion());
            if (chosenMapData != null) {
                SavedMapService.populateSavefileFromMapData(save, chosenMapData);
            }
            if (frame.getEngine().hasAchievementTaintingSandbox()) {
                save.disableAchievements();
            }
            saveManager.saveUserSlotAsync(save, success -> {
                if (!success) {
                    UiOptionPane.showMessageDialog(frame,
                            LanguageStrings.get(LanguageStrings.SAVE_ERROR_CREATE),
                            LanguageStrings.get(LanguageStrings.UI_ERROR),
                            JOptionPane.ERROR_MESSAGE);
                    return;
                }
                if (!save.isSpectatorMode() && frame.getEngine() != null) {
                    frame.getEngine().getGlobalStatsService().recordGameStarted();
                    frame.getEngine().flushGlobalStats();
                }
                refreshSlots();
                frame.openGameWithSave(save);
            });
        } else {
            loadExistingSlot(slotId);
        }
    }

    public boolean loadExistingSlot(int slotId) {
        if (slotId < 1 || slotId > SaveManager.MAX_SAVE_SLOTS) {
            return false;
        }
        Savefile fresh = saveManager.loadSlot(slotId);
        if (fresh == null) {
            refreshSlots();
            frame.refreshInitMenuOptions();
            UiOptionPane.showMessageDialog(frame,
                    LanguageStrings.get(LanguageStrings.UI_ERROR_LOADING),
                    LanguageStrings.get(LanguageStrings.UI_ERROR),
                    JOptionPane.ERROR_MESSAGE);
            return false;
        }
        if (!confirmAchievementTaintIfNeeded(false, fresh)) {
            return false;
        }
        taintSavefileIfSandboxActive(fresh);
        if (fresh.getVersion() == null || !fresh.getVersion().equals(SaveManager.getAppVersion())) {
            int choice = UiOptionPane.showConfirmDialog(
                    frame,
                    LanguageStrings.get(LanguageStrings.SAVE_UPDATE_VERSION_PROMPT),
                    LanguageStrings.get(LanguageStrings.SAVE_UPDATE_VERSION_TITLE),
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE);
            if (choice == JOptionPane.YES_OPTION) {
                fresh.setVersion(SaveManager.getAppVersion());
                saveManager.saveUserSlotAsync(fresh, null);
            }
        }
        cachedSaves[slotId - 1] = fresh;
        applySlotLabels();
        frame.openGameWithSave(fresh);
        return true;
    }

    private NewSaveRequest promptNewSave() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(AssetStyles.BACKGROUND_COLOR);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(6, 0, 6, 12);
        c.anchor = GridBagConstraints.WEST;

        JLabel nameLabel = new JLabel(LanguageStrings.get(LanguageStrings.SAVE_ENTER_NAME));
        nameLabel.setFont(AssetStyles.FONT_NORMAL);
        nameLabel.setForeground(AssetStyles.FONT_COLOR);
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 0;
        form.add(nameLabel, c);

        JTextField nameField = new JTextField();
        nameField.setPreferredSize(CREATE_SAVE_FIELD_SIZE);
        nameField.setMinimumSize(CREATE_SAVE_FIELD_SIZE);
        c.gridx = 1;
        c.weightx = 1.0;
        form.add(nameField, c);

        JLabel titleLabel = new JLabel(LanguageStrings.get(LanguageStrings.SAVE_ENTER_DYNASTY_TITLE));
        titleLabel.setFont(AssetStyles.FONT_NORMAL);
        titleLabel.setForeground(AssetStyles.FONT_COLOR);
        c.gridx = 0;
        c.gridy = 1;
        c.weightx = 0;
        form.add(titleLabel, c);

        JComboBox<DynastyTitle> titleCombo = new JComboBox<>(
                GameConstants.getDynastyTitles().toArray(new DynastyTitle[0]));
        titleCombo.setSelectedItem(GameConstants.DYNASTY_TITLE_DYNASTY);
        titleCombo.setPreferredSize(CREATE_SAVE_FIELD_SIZE);
        titleCombo.setMinimumSize(CREATE_SAVE_FIELD_SIZE);
        titleCombo.setRenderer((list, value, index, isSelected, cellHasFocus) -> {
            JLabel label = new JLabel(value != null ? value.getName() : "");
            if (isSelected) {
                label.setOpaque(true);
                label.setBackground(list.getSelectionBackground());
                label.setForeground(list.getSelectionForeground());
            }
            return label;
        });
        AssetStyles.styleComboBox(titleCombo);
        c.gridx = 1;
        c.weightx = 1.0;
        form.add(titleCombo, c);

        JLabel biomeLabel = new JLabel(LanguageStrings.get(LanguageStrings.WORLD_BIOME_PREFIX).trim());
        biomeLabel.setFont(AssetStyles.FONT_NORMAL);
        biomeLabel.setForeground(AssetStyles.FONT_COLOR);
        c.gridx = 0;
        c.gridy = 2;
        c.weightx = 0;
        form.add(biomeLabel, c);

        List<Biome> startingBiomes = GameConstants.getStartingBiomes();
        Biome[] biomeOptions = new Biome[startingBiomes.size() + 1];
        biomeOptions[0] = null;
        for (int i = 0; i < startingBiomes.size(); i++) {
            biomeOptions[i + 1] = startingBiomes.get(i);
        }
        JComboBox<Biome> biomeCombo = new JComboBox<>(biomeOptions);
        biomeCombo.setSelectedIndex(0);
        biomeCombo.setToolTipText(LanguageStrings.get(LanguageStrings.WORLD_BIOME_PREFIX).trim());
        biomeCombo.setPreferredSize(CREATE_SAVE_FIELD_SIZE);
        biomeCombo.setMinimumSize(CREATE_SAVE_FIELD_SIZE);
        biomeCombo.setRenderer((list, value, index, isSelected, cellHasFocus) -> {
            JLabel label = new JLabel(value != null
                    ? value.getName()
                    : LanguageStrings.get(LanguageStrings.SAVE_BIOME_RANDOM));
            if (value != null) {
                label.setIcon(value.getIcon());
                label.setIconTextGap(8);
                label.setToolTipText(value.getName());
            } else {
                label.setIcon(DiceRollResource.getFaceIcon(DiceRollResource.faceAtStep(0), 16));
                label.setIconTextGap(8);
                label.setToolTipText(LanguageStrings.get(LanguageStrings.SAVE_BIOME_RANDOM_TT));
            }
            if (isSelected) {
                label.setOpaque(true);
                label.setBackground(list.getSelectionBackground());
                label.setForeground(list.getSelectionForeground());
            }
            return label;
        });
        AssetStyles.styleComboBox(biomeCombo);
        c.gridx = 1;
        c.weightx = 1.0;
        form.add(biomeCombo, c);

        JLabel dietLabel = new JLabel(LanguageStrings.get(LanguageStrings.SAVE_ENTER_DIET));
        dietLabel.setFont(AssetStyles.FONT_NORMAL);
        dietLabel.setForeground(AssetStyles.FONT_COLOR);
        c.gridx = 0;
        c.gridy = 3;
        c.weightx = 0;
        form.add(dietLabel, c);

        JComboBox<SpeciesDiet> dietCombo = new JComboBox<>(
                GameConstants.getStartingSpeciesDiets().toArray(new SpeciesDiet[0]));
        dietCombo.setSelectedItem(GameConstants.DIET_FUNGIVOROUS);
        dietCombo.setToolTipText(LanguageStrings.get(LanguageStrings.SAVE_ENTER_DIET).replace(":", "").trim());
        dietCombo.setPreferredSize(CREATE_SAVE_FIELD_SIZE);
        dietCombo.setMinimumSize(CREATE_SAVE_FIELD_SIZE);
        dietCombo.setRenderer((list, value, index, isSelected, cellHasFocus) -> {
            JLabel label = new JLabel(value != null ? value.getName() : "");
            if (value != null) {
                label.setIcon(value.getIcon());
                label.setIconTextGap(8);
                label.setToolTipText(value.getName());
            }
            if (isSelected) {
                label.setOpaque(true);
                label.setBackground(list.getSelectionBackground());
                label.setForeground(list.getSelectionForeground());
            }
            return label;
        });
        AssetStyles.styleComboBox(dietCombo);
        c.gridx = 1;
        c.weightx = 1.0;
        form.add(dietCombo, c);

        JLabel worldLabel = new JLabel(LanguageStrings.get(LanguageStrings.SAVED_MAP_CHOOSE_MODE_TITLE) + ":");
        worldLabel.setFont(AssetStyles.FONT_NORMAL);
        worldLabel.setForeground(AssetStyles.FONT_COLOR);
        c.gridx = 0;
        c.gridy = 4;
        c.weightx = 0;
        form.add(worldLabel, c);

        JComboBox<WorldCreationMode> worldModeCombo = new JComboBox<>(WorldCreationMode.values());
        worldModeCombo.setSelectedItem(WorldCreationMode.GENERATE_NEW);
        worldModeCombo.setRenderer((list, value, index, isSelected, cellHasFocus) -> {
            String text = "";
            if (value != null) {
                text = LanguageStrings.get(value.labelKey);
            }
            JLabel label = new JLabel(text);
            if (isSelected) {
                label.setOpaque(true);
                label.setBackground(list.getSelectionBackground());
                label.setForeground(list.getSelectionForeground());
            }
            return label;
        });
        AssetStyles.styleComboBox(worldModeCombo);

        JButton worldActionButton = new JButton(LanguageStrings.get(LanguageStrings.SAVE_WORLD_PREVIEW));
        AssetStyles.styleCompactButton(worldActionButton);

        JPanel worldRow = new JPanel(new BorderLayout(8, 0));
        worldRow.setOpaque(false);
        worldRow.setPreferredSize(CREATE_SAVE_FIELD_SIZE);
        worldRow.setMinimumSize(CREATE_SAVE_FIELD_SIZE);
        worldRow.add(worldModeCombo, BorderLayout.CENTER);
        worldRow.add(worldActionButton, BorderLayout.EAST);
        c.gridx = 1;
        c.weightx = 1.0;
        form.add(worldRow, c);

        JLabel worldSummaryLabel = new JLabel();
        worldSummaryLabel.setFont(AssetStyles.FONT_SMALL);
        worldSummaryLabel.setForeground(AssetStyles.FONT_COLOR);
        worldSummaryLabel.setPreferredSize(new Dimension(CREATE_SAVE_FIELD_SIZE.width, 20));
        c.gridx = 1;
        c.gridy = 5;
        c.weightx = 1.0;
        c.insets = new Insets(0, 0, 6, 12);
        form.add(worldSummaryLabel, c);

        GeneratedMapPreviewDialog.WorldGenConfig[] genConfigRef = {
                GeneratedMapPreviewDialog.WorldGenConfig.defaultConfig()
        };
        World[] acceptedWorldRef = { null };
        SavedMapData[] chosenMapRef = { null };

        Runnable refreshWorldControls = () -> {
            WorldCreationMode mode = (WorldCreationMode) worldModeCombo.getSelectedItem();
            if (mode == WorldCreationMode.LOAD_SAVED) {
                worldActionButton.setText(LanguageStrings.get(LanguageStrings.SAVE_WORLD_CHOOSE_MAP));
                worldActionButton.setVisible(true);
                if (chosenMapRef[0] != null) {
                    String mName = chosenMapRef[0].mapName != null && !chosenMapRef[0].mapName.isBlank()
                            ? chosenMapRef[0].mapName
                            : LanguageStrings.get(LanguageStrings.WORLD_BUILDER_DEFAULT_NAME);
                    worldSummaryLabel.setText(mName + " (" + chosenMapRef[0].worldWidth + "x" + chosenMapRef[0].worldHeight + ")");
                } else {
                    worldSummaryLabel.setText(LanguageStrings.get(LanguageStrings.SAVE_WORLD_NO_MAP_SELECTED));
                }
            } else if (mode == WorldCreationMode.WORLD_DESIGNER) {
                worldActionButton.setVisible(false);
                worldSummaryLabel.setText(LanguageStrings.get(LanguageStrings.UI_WORLD_BUILDER_DESC));
            } else {
                worldActionButton.setText(LanguageStrings.get(LanguageStrings.SAVE_WORLD_PREVIEW));
                worldActionButton.setVisible(true);
                worldSummaryLabel.setText(formatWorldGenSummary(genConfigRef[0], acceptedWorldRef[0]));
            }
            worldRow.revalidate();
            worldRow.repaint();
        };

        worldActionButton.addActionListener(e -> {
            WorldCreationMode mode = (WorldCreationMode) worldModeCombo.getSelectedItem();
            Window dialogOwner = SwingUtilities.getWindowAncestor(worldActionButton);
            if (dialogOwner == null) {
                dialogOwner = frame;
            }
            if (mode == WorldCreationMode.LOAD_SAVED) {
                SavedMapData picked = openSavedMapPicker(dialogOwner);
                if (picked != null) {
                    chosenMapRef[0] = picked;
                }
            } else if (mode == WorldCreationMode.GENERATE_NEW) {
                GeneratedMapPreviewDialog previewDialog = new GeneratedMapPreviewDialog(
                        dialogOwner, genConfigRef[0], formatBaseName(nameField.getText()));
                previewDialog.setVisible(true);
                if (previewDialog.getOutcome() == GeneratedMapPreviewDialog.Outcome.ACCEPTED
                        && previewDialog.getPreviewWorld() != null) {
                    genConfigRef[0] = previewDialog.getCurrentConfig();
                    acceptedWorldRef[0] = previewDialog.getPreviewWorld();
                }
            }
            refreshWorldControls.run();
        });
        worldModeCombo.addActionListener(e -> refreshWorldControls.run());
        refreshWorldControls.run();

        JCheckBox spectatorCheck = new JCheckBox(LanguageStrings.get(LanguageStrings.SAVE_SPECTATOR_MODE));
        AssetStyles.styleCheckBox(spectatorCheck);

        JButton randomizeAllButton = new JButton(LanguageStrings.get(LanguageStrings.SAVE_RANDOMIZE_ALL));
        AssetStyles.styleButton(randomizeAllButton);
        randomizeAllButton.setIcon(DiceRollResource.getFaceIcon(DiceRollResource.faceAtStep(0), 16));
        randomizeAllButton.setIconTextGap(6);
        randomizeAllButton.setToolTipText(LanguageStrings.get(LanguageStrings.SAVE_RANDOMIZE_ALL_TT));
        randomizeAllButton.addActionListener(e -> {
            if (spectatorCheck.isSelected()) {
                return;
            }
            DiceRollResource.triggerRollAnimation(randomizeAllButton, 16);
            nameField.setText(pickRandomDynastyBaseName(nameField.getText()));
            List<DynastyTitle> titles = GameConstants.getDynastyTitles();
            if (!titles.isEmpty()) {
                titleCombo.setSelectedItem(titles.get(GameRandom.nextInt(titles.size())));
            }
            if (!startingBiomes.isEmpty()) {
                biomeCombo.setSelectedItem(startingBiomes.get(GameRandom.nextInt(startingBiomes.size())));
            }
            List<SpeciesDiet> diets = GameConstants.getStartingSpeciesDiets();
            if (!diets.isEmpty()) {
                dietCombo.setSelectedItem(diets.get(GameRandom.nextInt(diets.size())));
            }
        });

        JPanel optionsRow = new JPanel(new BorderLayout(12, 0));
        optionsRow.setOpaque(false);
        optionsRow.add(spectatorCheck, BorderLayout.WEST);
        optionsRow.add(randomizeAllButton, BorderLayout.EAST);
        c.gridx = 1;
        c.gridy = 6;
        c.weightx = 1.0;
        c.insets = new Insets(6, 0, 6, 12);
        form.add(optionsRow, c);

        JLabel previewLabel = new JLabel();
        previewLabel.setFont(AssetStyles.FONT_BOLD);
        previewLabel.setForeground(AssetStyles.FONT_COLOR_BRIGHT);
        previewLabel.setHorizontalAlignment(SwingConstants.CENTER);
        c.gridx = 0;
        c.gridy = 7;
        c.gridwidth = 2;
        c.insets = new Insets(14, 0, 0, 0);
        form.add(previewLabel, c);

        Runnable refreshPreview = () -> {
            if (spectatorCheck.isSelected()) {
                String base = formatBaseName(nameField.getText());
                previewLabel.setText(base.isEmpty()
                        ? LanguageStrings.get(LanguageStrings.SAVE_SPECTATOR_MODE)
                        : base + " (" + LanguageStrings.get(LanguageStrings.SAVE_SPECTATOR_MODE) + ")");
            } else {
                updateDynastyPreview(previewLabel, nameField, titleCombo);
            }
        };
        Runnable syncSpectatorControls = () -> {
            boolean spec = spectatorCheck.isSelected();
            titleCombo.setEnabled(!spec);
            biomeCombo.setEnabled(!spec);
            dietCombo.setEnabled(!spec);
            titleLabel.setEnabled(!spec);
            biomeLabel.setEnabled(!spec);
            dietLabel.setEnabled(!spec);
            randomizeAllButton.setEnabled(!spec);
            refreshPreview.run();
        };
        spectatorCheck.addActionListener(e -> syncSpectatorControls.run());
        syncSpectatorControls.run();
        nameField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                refreshPreview.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                refreshPreview.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                refreshPreview.run();
            }
        });
        titleCombo.addActionListener(e -> refreshPreview.run());
        refreshPreview.run();

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(AssetStyles.BACKGROUND_COLOR);
        panel.setBorder(new EmptyBorder(16, 24, 8, 24));
        panel.setPreferredSize(CREATE_SAVE_PANEL_SIZE);
        panel.setMinimumSize(CREATE_SAVE_PANEL_SIZE);
        panel.add(form, BorderLayout.CENTER);

        int result = UiOptionPane.showConfirmDialog(
                this,
                panel,
                LanguageStrings.get(LanguageStrings.SAVE_CREATE_TITLE),
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return null;
        }

        WorldCreationMode selectedMode = (WorldCreationMode) worldModeCombo.getSelectedItem();
        if (selectedMode == null) {
            selectedMode = WorldCreationMode.GENERATE_NEW;
        }
        if (selectedMode == WorldCreationMode.LOAD_SAVED && chosenMapRef[0] == null) {
            chosenMapRef[0] = openSavedMapPicker(frame);
            if (chosenMapRef[0] == null) {
                return null;
            }
        }
        SavedMapData selectedMapData = selectedMode == WorldCreationMode.LOAD_SAVED ? chosenMapRef[0] : null;

        String rawName = nameField.getText();
        Biome selectedBiomeItem = (Biome) biomeCombo.getSelectedItem();
        SpeciesDiet selectedDietItem = (SpeciesDiet) dietCombo.getSelectedItem();
        DynastyTitle selectedTitleItem = (DynastyTitle) titleCombo.getSelectedItem();

        if (!spectatorCheck.isSelected() && (rawName == null || rawName.trim().isEmpty())) {
            return null;
        }
        String baseName = spectatorCheck.isSelected()
                ? ((rawName == null || rawName.trim().isEmpty()) ? "Spectator" : formatBaseName(rawName))
                : formatBaseName(rawName);

        if (selectedMode == WorldCreationMode.GENERATE_NEW && acceptedWorldRef[0] == null) {
            GeneratedMapPreviewDialog previewDialog = new GeneratedMapPreviewDialog(
                    frame, genConfigRef[0], baseName);
            previewDialog.setVisible(true);
            if (previewDialog.getOutcome() != GeneratedMapPreviewDialog.Outcome.ACCEPTED
                    || previewDialog.getPreviewWorld() == null) {
                return null;
            }
            genConfigRef[0] = previewDialog.getCurrentConfig();
            acceptedWorldRef[0] = previewDialog.getPreviewWorld();
        }
        World acceptedPreviewWorld = selectedMode == WorldCreationMode.GENERATE_NEW ? acceptedWorldRef[0] : null;

        if (spectatorCheck.isSelected()) {
            return new NewSaveRequest(
                    baseName,
                    GameConstants.DYNASTY_TITLE_DYNASTY.getId(),
                    GameConstants.BIOME_PLAINS.getId(),
                    GameConstants.DIET_FUNGIVOROUS.getId(),
                    true,
                    selectedMode,
                    acceptedPreviewWorld,
                    selectedMapData);
        }

        int titleId = selectedTitleItem != null
                ? selectedTitleItem.getId()
                : GameConstants.DYNASTY_TITLE_DYNASTY.getId();
        String fullName = LanguageStrings.formatDynastyName(baseName, titleId);
        int confirm = UiOptionPane.showConfirmDialog(
                this,
                LanguageStrings.format(LanguageStrings.SAVE_DYNASTY_CONFIRM, fullName),
                LanguageStrings.get(LanguageStrings.SAVE_CREATE_TITLE),
                JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return null;
        }

        int starterBiomeId = resolveStarterBiomeId(selectedBiomeItem);
        int starterDietId = selectedDietItem != null ? selectedDietItem.getId() : GameConstants.DIET_FUNGIVOROUS.getId();
        return new NewSaveRequest(
                baseName,
                titleId,
                starterBiomeId,
                starterDietId,
                false,
                selectedMode,
                acceptedPreviewWorld,
                selectedMapData);
    }

    private SavedMapData openSavedMapPicker(Window owner) {
        SavedMapSelectionDialog dialog = new SavedMapSelectionDialog(owner instanceof JFrame ? (JFrame) owner : frame);
        Rectangle maxBounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        dialog.setBounds(maxBounds);
        dialog.setVisible(true);
        return dialog.getSelectedMapData();
    }

    private static GameConstants.WorldSizePreset findPresetForHeight(int height) {
        for (GameConstants.WorldSizePreset preset : GameConstants.getWorldSizePresets()) {
            if (preset.height() == height) {
                return preset;
            }
        }
        return GameConstants.getDefaultWorldSizePreset();
    }

    private static String formatWorldGenSummary(GeneratedMapPreviewDialog.WorldGenConfig cfg, World acceptedWorld) {
        if (acceptedWorld != null) {
            GameConstants.WorldSizePreset preset = findPresetForHeight(acceptedWorld.getWorldHeight());
            String sizeLabel = preset != null
                    ? preset.getLabel()
                    : (acceptedWorld.getWorldWidth() + "x" + acceptedWorld.getWorldHeight());
            return sizeLabel + " - " + GeneratedMapPreviewDialog.formatWorldStats(acceptedWorld);
        }
        GameConstants.WorldSizePreset preset = findPresetForHeight(cfg.worldHeight());
        String sizeLabel = preset != null
                ? preset.getLabel()
                : (GameNumbers.worldWidthForHeight(cfg.worldHeight()) + "x" + cfg.worldHeight());
        return sizeLabel + " - "
                + LanguageStrings.get(LanguageStrings.MULTI_MAP_PARAM_CONTINENTS) + " " + cfg.continents() + ", "
                + LanguageStrings.get(LanguageStrings.MULTI_MAP_PARAM_ISLANDS) + " " + cfg.islands() + ", "
                + cfg.landSharePct() + "%";
    }

    static int resolveStarterBiomeId(Biome selectedBiome) {
        if (selectedBiome != null) {
            return selectedBiome.getId();
        }
        List<Biome> startingBiomes = GameConstants.getStartingBiomes();
        if (startingBiomes != null && !startingBiomes.isEmpty()) {
            Biome picked = startingBiomes.get(GameRandom.nextInt(startingBiomes.size()));
            if (picked != null) {
                return picked.getId();
            }
        }
        return GameConstants.BIOME_PLAINS.getId();
    }

    static String pickRandomDynastyBaseName(String currentName) {
        List<String> keys = GameConstants.getAllDynastyThemeKeys();
        if (keys == null || keys.isEmpty()) {
            return "Solari";
        }
        String trimmedCurrent = currentName != null ? currentName.trim() : "";
        String picked = LanguageStrings.resolveDynastyThemeDisplay(keys.get(GameRandom.nextInt(keys.size())));
        for (int attempt = 0; attempt < 6 && keys.size() > 1 && picked.equalsIgnoreCase(trimmedCurrent); attempt++) {
            picked = LanguageStrings.resolveDynastyThemeDisplay(keys.get(GameRandom.nextInt(keys.size())));
        }
        String formatted = formatBaseName(picked);
        return formatted.isEmpty() ? "Solari" : formatted;
    }

    private static void updateDynastyPreview(JLabel previewLabel, JTextField nameField, JComboBox<DynastyTitle> titleCombo) {
        String baseName = formatBaseName(nameField.getText());
        DynastyTitle title = (DynastyTitle) titleCombo.getSelectedItem();
        if (title == null) {
            title = GameConstants.DYNASTY_TITLE_DYNASTY;
        }
        if (baseName.isEmpty()) {
            previewLabel.setText(LanguageStrings.format(LanguageStrings.SAVE_DYNASTY_PREVIEW, title.getName()));
        } else {
            previewLabel.setText(LanguageStrings.format(LanguageStrings.SAVE_DYNASTY_PREVIEW,
                    LanguageStrings.formatDynastyName(baseName, title)));
        }
    }

    private static String formatBaseName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "";
        }
        String trimmed = name.trim();
        return trimmed.substring(0, 1).toUpperCase() + trimmed.substring(1);
    }

    private void onDelete(int slotId, int idx) {
        int res = UiOptionPane.showConfirmDialog(this, LanguageStrings.format(LanguageStrings.SAVE_DELETE_CONFIRM, slotId), LanguageStrings.get(LanguageStrings.SAVE_DELETE_TITLE), JOptionPane.YES_NO_OPTION);
        if (res != JOptionPane.YES_OPTION) return;
        boolean ok = saveManager.deleteSlot(slotId);
        if (!ok) UiOptionPane.showMessageDialog(this, LanguageStrings.get(LanguageStrings.SAVE_DELETE_ERROR));
        refreshSlots();
    }

    enum WorldCreationMode {
        GENERATE_NEW(LanguageStrings.SAVED_MAP_GENERATE_NEW),
        LOAD_SAVED(LanguageStrings.SAVED_MAP_LOAD_SAVED),
        WORLD_DESIGNER(LanguageStrings.UI_WORLD_BUILDER);

        final String labelKey;

        WorldCreationMode(String labelKey) {
            this.labelKey = labelKey;
        }
    }

    private record NewSaveRequest(
            String baseName,
            int titleId,
            int starterBiomeId,
            int starterDietId,
            boolean spectatorMode,
            WorldCreationMode worldMode,
            World acceptedPreviewWorld,
            SavedMapData selectedMapData) {}
}
