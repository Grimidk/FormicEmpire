package com.grimidk.formicempire.classes.interfaces.game.dialogs;

import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.audio.SfxService;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.managers.GlossaryDiscoveryService;
import com.grimidk.formicempire.classes.infrasctructure.registries.SoundEffects;
import com.grimidk.formicempire.classes.interfaces.MainFrame;
import com.grimidk.formicempire.classes.interfaces.game.DialogTutorialCatalog;
import com.grimidk.formicempire.classes.interfaces.game.DialogTutorialCatalog.DialogTutorialPage;
import com.grimidk.formicempire.classes.interfaces.game.TutorialSpotlightOverlay;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;
import com.grimidk.formicempire.classes.interfaces.ui.util.EdgeTriggeredKeyBindings;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class ZeroDialog extends JDialog {

    protected final JPanel southPanel;
    
    private final String titleKey;
    private final JButton closeButton;
    private boolean hideOnClose;
    private TutorialSpotlightOverlay tutorialOverlay;
    private JButton tutorialReplayButton;
    private boolean tutorialControlsPrepared;

    public ZeroDialog(JFrame owner, String titleKey, Dimension preferredSize) {
        this((Window) owner, titleKey, preferredSize);
    }

    public ZeroDialog(Window owner, String titleKey, Dimension preferredSize) {
        this(owner, titleKey, preferredSize, ModalityType.APPLICATION_MODAL);
    }

    public ZeroDialog(Window owner, String titleKey, Dimension preferredSize, ModalityType modalityType) {
        super(owner, LanguageStrings.get(titleKey), modalityType != null ? modalityType : ModalityType.APPLICATION_MODAL);
        this.titleKey = titleKey;

        if (owner instanceof MainFrame mainFrame) {
            mainFrame.applyGameCursors(this);
        } else if (owner != null) {
            Window root = SwingUtilities.getWindowAncestor(owner);
            if (root instanceof MainFrame mf) {
                mf.applyGameCursors(this);
            }
        }
        
        getContentPane().setBackground(AssetStyles.UI_BG_PRIMARY);
        setLayout(new BorderLayout());
        
        Dimension size = (preferredSize != null) ? preferredSize : AssetStyles.DEFAULT_DIALOG_SIZE;
        setPreferredSize(size);

        southPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        southPanel.setBackground(AssetStyles.UI_BG_SECONDARY);
        
        closeButton = new JButton(LanguageStrings.get(LanguageStrings.UI_CLOSE));
        closeButton.setFocusable(false);
        AssetStyles.styleButton(closeButton);
        closeButton.addActionListener(e -> requestClose());
        southPanel.add(closeButton);
        add(southPanel, BorderLayout.SOUTH);

        EdgeTriggeredKeyBindings.bind(
                getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW),
                getRootPane().getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT),
                getRootPane().getActionMap(),
                KeyEvent.VK_ESCAPE,
                "escapeClose",
                this::handleEscapeKey);
        
        setFocusable(true);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                prepareTutorialControls();
                SwingUtilities.invokeLater(ZeroDialog.this::maybeAutoShowDialogTutorial);
            }

            @Override
            public void componentHidden(ComponentEvent e) {
                dismissTutorialOverlaySilently();
            }

            @Override
            public void componentResized(ComponentEvent e) {
                syncTutorialOverlayBounds();
            }
        });
    }

    protected void setHideOnClose(boolean hideOnClose) {
        this.hideOnClose = hideOnClose;
    }

    public void requestClose() {
        SfxService.play(SoundEffects.CLOSE_WINDOW);
        if (hideOnClose) {
            setVisible(false);
        } else {
            dispose();
        }
    }
    
    public void refreshTranslations() {
        setTitle(LanguageStrings.get(titleKey));
        closeButton.setText(LanguageStrings.get(LanguageStrings.UI_CLOSE));
        if (tutorialReplayButton != null) {
            styleTutorialReplayButton(tutorialReplayButton);
        }
        refreshDialog();
    }

    public void refreshTheme() {
        getContentPane().setBackground(AssetStyles.UI_BG_PRIMARY);
        southPanel.setBackground(AssetStyles.UI_BG_SECONDARY);
        AssetStyles.styleButton(closeButton);
        AssetStyles.applyThemeToContainer(getContentPane());
        if (tutorialReplayButton != null) {
            styleTutorialReplayButton(tutorialReplayButton);
        }
        if (tutorialOverlay != null) {
            tutorialOverlay.refreshTheme();
        }
        refreshDialog();
    }

    protected void disableFocusTraversal(Container container) {
        for (Component comp : container.getComponents()) {
            if (comp instanceof AbstractButton || comp instanceof JComboBox || comp instanceof JSpinner || comp instanceof JList || comp instanceof JTable || comp instanceof JTabbedPane) {
                comp.setFocusable(false);
            }
            if (comp instanceof Container) {
                disableFocusTraversal((Container) comp);
            }
        }
    }

    private void handleEscapeKey() {
        if (isTutorialOverlayVisible()) {
            tutorialOverlay.dismiss();
            return;
        }
        if (consumeEscape()) {
            return;
        }
        if (shouldDelegateEscapeToGamePanel()
                && getOwner() instanceof MainFrame frame && frame.getGamePanel() != null
                && frame.getGamePanel().handleEscapeKey()) {
            return;
        }
        requestClose();
    }

    @Override
    public void dispose() {
        dismissTutorialOverlaySilently();
        super.dispose();
    }

    protected List<DialogTutorialPage> buildTutorialPages() {
        return Collections.emptyList();
    }

    protected Engine resolveTutorialEngine() {
        Window owner = getOwner();
        if (owner instanceof MainFrame mainFrame) {
            return mainFrame.getEngine();
        }
        if (owner != null) {
            Window root = SwingUtilities.getWindowAncestor(owner);
            if (root instanceof MainFrame mainFrame) {
                return mainFrame.getEngine();
            }
        }
        return null;
    }

    protected void installTutorialReplayButton(JButton button) {
        addToSouthPanel(button);
    }

    protected void styleTutorialReplayButton(JButton button) {
        if (button == null) {
            return;
        }
        button.setText(LanguageStrings.get(LanguageStrings.UI_TUTORIAL));
        button.setToolTipText(LanguageStrings.get(LanguageStrings.UI_TUTORIAL));
        AssetStyles.styleButton(button);
    }

    protected void prepareTutorialControls() {
        if (tutorialControlsPrepared) {
            return;
        }
        if (buildTutorialPages().isEmpty()) {
            return;
        }
        tutorialControlsPrepared = true;
        tutorialReplayButton = new JButton();
        tutorialReplayButton.setFocusable(false);
        styleTutorialReplayButton(tutorialReplayButton);
        tutorialReplayButton.addActionListener(e -> replayDialogTutorial());
        installTutorialReplayButton(tutorialReplayButton);
    }

    public void maybeAutoShowDialogTutorial() {
        if (!isShowing()) {
            return;
        }
        Engine engine = resolveTutorialEngine();
        if (engine == null || engine.isSkipTutorials() || engine.isDisablePopups()) {
            return;
        }
        GlossaryDiscoveryService glossary = engine.getGlossaryDiscoveryService();
        List<DialogTutorialPage> unseen = DialogTutorialCatalog.selectUnseenUnlockedPages(buildTutorialPages(), glossary);
        if (unseen.isEmpty()) {
            return;
        }
        if (glossary != null && glossary.markTutorialsSeen(DialogTutorialCatalog.extractPageIds(unseen))) {
            engine.flushGlossaryDiscoveries();
        }
        ensureTutorialOverlay().showDialogTutorial(DialogTutorialCatalog.toSpotlightSteps(unseen), null);
    }

    public void replayDialogTutorial() {
        List<DialogTutorialPage> unlocked = DialogTutorialCatalog.selectAllUnlockedPages(buildTutorialPages());
        if (unlocked.isEmpty()) {
            return;
        }
        Engine engine = resolveTutorialEngine();
        if (engine != null && engine.getGlossaryDiscoveryService() != null) {
            GlossaryDiscoveryService glossary = engine.getGlossaryDiscoveryService();
            if (glossary.markTutorialsSeen(DialogTutorialCatalog.extractPageIds(unlocked))) {
                engine.flushGlossaryDiscoveries();
            }
        }
        ensureTutorialOverlay().showDialogTutorial(DialogTutorialCatalog.toSpotlightSteps(unlocked), null);
    }

    public boolean isTutorialOverlayVisible() {
        return tutorialOverlay != null && tutorialOverlay.isSpotlightVisible();
    }

    protected void dismissTutorialOverlaySilently() {
        if (tutorialOverlay != null) {
            tutorialOverlay.dismissSilently();
        }
    }

    private TutorialSpotlightOverlay ensureTutorialOverlay() {
        if (tutorialOverlay == null) {
            tutorialOverlay = new TutorialSpotlightOverlay();
            JLayeredPane layeredPane = getLayeredPane();
            layeredPane.add(tutorialOverlay, JLayeredPane.MODAL_LAYER);
            layeredPane.addComponentListener(new ComponentAdapter() {
                @Override
                public void componentResized(ComponentEvent e) {
                    syncTutorialOverlayBounds();
                }

                @Override
                public void componentShown(ComponentEvent e) {
                    syncTutorialOverlayBounds();
                }
            });
        }
        syncTutorialOverlayBounds();
        return tutorialOverlay;
    }

    private void syncTutorialOverlayBounds() {
        if (tutorialOverlay == null) {
            return;
        }
        JLayeredPane layeredPane = getLayeredPane();
        if (layeredPane == null) {
            return;
        }
        Dimension size = layeredPane.getSize();
        tutorialOverlay.setBounds(0, 0, Math.max(0, size.width), Math.max(0, size.height));
    }

    protected boolean shouldDelegateEscapeToGamePanel() {
        return true;
    }

    protected boolean consumeEscape() {
        return false;
    }

    protected void registerCloseKey(int keyEvent) {
        EdgeTriggeredKeyBindings.bind(
                getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW),
                getRootPane().getActionMap(),
                keyEvent,
                "closeKey",
                this::requestClose);
    }

    protected void addToSouthPanel(JComponent component) {
        southPanel.add(component, 0);
        if (component instanceof AbstractButton button) {
            AssetStyles.styleButton(button);
        }
    }

    protected void normalizeSouthPanelButtons() {
        int maxWidth = 0;
        int maxHeight = AssetStyles.MIN_CONTROL_HIT_SIZE;
        List<AbstractButton> buttons = new ArrayList<>();
        for (Component component : southPanel.getComponents()) {
            if (component instanceof AbstractButton button) {
                buttons.add(button);
                Dimension preferred = button.getPreferredSize();
                maxWidth = Math.max(maxWidth, preferred.width);
                maxHeight = Math.max(maxHeight, preferred.height);
            }
        }
        if (buttons.isEmpty()) {
            return;
        }
        Dimension size = new Dimension(maxWidth, maxHeight);
        for (AbstractButton button : buttons) {
            button.setPreferredSize(size);
            button.setMinimumSize(size);
        }
    }

    public void showDialog() {
        refreshDialog();
        prepareTutorialControls();
        normalizeSouthPanelButtons();

        disableFocusTraversal(this);

        Dimension size = getPreferredSize();
        if (size == null || size.width < AssetStyles.DEFAULT_DIALOG_SIZE.width) {
            size = AssetStyles.DEFAULT_DIALOG_SIZE;
        }
        setSize(size);

        if (getOwner() != null && getOwner().isVisible()) {
            Point ownerLoc = getOwner().getLocationOnScreen();
            int x = ownerLoc.x + (getOwner().getWidth() - getWidth()) / 2;
            int y = ownerLoc.y + 100;
            setLocation(x, y);
        } else {
            setLocationRelativeTo(null);
            Point loc = getLocation();
            setLocation(loc.x, loc.y + 60);
        }

        if (getOwner() instanceof MainFrame mainFrame) {
            mainFrame.applyGameCursors(this);
        }

        setVisible(true);
    }

    protected abstract void refreshDialog();

    public void liveUpdate() {}
}
