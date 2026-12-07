package com.grimidk.formicempire.classes.interfaces.game;

import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Area;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class TutorialSpotlightOverlay extends JComponent {

    public enum Mode {
        TOUR,
        TRIGGER,
        DIALOG
    }

    public static final class SpotlightStep {
        private final String title;
        private final String body;
        private final Icon icon;
        private final String hotkeyText;
        private final Supplier<Component> targetSupplier;
        private final String primaryActionLabel;
        private final Runnable primaryAction;
        private final String helpActionLabel;
        private final Runnable helpAction;
        private final Runnable onDismissWithoutAction;
        private final Runnable onShow;

        public SpotlightStep(
                String title,
                String body,
                Icon icon,
                String hotkeyText,
                Supplier<Component> targetSupplier,
                String primaryActionLabel,
                Runnable primaryAction,
                String helpActionLabel,
                Runnable helpAction,
                Runnable onDismissWithoutAction) {
            this(title, body, icon, hotkeyText, targetSupplier, primaryActionLabel, primaryAction,
                    helpActionLabel, helpAction, onDismissWithoutAction, null);
        }

        public SpotlightStep(
                String title,
                String body,
                Icon icon,
                String hotkeyText,
                Supplier<Component> targetSupplier,
                String primaryActionLabel,
                Runnable primaryAction,
                String helpActionLabel,
                Runnable helpAction,
                Runnable onDismissWithoutAction,
                Runnable onShow) {
            this.title = title != null ? title : "";
            this.body = body != null ? body : "";
            this.icon = icon;
            this.hotkeyText = hotkeyText != null ? hotkeyText : "";
            this.targetSupplier = targetSupplier;
            this.primaryActionLabel = primaryActionLabel;
            this.primaryAction = primaryAction;
            this.helpActionLabel = helpActionLabel;
            this.helpAction = helpAction;
            this.onDismissWithoutAction = onDismissWithoutAction;
            this.onShow = onShow;
        }

        public String getTitle() {
            return title;
        }

        public String getBody() {
            return body;
        }

        public Icon getIcon() {
            return icon;
        }

        public String getHotkeyText() {
            return hotkeyText;
        }

        public Supplier<Component> getTargetSupplier() {
            return targetSupplier;
        }

        public String getPrimaryActionLabel() {
            return primaryActionLabel;
        }

        public Runnable getPrimaryAction() {
            return primaryAction;
        }

        public String getHelpActionLabel() {
            return helpActionLabel;
        }

        public Runnable getHelpAction() {
            return helpAction;
        }

        public Runnable getOnDismissWithoutAction() {
            return onDismissWithoutAction;
        }

        public Runnable getOnShow() {
            return onShow;
        }
    }

    private static final int CUTOUT_PADDING = 6;
    private static final int CUTOUT_ARC = 14;
    private static final int CARD_MARGIN = 16;
    private static final int CARD_GAP = 14;
    private static final int CARD_MAX_WIDTH = 440;
    private static final int CARD_MIN_WIDTH = 280;

    private final JPanel cardPanel;
    private final JPanel headerPanel;
    private final JLabel iconLabel;
    private final JLabel titleLabel;
    private final JLabel stepCountLabel;
    private final JPanel hotkeyPanel;
    private final JLabel hotkeyBadgeLabel;
    private final JTextArea bodyArea;
    private final JScrollPane bodyScrollPane;
    private final JPanel footerPanel;
    private final JPanel buttonsPanel;
    private final JButton skipOrDismissAllButton;
    private final JButton backButton;
    private final JButton helpButton;
    private final JButton primaryButton;
    private final JButton nextOrContinueButton;

    private final List<SpotlightStep> steps = new ArrayList<>();
    private Mode mode = Mode.TOUR;
    private int currentIndex;
    private Runnable onOverlayClosed;
    private KeyEventDispatcher keyDispatcher;
    private boolean[] completedActionFlags = new boolean[0];

    public TutorialSpotlightOverlay() {
        setLayout(null);
        setOpaque(false);
        setVisible(false);

        addMouseListener(new MouseAdapter() {
        });
        addMouseMotionListener(new MouseMotionAdapter() {
        });
        addMouseWheelListener(e -> e.consume());

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                if (isVisible()) {
                    layoutCard();
                    repaint();
                }
            }
        });

        cardPanel = new JPanel(new BorderLayout());
        cardPanel.setBackground(AssetStyles.BACKGROUND_COLOR);
        cardPanel.setBorder(createCardBorder());

        headerPanel = new JPanel(new BorderLayout(8, 0));
        headerPanel.setBackground(AssetStyles.BACKGROUND_SECONDARY);
        headerPanel.setBorder(new EmptyBorder(10, 12, 10, 12));

        iconLabel = new JLabel();
        headerPanel.add(iconLabel, BorderLayout.WEST);

        titleLabel = new JLabel();
        titleLabel.setFont(AssetStyles.FONT_TITLE);
        titleLabel.setForeground(AssetStyles.FONT_COLOR_HEADER);
        headerPanel.add(titleLabel, BorderLayout.CENTER);

        stepCountLabel = new JLabel();
        stepCountLabel.setFont(AssetStyles.FONT_BOLD);
        stepCountLabel.setForeground(AssetStyles.FONT_COLOR);
        headerPanel.add(stepCountLabel, BorderLayout.EAST);

        cardPanel.add(headerPanel, BorderLayout.NORTH);

        JPanel centerContent = new JPanel(new BorderLayout(0, 8));
        centerContent.setBackground(AssetStyles.BACKGROUND_COLOR);
        centerContent.setBorder(new EmptyBorder(10, 14, 8, 14));

        hotkeyPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        hotkeyPanel.setBackground(AssetStyles.BACKGROUND_COLOR);
        hotkeyBadgeLabel = createHotkeyBadgeLabel();
        hotkeyPanel.add(hotkeyBadgeLabel);
        centerContent.add(hotkeyPanel, BorderLayout.NORTH);

        bodyArea = new JTextArea();
        bodyArea.setFont(AssetStyles.FONT_NORMAL);
        bodyArea.setForeground(AssetStyles.FONT_COLOR);
        bodyArea.setBackground(AssetStyles.BACKGROUND_COLOR);
        bodyArea.setWrapStyleWord(true);
        bodyArea.setLineWrap(true);
        bodyArea.setEditable(false);
        bodyArea.setFocusable(false);

        bodyScrollPane = new JScrollPane(bodyArea);
        bodyScrollPane.setBorder(null);
        bodyScrollPane.setBackground(AssetStyles.BACKGROUND_COLOR);
        bodyScrollPane.getViewport().setBackground(AssetStyles.BACKGROUND_COLOR);
        bodyScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        centerContent.add(bodyScrollPane, BorderLayout.CENTER);

        cardPanel.add(centerContent, BorderLayout.CENTER);

        footerPanel = new JPanel(new BorderLayout());
        footerPanel.setBackground(AssetStyles.BACKGROUND_COLOR);
        footerPanel.setBorder(new EmptyBorder(6, 12, 10, 12));

        buttonsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttonsPanel.setBackground(AssetStyles.BACKGROUND_COLOR);

        skipOrDismissAllButton = new JButton();
        backButton = new JButton();
        helpButton = new JButton();
        primaryButton = new JButton();
        nextOrContinueButton = new JButton();

        for (JButton button : new JButton[]{skipOrDismissAllButton, backButton, helpButton, primaryButton, nextOrContinueButton}) {
            AssetStyles.styleButton(button);
            button.setFocusable(false);
        }

        skipOrDismissAllButton.addActionListener(e -> dismiss());
        backButton.addActionListener(e -> previousStep());
        helpButton.addActionListener(e -> invokeHelpAction());
        primaryButton.addActionListener(e -> invokePrimaryAction());
        nextOrContinueButton.addActionListener(e -> handleNextOrContinue());

        buttonsPanel.add(skipOrDismissAllButton);
        buttonsPanel.add(helpButton);
        buttonsPanel.add(primaryButton);
        buttonsPanel.add(backButton);
        buttonsPanel.add(nextOrContinueButton);
        footerPanel.add(buttonsPanel, BorderLayout.CENTER);

        cardPanel.add(footerPanel, BorderLayout.SOUTH);
        add(cardPanel);
    }

    public static Border createCardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AssetStyles.SPOTLIGHT_RING_COLOR, 2),
                new EmptyBorder(0, 0, 0, 0));
    }

    public static JLabel createHotkeyBadgeLabel() {
        JLabel label = new JLabel();
        styleHotkeyBadgeLabel(label);
        return label;
    }

    public static void styleHotkeyBadgeLabel(JLabel label) {
        if (label == null) {
            return;
        }
        label.setOpaque(true);
        label.setBackground(AssetStyles.SPOTLIGHT_BADGE_BG);
        label.setForeground(AssetStyles.FONT_COLOR_HEADER);
        label.setFont(AssetStyles.FONT_BOLD);
        label.setBorder(BorderFactory.createCompoundBorder(
                AssetStyles.INTERNAL_BORDER,
                new EmptyBorder(3, 8, 3, 8)));
    }

    public void showTour(List<SpotlightStep> tourSteps, Runnable onOverlayClosed) {
        showStepSequence(tourSteps, Mode.TOUR, onOverlayClosed);
    }

    public void showDialogTutorial(List<SpotlightStep> dialogSteps, Runnable onOverlayClosed) {
        showStepSequence(dialogSteps, Mode.DIALOG, onOverlayClosed);
    }

    private void showStepSequence(List<SpotlightStep> stepList, Mode sequenceMode, Runnable onOverlayClosed) {
        if (stepList == null || stepList.isEmpty()) {
            return;
        }
        Runnable previousClose = this.onOverlayClosed;
        steps.clear();
        steps.addAll(stepList);
        completedActionFlags = new boolean[steps.size()];
        mode = sequenceMode;
        currentIndex = 0;
        this.onOverlayClosed = onOverlayClosed;
        if (previousClose != null && previousClose != onOverlayClosed) {
            previousClose.run();
        }
        presentCurrentStep();
    }

    public void enqueueTriggerStep(SpotlightStep step, Runnable onOverlayClosed) {
        if (step == null) {
            return;
        }
        if (isVisible() && mode == Mode.TRIGGER) {
            if (onOverlayClosed != null && this.onOverlayClosed == null) {
                this.onOverlayClosed = onOverlayClosed;
            }
            steps.add(step);
            boolean[] grown = new boolean[steps.size()];
            System.arraycopy(completedActionFlags, 0, grown, 0, Math.min(completedActionFlags.length, grown.length));
            completedActionFlags = grown;
            presentCurrentStep();
            return;
        }
        steps.clear();
        steps.add(step);
        completedActionFlags = new boolean[1];
        mode = Mode.TRIGGER;
        currentIndex = 0;
        this.onOverlayClosed = onOverlayClosed;
        presentCurrentStep();
    }

    public boolean isSpotlightVisible() {
        return isVisible();
    }

    public Mode getMode() {
        return mode;
    }

    public int getCurrentStepIndex() {
        return currentIndex;
    }

    public int getStepCount() {
        return steps.size();
    }

    public String getCurrentStepTitle() {
        if (steps.isEmpty() || currentIndex < 0 || currentIndex >= steps.size()) {
            return "";
        }
        return steps.get(currentIndex).getTitle();
    }

    public Rectangle getCardBounds() {
        return cardPanel.getBounds();
    }

    public boolean nextStep() {
        if (!isVisible() || currentIndex >= steps.size() - 1) {
            return false;
        }
        currentIndex++;
        presentCurrentStep();
        return true;
    }

    public boolean previousStep() {
        if (!isVisible() || currentIndex <= 0) {
            return false;
        }
        currentIndex--;
        presentCurrentStep();
        return true;
    }

    public void invokePrimaryAction() {
        if (!isVisible() || currentIndex < 0 || currentIndex >= steps.size()) {
            return;
        }
        SpotlightStep step = steps.get(currentIndex);
        if (step.getPrimaryAction() == null) {
            return;
        }
        if (currentIndex < completedActionFlags.length) {
            completedActionFlags[currentIndex] = true;
        }
        Runnable action = step.getPrimaryAction();
        dismiss();
        action.run();
    }

    private void invokeHelpAction() {
        if (!isVisible() || currentIndex < 0 || currentIndex >= steps.size()) {
            return;
        }
        SpotlightStep step = steps.get(currentIndex);
        if (step.getHelpAction() == null) {
            return;
        }
        if (currentIndex < completedActionFlags.length) {
            completedActionFlags[currentIndex] = true;
        }
        Runnable action = step.getHelpAction();
        dismiss();
        action.run();
    }

    private void handleNextOrContinue() {
        if (!nextStep()) {
            dismiss();
        }
    }

    public void dismiss() {
        if (mode == Mode.TRIGGER) {
            for (int i = 0; i < steps.size(); i++) {
                boolean acted = i < completedActionFlags.length && completedActionFlags[i];
                if (!acted && steps.get(i).getOnDismissWithoutAction() != null) {
                    steps.get(i).getOnDismissWithoutAction().run();
                }
            }
        }
        Runnable closedCallback = onOverlayClosed;
        hideOverlay();
        if (closedCallback != null) {
            closedCallback.run();
        }
    }

    public void dismissSilently() {
        hideOverlay();
    }

    private void hideOverlay() {
        uninstallKeyDispatcher();
        steps.clear();
        completedActionFlags = new boolean[0];
        currentIndex = 0;
        onOverlayClosed = null;
        setVisible(false);
        repaint();
    }

    public void refreshTheme() {
        cardPanel.setBackground(AssetStyles.BACKGROUND_COLOR);
        cardPanel.setBorder(createCardBorder());
        headerPanel.setBackground(AssetStyles.BACKGROUND_SECONDARY);
        titleLabel.setForeground(AssetStyles.FONT_COLOR_HEADER);
        stepCountLabel.setForeground(AssetStyles.FONT_COLOR);
        hotkeyPanel.setBackground(AssetStyles.BACKGROUND_COLOR);
        styleHotkeyBadgeLabel(hotkeyBadgeLabel);
        bodyArea.setBackground(AssetStyles.BACKGROUND_COLOR);
        bodyArea.setForeground(AssetStyles.FONT_COLOR);
        bodyScrollPane.setBackground(AssetStyles.BACKGROUND_COLOR);
        bodyScrollPane.getViewport().setBackground(AssetStyles.BACKGROUND_COLOR);
        footerPanel.setBackground(AssetStyles.BACKGROUND_COLOR);
        buttonsPanel.setBackground(AssetStyles.BACKGROUND_COLOR);
        for (JButton button : new JButton[]{skipOrDismissAllButton, backButton, helpButton, primaryButton, nextOrContinueButton}) {
            AssetStyles.styleButton(button);
        }
        AssetStyles.applyThemeToContainer(cardPanel);
        if (isVisible()) {
            layoutCard();
            repaint();
        }
    }

    private void presentCurrentStep() {
        if (steps.isEmpty()) {
            hideOverlay();
            return;
        }
        if (currentIndex < 0) {
            currentIndex = 0;
        } else if (currentIndex >= steps.size()) {
            currentIndex = steps.size() - 1;
        }
        SpotlightStep step = steps.get(currentIndex);

        if (step.getOnShow() != null) {
            step.getOnShow().run();
            if (getParent() != null) {
                getParent().validate();
            }
        }

        iconLabel.setIcon(step.getIcon());
        iconLabel.setVisible(step.getIcon() != null);
        titleLabel.setText(step.getTitle());

        boolean multiStep = steps.size() > 1;
        stepCountLabel.setText(LanguageStrings.format(LanguageStrings.HELP_TUTORIAL_STEP_FMT, currentIndex + 1, steps.size()));
        stepCountLabel.setVisible(mode == Mode.TOUR || multiStep);

        if (step.getHotkeyText() != null && !step.getHotkeyText().isBlank()) {
            hotkeyBadgeLabel.setText(LanguageStrings.format(LanguageStrings.SPOTLIGHT_HOTKEY_FMT, step.getHotkeyText()));
            hotkeyPanel.setVisible(true);
        } else {
            hotkeyPanel.setVisible(false);
        }

        bodyArea.setText(step.getBody());
        bodyArea.setCaretPosition(0);

        if (mode == Mode.TOUR) {
            skipOrDismissAllButton.setText(LanguageStrings.get(LanguageStrings.HELP_SKIP_TUTORIAL));
            skipOrDismissAllButton.setVisible(true);
            helpButton.setVisible(false);
            primaryButton.setVisible(false);
            backButton.setText("< " + LanguageStrings.get(LanguageStrings.UI_BACK));
            backButton.setVisible(true);
            backButton.setEnabled(currentIndex > 0);
            nextOrContinueButton.setText(currentIndex == steps.size() - 1
                    ? LanguageStrings.get(LanguageStrings.UI_FINISH)
                    : LanguageStrings.get(LanguageStrings.UI_NEXT) + " >");
        } else if (mode == Mode.DIALOG) {
            skipOrDismissAllButton.setText(LanguageStrings.get(LanguageStrings.HELP_SKIP_TUTORIAL));
            skipOrDismissAllButton.setVisible(multiStep);
            helpButton.setVisible(false);
            primaryButton.setVisible(false);
            backButton.setText("< " + LanguageStrings.get(LanguageStrings.UI_BACK));
            backButton.setVisible(multiStep);
            backButton.setEnabled(currentIndex > 0);
            nextOrContinueButton.setText(currentIndex == steps.size() - 1
                    ? LanguageStrings.get(LanguageStrings.UI_FINISH)
                    : LanguageStrings.get(LanguageStrings.UI_NEXT) + " >");
        } else {
            skipOrDismissAllButton.setText(LanguageStrings.get(LanguageStrings.SPOTLIGHT_DISMISS_ALL));
            skipOrDismissAllButton.setVisible(multiStep);

            if (step.getHelpAction() != null) {
                helpButton.setText(step.getHelpActionLabel() != null
                        ? step.getHelpActionLabel()
                        : LanguageStrings.get(LanguageStrings.SPOTLIGHT_VIEW_IN_HELP));
                helpButton.setVisible(true);
            } else {
                helpButton.setVisible(false);
            }

            if (step.getPrimaryAction() != null && step.getPrimaryActionLabel() != null) {
                primaryButton.setText(step.getPrimaryActionLabel());
                primaryButton.setVisible(true);
            } else {
                primaryButton.setVisible(false);
            }

            backButton.setText("< " + LanguageStrings.get(LanguageStrings.UI_BACK));
            backButton.setVisible(multiStep);
            backButton.setEnabled(currentIndex > 0);
            nextOrContinueButton.setText(currentIndex < steps.size() - 1
                    ? LanguageStrings.get(LanguageStrings.UI_NEXT) + " >"
                    : LanguageStrings.get(LanguageStrings.SPOTLIGHT_CONTINUE));
        }

        installKeyDispatcher();
        setVisible(true);
        layoutCard();
        revalidate();
        repaint();
    }

    public Rectangle computeHighlightRect() {
        if (steps.isEmpty() || currentIndex < 0 || currentIndex >= steps.size()) {
            return null;
        }
        Supplier<Component> supplier = steps.get(currentIndex).getTargetSupplier();
        Component target = supplier != null ? supplier.get() : null;
        if (target == null || !target.isVisible() || target.getWidth() <= 0 || target.getHeight() <= 0) {
            return null;
        }
        int overlayW = getWidth();
        int overlayH = getHeight();
        if (overlayW <= 0 || overlayH <= 0) {
            return null;
        }
        Container targetParent = target.getParent();
        if (targetParent == null) {
            return null;
        }
        Container overlayParent = getParent();
        if (overlayParent != null && !SwingUtilities.isDescendingFrom(target, overlayParent)) {
            Window myWindow = SwingUtilities.getWindowAncestor(this);
            Window targetWindow = SwingUtilities.getWindowAncestor(target);
            if (myWindow == null || myWindow != targetWindow) {
                return null;
            }
        }
        Rectangle converted = SwingUtilities.convertRectangle(targetParent, target.getBounds(), this);
        int x1 = Math.max(0, converted.x - CUTOUT_PADDING);
        int y1 = Math.max(0, converted.y - CUTOUT_PADDING);
        int x2 = Math.min(overlayW, converted.x + converted.width + CUTOUT_PADDING);
        int y2 = Math.min(overlayH, converted.y + converted.height + CUTOUT_PADDING);
        if (x2 <= x1 || y2 <= y1) {
            return null;
        }
        return new Rectangle(x1, y1, x2 - x1, y2 - y1);
    }

    private void layoutCard() {
        int overlayW = getWidth();
        int overlayH = getHeight();
        if (overlayW <= 0 || overlayH <= 0) {
            return;
        }

        int cardW = Math.min(CARD_MAX_WIDTH, Math.max(CARD_MIN_WIDTH, overlayW - CARD_MARGIN * 2));
        bodyArea.setSize(new Dimension(cardW - 36, Short.MAX_VALUE));
        Dimension bodyPref = bodyArea.getPreferredSize();
        int clampedBodyH = Math.min(Math.max(bodyPref.height + 6, 48), Math.max(120, overlayH / 3));
        bodyScrollPane.setPreferredSize(new Dimension(cardW - 36, clampedBodyH));

        cardPanel.invalidate();
        cardPanel.validate();
        Dimension pref = cardPanel.getPreferredSize();
        int cardH = Math.min(Math.max(pref.height, 160), Math.max(160, overlayH - CARD_MARGIN * 2));

        Rectangle hole = computeHighlightRect();
        int minX = CARD_MARGIN;
        int maxX = Math.max(CARD_MARGIN, overlayW - cardW - CARD_MARGIN);
        int minY = CARD_MARGIN;
        int maxY = Math.max(CARD_MARGIN, overlayH - cardH - CARD_MARGIN);

        int chosenX;
        int chosenY;
        if (hole == null) {
            chosenX = clamp((overlayW - cardW) / 2, minX, maxX);
            chosenY = clamp((overlayH - cardH) / 2, minY, maxY);
        } else if (hole.width > overlayW * 0.60 && hole.height > overlayH * 0.60) {
            chosenX = clamp(hole.x + (hole.width - cardW) / 2, minX, maxX);
            chosenY = clamp(hole.y + hole.height - cardH - 24, minY, maxY);
        } else {
            int centerX = clamp(hole.x + (hole.width - cardW) / 2, minX, maxX);
            int centerY = clamp(hole.y + (hole.height - cardH) / 2, minY, maxY);
            Rectangle[] candidates = {
                    new Rectangle(clamp(hole.x + hole.width + CARD_GAP, minX, maxX), centerY, cardW, cardH),
                    new Rectangle(clamp(hole.x - cardW - CARD_GAP, minX, maxX), centerY, cardW, cardH),
                    new Rectangle(centerX, clamp(hole.y - cardH - CARD_GAP, minY, maxY), cardW, cardH),
                    new Rectangle(centerX, clamp(hole.y + hole.height + CARD_GAP, minY, maxY), cardW, cardH)
            };
            Rectangle best = candidates[0];
            long lowestOverlap = Long.MAX_VALUE;
            for (Rectangle candidate : candidates) {
                Rectangle intersection = candidate.intersection(hole);
                long overlap = (intersection.width > 0 && intersection.height > 0)
                        ? (long) intersection.width * intersection.height
                        : 0L;
                if (overlap < lowestOverlap) {
                    lowestOverlap = overlap;
                    best = candidate;
                    if (overlap == 0L) {
                        break;
                    }
                }
            }
            chosenX = best.x;
            chosenY = best.y;
        }

        cardPanel.setBounds(chosenX, chosenY, cardW, cardH);
        cardPanel.doLayout();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private void installKeyDispatcher() {
        if (keyDispatcher != null) {
            return;
        }
        keyDispatcher = e -> {
            if (!isVisible() || e.getID() != KeyEvent.KEY_PRESSED) {
                return false;
            }
            Window overlayWindow = SwingUtilities.getWindowAncestor(this);
            if (overlayWindow != null && !isShowing()) {
                return false;
            }
            Component source = e.getComponent();
            Window sourceWindow = source != null ? SwingUtilities.getWindowAncestor(source) : null;
            if (overlayWindow != null && sourceWindow != null && sourceWindow != overlayWindow) {
                return false;
            }
            switch (e.getKeyCode()) {
                case KeyEvent.VK_ESCAPE -> {
                    dismiss();
                    return true;
                }
                case KeyEvent.VK_RIGHT -> {
                    nextStep();
                    return true;
                }
                case KeyEvent.VK_LEFT -> {
                    previousStep();
                    return true;
                }
                case KeyEvent.VK_ENTER -> {
                    handleNextOrContinue();
                    return true;
                }
                default -> {
                    return false;
                }
            }
        };
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(keyDispatcher);
    }

    private void uninstallKeyDispatcher() {
        if (keyDispatcher != null) {
            KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(keyDispatcher);
            keyDispatcher = null;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (!isVisible()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Rectangle hole = computeHighlightRect();
        Area scrim = new Area(new Rectangle(0, 0, getWidth(), getHeight()));
        if (hole != null && hole.width > 0 && hole.height > 0) {
            RoundRectangle2D cutout = new RoundRectangle2D.Float(
                    hole.x, hole.y, hole.width, hole.height, CUTOUT_ARC, CUTOUT_ARC);
            scrim.subtract(new Area(cutout));
            g2.setColor(AssetStyles.SPOTLIGHT_SCRIM_COLOR);
            g2.fill(scrim);

            g2.setColor(AssetStyles.SPOTLIGHT_HALO_COLOR);
            g2.setStroke(new BasicStroke(6f));
            g2.draw(cutout);

            g2.setColor(AssetStyles.SPOTLIGHT_RING_COLOR);
            g2.setStroke(new BasicStroke(2.5f));
            g2.draw(cutout);
        } else {
            g2.setColor(AssetStyles.SPOTLIGHT_SCRIM_COLOR);
            g2.fill(scrim);
        }

        g2.dispose();
    }
}
