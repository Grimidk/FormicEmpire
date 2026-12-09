package com.grimidk.formicempire.classes.interfaces.game.dialogs;

import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.maps.SavedMapData;
import com.grimidk.formicempire.classes.infrasctructure.maps.SavedMapService;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.interfaces.MainFrame;
import com.grimidk.formicempire.classes.interfaces.game.gamepanels.MiniMapPanel;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;
import com.grimidk.formicempire.classes.interfaces.ui.util.EdgeTriggeredKeyBindings;
import com.grimidk.formicempire.classes.interfaces.ui.util.InWindowDialog;
import com.grimidk.formicempire.classes.interfaces.ui.util.UiDialogUtils;
import com.grimidk.formicempire.classes.interfaces.ui.util.UiOptionPane;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ForkJoinPool;

public class SavedMapSelectionDialog extends InWindowDialog {

    private static final int PAGE_SIZE = 12;

    private final List<JPanel> cards = new ArrayList<>();
    private final List<MiniMapPanel> miniMaps = new ArrayList<>();
    private final List<JLabel> nameLabels = new ArrayList<>();
    private final List<JLabel> statLabels = new ArrayList<>();
    private final List<JButton> selectButtons = new ArrayList<>();
    private final List<JButton> editButtons = new ArrayList<>();
    private final List<JButton> deleteButtons = new ArrayList<>();

    private final JButton prevButton;
    private final JButton nextButton;
    private final JLabel pageLabel;
    private final JButton clearAllButton;
    private final JButton closeButton;

    private int currentPage = 0;
    private File[] allFiles = new File[0];
    private final Map<String, SavedMapData> cachedData = new ConcurrentHashMap<>();
    private final Map<String, World> cachedWorlds = new ConcurrentHashMap<>();
    private final SavedMapData[] pageData = new SavedMapData[PAGE_SIZE];

    private final Engine engine;
    private final boolean allowSelect;
    private SavedMapData selectedMapData = null;
    private SwingWorker<Void, PageLoadItem> currentWorker = null;

    public SavedMapSelectionDialog(JFrame owner) {
        this(owner, null, true);
    }

    public SavedMapSelectionDialog(JFrame owner, boolean allowSelect) {
        this(owner, null, allowSelect);
    }

    public SavedMapSelectionDialog(JFrame owner, Engine engine, boolean allowSelect) {
        super(owner, LanguageStrings.get(LanguageStrings.SAVED_MAP_GALLERY_TITLE), true);
        this.engine = engine;
        this.allowSelect = allowSelect;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setFillParent(true);
        setMinimumSize(new Dimension(860, 640));
        setPreferredSize(new Dimension(1080, 780));

        JPanel contentPane = new JPanel(new BorderLayout());
        contentPane.setBackground(AssetStyles.UI_BG_PRIMARY);

        MultiMapGalleryDialog.GalleryGridPanel gridPanel = new MultiMapGalleryDialog.GalleryGridPanel(new GridLayout(3, 4, 10, 10));
        gridPanel.setBackground(AssetStyles.UI_BG_PRIMARY);
        gridPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        for (int i = 0; i < PAGE_SIZE; i++) {
            final int slotIndex = i;
            JPanel card = new JPanel(new BorderLayout(0, 4));
            card.setMinimumSize(new Dimension(0, 0));
            card.setBackground(AssetStyles.UI_BG_SECONDARY);
            card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(AssetStyles.BORDER_COLOR, AssetStyles.BORDER_THICKNESS_INTERNAL),
                    BorderFactory.createEmptyBorder(6, 6, 6, 6)));

            JLabel nameLabel = new JLabel("", SwingConstants.CENTER);
            nameLabel.setFont(AssetStyles.FONT_BOLD);
            nameLabel.setForeground(AssetStyles.FONT_COLOR_BRIGHT);
            nameLabel.setMinimumSize(new Dimension(0, 0));
            nameLabels.add(nameLabel);
            card.add(nameLabel, BorderLayout.NORTH);

            MiniMapPanel miniMap = new MiniMapPanel(null, (World) null, allowSelect ? () -> selectMapAt(slotIndex) : null);
            miniMap.setPreferredSize(new Dimension(220, 140));
            miniMap.setMinimumSize(new Dimension(120, 80));
            miniMaps.add(miniMap);
            card.add(miniMap, BorderLayout.CENTER);

