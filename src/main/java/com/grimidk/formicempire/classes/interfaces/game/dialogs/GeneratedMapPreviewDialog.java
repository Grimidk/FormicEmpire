package com.grimidk.formicempire.classes.interfaces.game.dialogs;

import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.util.GameRandom;
import com.grimidk.formicempire.classes.interfaces.MainFrame;
import com.grimidk.formicempire.classes.interfaces.game.gamepanels.MiniMapPanel;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;
import com.grimidk.formicempire.classes.interfaces.ui.util.DiceRollResource;
import com.grimidk.formicempire.classes.interfaces.ui.util.EdgeTriggeredKeyBindings;
import com.grimidk.formicempire.classes.interfaces.ui.util.UiDialogUtils;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;

public class GeneratedMapPreviewDialog extends JDialog {

    private static final String CARD_PARAMS = "PARAMS";
    private static final String CARD_PREVIEW = "PREVIEW";

    public enum Outcome {
        ACCEPTED,
        CANCELLED
    }

    public record WorldGenConfig(
            int worldHeight,
            int continents,
            int islands,
            int landSharePct,
            int iceCapPct,
            int plates) {

        public static WorldGenConfig defaultConfig() {
            return new WorldGenConfig(GameNumbers.WORLD_RECT_HEIGHT, 3, 10, 28, 18, 6);
        }

        public static WorldGenConfig randomize(int worldHeight) {
            int resolvedHeight = worldHeight > 0 ? worldHeight : GameNumbers.WORLD_RECT_HEIGHT;
            return new WorldGenConfig(
                    resolvedHeight,
                    1 + GameRandom.nextInt(10),
                    GameRandom.nextInt(51),
                    10 + GameRandom.nextInt(26) * 2,
                    GameRandom.nextInt(51),
                    2 + GameRandom.nextInt(15));
        }

        public static WorldGenConfig clamped(WorldGenConfig config) {
            WorldGenConfig base = config != null ? config : defaultConfig();
            int resolvedHeight = base.worldHeight() > 0 ? base.worldHeight() : GameNumbers.WORLD_RECT_HEIGHT;
            return new WorldGenConfig(
                    resolvedHeight,
                    clamp(base.continents(), 0, 10),
                    clamp(base.islands(), -1, 50),
                    clamp(base.landSharePct(), 10, 60),
                    clamp(base.iceCapPct(), 0, 50),
                    clamp(base.plates(), 0, 16));
        }

        public static World generatePreviewWorld(WorldGenConfig config, String mapName) {
            WorldGenConfig resolved = clamped(config);
            World world = new World();
            world.setTargetContinentCount(resolved.continents());
            world.setMinIslandCount(resolved.islands());
            world.setContinentalLandPercentage(resolved.landSharePct() / 100.0);
            world.setTectonicPlateCount(resolved.plates());
            if (resolved.iceCapPct() <= 0) {
                world.setHasIceCaps(false);
                world.setIceCapPolarLimit(1.0);
            } else {
                world.setHasIceCaps(true);
                world.setIceCapPolarLimit(1.0 - (resolved.iceCapPct() / 100.0));
            }
            String effectiveName = (mapName != null && !mapName.isBlank())
                    ? mapName.trim()
                    : LanguageStrings.get(LanguageStrings.WORLD_BUILDER_DEFAULT_NAME);
            world.generateRectangularWorld(null, null, effectiveName, null, resolved.worldHeight(), false);
            return world;
        }
    }

    private final String mapName;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardsPanel = new JPanel(cardLayout);
    private final JComboBox<GameConstants.WorldSizePreset> worldSizeCombo;
    private final JSpinner continentSpinner;
    private final JSpinner islandSpinner;
    private final JSpinner landShareSpinner;
    private final JSpinner icecapSpinner;
    private final JSpinner plateSpinner;
    private final JButton randomizeButton;
    private final JButton resetParamsButton;
    private final MiniMapPanel miniMapPanel;
    private final JLabel statsLabel;
    private final JButton regenerateButton;
    private final JButton backToParamsButton;
    private final JButton acceptButton;

    private String activeCard = CARD_PARAMS;
    private SwingWorker<World, Void> currentWorker;
    private World previewWorld;
    private WorldGenConfig currentConfig;
    private Outcome outcome = Outcome.CANCELLED;

