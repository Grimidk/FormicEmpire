package com.grimidk.formicempire.classes.interfaces.game.gamepanels;

import com.grimidk.formicempire.classes.constants.world.DisasterType;
import com.grimidk.formicempire.classes.constants.world.MoonPhase;
import com.grimidk.formicempire.classes.constants.world.Season;
import com.grimidk.formicempire.classes.constants.world.TimeOfDay;
import com.grimidk.formicempire.classes.constants.world.Weather;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.Set;

public class WorldPanel extends ZeroGamePanel {
    
    // --- Time Components ---
    private final JLabel dateTimeLabel = new JLabel("00:00 01/01/0000");
    private final JLabel timeOfDayLabel = new JLabel(); 
    private final JLabel moonPhaseLabel = new JLabel(); 
    private final JLabel seasonLabel = new JLabel();    
    private final JLabel weatherLabel = new JLabel();  

    // --- World Components ---
    private final JLabel biomeLabel = new JLabel(); 
    private final JLabel temperatureLabel = new JLabel(); 
    private final JLabel humidityLabel = new JLabel(); 

    private final JLabel cheatWeatherLabel = new JLabel();
    private final JLabel cheatDisasterLabel = new JLabel();
    private final JComboBox<Weather> cheatWeatherCombo = new JComboBox<>();
    private final JComboBox<DisasterType> cheatDisasterCombo = new JComboBox<>();
    private JPanel cheatEnvPanel;

    // --- Cached Values ---
    private String lastDateTime = "";
    private TimeOfDay lastTimeOfDay = null;
    private MoonPhase lastMoonPhase = null;
    private Season lastSeason = null;
    private Weather lastWeather = null;
    private int lastTemperature = -999;
    private int lastHumidity = -1;
    
    private World lastWorldRef;
    private Engine engine;
    private Runnable environmentChangeListener;
    private boolean syncingCheatPickers = false;

    public WorldPanel() {
        super(new GridBagLayout());
        initComponents();
        initLayout();
    }

    public void setEngine(Engine engine) {
        this.engine = engine;
        refreshCheatPickerVisibility();
    }

    public void setEnvironmentChangeListener(Runnable environmentChangeListener) {
        this.environmentChangeListener = environmentChangeListener;
    }
    
    @Override
    protected void initComponents() {
        biomeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        temperatureLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        humidityLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        dateTimeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        timeOfDayLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        moonPhaseLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        seasonLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        weatherLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        initCheatPickers();
    }