            if (allowSelect) {
                MouseAdapter clickHandler = new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        if (e.getButton() == MouseEvent.BUTTON1) {
                            selectMapAt(slotIndex);
                        }
                    }
                };
                card.addMouseListener(clickHandler);
                AssetStyles.markClickable(card);
            }

            JPanel cardSouth = new JPanel(new BorderLayout(0, 4));
            cardSouth.setOpaque(false);

            JLabel statLabel = new JLabel("", SwingConstants.CENTER);
            statLabel.setFont(AssetStyles.FONT_SMALL);
            statLabel.setForeground(AssetStyles.FONT_COLOR);
            statLabel.setMinimumSize(new Dimension(0, 0));
            statLabels.add(statLabel);
            cardSouth.add(statLabel, BorderLayout.NORTH);

            JPanel actionPanel = new JPanel(new GridLayout(1, allowSelect ? 3 : 2, 4, 0));
            actionPanel.setOpaque(false);

            if (allowSelect) {
                JButton selectBtn = new JButton(LanguageStrings.get(LanguageStrings.SAVED_MAP_SELECT));
                AssetStyles.styleCompactButton(selectBtn);
                selectBtn.setMinimumSize(new Dimension(0, AssetStyles.MIN_CONTROL_HIT_SIZE));
                selectBtn.setEnabled(false);
                selectBtn.addActionListener(e -> selectMapAt(slotIndex));
                selectButtons.add(selectBtn);
                actionPanel.add(selectBtn);
            }

            JButton editBtn = new JButton(LanguageStrings.get(LanguageStrings.UI_EDIT));
            AssetStyles.styleCompactButton(editBtn);
            editBtn.setMinimumSize(new Dimension(0, AssetStyles.MIN_CONTROL_HIT_SIZE));
            editBtn.setEnabled(false);
            editBtn.addActionListener(e -> editMapAt(slotIndex));
            editButtons.add(editBtn);
            actionPanel.add(editBtn);

            JButton deleteBtn = new JButton(LanguageStrings.get(LanguageStrings.SAVED_MAP_DELETE));
            AssetStyles.styleCompactButton(deleteBtn);
            deleteBtn.setMinimumSize(new Dimension(0, AssetStyles.MIN_CONTROL_HIT_SIZE));
            deleteBtn.setEnabled(false);
            deleteBtn.addActionListener(e -> deleteMapAt(slotIndex));
            deleteButtons.add(deleteBtn);
            actionPanel.add(deleteBtn);

            cardSouth.add(actionPanel, BorderLayout.SOUTH);

            card.add(cardSouth, BorderLayout.SOUTH);
            cards.add(card);
            gridPanel.add(card);
        }

        JScrollPane scrollPane = new JScrollPane(gridPanel);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(24);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(AssetStyles.UI_BG_PRIMARY);
        contentPane.add(scrollPane, BorderLayout.CENTER);

        JPanel southPanel = new JPanel(new BorderLayout());
        southPanel.setBackground(AssetStyles.UI_BG_SECONDARY);
        southPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(AssetStyles.BORDER_THICKNESS_INTERNAL, 0, 0, 0, AssetStyles.BORDER_COLOR),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));

        JPanel navPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        navPanel.setOpaque(false);

        prevButton = new JButton(LanguageStrings.get(LanguageStrings.UI_PREVIOUS));
        AssetStyles.styleButton(prevButton);
        prevButton.addActionListener(e -> changePage(-1));
        navPanel.add(prevButton);

        pageLabel = new JLabel(LanguageStrings.format(LanguageStrings.SAVED_MAP_PAGE_FMT, 1, 1));
        pageLabel.setFont(AssetStyles.FONT_BOLD);
        pageLabel.setForeground(AssetStyles.FONT_COLOR_BRIGHT);
        navPanel.add(pageLabel);

        nextButton = new JButton(LanguageStrings.get(LanguageStrings.UI_NEXT) + " >");
        AssetStyles.styleButton(nextButton);
        nextButton.addActionListener(e -> changePage(1));
        navPanel.add(nextButton);

        clearAllButton = new JButton(LanguageStrings.get(LanguageStrings.SAVED_MAP_CLEAR_ALL));
        AssetStyles.styleButton(clearAllButton);
        clearAllButton.addActionListener(e -> clearAllMaps());

        closeButton = new JButton(LanguageStrings.get(LanguageStrings.UI_CLOSE));
        AssetStyles.styleButton(closeButton);
        closeButton.setPreferredSize(new Dimension(Math.max(100, AssetStyles.MIN_CONTROL_HIT_SIZE * 4), AssetStyles.MIN_CONTROL_HIT_SIZE + 8));
        closeButton.addActionListener(e -> dispose());

        JPanel eastActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        eastActions.setOpaque(false);
        eastActions.add(clearAllButton);
        eastActions.add(closeButton);

        southPanel.add(navPanel, BorderLayout.WEST);
        southPanel.add(eastActions, BorderLayout.EAST);
        contentPane.add(southPanel, BorderLayout.SOUTH);

        setContentPane(contentPane);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cancelCurrentWorker();
                dispose();
            }
        });

        EdgeTriggeredKeyBindings.bind(
                getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW),
                getRootPane().getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT),
                getRootPane().getActionMap(),
                KeyEvent.VK_ESCAPE,
                "saved_map_dialog_close",
                this::dispose);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                loadFilesAndRenderPage();
            }
        });

        UiDialogUtils.prepareDialog(this, owner);
        Rectangle maxBounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setBounds(maxBounds);
    }

    @Override
    public void dispose() {
        cancelCurrentWorker();
        super.dispose();
    }

    private void cancelCurrentWorker() {
        if (currentWorker != null && !currentWorker.isDone()) {
            currentWorker.cancel(true);
            currentWorker = null;
        }
    }

    private void changePage(int delta) {
        cancelCurrentWorker();
        int totalPages = Math.max(1, (int) Math.ceil((double) allFiles.length / PAGE_SIZE));
        int next = currentPage + delta;
        if (next >= 0 && next < totalPages) {
            currentPage = next;
            renderCurrentPage();
        }
    }

    private void loadFilesAndRenderPage() {
        allFiles = SavedMapService.getSavedMapFiles();
        currentPage = 0;
        renderCurrentPage();
    }

    private record PageLoadItem(int slotIndex, SavedMapData data, World world) {}

    private void renderCurrentPage() {
        cancelCurrentWorker();
        int totalFiles = allFiles.length;
        int totalPages = Math.max(1, (int) Math.ceil((double) totalFiles / PAGE_SIZE));
        if (currentPage >= totalPages) {
            currentPage = totalPages - 1;
        }
        if (currentPage < 0) {
            currentPage = 0;
        }

        pageLabel.setText(LanguageStrings.format(LanguageStrings.SAVED_MAP_PAGE_FMT, currentPage + 1, totalPages));
        prevButton.setEnabled(currentPage > 0);
        nextButton.setEnabled(currentPage < totalPages - 1);
        clearAllButton.setEnabled(totalFiles > 0);

        int startIndex = currentPage * PAGE_SIZE;

        for (int i = 0; i < PAGE_SIZE; i++) {
            pageData[i] = null;
            int fileIndex = startIndex + i;
            if (fileIndex < totalFiles) {
                cards.get(i).setVisible(true);
                nameLabels.get(i).setText(LanguageStrings.get(LanguageStrings.UI_LOADING));
                statLabels.get(i).setText("");
                if (allowSelect && i < selectButtons.size()) {
                    selectButtons.get(i).setEnabled(false);
                }
                editButtons.get(i).setEnabled(false);
                deleteButtons.get(i).setEnabled(false);
                miniMaps.get(i).setExplicitWorld(null);
            } else {
                cards.get(i).setVisible(false);
            }
        }

        currentWorker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                ForkJoinPool pool = ForkJoinPool.commonPool();
                List<CompletableFuture<Void>> futures = new ArrayList<>();
                for (int i = 0; i < PAGE_SIZE; i++) {
                    int fileIndex = startIndex + i;
                    if (fileIndex >= totalFiles) break;
                    final int slotIdx = i;
                    final File f = allFiles[fileIndex];
                    futures.add(CompletableFuture.runAsync(() -> {
                        if (isCancelled()) return;
                        String path = f.getAbsolutePath();
                        SavedMapData data = cachedData.get(path);
                        World world = cachedWorlds.get(path);
                        if (data == null) {
                            try {
                                data = SavedMapService.loadMapData(f);
                                cachedData.put(path, data);
                                world = SavedMapService.buildWorldFromMapData(data);
                                cachedWorlds.put(path, world);
                            } catch (Exception ex) {
                                ex.printStackTrace();
                            }
                        } else if (world == null) {
                            world = SavedMapService.buildWorldFromMapData(data);
                            cachedWorlds.put(path, world);
                        }
                        if (!isCancelled() && data != null && world != null) {
                            publish(new PageLoadItem(slotIdx, data, world));
                        }
                    }, pool));
                }
                CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
                return null;
            }

            @Override
            protected void process(List<PageLoadItem> chunks) {
                for (PageLoadItem item : chunks) {
                    if (isCancelled()) return;
                    int idx = item.slotIndex();
                    SavedMapData d = item.data();
                    World w = item.world();
                    pageData[idx] = d;

                    String displayName = (d.mapName != null && !d.mapName.isEmpty())
                            ? d.mapName
                            : LanguageStrings.format(LanguageStrings.MULTI_MAP_DEFAULT_NAME_FMT, startIndex + idx + 1);
                    nameLabels.get(idx).setText(displayName);
                    nameLabels.get(idx).setToolTipText(displayName);
                    miniMaps.get(idx).setExplicitWorld(w);

                    int totalHexes = (w.getHexes() != null) ? w.getHexes().size() : 0;
                    int landHexes = 0;
                    if (w.getHexes() != null) {
                        for (Hex h : w.getHexes()) {
                            if (h != null && h.getBiome() != GameConstants.BIOME_OCEAN
                                    && h.getBiome() != GameConstants.BIOME_DEEP_OCEAN
                                    && h.getBiome() != GameConstants.BIOME_SHALLOW_OCEAN
                                    && h.getBiome() != GameConstants.BIOME_ABYSS) {
                                landHexes++;
                            }
                        }
                    }
                    double landPct = (totalHexes > 0) ? (100.0 * landHexes / totalHexes) : 0.0;
                    String info = String.format(LanguageStrings.get(LanguageStrings.SAVED_MAP_STATS_FMT),
                            w.getWorldWidth(), w.getWorldHeight(), landPct, w.getContinentCount(), w.getIslandCount());
                    statLabels.get(idx).setText(info);
                    statLabels.get(idx).setToolTipText(info);
                    if (allowSelect && idx < selectButtons.size()) {
                        selectButtons.get(idx).setEnabled(true);
                    }
                    editButtons.get(idx).setEnabled(true);
                    deleteButtons.get(idx).setEnabled(true);
                }
            }
        };
        currentWorker.execute();
    }

    private void selectMapAt(int slotIndex) {
        if (slotIndex < 0 || slotIndex >= PAGE_SIZE) {
            return;
        }
        SavedMapData data = pageData[slotIndex];
        if (data == null) {
            return;
        }
        this.selectedMapData = data;
        cancelCurrentWorker();
        dispose();
    }

    private void editMapAt(int slotIndex) {
        if (slotIndex < 0 || slotIndex >= PAGE_SIZE) {
            return;
        }
        SavedMapData data = pageData[slotIndex];
        if (data == null) {
            return;
        }
        MainFrame mf = (getOwner() instanceof MainFrame m) ? m : null;
        Engine eng = this.engine != null ? this.engine : (mf != null ? mf.getEngine() : null);
        WorldBuilderDialog builder = new WorldBuilderDialog(mf, eng, data);
        builder.setVisible(true);
        if (mf != null && MainFrame.CARD_GAME.equals(mf.getCurrentCard())) {
            cancelCurrentWorker();
            dispose();
        } else {
            cachedData.clear();
            cachedWorlds.clear();
            loadFilesAndRenderPage();
        }
    }

    private void deleteMapAt(int slotIndex) {
        if (slotIndex < 0 || slotIndex >= PAGE_SIZE) {
            return;
        }
        int fileIndex = currentPage * PAGE_SIZE + slotIndex;
        if (fileIndex >= allFiles.length) {
            return;
        }
        File f = allFiles[fileIndex];
        SavedMapData data = pageData[slotIndex];
        String mapName = (data != null && data.mapName != null && !data.mapName.isEmpty())
                ? data.mapName
                : f.getName();
        int res = UiOptionPane.showConfirmDialog(
                this,
                LanguageStrings.format(LanguageStrings.SAVED_MAP_CONFIRM_DELETE, mapName),
                LanguageStrings.get(LanguageStrings.SAVED_MAP_DELETE),
                JOptionPane.YES_NO_OPTION);
        if (res == JOptionPane.YES_OPTION) {
            SavedMapService.deleteMapFile(f);
            cachedData.remove(f.getAbsolutePath());
            cachedWorlds.remove(f.getAbsolutePath());
            loadFilesAndRenderPage();
        }
    }

    private void clearAllMaps() {
        if (allFiles.length == 0) {
            return;
        }
        int res = UiOptionPane.showConfirmDialog(
                this,
                LanguageStrings.get(LanguageStrings.SAVED_MAP_CONFIRM_CLEAR_ALL),
                LanguageStrings.get(LanguageStrings.SAVED_MAP_CLEAR_ALL),
                JOptionPane.YES_NO_OPTION);
        if (res == JOptionPane.YES_OPTION) {
            SavedMapService.clearAllSavedMaps();
            cachedData.clear();
            cachedWorlds.clear();
            loadFilesAndRenderPage();
        }
    }

    public SavedMapData getSelectedMapData() {
        return selectedMapData;
    }
}
