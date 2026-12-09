package com.grimidk.formicempire.classes.interfaces.game.dialogs;

import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.interfaces.MainFrame;
import com.grimidk.formicempire.classes.interfaces.game.gamepanels.MiniMapPanel;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MultiMapGalleryDialogLayoutTest {

    private static <T extends Component> T findFirst(Component root, Class<T> type) {
        if (type.isInstance(root)) {
            return type.cast(root);
        }
        if (root instanceof Container container) {
            for (Component child : container.getComponents()) {
                T found = findFirst(child, type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static <T extends Component> void collectAll(Component root, Class<T> type, List<T> out) {
        if (type.isInstance(root)) {
            out.add(type.cast(root));
        }
        if (root instanceof Container container) {
            for (Component child : container.getComponents()) {
                collectAll(child, type, out);
            }
        }
    }

    @Test
    void galleryCardsAlwaysFitInsideViewportWidthAtNarrowAndStandardSizes() throws Exception {
        Engine engine = new Engine();
        SwingUtilities.invokeAndWait(() -> {
            MainFrame frame = new MainFrame(engine);
            MultiMapGalleryDialog dialog = null;
            try {
                frame.setSize(new Dimension(1280, 720));
                dialog = new MultiMapGalleryDialog(frame, engine);
                dialog.setModalityType(Dialog.ModalityType.MODELESS);
                dialog.setVisible(true);

                JScrollPane scrollPane = findFirst(dialog.getContentPane(), JScrollPane.class);
                assertNotNull(scrollPane);
                assertEquals(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER, scrollPane.getHorizontalScrollBarPolicy());

                JViewport viewport = scrollPane.getViewport();
                assertNotNull(viewport);
                JPanel gridPanel = (JPanel) viewport.getView();
                assertNotNull(gridPanel);
                assertEquals(12, gridPanel.getComponentCount());

                List<JLabel> allLabels = new ArrayList<>();
                collectAll(gridPanel, JLabel.class, allLabels);
                for (JLabel label : allLabels) {
                    label.setText("Cont.: 10 | Islas: 25 | Tierra: 60% | Hielo: 18%");
                }

                int[][] testSizes = {{1024, 720}, {1280, 720}, {1440, 900}};
                for (int[] size : testSizes) {
                    frame.setSize(new Dimension(size[0], size[1]));
                    frame.getDialogOverlayHost().setBounds(0, 0, size[0], size[1]);
                    frame.getDialogOverlayHost().onHostResized();
                    dialog.validate();
                    scrollPane.getViewport().doLayout();
                    gridPanel.doLayout();

                    int viewportW = viewport.getWidth();
                    assertTrue(viewportW > 0, "Expected positive viewport width at " + size[0] + "x" + size[1]);
                    assertEquals(viewportW, gridPanel.getWidth(),
                            "Grid panel width must match viewport width at " + size[0] + "x" + size[1]);

                    for (int i = 0; i < gridPanel.getComponentCount(); i++) {
                        Component card = gridPanel.getComponent(i);
                        assertTrue(card.getX() >= 0, "Card " + i + " X out of bounds");
                        assertTrue(card.getWidth() > 0, "Card " + i + " width must be positive");
                        assertTrue(card.getX() + card.getWidth() <= viewportW,
                                "Card " + i + " right edge " + (card.getX() + card.getWidth())
                                        + " exceeds viewport width " + viewportW + " at " + size[0] + "x" + size[1]);

                        MiniMapPanel miniMap = findFirst(card, MiniMapPanel.class);
                        assertNotNull(miniMap);
                        if (card instanceof Container cardContainer) {
                            cardContainer.doLayout();
                        }
                        assertTrue(miniMap.getWidth() > 0 && miniMap.getHeight() > 0,
                                "MiniMapPanel " + i + " must have positive size at " + size[0] + "x" + size[1]);
                    }
                }
            } finally {
                if (dialog != null) {
                    dialog.dispose();
                }
                if (frame.getDialogOverlayHost() != null) {
                    frame.getDialogOverlayHost().disposeAll();
                }
                frame.dispose();
            }
        });
    }

    @Test
    void savedMapSelectionCardsAlwaysFitInsideViewportWidthAtNarrowAndStandardSizes() throws Exception {
        Engine engine = new Engine();
        SwingUtilities.invokeAndWait(() -> {
            MainFrame frame = new MainFrame(engine);
            SavedMapSelectionDialog dialog = null;
            try {
                frame.setSize(new Dimension(1280, 720));
                dialog = new SavedMapSelectionDialog(frame, engine, true);
                dialog.setModalityType(Dialog.ModalityType.MODELESS);
                dialog.setVisible(true);

                JScrollPane scrollPane = findFirst(dialog.getContentPane(), JScrollPane.class);
                assertNotNull(scrollPane);
                assertEquals(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER, scrollPane.getHorizontalScrollBarPolicy());

                JViewport viewport = scrollPane.getViewport();
                assertNotNull(viewport);
                JPanel gridPanel = (JPanel) viewport.getView();
                assertNotNull(gridPanel);
                assertEquals(12, gridPanel.getComponentCount());

                for (int i = 0; i < gridPanel.getComponentCount(); i++) {
                    Component card = gridPanel.getComponent(i);
                    card.setVisible(true);
                    List<JLabel> cardLabels = new ArrayList<>();
                    collectAll(card, JLabel.class, cardLabels);
                    if (cardLabels.size() >= 2) {
                        cardLabels.get(0).setText("Very Long Custom Saved World Name #" + (i + 1));
                        cardLabels.get(1).setText("256x128 | Land: 42% | Cont: 5 | Isl: 18");
                    }
                }

                int[][] testSizes = {{1024, 720}, {1280, 720}, {1440, 900}};
                for (int[] size : testSizes) {
                    frame.setSize(new Dimension(size[0], size[1]));
                    frame.getDialogOverlayHost().setBounds(0, 0, size[0], size[1]);
                    frame.getDialogOverlayHost().onHostResized();
                    dialog.validate();
                    scrollPane.getViewport().doLayout();
                    gridPanel.doLayout();

                    int viewportW = viewport.getWidth();
                    assertTrue(viewportW > 0, "Expected positive viewport width at " + size[0] + "x" + size[1]);
                    assertEquals(viewportW, gridPanel.getWidth(),
                            "Grid panel width must match viewport width at " + size[0] + "x" + size[1]);

                    for (int i = 0; i < gridPanel.getComponentCount(); i++) {
                        Component card = gridPanel.getComponent(i);
                        assertTrue(card.getX() >= 0, "Card " + i + " X out of bounds");
                        assertTrue(card.getWidth() > 0, "Card " + i + " width must be positive");
                        assertTrue(card.getX() + card.getWidth() <= viewportW,
                                "Card " + i + " right edge " + (card.getX() + card.getWidth())
                                        + " exceeds viewport width " + viewportW + " at " + size[0] + "x" + size[1]);

                        MiniMapPanel miniMap = findFirst(card, MiniMapPanel.class);
                        assertNotNull(miniMap);
                        if (card instanceof Container cardContainer) {
                            cardContainer.doLayout();
                        }
                        assertTrue(miniMap.getWidth() > 0 && miniMap.getHeight() > 0,
                                "MiniMapPanel " + i + " must have positive size at " + size[0] + "x" + size[1]);

                        List<JButton> buttons = new ArrayList<>();
                        collectAll(card, JButton.class, buttons);
                        for (JButton btn : buttons) {
                            assertTrue(btn.getHeight() >= 20, "Button height too small");
                        }
                    }
                }
            } finally {
                if (dialog != null) {
                    dialog.dispose();
                }
                if (frame.getDialogOverlayHost() != null) {
                    frame.getDialogOverlayHost().disposeAll();
                }
                frame.dispose();
            }
        });
    }
}
