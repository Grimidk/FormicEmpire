package com.grimidk.formicempire.classes.interfaces.game.dialogs;

import com.grimidk.formicempire.classes.constants.misc.ResourceType;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.entities.services.colony.ColonyLabourService;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.interfaces.game.DialogTutorialCatalog;
import com.grimidk.formicempire.classes.interfaces.game.DialogTutorialCatalog.DialogTutorialPage;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;
import com.grimidk.formicempire.classes.interfaces.ui.util.UiOptionPane;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.interfaces.MainFrame;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Semaphore;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

public class AbilitiesDialog extends ZeroDialog {

    private static final int ACTION_PANEL_WIDTH = 155;

    private final Colony colony;
    private final JPanel listPanel;
    private final JLabel researchPointsLabel;
    private final JLabel syrupStockLabel;
    private final JLabel proteinStockLabel;

    @FunctionalInterface
    private interface TriggerSync {
        void sync();
    }

    private record AbilityRow(JPanel panel, JButton button, JLabel costLabel, JLabel statusLabel) {}

    private final List<TriggerSync> triggerSyncs = new ArrayList<>();
    private final List<AbilityRow> abilityRows = new ArrayList<>();

    public AbilitiesDialog(JFrame owner, Colony colony) {
        super(owner, LanguageStrings.DIALOG_ABILITIES_TITLE, AssetStyles.DEFAULT_DIALOG_SIZE);
        this.colony = colony;

        JPanel northPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 4));
        northPanel.setBackground(AssetStyles.UI_BG_SECONDARY);
        northPanel.setBorder(new EmptyBorder(5, 5, 5, 5));
        researchPointsLabel = createHeaderStockLabel(
                GameConstants.ICON_RESEARCH,
                LanguageStrings.get(LanguageStrings.TOOLTIP_RESEARCH_POINTS));
        syrupStockLabel = createHeaderStockLabel(
                GameConstants.RESOURCE_SYRUP.getIcon(),
                GameConstants.RESOURCE_SYRUP.getName());
        proteinStockLabel = createHeaderStockLabel(
                GameConstants.RESOURCE_MEAT.getIcon(),
                GameConstants.RESOURCE_MEAT.getName());
        northPanel.add(researchPointsLabel);
        northPanel.add(syrupStockLabel);
        northPanel.add(proteinStockLabel);
        add(northPanel, BorderLayout.NORTH);

        listPanel = new JPanel();
        listPanel.setBackground(AssetStyles.UI_BG_PRIMARY);
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        JScrollPane scrollPane = new JScrollPane(listPanel);
        scrollPane.getViewport().setBackground(AssetStyles.UI_BG_PRIMARY);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(scrollPane, BorderLayout.CENTER);

        registerCloseKey(KeyEvent.VK_C);
    }

    private static JLabel createHeaderStockLabel(Icon icon, String tooltip) {
        JLabel label = new JLabel();
        label.setFont(AssetStyles.FONT_BOLD);
        label.setForeground(AssetStyles.TEXT_HEADER);
        label.setIcon(icon);
        label.setIconTextGap(6);
        label.setToolTipText(tooltip);
        return label;
    }

    @Override
    protected List<DialogTutorialPage> buildTutorialPages() {
        return DialogTutorialCatalog.forAbilities(colony, () -> listPanel);
    }

    @Override
    protected void refreshDialog() {
        listPanel.removeAll();
        triggerSyncs.clear();
        abilityRows.clear();

        updateStockLabels();

        boolean hasAnyAbility = false;

        if (colony.hasUpgrade(GameUnlocks.ABILITY_FORCED_FLIGHT)) {
            int currentCost = colony.getNuptialFlightCost();
            AbilityRow row = createAbilityPanel(
                    LanguageStrings.get(LanguageStrings.ABILITY_FORCED_FLIGHT),
                    GameUnlocks.ABILITY_FORCED_FLIGHT.getIcon(),
                    LanguageStrings.format(LanguageStrings.ABILITY_FORCED_FLIGHT_DESC, currentCost),
                    createCostLabel(GameConstants.ICON_RESEARCH, currentCost),
                    e -> triggerForcedFlight());
            abilityRows.add(row);
            triggerSyncs.add(() -> syncForcedFlight(row));
            listPanel.add(row.panel());
            listPanel.add(Box.createVerticalStrut(10));
            hasAnyAbility = true;
        }

        if (colony.hasUpgrade(GameUnlocks.ABILITY_MASS_FLIGHT) && colony.getDynasty() != null) {
            int massCost = colony.getDynasty().getMassNuptialFlightCost();
            AbilityRow row = createAbilityPanel(
                    LanguageStrings.get(LanguageStrings.ABILITY_MASS_FLIGHT),
                    GameUnlocks.ABILITY_MASS_FLIGHT.getIcon(),
                    LanguageStrings.format(LanguageStrings.ABILITY_MASS_FLIGHT_DESC, massCost),
                    createCostLabel(GameConstants.ICON_RESEARCH, massCost),
                    e -> runWithEngineLock(world -> colony.getDynasty().runMassNuptialFlight(world)));
            abilityRows.add(row);
            triggerSyncs.add(() -> syncMassFlight(row));
            listPanel.add(row.panel());
            listPanel.add(Box.createVerticalStrut(10));
            hasAnyAbility = true;
        }

        if (colony.hasUpgrade(GameUnlocks.ABILITY_PHEROMONE_STORM)) {
            int syrupCost = GameNumbers.PHEROMONE_STORM_SYRUP_COST;
            AbilityRow row = createAbilityPanel(
                    GameUnlocks.ABILITY_PHEROMONE_STORM.getName(),
                    GameUnlocks.ABILITY_PHEROMONE_STORM.getIcon(),
                    GameUnlocks.ABILITY_PHEROMONE_STORM.getDescription(),
                    createCostLabel(GameConstants.RESOURCE_SYRUP.getIcon(), syrupCost),
                    e -> {
                        if (colony.activatePheromoneStorm()) {
                            refreshDialog();
                        }
                    });
            abilityRows.add(row);
            triggerSyncs.add(() -> syncResourceAbility(
                    row,
                    syrupCost,
                    GameConstants.RESOURCE_SYRUP,
                    colony::getPheromoneStormMonthsRemaining,
                    colony::getSyrups));
            listPanel.add(row.panel());
            listPanel.add(Box.createVerticalStrut(10));
            hasAnyAbility = true;
        }

        if (colony.hasUpgrade(GameUnlocks.ABILITY_CREATINE_DIET)) {
            int proteinCost = GameNumbers.CREATINE_DIET_PROTEIN_COST;
            AbilityRow row = createAbilityPanel(
                    GameUnlocks.ABILITY_CREATINE_DIET.getName(),
                    GameUnlocks.ABILITY_CREATINE_DIET.getIcon(),
                    GameUnlocks.ABILITY_CREATINE_DIET.getDescription(),
                    createCostLabel(GameConstants.RESOURCE_MEAT.getIcon(), proteinCost),
                    e -> {
                        if (colony.activateCreatineDiet()) {
                            refreshDialog();
                        }
                    });
            abilityRows.add(row);
            triggerSyncs.add(() -> syncResourceAbility(
                    row,
                    proteinCost,
                    GameConstants.RESOURCE_MEAT,
                    colony::getCreatineDietMonthsRemaining,
                    colony::getProtein));
            listPanel.add(row.panel());
            listPanel.add(Box.createVerticalStrut(10));
            hasAnyAbility = true;
        }

        if (!hasAnyAbility) {
            JLabel empty = new JLabel(LanguageStrings.get(LanguageStrings.ABILITY_NO_ABILITIES));
            empty.setForeground(AssetStyles.TEXT_NORMAL);
            empty.setFont(AssetStyles.FONT_NORMAL);
            empty.setAlignmentX(Component.CENTER_ALIGNMENT);
            listPanel.add(Box.createVerticalGlue());
            listPanel.add(empty);
            listPanel.add(Box.createVerticalGlue());
        }

        syncAllTriggers();
        listPanel.revalidate();
        listPanel.repaint();
    }

    private void triggerForcedFlight() {
        World world = resolveWorld();
        if (world == null) {
            return;
        }
        Hex targetHex = null;
        for (Hex h : world.getHexes()) {
            if (h.getColony() == colony) {
                targetHex = h;
                break;
            }
        }
        if (targetHex == null) {
            UiOptionPane.showMessageDialog(this,
                    LanguageStrings.get(LanguageStrings.ABILITY_ERROR_LOCATE_COLONY));
            return;
        }
        Hex resolvedHex = targetHex;
        runWithEngineLock(w -> colony.forceNuptialFlight(w, resolvedHex));
    }

    private void runWithEngineLock(Consumer<World> action) {
        Engine engine = resolveEngine();
        if (engine == null) {
            return;
        }
        World world = engine.getWorld();
        if (world == null) {
            return;
        }
        boolean resumeAfter = !engine.isPaused();
        if (resumeAfter) {
            engine.pauseEngine();
        }
        Semaphore sema = engine.getSema();
        if (sema != null) {
            sema.acquireUninterruptibly();
        }
        try {
            action.accept(world);
        } finally {
            if (sema != null) {
                sema.release();
            }
            if (resumeAfter) {
                engine.resumeEngine();
            }
        }
        refreshDialog();
    }

    private void syncForcedFlight(AbilityRow row) {
        int cost = colony.getNuptialFlightCost();
        row.costLabel().setText(AssetStyles.formatNumber(cost));
        row.statusLabel().setText("");
        applyTriggerState(row.button(), getNuptialFailureReason(cost));
    }

    private void syncMassFlight(AbilityRow row) {
        if (colony.getDynasty() == null) {
            return;
        }
        int cost = colony.getDynasty().getMassNuptialFlightCost();
        row.costLabel().setText(AssetStyles.formatNumber(cost));
        World world = resolveWorld();
        int eligible = world != null ? colony.getDynasty().countNuptialEligibleColonies(world) : -1;
        String fail;
        if (eligible == 0) {
            fail = LanguageStrings.get(LanguageStrings.ABILITY_ERROR_NO_ELIGIBLE_COLONIES);
        } else if (!isFreeAbilities() && colony.getResearchPoints() < cost) {
            fail = LanguageStrings.format(LanguageStrings.ABILITY_ERROR_NOT_ENOUGH_RP, cost);
        } else {
            fail = null;
        }
        if (eligible >= 0) {
            row.statusLabel().setText(LanguageStrings.format(
                    LanguageStrings.ABILITY_MASS_FLIGHT_READY_FMT,
                    AssetStyles.formatNumber(eligible)));
            row.statusLabel().setForeground(eligible > 0 ? AssetStyles.TEXT_SUCCESS : AssetStyles.TEXT_WARNING);
        } else {
            row.statusLabel().setText("");
        }
        applyTriggerState(row.button(), fail);
    }

    private void syncResourceAbility(AbilityRow row, int cost, ResourceType resourceType,
            IntSupplier remainingMonthsSupplier, IntSupplier availableSupplier) {
        row.costLabel().setText(AssetStyles.formatNumber(cost));
        int monthsLeft = remainingMonthsSupplier.getAsInt();
        String fail;
        if (monthsLeft > 0) {
            fail = LanguageStrings.get(LanguageStrings.ABILITY_ERROR_ALREADY_ACTIVE);
            row.statusLabel().setText(LanguageStrings.format(
                    LanguageStrings.ABILITY_ACTIVE_MONTHS_FMT,
                    AssetStyles.formatNumber(monthsLeft)));
            row.statusLabel().setForeground(AssetStyles.TEXT_SUCCESS);
        } else {
            row.statusLabel().setText("");
            int available = availableSupplier.getAsInt();
            if (isFreeAbilities() || available >= cost) {
                fail = null;
            } else {
                fail = String.format(
                        LanguageStrings.get(LanguageStrings.ABILITY_ERROR_NOT_ENOUGH_RESOURCE),
                        cost,
                        resourceType.getName());
            }
        }
        applyTriggerState(row.button(), fail);
    }

    private static void applyTriggerState(JButton button, String failureReason) {
        boolean enabled = failureReason == null;
        button.setEnabled(enabled);
        button.setToolTipText(enabled ? null : failureReason);
    }

    private void syncAllTriggers() {
        for (TriggerSync sync : triggerSyncs) {
            sync.sync();
        }
    }

    private String getNuptialFailureReason(int cost) {
        if (!isFreeAbilities() && colony.getResearchPoints() < cost) {
            return LanguageStrings.format(LanguageStrings.ABILITY_ERROR_NOT_ENOUGH_RP, cost);
        }
        if (!ColonyLabourService.meetsNuptialRequirements(colony)) {
            if (colony.getDrones().isEmpty()) {
                return LanguageStrings.get(LanguageStrings.ABILITY_ERROR_NO_DRONES);
            }
            return LanguageStrings.get(LanguageStrings.ABILITY_ERROR_NO_BREEDERS);
        }
        return null;
    }

    private void updateStockLabels() {
        Engine eng = resolveEngine();
        researchPointsLabel.setText(eng != null && eng.isInfiniteResearch()
                ? "\u221E"
                : AssetStyles.formatNumber(colony.getResearchPoints()));
        syrupStockLabel.setText(AssetStyles.formatNumber(colony.getSyrups()));
        proteinStockLabel.setText(AssetStyles.formatNumber(colony.getProtein()));
    }

    private boolean isFreeAbilities() {
        Engine eng = resolveEngine();
        return eng != null && eng.isFreeAbilities();
    }

    private Engine resolveEngine() {
        if (getOwner() instanceof MainFrame main && main.getEngine() != null) {
            return main.getEngine();
        }
        if (colony == null || colony.getDynasty() == null || colony.getDynasty().getOwningWorld() == null) {
            return null;
        }
        return colony.getDynasty().getOwningWorld().getEngine();
    }

    private World resolveWorld() {
        Engine eng = resolveEngine();
        if (eng != null && eng.getWorld() != null) {
            return eng.getWorld();
        }
        if (colony != null && colony.getDynasty() != null) {
            return colony.getDynasty().getOwningWorld();
        }
        return null;
    }

    private JLabel createCostLabel(Icon icon, int amount) {
        JLabel label = new JLabel(AssetStyles.formatNumber(amount), icon, SwingConstants.CENTER);
        label.setForeground(AssetStyles.TEXT_NORMAL);
        label.setFont(AssetStyles.FONT_BOLD);
        label.setIconTextGap(6);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        return label;
    }

    private AbilityRow createAbilityPanel(String title, Icon titleIcon, String desc, JLabel costLabel, ActionListener action) {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(AssetStyles.UI_BG_SECONDARY);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        TitledBorder border = new TitledBorder(AssetStyles.PANEL_BORDER, title);
        border.setTitleColor(AssetStyles.TEXT_HEADER);
        border.setTitleFont(AssetStyles.FONT_BOLD);
        panel.setBorder(border);

        if (titleIcon != null) {
            JLabel iconLabel = new JLabel(titleIcon);
            iconLabel.setBorder(new EmptyBorder(5, 5, 5, 5));
            iconLabel.setVerticalAlignment(SwingConstants.TOP);
            panel.add(iconLabel, BorderLayout.WEST);
        }

        JTextArea descriptionArea = new JTextArea(desc);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setLineWrap(true);
        descriptionArea.setEditable(false);
        descriptionArea.setFocusable(false);
        descriptionArea.setEnabled(false);
        descriptionArea.setDisabledTextColor(AssetStyles.TEXT_NORMAL);
        descriptionArea.setBackground(panel.getBackground());
        descriptionArea.setForeground(AssetStyles.TEXT_NORMAL);
        descriptionArea.setFont(AssetStyles.FONT_NORMAL);
        panel.add(descriptionArea, BorderLayout.CENTER);

        JPanel actionPanel = new JPanel();
        actionPanel.setOpaque(false);
        actionPanel.setLayout(new BoxLayout(actionPanel, BoxLayout.Y_AXIS));
        actionPanel.setBorder(new EmptyBorder(0, 0, 0, 5));

        costLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton btn = new JButton(LanguageStrings.get(LanguageStrings.UI_TRIGGER));
        AssetStyles.styleButton(btn);
        btn.setFocusable(false);
        btn.addActionListener(action);
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        Dimension btnSize = new Dimension(ACTION_PANEL_WIDTH, btn.getPreferredSize().height);
        btn.setPreferredSize(btnSize);
        btn.setMinimumSize(btnSize);
        btn.setMaximumSize(btnSize);

        JLabel statusLabel = new JLabel("", SwingConstants.CENTER);
        statusLabel.setFont(AssetStyles.FONT_SMALL);
        statusLabel.setForeground(AssetStyles.TEXT_NORMAL);
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        actionPanel.add(costLabel);
        actionPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        actionPanel.add(btn);
        actionPanel.add(Box.createRigidArea(new Dimension(0, 4)));
        actionPanel.add(statusLabel);
        panel.add(actionPanel, BorderLayout.EAST);

        return new AbilityRow(panel, btn, costLabel, statusLabel);
    }

    int getAbilityRowCount() {
        return abilityRows.size();
    }

    List<JButton> getTriggerButtons() {
        List<JButton> buttons = new ArrayList<>(abilityRows.size());
        for (AbilityRow row : abilityRows) {
            buttons.add(row.button());
        }
        return buttons;
    }

    List<JLabel> getStatusLabels() {
        List<JLabel> labels = new ArrayList<>(abilityRows.size());
        for (AbilityRow row : abilityRows) {
            labels.add(row.statusLabel());
        }
        return labels;
    }

    void syncLiveState() {
        updateStockLabels();
        syncAllTriggers();
    }

    @Override
    public void liveUpdate() {
        if (!isShowing()) {
            return;
        }
        syncLiveState();
    }
}