    private void initCheatPickers() {
        cheatWeatherLabel.setFont(AssetStyles.FONT_NORMAL);
        cheatWeatherLabel.setForeground(AssetStyles.FONT_COLOR);
        cheatDisasterLabel.setFont(AssetStyles.FONT_NORMAL);
        cheatDisasterLabel.setForeground(AssetStyles.FONT_COLOR);

        for (Weather weather : GameConstants.getWeathers()) {
            cheatWeatherCombo.addItem(weather);
        }
        AssetStyles.styleComboBox(cheatWeatherCombo);
        disableSpaceFocus(cheatWeatherCombo);
        int hitHeight = Math.max(AssetStyles.MIN_CONTROL_HIT_SIZE, cheatWeatherCombo.getPreferredSize().height);
        cheatWeatherCombo.setPreferredSize(new Dimension(126, hitHeight));
        cheatWeatherCombo.setMinimumSize(new Dimension(96, AssetStyles.MIN_CONTROL_HIT_SIZE));
        cheatWeatherCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Weather w) {
                    setText(w.getName());
                    setIcon(w.getIcon());
                    setIconTextGap(6);
                }
                return this;
            }
        });
        cheatWeatherCombo.addActionListener(e -> {
            if (syncingCheatPickers || lastWorldRef == null) {
                return;
            }
            Hex activeHex = lastWorldRef.getActiveHex();
            Weather selected = (Weather) cheatWeatherCombo.getSelectedItem();
            if (activeHex != null && selected != null) {
                applyHexWeatherCheat(lastWorldRef, activeHex, selected);
            }
        });

        cheatDisasterCombo.addItem(null);
        for (DisasterType disaster : GameConstants.getDisasterTypes()) {
            cheatDisasterCombo.addItem(disaster);
        }
        AssetStyles.styleComboBox(cheatDisasterCombo);
        disableSpaceFocus(cheatDisasterCombo);
        int disHeight = Math.max(AssetStyles.MIN_CONTROL_HIT_SIZE, cheatDisasterCombo.getPreferredSize().height);
        cheatDisasterCombo.setPreferredSize(new Dimension(126, disHeight));
        cheatDisasterCombo.setMinimumSize(new Dimension(96, AssetStyles.MIN_CONTROL_HIT_SIZE));
        cheatDisasterCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof DisasterType d) {
                    setText(d.getName());
                    setIcon(d.getIcon());
                    setIconTextGap(6);
                } else {
                    setText(LanguageStrings.get(LanguageStrings.CHEAT_DISASTER_NONE));
                    setIcon(null);
                }
                return this;
            }
        });
        cheatDisasterCombo.addActionListener(e -> {
            if (syncingCheatPickers || lastWorldRef == null) {
                return;
            }
            Hex activeHex = lastWorldRef.getActiveHex();
            DisasterType selected = (DisasterType) cheatDisasterCombo.getSelectedItem();
            if (activeHex != null) {
                applyHexDisasterCheat(lastWorldRef, activeHex, selected);
            }
        });
    }

    private void disableSpaceFocus(JComboBox<?> combo) {
        combo.setFocusable(false);
        combo.setRequestFocusEnabled(false);
        KeyStroke space = KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0);
        combo.getInputMap(JComponent.WHEN_FOCUSED).put(space, "none");
        combo.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(space, "none");
    }

    @Override
    protected void initLayout() {
        GridBagConstraints gbc = new GridBagConstraints();
        
        JPanel timePanel = createTimePanel();
        JPanel infoPanel = createWorldInfoPanel();
        cheatEnvPanel = createCheatEnvPanel();
        
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTH;
        add(timePanel, gbc);
        
        gbc.gridy = 1;
        gbc.weighty = 0.0; 
        add(infoPanel, gbc);

        gbc.gridy = 2;
        gbc.weighty = 0.0;
        add(cheatEnvPanel, gbc);
        
        gbc.gridy = 3;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        add(Box.createGlue(), gbc);

        refreshCheatPickerTexts();
        refreshCheatPickerVisibility();
    }
    
    public void reset() {
        lastDateTime = "";
        lastTimeOfDay = null;
        lastMoonPhase = null;
        lastSeason = null;
        lastWeather = null;
        lastTemperature = -999;
        lastHumidity = -1;
        lastWorldRef = null;
        
        dateTimeLabel.setText("00:00 01/01/0000");
        biomeLabel.setText("");
        biomeLabel.setIcon(null);
        temperatureLabel.setText("");
        temperatureLabel.setIcon(null);
        humidityLabel.setText("");
        humidityLabel.setIcon(null);
        timeOfDayLabel.setIcon(null);
        moonPhaseLabel.setIcon(null);
        seasonLabel.setIcon(null);
        weatherLabel.setIcon(null);
        refreshCheatPickerVisibility();
    }
    
    @Override
    public void refreshTranslations() {
        super.refreshTranslations();
        refreshCheatPickerTexts();
        if (lastWorldRef != null) {
            updateStaticData(lastWorldRef);
            updateDateTimeTooltip(lastWorldRef);
            
            if (lastTimeOfDay != null) timeOfDayLabel.setToolTipText(lastTimeOfDay.getName());
            if (lastWeather != null) weatherLabel.setToolTipText(lastWeather.getName());
            if (lastMoonPhase != null) moonPhaseLabel.setToolTipText(lastMoonPhase.getName());
            if (lastSeason != null) seasonLabel.setToolTipText(lastSeason.getName());
            
            if (lastTemperature != -999 && lastWorldRef.getTemperatureIcon() != null) {
                temperatureLabel.setToolTipText(LanguageStrings.get(LanguageStrings.WORLD_TEMP_PREFIX) + lastTemperature + "°C" + " (" + lastWorldRef.getTemperatureIcon().getName() + ")");
            }
            if (lastWorldRef.getHumidityIcon() != null) {
                humidityLabel.setToolTipText(LanguageStrings.get(LanguageStrings.WORLD_HUMIDITY_PREFIX) + lastWorldRef.getHumidityIcon().getName());
            }
        }
    }

    private void refreshCheatPickerTexts() {
        cheatWeatherLabel.setText(LanguageStrings.get(LanguageStrings.CHEAT_WEATHER_LABEL));
        cheatDisasterLabel.setText(LanguageStrings.get(LanguageStrings.CHEAT_DISASTER_LABEL));
        if (cheatEnvPanel != null && cheatEnvPanel.getBorder() instanceof javax.swing.border.TitledBorder tb) {
            tb.setTitle(LanguageStrings.get(LanguageStrings.PANEL_CHEAT_HEX_ENV));
        }
        cheatDisasterCombo.repaint();
        cheatWeatherCombo.repaint();
    }

    public void refreshCheatPickerVisibility() {
        boolean visible = engine != null && engine.isCheatHexEnvironmentPicker();
        if (cheatEnvPanel != null) {
            cheatEnvPanel.setVisible(visible);
        }
        if (visible && lastWorldRef != null) {
            syncCheatPickers(lastWorldRef);
        }
        revalidate();
        repaint();
    }

    void applyHexWeatherCheat(World world, Hex hex, Weather selected) {
        if (world == null || hex == null || selected == null) {
            return;
        }
        hex.setLocalWeather(selected);
        Set<Hex> activeWeathers = world.getActiveWeatherHexes();
        if (activeWeathers != null) {
            if (selected == GameConstants.WEATHER_CLEAR) {
                activeWeathers.remove(hex);
            } else {
                activeWeathers.add(hex);
            }
        }
        world.setWeather(selected);
        updateHourData(world);
        if (environmentChangeListener != null) {
            environmentChangeListener.run();
        }
    }

    void applyHexDisasterCheat(World world, Hex hex, DisasterType selected) {
        if (hex == null) {
            return;
        }
        if (selected == null) {
            hex.clearDisaster();
        } else {
            hex.recordDisaster(selected);
        }
        syncCheatPickers(world);
        if (environmentChangeListener != null) {
            environmentChangeListener.run();
        }
    }

    private void syncCheatPickers(World world) {
        if (world == null) {
            return;
        }
        Hex activeHex = world.getActiveHex();
        Weather activeWeather = (activeHex != null && activeHex.getLocalWeather() != null)
                ? activeHex.getLocalWeather()
                : world.getWeather();
        DisasterType activeDisaster = (activeHex != null
                && activeHex.getDisasterType() != null
                && activeHex.getDisasterAgeHours() < GameNumbers.DISASTER_GAME_AREA_EFFECT_HOURS)
                ? activeHex.getDisasterType()
                : null;
        syncingCheatPickers = true;
        try {
            cheatWeatherCombo.setSelectedItem(activeWeather);
            cheatDisasterCombo.setSelectedItem(activeDisaster);
        } finally {
            syncingCheatPickers = false;
        }
    }
    
    private JPanel createTimePanel() {
        JPanel panel = createTitledPanel(LanguageStrings.PANEL_TIME, null);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.add(dateTimeLabel);
        panel.add(timeOfDayLabel);
        panel.add(moonPhaseLabel);
        panel.add(weatherLabel);
        panel.add(seasonLabel);
        return panel;
    }

    private JPanel createWorldInfoPanel() {
        JPanel panel = createTitledPanel(LanguageStrings.PANEL_WORLD, null);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.add(biomeLabel);
        panel.add(temperatureLabel);
        panel.add(humidityLabel);
        return panel;
    }

    private JPanel createCheatEnvPanel() {
        JPanel panel = createTitledPanel(LanguageStrings.PANEL_CHEAT_HEX_ENV, null);
        panel.setLayout(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(2, 4, 2, 4);
        c.anchor = GridBagConstraints.WEST;

        c.gridy = 0;
        c.gridx = 0;
        c.weightx = 0.0;
        c.fill = GridBagConstraints.NONE;
        panel.add(cheatWeatherLabel, c);

        c.gridx = 1;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(cheatWeatherCombo, c);

        c.gridy = 1;
        c.gridx = 0;
        c.weightx = 0.0;
        c.fill = GridBagConstraints.NONE;
        panel.add(cheatDisasterLabel, c);

        c.gridx = 1;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(cheatDisasterCombo, c);

        return panel;
    }

    JComboBox<Weather> getCheatWeatherCombo() {
        return cheatWeatherCombo;
    }

    JComboBox<DisasterType> getCheatDisasterCombo() {
        return cheatDisasterCombo;
    }

    JPanel getCheatEnvPanel() {
        return cheatEnvPanel;
    }
    
    public void updateStaticData(World world) {
        if (world == null || world.getActiveHex() == null) return;
        this.lastWorldRef = world;
        
        String name = (world.getActiveHex().getBiome() != null) ? world.getActiveHex().getBiome().getName() : LanguageStrings.get(LanguageStrings.WORLD_NA);
        String fullTooltip = LanguageStrings.get(LanguageStrings.WORLD_BIOME_PREFIX) + name;
        
        biomeLabel.setText(name); 
        biomeLabel.setToolTipText(fullTooltip);
        if (world.getActiveHex().getBiome() != null) {
            biomeLabel.setIcon(world.getActiveHex().getBiome().getIcon());
        }
        refreshCheatPickerVisibility();
        updateMinuteData(world);
        updateHourData(world);
    }
    
    public void updateMinuteData(World world) {
        if (world == null) return;
        Hex activeHex = world.getActiveHex();
        int hour = (activeHex != null) ? world.getLocalHour(activeHex) : world.getHour();
        int day = (activeHex != null) ? world.getLocalDay(activeHex) : world.getDay();
        int month = (activeHex != null) ? world.getLocalMonth(activeHex) : world.getMonth();
        int year = (activeHex != null) ? world.getLocalYear(activeHex) : world.getYear();
        String dateTime = String.format("%02d:%02d %02d/%02d/%04d",
            hour, world.getMinute(), day, month, year);
        if (!dateTime.equals(lastDateTime)) {
            dateTimeLabel.setText(dateTime);
            lastDateTime = dateTime;
        }
        updateDateTimeTooltip(world);
    }

    private void updateDateTimeTooltip(World world) {
        Hex activeHex = world != null ? world.getActiveHex() : null;
        if (world != null && activeHex != null && world.getWorldWidth() > 0) {
            dateTimeLabel.setToolTipText(LanguageStrings.get(LanguageStrings.STAT_TIMEZONE)
                    + ": " + GameNumbers.formatTimeZoneOffset(activeHex.getTimeOffset()));
        } else {
            dateTimeLabel.setToolTipText(null);
        }
    }
    
    public void updateHourData(World world) {
        this.lastWorldRef = world;
        if (world == null) return;
        Hex activeHex = world.getActiveHex();
        TimeOfDay currentTimeOfDay = (activeHex != null) ? world.getTimeOfDay(activeHex) : world.getTimeOfDay();
        if (currentTimeOfDay != lastTimeOfDay) {
            timeOfDayLabel.setIcon(currentTimeOfDay != null ? currentTimeOfDay.getIcon() : null);
            timeOfDayLabel.setToolTipText(currentTimeOfDay != null ? currentTimeOfDay.getName() : null);
            lastTimeOfDay = currentTimeOfDay;
        }
        Weather currentWeather = (activeHex != null && activeHex.getLocalWeather() != null)
                ? activeHex.getLocalWeather()
                : world.getWeather();
        if (currentWeather != lastWeather) {
            weatherLabel.setIcon(currentWeather != null ? currentWeather.getIcon() : null);
            weatherLabel.setToolTipText(currentWeather != null ? currentWeather.getName() : null);
            lastWeather = currentWeather;
        }
        
        int temp = world.getTemperature();
        if (temp != lastTemperature) {
            temperatureLabel.setText("");
            temperatureLabel.setToolTipText(LanguageStrings.get(LanguageStrings.WORLD_TEMP_PREFIX) + temp + "°C" + " (" + world.getTemperatureIcon().getName() + ")");
            temperatureLabel.setIcon(world.getTemperatureIcon().getIcon());
            lastTemperature = temp;
        }
        int humidity = world.getHumidity();
        if (humidity != lastHumidity) {
            humidityLabel.setText("");
            humidityLabel.setToolTipText(LanguageStrings.get(LanguageStrings.WORLD_HUMIDITY_PREFIX) + world.getHumidityIcon().getName());
            humidityLabel.setIcon(world.getHumidityIcon().getIcon());
            lastHumidity = humidity;
        }
        if (cheatEnvPanel != null && cheatEnvPanel.isVisible()) {
            syncCheatPickers(world);
        }
    }

    public void updateDayData(World world) {
        this.lastWorldRef = world;
        MoonPhase currentMoonPhase = world.getMoonPhase();
        if (currentMoonPhase != lastMoonPhase) {
            moonPhaseLabel.setIcon(currentMoonPhase.getIcon());
            moonPhaseLabel.setToolTipText(currentMoonPhase.getName());
            lastMoonPhase = currentMoonPhase;
        }
    }

    public void updateMonthData(World world) {
        this.lastWorldRef = world;
        Season currentSeason = world.getSeason();
        if (currentSeason != lastSeason) {
            seasonLabel.setIcon(currentSeason.getIcon());
            seasonLabel.setToolTipText(currentSeason.getName());
            lastSeason = currentSeason;
        }
    }
}