    public GeneratedMapPreviewDialog(Window owner, WorldGenConfig initialConfig, String mapName) {
        super(owner, LanguageStrings.get(LanguageStrings.SAVE_WORLD_PARAMS_TITLE), ModalityType.DOCUMENT_MODAL);
        this.currentConfig = WorldGenConfig.clamped(initialConfig);
        this.mapName = mapName;
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        if (owner instanceof MainFrame mainFrame) {
            mainFrame.applyGameCursors(this);
        } else if (owner != null) {
            Window root = SwingUtilities.getWindowAncestor(owner);
            if (root instanceof MainFrame mf) {
                mf.applyGameCursors(this);
            }
        }

        cardsPanel.setBackground(AssetStyles.UI_BG_PRIMARY);
        cardsPanel.setBorder(BorderFactory.createLineBorder(AssetStyles.BORDER_COLOR, AssetStyles.BORDER_THICKNESS_EXTERNAL));

        worldSizeCombo = new JComboBox<>(GameConstants.getWorldSizePresets().toArray(new GameConstants.WorldSizePreset[0]));
        worldSizeCombo.setSelectedItem(findPresetForHeight(currentConfig.worldHeight()));
        worldSizeCombo.setPreferredSize(new Dimension(240, 32));
        worldSizeCombo.setMinimumSize(new Dimension(240, 32));
        worldSizeCombo.setRenderer((list, value, index, isSelected, cellHasFocus) -> {
            JLabel label = new JLabel(value != null ? value.getLabel() : "");
            if (isSelected) {
                label.setOpaque(true);
                label.setBackground(list.getSelectionBackground());
                label.setForeground(list.getSelectionForeground());
            }
            return label;
        });
        AssetStyles.styleComboBox(worldSizeCombo);

        continentSpinner = new JSpinner(new SpinnerNumberModel(currentConfig.continents(), 0, 10, 1));
        continentSpinner.setPreferredSize(AssetStyles.preferredSpinnerSize(240));
        AssetStyles.styleSpinner(continentSpinner);
        continentSpinner.setToolTipText(LanguageStrings.get(LanguageStrings.MULTI_MAP_PARAM_CONTINENTS_TT));

        islandSpinner = new JSpinner(new SpinnerNumberModel(currentConfig.islands(), -1, 50, 1));
        islandSpinner.setPreferredSize(AssetStyles.preferredSpinnerSize(240));
        AssetStyles.styleSpinner(islandSpinner);
        islandSpinner.setToolTipText(LanguageStrings.get(LanguageStrings.MULTI_MAP_PARAM_ISLANDS_TT));

        landShareSpinner = new JSpinner(new SpinnerNumberModel(currentConfig.landSharePct(), 10, 60, 2));
        landShareSpinner.setPreferredSize(AssetStyles.preferredSpinnerSize(240));
        AssetStyles.styleSpinner(landShareSpinner);
        landShareSpinner.setToolTipText("10% - 60%");

        icecapSpinner = new JSpinner(new SpinnerNumberModel(currentConfig.iceCapPct(), 0, 50, 1));
        icecapSpinner.setPreferredSize(AssetStyles.preferredSpinnerSize(240));
        AssetStyles.styleSpinner(icecapSpinner);
        icecapSpinner.setToolTipText(LanguageStrings.get(LanguageStrings.MULTI_MAP_PARAM_ICECAP_TT));

        plateSpinner = new JSpinner(new SpinnerNumberModel(currentConfig.plates(), 0, 16, 1));
        plateSpinner.setPreferredSize(AssetStyles.preferredSpinnerSize(240));
        AssetStyles.styleSpinner(plateSpinner);
        plateSpinner.setToolTipText(LanguageStrings.get(LanguageStrings.MULTI_MAP_PARAM_PLATES_TT));

        randomizeButton = new JButton(LanguageStrings.get(LanguageStrings.SAVE_WORLD_RANDOMIZE));
        AssetStyles.styleButton(randomizeButton);
        randomizeButton.setIcon(DiceRollResource.getFaceIcon(DiceRollResource.faceAtStep(0), 16));
        randomizeButton.setIconTextGap(6);
        randomizeButton.addActionListener(e -> applyRandomizedParameters());

        resetParamsButton = new JButton(LanguageStrings.get(LanguageStrings.MULTI_MAP_PARAM_RESET));
        AssetStyles.styleCompactButton(resetParamsButton);
        resetParamsButton.addActionListener(e -> resetParameters());

        JPanel paramsCard = buildParamsCard();

        miniMapPanel = new MiniMapPanel(null, (World) null, null);
        miniMapPanel.setPreferredSize(new Dimension(760, 420));
        statsLabel = new JLabel(LanguageStrings.get(LanguageStrings.MULTI_MAP_GENERATING), SwingConstants.CENTER);
        statsLabel.setFont(AssetStyles.FONT_NORMAL);
        statsLabel.setForeground(AssetStyles.FONT_COLOR);

        regenerateButton = new JButton(LanguageStrings.get(LanguageStrings.SAVE_WORLD_REGENERATE));
        AssetStyles.styleButton(regenerateButton);
        regenerateButton.addActionListener(e -> generatePreview());

        backToParamsButton = new JButton(LanguageStrings.get(LanguageStrings.SAVE_WORLD_BACK_TO_PARAMS));
        AssetStyles.styleButton(backToParamsButton);
        backToParamsButton.addActionListener(e -> showParamsCard());

        acceptButton = new JButton(LanguageStrings.get(LanguageStrings.SAVE_WORLD_ACCEPT));
        AssetStyles.styleButton(acceptButton);
        acceptButton.setEnabled(false);
        acceptButton.addActionListener(e -> acceptPreview());

        JPanel previewCard = buildPreviewCard();

        cardsPanel.add(paramsCard, CARD_PARAMS);
        cardsPanel.add(previewCard, CARD_PREVIEW);
        setContentPane(cardsPanel);
        showParamsCard();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cancelWorker();
                currentConfig = captureConfig();
                outcome = Outcome.CANCELLED;
            }
        });

        EdgeTriggeredKeyBindings.bind(
                getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW),
                getRootPane().getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT),
                getRootPane().getActionMap(),
                KeyEvent.VK_ESCAPE,
                "escapeGeneratedPreviewDialog",
                () -> {
                    if (CARD_PREVIEW.equals(activeCard)) {
                        showParamsCard();
                    } else {
                        cancelDialog();
                    }
                });

        UiDialogUtils.prepareDialog(this, owner);
        pack();
        Dimension packed = getSize();
        setSize(Math.max(820, packed.width), Math.max(540, packed.height));
        setMinimumSize(new Dimension(680, 480));
        setLocationRelativeTo(owner);
    }

    private JPanel buildParamsCard() {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(AssetStyles.UI_BG_PRIMARY);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.insets = new Insets(6, 0, 6, 16);
        gc.anchor = GridBagConstraints.WEST;

        addFormRow(form, gc, 0, LanguageStrings.get(LanguageStrings.UI_WORLD_SIZE) + ":", worldSizeCombo);
        addFormRow(form, gc, 1, LanguageStrings.get(LanguageStrings.MULTI_MAP_PARAM_CONTINENTS), continentSpinner);
        addFormRow(form, gc, 2, LanguageStrings.get(LanguageStrings.MULTI_MAP_PARAM_ISLANDS), islandSpinner);
        addFormRow(form, gc, 3, LanguageStrings.get(LanguageStrings.MULTI_MAP_PARAM_LAND_SHARE), landShareSpinner);
        addFormRow(form, gc, 4, LanguageStrings.get(LanguageStrings.MULTI_MAP_PARAM_ICECAP), icecapSpinner);
        addFormRow(form, gc, 5, LanguageStrings.get(LanguageStrings.MULTI_MAP_PARAM_PLATES), plateSpinner);

        JPanel paramTools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        paramTools.setOpaque(false);
        paramTools.add(resetParamsButton);
        paramTools.add(randomizeButton);
        gc.gridx = 0;
        gc.gridy = 6;
        gc.gridwidth = 2;
        gc.insets = new Insets(14, 0, 0, 0);
        form.add(paramTools, gc);

        JPanel centerWrap = new JPanel(new GridBagLayout());
        centerWrap.setOpaque(false);
        centerWrap.setBorder(new EmptyBorder(24, 32, 24, 32));
        centerWrap.add(form);
        card.add(centerWrap, BorderLayout.CENTER);

        JPanel southPanel = new JPanel(new BorderLayout());
        southPanel.setBackground(AssetStyles.UI_BG_SECONDARY);
        southPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(AssetStyles.BORDER_THICKNESS_INTERNAL, 0, 0, 0, AssetStyles.BORDER_COLOR),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));

        JButton backButton = new JButton(LanguageStrings.get(LanguageStrings.UI_BACK));
        AssetStyles.styleButton(backButton);
        backButton.addActionListener(e -> cancelDialog());

        JButton generateButton = new JButton(LanguageStrings.get(LanguageStrings.SAVE_WORLD_GENERATE));
        AssetStyles.styleButton(generateButton);
        generateButton.addActionListener(e -> showPreviewAndGenerate());

        southPanel.add(backButton, BorderLayout.WEST);
        southPanel.add(generateButton, BorderLayout.EAST);
        card.add(southPanel, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildPreviewCard() {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(AssetStyles.UI_BG_PRIMARY);

        JPanel centerPanel = new JPanel(new BorderLayout(0, 8));
        centerPanel.setOpaque(false);
        centerPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 8, 12));

        JPanel mapFrame = new JPanel(new BorderLayout());
        mapFrame.setBackground(AssetStyles.UI_BG_SECONDARY);
        mapFrame.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AssetStyles.BORDER_COLOR, AssetStyles.BORDER_THICKNESS_INTERNAL),
                BorderFactory.createEmptyBorder(6, 6, 6, 6)));
        mapFrame.add(miniMapPanel, BorderLayout.CENTER);
        centerPanel.add(mapFrame, BorderLayout.CENTER);
        centerPanel.add(statsLabel, BorderLayout.SOUTH);
        card.add(centerPanel, BorderLayout.CENTER);

        JPanel southPanel = new JPanel(new BorderLayout());
        southPanel.setBackground(AssetStyles.UI_BG_SECONDARY);
        southPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(AssetStyles.BORDER_THICKNESS_INTERNAL, 0, 0, 0, AssetStyles.BORDER_COLOR),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));

        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftActions.setOpaque(false);
        leftActions.add(regenerateButton);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightActions.setOpaque(false);
        rightActions.add(backToParamsButton);
        rightActions.add(acceptButton);

        southPanel.add(leftActions, BorderLayout.WEST);
        southPanel.add(rightActions, BorderLayout.EAST);
        card.add(southPanel, BorderLayout.SOUTH);
        return card;
    }

    private static void addFormRow(JPanel form, GridBagConstraints gc, int row, String labelText, JComponent field) {
        JLabel label = new JLabel(labelText);
        label.setFont(AssetStyles.FONT_NORMAL);
        label.setForeground(AssetStyles.FONT_COLOR);
        gc.gridx = 0;
        gc.gridy = row;
        gc.weightx = 0;
        gc.gridwidth = 1;
        form.add(label, gc);
        gc.gridx = 1;
        gc.weightx = 1.0;
        form.add(field, gc);
    }

    public Outcome getOutcome() {
        return outcome;
    }

    public World getPreviewWorld() {
        return previewWorld;
    }

    public WorldGenConfig getCurrentConfig() {
        return currentConfig;
    }

    public static String formatWorldStats(World w) {
        if (w == null) {
            return "";
        }
        List<Hex> hexes = w.getHexes();
        int totalHexes = hexes != null ? hexes.size() : 0;
        int contHexes = 0;
        int iceHexes = 0;
        if (hexes != null) {
            for (Hex h : hexes) {
                if (h == null) {
                    continue;
                }
                if (h.getBiome() == GameConstants.BIOME_ICE_FIELD
                        || (h.getContinentId() == 0 && !h.isIsland()
                                && h.getBiome() != GameConstants.BIOME_OCEAN
                                && h.getBiome() != GameConstants.BIOME_DEEP_OCEAN
                                && h.getBiome() != GameConstants.BIOME_SHALLOW_OCEAN
                                && h.getBiome() != GameConstants.BIOME_ABYSS)) {
                    iceHexes++;
                } else if (h.getContinentId() > 0 || h.isIsland()) {
                    contHexes++;
                }
            }
        }
        double contPct = totalHexes > 0 ? (100.0 * contHexes / totalHexes) : 0.0;
        double icePct = totalHexes > 0 ? (100.0 * iceHexes / totalHexes) : 0.0;
        return String.format(
                LanguageStrings.get(LanguageStrings.MULTI_MAP_STATS_FMT),
                w.getContinentCount(), w.getIslandCount(), contPct, icePct);
    }

    private void showParamsCard() {
        cancelWorker();
        activeCard = CARD_PARAMS;
        setTitle(LanguageStrings.get(LanguageStrings.SAVE_WORLD_PARAMS_TITLE));
        cardLayout.show(cardsPanel, CARD_PARAMS);
    }

    private void showPreviewAndGenerate() {
        currentConfig = captureConfig();
        activeCard = CARD_PREVIEW;
        setTitle(LanguageStrings.get(LanguageStrings.SAVE_WORLD_PREVIEW_TITLE));
        cardLayout.show(cardsPanel, CARD_PREVIEW);
        generatePreview();
    }

    private void acceptPreview() {
        if (previewWorld == null) {
            return;
        }
        cancelWorker();
        currentConfig = captureConfig();
        outcome = Outcome.ACCEPTED;
        dispose();
    }

    private void cancelDialog() {
        cancelWorker();
        currentConfig = captureConfig();
        outcome = Outcome.CANCELLED;
        dispose();
    }

    private void cancelWorker() {
        if (currentWorker != null && !currentWorker.isDone()) {
            currentWorker.cancel(true);
        }
    }

    private void applyRandomizedParameters() {
        DiceRollResource.triggerRollAnimation(randomizeButton, 16);
        GameConstants.WorldSizePreset selectedSizePreset = (GameConstants.WorldSizePreset) worldSizeCombo.getSelectedItem();
        int h = selectedSizePreset != null ? selectedSizePreset.height() : GameNumbers.WORLD_RECT_HEIGHT;
        applyConfigToInputs(WorldGenConfig.randomize(h));
    }

    private void resetParameters() {
        applyConfigToInputs(WorldGenConfig.defaultConfig());
    }

    private void applyConfigToInputs(WorldGenConfig cfg) {
        worldSizeCombo.setSelectedItem(findPresetForHeight(cfg.worldHeight()));
        continentSpinner.setValue(cfg.continents());
        islandSpinner.setValue(cfg.islands());
        landShareSpinner.setValue(cfg.landSharePct());
        icecapSpinner.setValue(cfg.iceCapPct());
        plateSpinner.setValue(cfg.plates());
        currentConfig = cfg;
    }

    private WorldGenConfig captureConfig() {
        GameConstants.WorldSizePreset selectedSizePreset = (GameConstants.WorldSizePreset) worldSizeCombo.getSelectedItem();
        int h = selectedSizePreset != null ? selectedSizePreset.height() : GameNumbers.WORLD_RECT_HEIGHT;
        return WorldGenConfig.clamped(new WorldGenConfig(
                h,
                ((Number) continentSpinner.getValue()).intValue(),
                ((Number) islandSpinner.getValue()).intValue(),
                ((Number) landShareSpinner.getValue()).intValue(),
                ((Number) icecapSpinner.getValue()).intValue(),
                ((Number) plateSpinner.getValue()).intValue()));
    }

    private void generatePreview() {
        cancelWorker();
        currentConfig = captureConfig();
        previewWorld = null;
        acceptButton.setEnabled(false);
        miniMapPanel.setExplicitWorld(null);
        statsLabel.setText(LanguageStrings.get(LanguageStrings.MULTI_MAP_GENERATING));

        final WorldGenConfig cfg = currentConfig;
        final String targetName = mapName;
        SwingWorker<World, Void> worker = new SwingWorker<>() {
            @Override
            protected World doInBackground() {
                if (isCancelled()) {
                    return null;
                }
                return WorldGenConfig.generatePreviewWorld(cfg, targetName);
            }

            @Override
            protected void done() {
                if (isCancelled()) {
                    return;
                }
                try {
                    World world = get();
                    if (world == null) {
                        return;
                    }
                    previewWorld = world;
                    miniMapPanel.setExplicitWorld(world);
                    statsLabel.setText(formatWorldStats(world));
                    acceptButton.setEnabled(true);
                } catch (Exception ignored) {
                }
            }
        };
        currentWorker = worker;
        worker.execute();
    }

    private static GameConstants.WorldSizePreset findPresetForHeight(int height) {
        for (GameConstants.WorldSizePreset preset : GameConstants.getWorldSizePresets()) {
            if (preset.height() == height) {
                return preset;
            }
        }
        return GameConstants.getDefaultWorldSizePreset();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
