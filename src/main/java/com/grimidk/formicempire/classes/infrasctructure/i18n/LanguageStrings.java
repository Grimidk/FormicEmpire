package com.grimidk.formicempire.classes.infrasctructure.i18n;

import com.grimidk.formicempire.classes.constants.dynasty.DynastyTitle;
import com.grimidk.formicempire.classes.constants.dynasty.colony.CityTitle;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.i18n.translations.EnglishTranslation;
import com.grimidk.formicempire.classes.infrasctructure.i18n.translations.FrenchTranslation;
import com.grimidk.formicempire.classes.infrasctructure.i18n.translations.PortugueseTranslation;
import com.grimidk.formicempire.classes.infrasctructure.i18n.translations.SpanishTranslation;
import com.grimidk.formicempire.classes.infrasctructure.i18n.translations.Translation;
import com.grimidk.formicempire.classes.interfaces.ui.util.UiNumberFormat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class LanguageStrings {
    private LanguageStrings() {}

    private static String currentLanguage = "en";
    private static final Map<String, Map<String, String>> translations = new HashMap<>();
    private static final Map<String, String> languageNames = new HashMap<>();
    
    private static final List<Runnable> listeners = new ArrayList<>();

    static {
        registerLanguage("en", new EnglishTranslation());
        registerLanguage("es", new SpanishTranslation());
        registerLanguage("fr", new FrenchTranslation());
        registerLanguage("pt", new PortugueseTranslation());
    }

    public static void registerLanguage(String code, Translation translation) {
        translations.put(code, translation.getStrings());
        languageNames.put(code, translation.getLanguageName());
    }

    public static boolean setLanguage(String lang) {
        if (lang == null || !translations.containsKey(lang) || lang.equals(currentLanguage)) {
            return false;
        }
        currentLanguage = lang;
        notifyListeners();
        return true;
    }
    
    public static String getCurrentLanguage() {
        return currentLanguage;
    }
    
    public static List<String> getAvailableLanguageCodes() {
        return new ArrayList<>(translations.keySet());
    }
    
    public static String getLanguageName(String code) {
        return languageNames.getOrDefault(code, code);
    }

    public static String get(String key) {
        if (UI_APP_TITLE.equals(key)) {
            return APP_DISPLAY_NAME;
        }
        Map<String, String> langMap = translations.get(currentLanguage);
        if (langMap != null && langMap.containsKey(key)) {
            return langMap.get(key);
        }
        langMap = translations.get("en");
        if (langMap != null && langMap.containsKey(key)) {
            return langMap.get(key);
        }
        return key;
    }

    public static String withAppDisplayName(String key) {
        return format(key, APP_DISPLAY_NAME);
    }

    public static String format(String key, Object... args) {
        return String.format(get(key), UiNumberFormat.formatDisplayArgs(args));
    }

    public static String formatSigned(int value) {
        return UiNumberFormat.formatSigned(value);
    }

    public static String formatNumber(int value) {
        return UiNumberFormat.format(value);
    }

    public static String formatNumber(long value) {
        return UiNumberFormat.format(value);
    }

    public static String formatDynastyName(String baseName, DynastyTitle title) {
        if (title == null) {
            title = GameConstants.DYNASTY_TITLE_DYNASTY;
        }
        return title.formatName(resolveDynastyThemeDisplay(baseName));
    }

    public static String formatDynastyName(String baseName, int titleId) {
        return formatDynastyName(baseName, GameConstants.getDynastyTitleById(titleId));
    }

    public static String formatDynastyName(String baseName, String titleKey) {
        return formatDynastyName(baseName, GameConstants.getDynastyTitleByKey(titleKey));
    }

    public static String formatCityName(String baseName, CityTitle cityTitle) {
        if (cityTitle == null) {
            cityTitle = GameConstants.CITY_TITLE_CITY;
        }
        return cityTitle.formatName(resolveDynastyThemeDisplay(baseName));
    }

    public static String formatCityName(String baseName, String cityTitleKey) {
        return formatCityName(baseName, GameConstants.getCityTitleByKey(cityTitleKey));
    }

    public static String formatPlayerDynastyName(String baseName) {
        return formatDynastyName(baseName, GameConstants.DYNASTY_TITLE_DYNASTY);
    }

    public static String formatWildDynastyName(DynastyTitle title) {
        if (title == null) {
            title = GameConstants.DYNASTY_TITLE_DYNASTY;
        }
        return String.format(get(DYNASTY_WILD_NAME_FMT), title.getName());
    }

    public static String formatWildDynastyName(String titleKey) {
        return formatWildDynastyName(GameConstants.getDynastyTitleByKey(titleKey));
    }

    public static String stripDynastyNameSuffix(String dynastyName) {
        return stripDynastyNameSuffix(dynastyName, null);
    }

    public static String stripDynastyNameSuffix(String dynastyName, String titleKey) {
        if (dynastyName == null) {
            return null;
        }
        String trimmed = dynastyName.trim();
        int bestRemoved = 0;
        String result = trimmed;

        List<DynastyTitle> titles = new ArrayList<>();
        if (titleKey != null) {
            titles.add(GameConstants.getDynastyTitleByKey(titleKey));
        }
        for (DynastyTitle title : GameConstants.getDynastyTitles()) {
            if (!titles.contains(title)) {
                titles.add(title);
            }
        }

        for (DynastyTitle title : titles) {
            if (title == null) {
                continue;
            }
            for (Map<String, String> langMap : translations.values()) {
                String format = langMap.get(title.getFormatKey());
                String strippedByFormat = stripByDynastyTitleFormat(trimmed, format);
                if (strippedByFormat != null) {
                    int removed = trimmed.length() - strippedByFormat.length();
                    if (removed > bestRemoved) {
                        bestRemoved = removed;
                        result = strippedByFormat;
                    }
                }
                String localizedTitle = langMap.get(title.getNameKey());
                String strippedByTitle = stripByDynastyTitleWord(trimmed, localizedTitle);
                if (strippedByTitle != null) {
                    int removed = trimmed.length() - strippedByTitle.length();
                    if (removed > bestRemoved) {
                        bestRemoved = removed;
                        result = strippedByTitle;
                    }
                }
            }
        }

        String legacySuffix = " Dynasty";
        if (legacySuffix.length() > bestRemoved && trimmed.endsWith(legacySuffix)) {
            result = trimmed.substring(0, trimmed.length() - legacySuffix.length());
        }
        return result.trim();   
    }

    private static String stripByDynastyTitleFormat(String fullName, String format) {
        if (fullName == null || format == null) {
            return null;
        }
        int placeholder = format.indexOf("%s");
        if (placeholder < 0) {
            return null;
        }
        String prefix = format.substring(0, placeholder);
        String suffix = format.substring(placeholder + 2);
        if (prefix.isEmpty() && suffix.isEmpty()) {
            return null;
        }
        if (!prefix.isEmpty()
                && !fullName.regionMatches(true, 0, prefix, 0, prefix.length())) {
            return null;
        }
        if (!suffix.isEmpty()) {
            int suffixStart = fullName.length() - suffix.length();
            if (suffixStart < prefix.length()
                    || !fullName.regionMatches(true, suffixStart, suffix, 0, suffix.length())) {
                return null;
            }
        }
        return fullName.substring(prefix.length(), fullName.length() - suffix.length()).trim();
    }

    private static String stripByDynastyTitleWord(String fullName, String localizedTitle) {
        if (fullName == null || localizedTitle == null || localizedTitle.isEmpty()) {
            return null;
        }
        String title = localizedTitle.trim();
        if (title.isEmpty()) {
            return null;
        }
        String prefix = title + " ";
        if (fullName.regionMatches(true, 0, prefix, 0, prefix.length())) {
            return fullName.substring(prefix.length()).trim();
        }
        String suffix = " " + title;
        if (fullName.length() > suffix.length()
                && fullName.regionMatches(true, fullName.length() - suffix.length(), suffix, 0, suffix.length())) {
            return fullName.substring(0, fullName.length() - suffix.length()).trim();
        }
        return null;
    }

    public static String stripCityTitleAffix(String colonyName) {
        return stripCityTitleAffix(colonyName, null);
    }

    public static String stripCityTitleAffix(String colonyName, String cityTitleKey) {
        if (colonyName == null) {
            return null;
        }
        String trimmed = colonyName.trim();
        String best = trimmed;
        int bestRemoved = 0;

        List<CityTitle> titles = new ArrayList<>();
        if (cityTitleKey != null) {
            titles.add(GameConstants.getCityTitleByKey(cityTitleKey));
        }
        for (CityTitle title : GameConstants.getCityTitles()) {
            if (!titles.contains(title)) {
                titles.add(title);
            }
        }

        for (CityTitle title : titles) {
            if (title == null) {
                continue;
            }
            for (Map<String, String> langMap : translations.values()) {
                String localized = langMap.get(title.getNameKey());
                if (localized == null || localized.isEmpty()) {
                    continue;
                }
                String stripped = title.stripLocalizedTitle(trimmed, localized);
                if (stripped == null || stripped.equals(trimmed)) {
                    continue;
                }
                int removed = trimmed.length() - stripped.length();
                if (removed > bestRemoved) {
                    bestRemoved = removed;
                    best = stripped;
                }
            }
        }
        return best;
    }

    public static String formatSaveSlotDisplayName(String saveName, int titleId, int slotId) {
        if (saveName == null || saveName.trim().isEmpty()) {
            return saveName;
        }
        String trimmed = saveName.trim();
        if (isGenericSaveName(trimmed, slotId)) {
            return trimmed;
        }
        String base = resolvePlayerThemeName(trimmed, titleId);
        return formatDynastyName(base, titleId);
    }

    public static String formatSaveSlotDisplayName(String saveName, String titleKey, int slotId) {
        return formatSaveSlotDisplayName(saveName, GameConstants.getDynastyTitleByKey(titleKey).getId(), slotId);
    }

    public static String resolvePlayerThemeName(String saveName, int titleId) {
        if (saveName == null || saveName.isEmpty()) {
            return "";
        }
        String trimmed = saveName.trim();
        DynastyTitle title = GameConstants.getDynastyTitleById(titleId);
        String stripped = stripDynastyNameSuffix(trimmed, title.getNameKey());
        if (!stripped.equals(trimmed)) {
            return capitalizeTheme(stripped);
        }
        stripped = stripDynastyNameSuffix(trimmed);
        if (!stripped.equals(trimmed)) {
            return capitalizeTheme(stripped);
        }
        return capitalizeTheme(trimmed);
    }

    public static String capitalizeTheme(String theme) {
        if (theme == null || theme.isEmpty()) {
            return "";
        }
        theme = theme.trim();
        if (theme.isEmpty()) {
            return "";
        }
        return Character.toUpperCase(theme.charAt(0)) + theme.substring(1);
    }

    public static String dynastyThemeBase(String dynastyName) {
        return capitalizeTheme(stripCityTitleAffix(stripDynastyNameSuffix(dynastyName)));
    }

    public static String dynastyThemeBase(String dynastyName, String titleKey) {
        return capitalizeTheme(stripCityTitleAffix(stripDynastyNameSuffix(dynastyName, titleKey)));
    }

    public static String expectedCapitalColonyName(String dynastyName) {
        return formatCityName(dynastyThemeBase(dynastyName), GameConstants.CITY_TITLE_PRIME);
    }

    public static String getWarOrdinal(int ordinal) {
        if (ordinal <= 0) {
            ordinal = 1;
        }
        return switch (ordinal) {
            case 1 -> get(WAR_ORDINAL_1);
            case 2 -> get(WAR_ORDINAL_2);
            case 3 -> get(WAR_ORDINAL_3);
            case 4 -> get(WAR_ORDINAL_4);
            case 5 -> get(WAR_ORDINAL_5);
            default -> format(WAR_ORDINAL_N_FMT, ordinal);
        };
    }

    public static String formatProceduralColonyName(String themeBase, int colonyIndex) {
        String base = resolveDynastyThemeDisplay(themeBase);
        if (base.isEmpty()) {
            base = get(COLONY_NAME_DEFAULT_THEME);
        }
        if (colonyIndex <= 0) {
            return formatCityName(base, GameConstants.CITY_TITLE_PRIME);
        }
        List<CityTitle> satellites = GameConstants.getSatelliteCityTitles();
        int satelliteIndex = colonyIndex - 1;
        if (satelliteIndex < satellites.size()) {
            return formatCityName(base, satellites.get(satelliteIndex));
        }
        return format(COLONY_NAME_ORDINAL_N_FMT, base, colonyIndex + 1);
    }

    public static boolean isDynastyThemeKey(String value) {
        return value != null && value.startsWith("DYNASTY_THEME_");
    }

    public static String resolveDynastyThemeDisplay(String themeKeyOrDisplay) {
        if (themeKeyOrDisplay == null || themeKeyOrDisplay.trim().isEmpty()) {
            return "";
        }
        String trimmed = themeKeyOrDisplay.trim();
        if (isDynastyThemeKey(trimmed)) {
            String translated = get(trimmed);
            return translated != null && !translated.isEmpty() ? translated : trimmed;
        }
        return trimmed;
    }

    public static String findDynastyThemeKey(String displayOrKey) {
        if (displayOrKey == null || displayOrKey.trim().isEmpty()) {
            return null;
        }
        String trimmed = displayOrKey.trim();
        if (isDynastyThemeKey(trimmed)) {
            return trimmed;
        }
        for (String key : GameConstants.getAllDynastyThemeKeys()) {
            if (trimmed.equalsIgnoreCase(key)) {
                return key;
            }
            for (Map<String, String> langMap : translations.values()) {
                String localized = langMap.get(key);
                if (localized != null && trimmed.equalsIgnoreCase(localized)) {
                    return key;
                }
            }
        }
        return null;
    }

    public static boolean isAutosaveSaveName(String name) {
        return "Autosave".equals(name) || get(SAVE_AUTOSAVE_NAME).equals(name);
    }

    public static boolean isGenericSaveName(String name, int slotId) {
        if (name == null || name.trim().isEmpty()) {
            return true;
        }
        String trimmed = name.trim();
        if (isAutosaveSaveName(trimmed)) {
            return true;
        }
        if (("Save " + slotId).equals(trimmed)) {
            return true;
        }
        return String.format(get(SAVE_DEFAULT_NAME_FMT), slotId).equals(trimmed);
    }
    
    public static void addListener(Runnable listener) {
        listeners.add(listener);
    }
    
    public static void removeListener(Runnable listener) {
        listeners.remove(listener);
    }
    
    private static void notifyListeners() {
        for (Runnable listener : List.copyOf(listeners)) {
            listener.run();
        }
    }

    // --- Keys ---
    public static final String APP_DISPLAY_NAME = "Formic Empire";
    public static final String UI_APP_TITLE = "UI_APP_TITLE";
    public static final String UI_BACK_TO_GAME = "UI_BACK_TO_GAME";
    public static final String UI_BACK_TO_MENU = "UI_BACK_TO_MENU";
    public static final String UI_MENU = "UI_MENU";
    public static final String UI_SETTINGS = "UI_SETTINGS";
    public static final String UI_SETTINGS_TT = "UI_SETTINGS_TT";
    public static final String UI_TUTORIAL = "UI_TUTORIAL";
    public static final String UI_PAUSE = "UI_PAUSE";
    public static final String UI_PLAY = "UI_PLAY";
    public static final String UI_CONTINUE = "UI_CONTINUE";
    public static final String UI_LOAD_GAME = "UI_LOAD_GAME";
    public static final String UI_SPEED_UP = "UI_SPEED_UP";
    public static final String UI_SPEED_DOWN = "UI_SPEED_DOWN";
    public static final String UI_SPEED_VERY_SLOW = "UI_SPEED_VERY_SLOW";
    public static final String UI_SPEED_SLOW = "UI_SPEED_SLOW";
    public static final String UI_SPEED_NORMAL = "UI_SPEED_NORMAL";
    public static final String UI_SPEED_FAST = "UI_SPEED_FAST";
    public static final String UI_SPEED_VERY_FAST = "UI_SPEED_VERY_FAST";
    public static final String UI_SPEED_TURBO = "UI_SPEED_TURBO";
    public static final String UI_CONTROL_SPEED_UP_TT = "UI_CONTROL_SPEED_UP_TT";
    public static final String UI_CONTROL_SPEED_DOWN_TT = "UI_CONTROL_SPEED_DOWN_TT";
    public static final String UI_CONTROL_PLAY_TT = "UI_CONTROL_PLAY_TT";
    public static final String UI_CONTROL_PAUSE_TT = "UI_CONTROL_PAUSE_TT";
    public static final String UI_CONTROL_MENU_TT = "UI_CONTROL_MENU_TT";
    public static final String UI_CONTROL_SPEED_TT = "UI_CONTROL_SPEED_TT";
    public static final String UI_CONTROL_PAUSED_TT = "UI_CONTROL_PAUSED_TT";
    public static final String UI_TICK_PREFIX = "UI_TICK_PREFIX";
    public static final String UI_MS_SUFFIX = "UI_MS_SUFFIX";
    public static final String UI_PAUSED_TICK = "UI_PAUSED_TICK";
    public static final String UI_NOT_STARTED = "UI_NOT_STARTED";
    public static final String UI_STARTING = "UI_STARTING";
    public static final String UI_RUNNING = "UI_RUNNING";
    public static final String UI_ERROR_LOADING = "UI_ERROR_LOADING";
    public static final String UI_LOADING_WAIT = "UI_LOADING_WAIT";
    public static final String UI_CLOSE = "UI_CLOSE";
    public static final String UI_SAVE = "UI_SAVE";
    public static final String UI_DELETE = "UI_DELETE";
    public static final String UI_CANCEL = "UI_CANCEL";
    public static final String UI_ABORT = "UI_ABORT";
    public static final String UI_CONFIRM = "UI_CONFIRM";
    public static final String UI_YES = "UI_YES";
    public static final String UI_NO = "UI_NO";
    public static final String UI_OK = "UI_OK";
    public static final String UI_LEVEL = "UI_LEVEL";
    public static final String UI_TOTAL = "UI_TOTAL";
    public static final String UI_UPGRADE = "UI_UPGRADE";
    public static final String UI_LOCKED = "UI_LOCKED";
    public static final String UI_UNLOCKED = "UI_UNLOCKED";
    public static final String UI_COST = "UI_COST";
    public static final String UI_REQUIREMENTS = "UI_REQUIREMENTS";
    public static final String UI_BUY = "UI_BUY";
    public static final String UI_BUILD = "UI_BUILD";
    public static final String UI_BEGIN = "UI_BEGIN";
    public static final String UI_TRIGGER = "UI_TRIGGER";
    public static final String UI_ENABLED = "UI_ENABLED";
    public static final String UI_DISABLED = "UI_DISABLED";
    public static final String UI_HEALTHY = "UI_HEALTHY";
    public static final String UI_MISSING = "UI_MISSING";
    public static final String UI_COMBINED = "UI_COMBINED";
    public static final String UI_SUMMARY = "UI_SUMMARY";
    public static final String UI_MAX = "UI_MAX";
    public static final String UI_TRANSIT = "UI_TRANSIT";
    public static final String UI_RETURNING = "UI_RETURNING";
    public static final String UI_MODIFIED = "UI_MODIFIED";
    public static final String UI_BILATERAL = "UI_BILATERAL";
    public static final String UI_ESTABLISH = "UI_ESTABLISH";
    public static final String UI_MANAGE = "UI_MANAGE";
    public static final String UI_EDIT = "UI_EDIT";
    public static final String UI_VIEW = "UI_VIEW";
    public static final String UI_MATURING = "UI_MATURING";
    public static final String UI_BACK = "UI_BACK";
    public static final String UI_CREATE = "UI_CREATE";
    public static final String UI_LOAD = "UI_LOAD";
    public static final String UI_HELP = "UI_HELP";
    public static final String UI_HELP_TT = "UI_HELP_TT";
    public static final String UI_ROADMAP = "UI_ROADMAP";
    public static final String UI_QUIT = "UI_QUIT";
    public static final String INTRO_WARNING = "INTRO_WARNING";
    public static final String INTRO_PHOTOSENSITIVITY_WARNING = "INTRO_PHOTOSENSITIVITY_WARNING";
    public static final String INTRO_LICENSE_SUMMARY = "INTRO_LICENSE_SUMMARY";
    public static final String ROADMAP_TITLE = "ROADMAP_TITLE";
    public static final String ROADMAP_UNAVAILABLE = "ROADMAP_UNAVAILABLE";
    public static final String UI_CREDITS = "UI_CREDITS";
    public static final String UI_DISCORD = "UI_DISCORD";
    public static final String UI_DISCORD_TT = "UI_DISCORD_TT";
    public static final String UI_INSTAGRAM = "UI_INSTAGRAM";
    public static final String UI_INSTAGRAM_TT = "UI_INSTAGRAM_TT";
    public static final String UI_FEEDBACK = "UI_FEEDBACK";
    public static final String UI_SOCIAL_COMING_SOON = "UI_SOCIAL_COMING_SOON";
    public static final String UI_SOCIAL_COMING_SOON_FMT = "UI_SOCIAL_COMING_SOON_FMT";
    public static final String UI_FEEDBACK_TT = "UI_FEEDBACK_TT";
    public static final String CREDITS_TITLE = "CREDITS_TITLE";
    public static final String CREDITS_UNAVAILABLE = "CREDITS_UNAVAILABLE";
    public static final String UI_LICENSE = "UI_LICENSE";
    public static final String LICENSE_TITLE = "LICENSE_TITLE";
    public static final String LICENSE_UNAVAILABLE = "LICENSE_UNAVAILABLE";
    public static final String VERSION_UNAVAILABLE = "VERSION_UNAVAILABLE";
    public static final String UI_AUDIT = "UI_AUDIT";
    public static final String AUDIT_TITLE = "AUDIT_TITLE";
    public static final String AUDIT_UNAVAILABLE = "AUDIT_UNAVAILABLE";
    public static final String UI_ERROR = "UI_ERROR";
    public static final String UI_NEXT = "UI_NEXT";
    public static final String UI_FINISH = "UI_FINISH";
    
    public static final String UI_CONFIRM_EXIT_TITLE = "UI_CONFIRM_EXIT_TITLE";
    public static final String UI_CONFIRM_EXIT_MSG = "UI_CONFIRM_EXIT_MSG";

    public static final String PANEL_ALERTS = "PANEL_ALERTS";
    public static final String PANEL_NO_ALERTS = "PANEL_NO_ALERTS";
    public static final String PANEL_MUSIC = "PANEL_MUSIC";
    public static final String PANEL_MINIMAP = "PANEL_MINIMAP";
    public static final String PANEL_NO_MUSIC = "PANEL_NO_MUSIC";
    public static final String MUSIC_PLAY_TT = "MUSIC_PLAY_TT";
    public static final String MUSIC_PAUSE_TT = "MUSIC_PAUSE_TT";
    public static final String MUSIC_PREV_TT = "MUSIC_PREV_TT";
    public static final String MUSIC_NEXT_TT = "MUSIC_NEXT_TT";
    public static final String MUSIC_SHUFFLE_TT = "MUSIC_SHUFFLE_TT";
    public static final String MUSIC_MUTE_TT = "MUSIC_MUTE_TT";
    public static final String MUSIC_UNMUTE_TT = "MUSIC_UNMUTE_TT";
    public static final String PANEL_TIME = "PANEL_TIME";
    public static final String PANEL_WORLD = "PANEL_WORLD";
    public static final String PANEL_COLONY = "PANEL_COLONY";
    public static final String PANEL_RESOURCES = "PANEL_RESOURCES";
    public static final String PANEL_ANTS = "PANEL_ANTS";
    public static final String PANEL_POPULATION = "PANEL_POPULATION";
    public static final String PANEL_STATS = "PANEL_STATS";
    public static final String PANEL_COLONY_STATS = "PANEL_COLONY_STATS";
    public static final String PANEL_NO_COLONY = "PANEL_NO_COLONY";
    public static final String PANEL_TRADE = "PANEL_TRADE";

    public static final String MENU_WORLD_MAP = "MENU_WORLD_MAP";
    public static final String MENU_STATS = "MENU_STATS";
    public static final String MENU_ROLES = "MENU_ROLES";
    public static final String MENU_HATCH_RATES = "MENU_HATCH_RATES";
    public static final String MENU_RESEARCH = "MENU_RESEARCH";
    public static final String MENU_BUILD = "MENU_BUILD";
    public static final String MENU_ASSIMILATION = "MENU_ASSIMILATION";
    public static final String MENU_SYNERGY = "MENU_SYNERGY";
    public static final String MENU_ABILITIES = "MENU_ABILITIES";
    public static final String MENU_DYNASTY = "MENU_DYNASTY";
    public static final String MENU_TRADE = "MENU_TRADE";
    public static final String MENU_DIPLOMACY = "MENU_DIPLOMACY";
    public static final String MENU_GROUP_COLONY = "MENU_GROUP_COLONY";
    public static final String MENU_GROUP_DYNASTY = "MENU_GROUP_DYNASTY";
    public static final String MENU_WARS = "MENU_WARS";
    public static final String MENU_TOGGLE_VIEW = "MENU_TOGGLE_VIEW";

    public static final String COLONY_RANK = "COLONY_RANK";
    public static final String COLONY_TOTAL_RESOURCES = "COLONY_TOTAL_RESOURCES";
    public static final String COLONY_TOTAL_ANTS = "COLONY_TOTAL_ANTS";
    public static final String COLONY_QUEENS = "COLONY_QUEENS";
    public static final String COLONY_CONSUMPTION = "COLONY_CONSUMPTION";
    public static final String COLONY_MAX_FOOD_PROD = "COLONY_MAX_FOOD_PROD";
    public static final String COLONY_NET_FOOD = "COLONY_NET_FOOD";
    public static final String COLONY_LAYING_RATE = "COLONY_LAYING_RATE";
    public static final String COLONY_NURSE_COVERAGE = "COLONY_NURSE_COVERAGE";
    public static final String COLONY_GRAVE_CLEANING = "COLONY_GRAVE_CLEANING";
    public static final String COLONY_PET_INSECTS = "COLONY_PET_INSECTS";
    public static final String COLONY_PARASITIC_MITES = "COLONY_PARASITIC_MITES";
    public static final String COLONY_PARASITE_ANTS = "COLONY_PARASITE_ANTS";
    public static final String COLONY_POLICING = "COLONY_POLICING";
    public static final String COLONY_DETECTION_RATE = "COLONY_DETECTION_RATE";
    public static final String COLONY_RESEARCH = "COLONY_RESEARCH";
    public static final String COLONY_RESEARCH_RATE = "COLONY_RESEARCH_RATE";
    public static final String COLONY_JUVENILE_ANTS = "COLONY_JUVENILE_ANTS";
    public static final String COLONY_ADULT_ANTS = "COLONY_ADULT_ANTS";
    public static final String COLONY_MILITARY_POWER = "COLONY_MILITARY_POWER";
    public static final String COLONY_MILITARY_POWER_AT_WAR = "COLONY_MILITARY_POWER_AT_WAR";
    
    public static final String TOOLTIP_PET_INSECTS = "TOOLTIP_PET_INSECTS";
    public static final String TOOLTIP_PARASITIC_MITES = "TOOLTIP_PARASITIC_MITES";
    public static final String TOOLTIP_PARASITE_ANTS = "TOOLTIP_PARASITE_ANTS";
    public static final String TOOLTIP_POLICING = "TOOLTIP_POLICING";
    public static final String TOOLTIP_RESEARCH_POINTS = "TOOLTIP_RESEARCH_POINTS";
    public static final String TOOLTIP_RESOURCE_SOURCE_FMT = "TOOLTIP_RESOURCE_SOURCE_FMT";

    public static final String DIALOG_UPGRADES_TITLE = "DIALOG_UPGRADES_TITLE";
    public static final String TAB_RESEARCH = "TAB_RESEARCH";
    public static final String TAB_CONSTRUCTION = "TAB_CONSTRUCTION";
    public static final String TAB_ASSIMILATIONS = "TAB_ASSIMILATIONS";
    public static final String TAB_SYNERGIES = "TAB_SYNERGIES";
    public static final String UPGRADE_RESEARCH_AVAILABLE = "UPGRADE_RESEARCH_AVAILABLE";
    public static final String UPGRADE_NO_RESEARCH = "UPGRADE_NO_RESEARCH";
    public static final String UPGRADE_COST_RP = "UPGRADE_COST_RP";
    public static final String UPGRADE_NOT_ENOUGH_RP = "UPGRADE_NOT_ENOUGH_RP";
    public static final String UPGRADE_CLICK_FOR_DETAILS = "UPGRADE_CLICK_FOR_DETAILS";
    public static final String UPGRADE_REQUIRES_FMT = "UPGRADE_REQUIRES_FMT";
    public static final String UPGRADE_REQUIRES_LIST_SEPARATOR = "UPGRADE_REQUIRES_LIST_SEPARATOR";
    public static final String UPGRADE_REQUIRES_TIER_ANTS_FMT = "UPGRADE_REQUIRES_TIER_ANTS_FMT";
    public static final String UPGRADE_REQUIRES_ASSIMILATION_FMT = "UPGRADE_REQUIRES_ASSIMILATION_FMT";
    public static final String UPGRADE_REQUIRES_SYNERGY_FMT = "UPGRADE_REQUIRES_SYNERGY_FMT";
    public static final String BUILD_NO_CONSTRUCTIONS = "BUILD_NO_CONSTRUCTIONS";
    public static final String BUILD_UNDER_CONSTRUCTION = "BUILD_UNDER_CONSTRUCTION";
    public static final String BUILD_PROGRESS_HOURS = "BUILD_PROGRESS_HOURS";
    public static final String BUILD_STATUS_BUILDERS = "BUILD_STATUS_BUILDERS";
    public static final String BUILD_STATUS_CRANES = "BUILD_STATUS_CRANES";
    public static final String BUILD_STATUS_SPEED = "BUILD_STATUS_SPEED";
    public static final String BUILD_REQUIREMENT_ERROR = "BUILD_REQUIREMENT_ERROR";
    public static final String BUILD_MATERIAL_UNLOCK_ERROR = "BUILD_MATERIAL_UNLOCK_ERROR";
    public static final String BUILD_RESOURCES_ERROR = "BUILD_RESOURCES_ERROR";
    public static final String BUILD_COST_FORMAT = "BUILD_COST_FORMAT";
    public static final String ASSIMILATION_CURRENT = "ASSIMILATION_CURRENT";
    public static final String ASSIMILATION_NONE = "ASSIMILATION_NONE";
    public static final String ASSIMILATION_NO_GENOMES = "ASSIMILATION_NO_GENOMES";
    public static final String ASSIMILATION_NO_PENDING_GENOMES = "ASSIMILATION_NO_PENDING_GENOMES";
    public static final String ASSIMILATION_TARGET = "ASSIMILATION_TARGET";
    public static final String ASSIMILATION_ACTIVE = "ASSIMILATION_ACTIVE";
    public static final String ASSIMILATION_PROGRESS = "ASSIMILATION_PROGRESS";
    public static final String ASSIMILATION_INFO = "ASSIMILATION_INFO";
    public static final String ASSIMILATION_RP_PAUSE_NOTE = "ASSIMILATION_RP_PAUSE_NOTE";
    public static final String SYNERGY_COMING_SOON = "SYNERGY_COMING_SOON";
    public static final String SYNERGY_REQUIREMENTS_FMT = "SYNERGY_REQUIREMENTS_FMT";
    public static final String SYNERGY_NONE_IN_PROGRESS = "SYNERGY_NONE_IN_PROGRESS";
    public static final String SYNERGY_STATUS_ACTIVE = "SYNERGY_STATUS_ACTIVE";
    public static final String SYNERGY_STATUS_PARTIAL = "SYNERGY_STATUS_PARTIAL";
    public static final String SYNERGY_REQUIREMENT_SEPARATOR = "SYNERGY_REQUIREMENT_SEPARATOR";
    public static final String SYNERGY_REQUIREMENT_MET_FMT = "SYNERGY_REQUIREMENT_MET_FMT";
    public static final String SYNERGY_REQUIREMENT_MISSING_FMT = "SYNERGY_REQUIREMENT_MISSING_FMT";
    public static final String SYNERGY_SUPER_VENOM = "SYNERGY_SUPER_VENOM";
    public static final String SYNERGY_SUPER_VENOM_FLAVOR = "SYNERGY_SUPER_VENOM_FLAVOR";
    public static final String SYNERGY_SUPER_VENOM_DESC = "SYNERGY_SUPER_VENOM_DESC";
    public static final String SYNERGY_ACID_ARTILLERY = "SYNERGY_ACID_ARTILLERY";
    public static final String SYNERGY_ACID_ARTILLERY_FLAVOR = "SYNERGY_ACID_ARTILLERY_FLAVOR";
    public static final String SYNERGY_ACID_ARTILLERY_DESC = "SYNERGY_ACID_ARTILLERY_DESC";
    public static final String SYNERGY_WEB_BUILDING = "SYNERGY_WEB_BUILDING";
    public static final String SYNERGY_WEB_BUILDING_FLAVOR = "SYNERGY_WEB_BUILDING_FLAVOR";
    public static final String SYNERGY_WEB_BUILDING_DESC = "SYNERGY_WEB_BUILDING_DESC";
    public static final String SYNERGY_CORROSIVE_BOMBS = "SYNERGY_CORROSIVE_BOMBS";
    public static final String SYNERGY_CORROSIVE_BOMBS_FLAVOR = "SYNERGY_CORROSIVE_BOMBS_FLAVOR";
    public static final String SYNERGY_CORROSIVE_BOMBS_DESC = "SYNERGY_CORROSIVE_BOMBS_DESC";
    public static final String SYNERGY_AIR_BOMBER = "SYNERGY_AIR_BOMBER";
    public static final String SYNERGY_AIR_BOMBER_DESC = "SYNERGY_AIR_BOMBER_DESC";
    public static final String TRIGGER_PROGRESS_NONE = "TRIGGER_PROGRESS_NONE";
    public static final String TRIGGER_PROGRESS_SHOW_COMPLETED = "TRIGGER_PROGRESS_SHOW_COMPLETED";
    public static final String TRIGGER_PROGRESS_STATUS_UNLOCKED = "TRIGGER_PROGRESS_STATUS_UNLOCKED";
    public static final String TRIGGER_PROGRESS_STATUS_PARTIAL = "TRIGGER_PROGRESS_STATUS_PARTIAL";
    public static final String TRIGGER_PROGRESS_METRIC_FMT = "TRIGGER_PROGRESS_METRIC_FMT";
    public static final String TRIGGER_PROGRESS_METRIC_MONTHS = "TRIGGER_PROGRESS_METRIC_MONTHS";
    public static final String TRIGGER_PROGRESS_METRIC_CORPSES = "TRIGGER_PROGRESS_METRIC_CORPSES";
    public static final String TRIGGER_PROGRESS_METRIC_RP = "TRIGGER_PROGRESS_METRIC_RP";
    public static final String TRIGGER_PROGRESS_METRIC_POPULATION = "TRIGGER_PROGRESS_METRIC_POPULATION";
    public static final String TRIGGER_PROGRESS_METRIC_COLONIES = "TRIGGER_PROGRESS_METRIC_COLONIES";
    public static final String TRIGGER_PROGRESS_METRIC_NUPTIALS = "TRIGGER_PROGRESS_METRIC_NUPTIALS";
    public static final String TRIGGER_PROGRESS_METRIC_TRADES = "TRIGGER_PROGRESS_METRIC_TRADES";
    public static final String TRIGGER_PROGRESS_METRIC_TUNNELS = "TRIGGER_PROGRESS_METRIC_TUNNELS";
    public static final String TRIGGER_PROGRESS_METRIC_DIPLOMATS = "TRIGGER_PROGRESS_METRIC_DIPLOMATS";
    public static final String TRIGGER_PROGRESS_METRIC_ABSORBED = "TRIGGER_PROGRESS_METRIC_ABSORBED";
    public static final String TRIGGER_PROGRESS_METRIC_WARS = "TRIGGER_PROGRESS_METRIC_WARS";
    public static final String TRIGGER_PROGRESS_METRIC_RANK = "TRIGGER_PROGRESS_METRIC_RANK";
    public static final String TRIGGER_PROGRESS_METRIC_PLANTS = "TRIGGER_PROGRESS_METRIC_PLANTS";
    public static final String TRIGGER_PROGRESS_METRIC_TIER3_BUILDINGS = "TRIGGER_PROGRESS_METRIC_TIER3_BUILDINGS";
    public static final String TRIGGER_PROGRESS_METRIC_RESOURCES = "TRIGGER_PROGRESS_METRIC_RESOURCES";
    public static final String TRIGGER_PROGRESS_METRIC_HEXES = "TRIGGER_PROGRESS_METRIC_HEXES";
    public static final String TRIGGER_PROGRESS_HINT_RESEARCHER = "TRIGGER_PROGRESS_HINT_RESEARCHER";
    public static final String TRIGGER_PROGRESS_HINT_GRAVER = "TRIGGER_PROGRESS_HINT_GRAVER";
    public static final String TRIGGER_PROGRESS_HINT_RESEARCH = "TRIGGER_PROGRESS_HINT_RESEARCH";
    public static final String TRIGGER_PROGRESS_HINT_POLICE = "TRIGGER_PROGRESS_HINT_POLICE";
    public static final String TRIGGER_PROGRESS_HINT_COLONIES = "TRIGGER_PROGRESS_HINT_COLONIES";
    public static final String TRIGGER_PROGRESS_HINT_NUPTIALS = "TRIGGER_PROGRESS_HINT_NUPTIALS";
    public static final String TRIGGER_PROGRESS_HINT_TRADES = "TRIGGER_PROGRESS_HINT_TRADES";
    public static final String TRIGGER_PROGRESS_HINT_TUNNELS = "TRIGGER_PROGRESS_HINT_TUNNELS";
    public static final String TRIGGER_PROGRESS_HINT_DIPLOMATS = "TRIGGER_PROGRESS_HINT_DIPLOMATS";
    public static final String TRIGGER_PROGRESS_HINT_ABSORBED = "TRIGGER_PROGRESS_HINT_ABSORBED";
    public static final String TRIGGER_PROGRESS_HINT_COMMANDER = "TRIGGER_PROGRESS_HINT_COMMANDER";
    public static final String TRIGGER_PROGRESS_HINT_RANK = "TRIGGER_PROGRESS_HINT_RANK";
    public static final String TRIGGER_PROGRESS_HINT_SCOUT = "TRIGGER_PROGRESS_HINT_SCOUT";
    public static final String TRIGGER_PROGRESS_HINT_MINER = "TRIGGER_PROGRESS_HINT_MINER";
    public static final String TRIGGER_PROGRESS_HINT_PARASITIC_MITE = "TRIGGER_PROGRESS_HINT_PARASITIC_MITE";
    public static final String TRIGGER_PROGRESS_HINT_EXPLORER = "TRIGGER_PROGRESS_HINT_EXPLORER";

    public static final String DIALOG_HATCH_RATES_TITLE = "DIALOG_HATCH_RATES_TITLE";
    public static final String HATCH_DESC = "HATCH_DESC";
    public static final String HATCH_TOTAL = "HATCH_TOTAL";
    public static final String HATCH_WARNING_TOTAL = "HATCH_WARNING_TOTAL";
    public static final String HATCH_TOTAL_OK = "HATCH_TOTAL_OK";
    public static final String HATCH_SUBTYPE_HEAD_SECTION = "HATCH_SUBTYPE_HEAD_SECTION";
    public static final String HATCH_SUBTYPE_TORSO_SECTION = "HATCH_SUBTYPE_TORSO_SECTION";
    public static final String HATCH_SUBTYPE_ABDOMEN_SECTION = "HATCH_SUBTYPE_ABDOMEN_SECTION";
    public static final String HATCH_SUBTYPE_ROW_TOTAL = "HATCH_SUBTYPE_ROW_TOTAL";
    public static final String SUBTYPE_FOOD_COST_PER_TRAIT = "SUBTYPE_FOOD_COST_PER_TRAIT";

    public static final String SUBTYPE_NOTHING = "SUBTYPE_NOTHING";
    public static final String SUBTYPE_NOTHING_DESC = "SUBTYPE_NOTHING_DESC";
    public static final String SUBTYPE_HEAD_TRAPJAW = "SUBTYPE_HEAD_TRAPJAW";
    public static final String SUBTYPE_HEAD_DOORHEAD = "SUBTYPE_HEAD_DOORHEAD";
    public static final String SUBTYPE_HEAD_FARSIGHT = "SUBTYPE_HEAD_FARSIGHT";
    public static final String SUBTYPE_HEAD_FARSIGHT_DESC = "SUBTYPE_HEAD_FARSIGHT_DESC";
    public static final String SUBTYPE_HEAD_LEAFCUTTER = "SUBTYPE_HEAD_LEAFCUTTER";
    public static final String SUBTYPE_HEAD_LEAFCUTTER_DESC = "SUBTYPE_HEAD_LEAFCUTTER_DESC";
    public static final String SUBTYPE_ABDOMEN_STINGER = "SUBTYPE_ABDOMEN_STINGER";
    public static final String SUBTYPE_ABDOMEN_HONEYPOT = "SUBTYPE_ABDOMEN_HONEYPOT";

    public static final String SKILL_BASIC_BITE = "SKILL_BASIC_BITE";
    public static final String SKILL_POWERFUL_BITE = "SKILL_POWERFUL_BITE";
    public static final String SKILL_SHEARING_BITE = "SKILL_SHEARING_BITE";
    public static final String SKILL_SHEARING_BITE_DESC = "SKILL_SHEARING_BITE_DESC";
    public static final String SKILL_STINGING = "SKILL_STINGING";
    public static final String SKILL_SHIELDING = "SKILL_SHIELDING";
    public static final String SKILL_BOOST_REGEN = "SKILL_BOOST_REGEN";
    public static final String SKILL_ACID_SPITTING = "SKILL_ACID_SPITTING";
    public static final String SKILL_ACID_ARTILLERY = "SKILL_ACID_ARTILLERY";
    public static final String SKILL_SELFDESTRUCT = "SKILL_SELFDESTRUCT";
    public static final String SKILL_ACIDIC_SELFDESTRUCT = "SKILL_ACIDIC_SELFDESTRUCT";
    public static final String SKILL_ARTILLERY_LEADER = "SKILL_ARTILLERY_LEADER";
    public static final String SKILL_INFANTRY_LEADER = "SKILL_INFANTRY_LEADER";
    public static final String SKILL_CLOSE_ANT_SUPPORT = "SKILL_CLOSE_ANT_SUPPORT";
    public static final String SKILL_AIR_BOMBING = "SKILL_AIR_BOMBING";
    public static final String SKILL_COCKROACH_BITE = "SKILL_COCKROACH_BITE";
    public static final String SKILL_COCKROACH_SPIN = "SKILL_COCKROACH_SPIN";

    public static final String BATTLE_LINE_INFANTRY = "BATTLE_LINE_INFANTRY";
    public static final String BATTLE_LINE_ARTILLERY = "BATTLE_LINE_ARTILLERY";
    public static final String BATTLE_LINE_AIR_SUPPORT = "BATTLE_LINE_AIR_SUPPORT";

    public static final String DIALOG_ABILITIES_TITLE = "DIALOG_ABILITIES_TITLE";
    public static final String DIALOG_HUNTS_TITLE = "DIALOG_HUNTS_TITLE";
    public static final String DIALOG_HUNT_DISPATCH_TITLE = "DIALOG_HUNT_DISPATCH_TITLE";
    public static final String DIALOG_HUNT_BATTLE_TITLE = "DIALOG_HUNT_BATTLE_TITLE";
    public static final String MENU_HUNTS = "MENU_HUNTS";
    public static final String HUNT_STATUS_PEACE = "HUNT_STATUS_PEACE";
    public static final String HUNT_STATUS_AT_WAR = "HUNT_STATUS_AT_WAR";
    public static final String HUNT_STATUS_NEED_SCOUTS = "HUNT_STATUS_NEED_SCOUTS";
    public static final String HUNT_STATUS_UNAVAILABLE = "HUNT_STATUS_UNAVAILABLE";
    public static final String HUNT_TARGETS_CAPACITY_FMT = "HUNT_TARGETS_CAPACITY_FMT";
    public static final String HUNT_NO_TARGETS = "HUNT_NO_TARGETS";
    public static final String HUNT_ACTIVE_EXPEDITION = "HUNT_ACTIVE_EXPEDITION";
    public static final String HUNT_OPEN_BATTLE = "HUNT_OPEN_BATTLE";
    public static final String HUNT_DISPATCH = "HUNT_DISPATCH";
    public static final String HUNT_SETUP_PARTY = "HUNT_SETUP_PARTY";
    public static final String HUNT_DISPATCH_FAILED = "HUNT_DISPATCH_FAILED";
    public static final String HUNT_PERSONNEL = "HUNT_PERSONNEL";
    public static final String HUNT_DISPATCH_TARGET_FMT = "HUNT_DISPATCH_TARGET_FMT";
    public static final String HUNT_LABEL_TARGET = "HUNT_LABEL_TARGET";
    public static final String HUNT_LABEL_REWARDS = "HUNT_LABEL_REWARDS";
    public static final String HUNT_REWARDS_NONE = "HUNT_REWARDS_NONE";
    public static final String HUNT_TRAVEL_ESTIMATE_FMT = "HUNT_TRAVEL_ESTIMATE_FMT";
    public static final String HUNT_WIN_CHANCE_FMT = "HUNT_WIN_CHANCE_FMT";
    public static final String HUNT_EXPECTED_REWARDS_FMT = "HUNT_EXPECTED_REWARDS_FMT";
    public static final String HUNT_EXPECTED_REWARDS_NONE = "HUNT_EXPECTED_REWARDS_NONE";
    public static final String HUNT_PARTY_LIMIT_FMT = "HUNT_PARTY_LIMIT_FMT";
    public static final String HUNT_EXPEDITION_PHASE_TRAVELING = "HUNT_EXPEDITION_PHASE_TRAVELING";
    public static final String HUNT_EXPEDITION_PHASE_FIGHTING = "HUNT_EXPEDITION_PHASE_FIGHTING";
    public static final String HUNT_EXPEDITION_TRAVEL_REMAINING_FMT = "HUNT_EXPEDITION_TRAVEL_REMAINING_FMT";
    public static final String HUNT_EXPEDITION_COMBAT_DETAIL_FMT = "HUNT_EXPEDITION_COMBAT_DETAIL_FMT";
    public static final String HUNT_EXPEDITION_ONE_ACTIVE = "HUNT_EXPEDITION_ONE_ACTIVE";
    public static final String HUNT_ACTIVE_EXPEDITIONS_FMT = "HUNT_ACTIVE_EXPEDITIONS_FMT";
    public static final String HUNT_PARTY_SIZE = "HUNT_PARTY_SIZE";
    public static final String HUNT_TRAVEL_STATUS_FMT = "HUNT_TRAVEL_STATUS_FMT";
    public static final String HUNT_COMBAT_STATUS_FMT = "HUNT_COMBAT_STATUS_FMT";
    public static final String HUNT_TARGET_ROW_FMT = "HUNT_TARGET_ROW_FMT";
    public static final String HUNT_TARGET_ESCAPES_FMT = "HUNT_TARGET_ESCAPES_FMT";
    public static final String HUNT_BATTLE_UNAVAILABLE = "HUNT_BATTLE_UNAVAILABLE";
    public static final String HUNT_BATTLE_STATUS_FMT = "HUNT_BATTLE_STATUS_FMT";
    public static final String LOG_HUNT_SCOUT_FOUND_FMT = "LOG_HUNT_SCOUT_FOUND_FMT";
    public static final String LOG_HUNT_TARGETS_FULL_FMT = "LOG_HUNT_TARGETS_FULL_FMT";
    public static final String LOG_HUNT_BUG_ESCAPED_FMT = "LOG_HUNT_BUG_ESCAPED_FMT";
    public static final String LOG_HUNT_DISPATCHED_FMT = "LOG_HUNT_DISPATCHED_FMT";
    public static final String LOG_HUNT_COMBAT_STARTED_FMT = "LOG_HUNT_COMBAT_STARTED_FMT";
    public static final String LOG_HUNT_VICTORY_FMT = "LOG_HUNT_VICTORY_FMT";
    public static final String LOG_HUNT_DEFEAT_FMT = "LOG_HUNT_DEFEAT_FMT";
    public static final String ALERT_DETAIL_HUNT = "ALERT_DETAIL_HUNT";
    public static final String ALERT_DETAIL_HUNT_SUCCESS = "ALERT_DETAIL_HUNT_SUCCESS";
    public static final String ALERT_DETAIL_HUNT_FAILURE = "ALERT_DETAIL_HUNT_FAILURE";
    public static final String ALERT_DETAIL_INVASION = "ALERT_DETAIL_INVASION";
    public static final String ALERT_DETAIL_INVASION_SUCCESS = "ALERT_DETAIL_INVASION_SUCCESS";
    public static final String ALERT_DETAIL_INVASION_FAILURE = "ALERT_DETAIL_INVASION_FAILURE";
    public static final String DIALOG_CRITTER_MANAGEMENT_TITLE = "DIALOG_CRITTER_MANAGEMENT_TITLE";
    public static final String MENU_CRITTER_MANAGEMENT = "MENU_CRITTER_MANAGEMENT";
    public static final String CRITTER_TAB_HUNTS = "CRITTER_TAB_HUNTS";
    public static final String CRITTER_TAB_INVASIONS = "CRITTER_TAB_INVASIONS";
    public static final String CRITTER_TAB_PETS = "CRITTER_TAB_PETS";
    public static final String CRITTER_TAB_PARASITES = "CRITTER_TAB_PARASITES";
    public static final String CRITTER_TAB_PETS_PLACEHOLDER = "CRITTER_TAB_PETS_PLACEHOLDER";
    public static final String CRITTER_TAB_PARASITES_PLACEHOLDER = "CRITTER_TAB_PARASITES_PLACEHOLDER";
    public static final String CRITTER_PETS_UNAVAILABLE = "CRITTER_PETS_UNAVAILABLE";
    public static final String CRITTER_PARASITES_UNAVAILABLE = "CRITTER_PARASITES_UNAVAILABLE";
    public static final String CRITTER_PETS_EMPTY = "CRITTER_PETS_EMPTY";
    public static final String CRITTER_PETS_LOCKED = "CRITTER_PETS_LOCKED";
    public static final String CRITTER_PETS_COUNT_FMT = "CRITTER_PETS_COUNT_FMT";
    public static final String CRITTER_PETS_POOL_FMT = "CRITTER_PETS_POOL_FMT";
    public static final String CRITTER_PETS_REQUIRES_FMT = "CRITTER_PETS_REQUIRES_FMT";
    public static final String CRITTER_PETS_NOT_NATIVE = "CRITTER_PETS_NOT_NATIVE";
    public static final String CRITTER_NATIVE_BIOME_FMT = "CRITTER_NATIVE_BIOME_FMT";
    public static final String CRITTER_NATIVE_PETS_HERE = "CRITTER_NATIVE_PETS_HERE";
    public static final String CRITTER_NATIVE_PARASITES_HERE = "CRITTER_NATIVE_PARASITES_HERE";
    public static final String CRITTER_REQUIRES_LABEL = "CRITTER_REQUIRES_LABEL";
    public static final String CRITTER_NATIVE_NONE = "CRITTER_NATIVE_NONE";
    public static final String CRITTER_PET_APHID_DETAIL = "CRITTER_PET_APHID_DETAIL";
    public static final String CRITTER_PET_SYMBIOTIC_DETAIL = "CRITTER_PET_SYMBIOTIC_DETAIL";
    public static final String CRITTER_PET_DERMESTID_DETAIL = "CRITTER_PET_DERMESTID_DETAIL";
    public static final String CRITTER_PARASITES_CLEAR = "CRITTER_PARASITES_CLEAR";
    public static final String CRITTER_PARASITES_INTRO = "CRITTER_PARASITES_INTRO";
    public static final String CRITTER_PARASITES_STATUS_FMT = "CRITTER_PARASITES_STATUS_FMT";
    public static final String CRITTER_PARASITE_NATIVE_FMT = "CRITTER_PARASITE_NATIVE_FMT";
    public static final String CRITTER_PARASITE_POLICE_FMT = "CRITTER_PARASITE_POLICE_FMT";
    public static final String INVASION_STATUS_PEACE = "INVASION_STATUS_PEACE";
    public static final String INVASION_STATUS_AT_WAR = "INVASION_STATUS_AT_WAR";
    public static final String INVASION_STATUS_UNAVAILABLE = "INVASION_STATUS_UNAVAILABLE";
    public static final String INVASION_NO_ALERTS = "INVASION_NO_ALERTS";
    public static final String INVASION_SCOPE_COLONY = "INVASION_SCOPE_COLONY";
    public static final String INVASION_SCOPE_DYNASTY = "INVASION_SCOPE_DYNASTY";
    public static final String INVASION_ALERT_ROW_FMT = "INVASION_ALERT_ROW_FMT";
    public static final String INVASION_ALERT_DETAIL_FMT = "INVASION_ALERT_DETAIL_FMT";
    public static final String INVASION_LABEL_THREAT = "INVASION_LABEL_THREAT";
    public static final String INVASION_SETUP_PARTY = "INVASION_SETUP_PARTY";
    public static final String INVASION_DEFEND_AT_TARGET = "INVASION_DEFEND_AT_TARGET";
    public static final String DIALOG_INVASION_DISPATCH_TITLE = "DIALOG_INVASION_DISPATCH_TITLE";
    public static final String INVASION_DISPATCH_TARGET_FMT = "INVASION_DISPATCH_TARGET_FMT";
    public static final String INVASION_PERSONNEL = "INVASION_PERSONNEL";
    public static final String INVASION_DISPATCH = "INVASION_DISPATCH";
    public static final String INVASION_DISPATCH_FAILED = "INVASION_DISPATCH_FAILED";
    public static final String DIALOG_INVASION_BATTLE_TITLE = "DIALOG_INVASION_BATTLE_TITLE";
    public static final String INVASION_BATTLE_UNAVAILABLE = "INVASION_BATTLE_UNAVAILABLE";
    public static final String INVASION_BATTLE_STATUS_FMT = "INVASION_BATTLE_STATUS_FMT";
    public static final String INVASION_OPEN_BATTLE = "INVASION_OPEN_BATTLE";
    public static final String INVASION_ACTIVE_BATTLES_FMT = "INVASION_ACTIVE_BATTLES_FMT";
    public static final String INVASION_EXPEDITION_PHASE_FIGHTING = "INVASION_EXPEDITION_PHASE_FIGHTING";
    public static final String INVASION_EXPEDITION_COMBAT_DETAIL_FMT = "INVASION_EXPEDITION_COMBAT_DETAIL_FMT";
    public static final String LOG_INVASION_COMBAT_STARTED_FMT = "LOG_INVASION_COMBAT_STARTED_FMT";
    public static final String INVASION_DEADLINE_FMT = "INVASION_DEADLINE_FMT";
    public static final String INVASION_PARTY_SIZE_FMT = "INVASION_PARTY_SIZE_FMT";
    public static final String LOG_INVASION_ALERT_FMT = "LOG_INVASION_ALERT_FMT";
    public static final String LOG_INVASION_RAID_FMT = "LOG_INVASION_RAID_FMT";
    public static final String LOG_INVASION_RAID_DAMAGE_FMT = "LOG_INVASION_RAID_DAMAGE_FMT";
    public static final String LOG_INVASION_DEFENDED_FMT = "LOG_INVASION_DEFENDED_FMT";
    public static final String LOG_INVASION_DEFENSE_LOST_FMT = "LOG_INVASION_DEFENSE_LOST_FMT";
    public static final String ROLE_UNASSIGNED_PCT_FMT = "ROLE_UNASSIGNED_PCT_FMT";
    public static final String ROLE_UNASSIGNED_LOW_TT = "ROLE_UNASSIGNED_LOW_TT";
    public static final String ABILITY_RP_LABEL = "ABILITY_RP_LABEL";
    public static final String ABILITY_NO_ABILITIES = "ABILITY_NO_ABILITIES";
    public static final String ABILITY_FORCED_FLIGHT = "ABILITY_FORCED_FLIGHT";
    public static final String ABILITY_FORCED_FLIGHT_DESC = "ABILITY_FORCED_FLIGHT_DESC";
    public static final String ABILITY_MASS_FLIGHT = "ABILITY_MASS_FLIGHT";
    public static final String ABILITY_MASS_FLIGHT_DESC = "ABILITY_MASS_FLIGHT_DESC";
    public static final String ABILITY_ERROR_NOT_ENOUGH_RP = "ABILITY_ERROR_NOT_ENOUGH_RP";
    public static final String ABILITY_ERROR_NO_DRONES = "ABILITY_ERROR_NO_DRONES";
    public static final String ABILITY_ERROR_NO_BREEDERS = "ABILITY_ERROR_NO_BREEDERS";
    public static final String ABILITY_ERROR_LOCATE_COLONY = "ABILITY_ERROR_LOCATE_COLONY";
    public static final String ABILITY_ERROR_ALREADY_ACTIVE = "ABILITY_ERROR_ALREADY_ACTIVE";
    public static final String ABILITY_ERROR_NOT_ENOUGH_RESOURCE = "ABILITY_ERROR_NOT_ENOUGH_RESOURCE";
    public static final String ABILITY_COST_RESOURCE_FMT = "ABILITY_COST_RESOURCE_FMT";
    public static final String ABILITY_PHEROMONE_STORM = "ABILITY_PHEROMONE_STORM";
    public static final String ABILITY_PHEROMONE_STORM_FLAVOR = "ABILITY_PHEROMONE_STORM_FLAVOR";
    public static final String ABILITY_PHEROMONE_STORM_DESC = "ABILITY_PHEROMONE_STORM_DESC";
    public static final String ABILITY_CREATINE_DIET = "ABILITY_CREATINE_DIET";
    public static final String ABILITY_CREATINE_DIET_FLAVOR = "ABILITY_CREATINE_DIET_FLAVOR";
    public static final String ABILITY_CREATINE_DIET_DESC = "ABILITY_CREATINE_DIET_DESC";
    public static final String ABILITY_JUMPING = "ABILITY_JUMPING";
    public static final String ABILITY_JUMPING_FLAVOR = "ABILITY_JUMPING_FLAVOR";
    public static final String ABILITY_JUMPING_DESC = "ABILITY_JUMPING_DESC";
    public static final String ABILITY_SWARMING = "ABILITY_SWARMING";
    public static final String ABILITY_SWARMING_FLAVOR = "ABILITY_SWARMING_FLAVOR";
    public static final String ABILITY_SWARMING_DESC = "ABILITY_SWARMING_DESC";
    public static final String ABILITY_HUNTS = "ABILITY_HUNTS";
    public static final String ABILITY_HUNTS_FLAVOR = "ABILITY_HUNTS_FLAVOR";
    public static final String ABILITY_HUNTS_DESC = "ABILITY_HUNTS_DESC";
    public static final String STAT_RAFTING_1 = "STAT_RAFTING_1";
    public static final String STAT_RAFTING_1_FLAVOR = "STAT_RAFTING_1_FLAVOR";
    public static final String STAT_RAFTING_1_DESC = "STAT_RAFTING_1_DESC";
    public static final String STAT_RAFTING_2 = "STAT_RAFTING_2";
    public static final String STAT_RAFTING_2_FLAVOR = "STAT_RAFTING_2_FLAVOR";
    public static final String STAT_RAFTING_2_DESC = "STAT_RAFTING_2_DESC";

    public static final String DIALOG_STATS_TITLE = "DIALOG_STATS_TITLE";
    public static final String STATS_DYNASTY_MODE = "STATS_DYNASTY_MODE";
    public static final String STATS_TAB_GENERAL = "STATS_TAB_GENERAL";
    public static final String STATS_TAB_DYNASTY = "STATS_TAB_DYNASTY";
    public static final String STATS_TAB_ECONOMY = "STATS_TAB_ECONOMY";
    public static final String STATS_TAB_POPULATION = "STATS_TAB_POPULATION";
    public static final String STATS_TAB_LOCAL_HEX = "STATS_TAB_LOCAL_HEX";
    public static final String STATS_TAB_RATES = "STATS_TAB_RATES";
    public static final String STATS_TAB_INSECTS = "STATS_TAB_INSECTS";
    public static final String STATS_TAB_UNIT_STATS = "STATS_TAB_UNIT_STATS";
    public static final String STATS_TAB_MORTALITY = "STATS_TAB_MORTALITY";
    public static final String STATS_TAB_WORLD_HISTORY = "STATS_TAB_WORLD_HISTORY";
    public static final String STAT_BIRTH_RATE = "STAT_BIRTH_RATE";
    public static final String HISTORY_FILTER_ALL = "HISTORY_FILTER_ALL";
    public static final String HISTORY_FILTER_OWN_ONLY = "HISTORY_FILTER_OWN_ONLY";
    public static final String HISTORY_FILTER_COLONY = "HISTORY_FILTER_COLONY";
    public static final String HISTORY_FILTER_DYNASTY = "HISTORY_FILTER_DYNASTY";
    public static final String HISTORY_FILTER_WAR = "HISTORY_FILTER_WAR";
    public static final String HISTORY_FILTER_BATTLE = "HISTORY_FILTER_BATTLE";
    public static final String HISTORY_FILTER_REBELLION = "HISTORY_FILTER_REBELLION";
    public static final String HISTORY_FILTER_NUPTIAL = "HISTORY_FILTER_NUPTIAL";
    public static final String HISTORY_FILTER_ASSIMILATION = "HISTORY_FILTER_ASSIMILATION";
    public static final String HISTORY_COL_DATE = "HISTORY_COL_DATE";
    public static final String HISTORY_COL_CATEGORY = "HISTORY_COL_CATEGORY";
    public static final String HISTORY_COL_EVENT = "HISTORY_COL_EVENT";
    public static final String HISTORY_EMPTY = "HISTORY_EMPTY";
    public static final String HISTORY_UNKNOWN_DYNASTY_FMT = "HISTORY_UNKNOWN_DYNASTY_FMT";
    public static final String HISTORY_UNKNOWN_COLONY_FMT = "HISTORY_UNKNOWN_COLONY_FMT";
    public static final String HISTORY_UNKNOWN_ASSIMILATION_FMT = "HISTORY_UNKNOWN_ASSIMILATION_FMT";
    public static final String HISTORY_COLONY_FOUNDED_FMT = "HISTORY_COLONY_FOUNDED_FMT";
    public static final String HISTORY_COLONY_DIED_FMT = "HISTORY_COLONY_DIED_FMT";
    public static final String HISTORY_DYNASTY_FORMED_FMT = "HISTORY_DYNASTY_FORMED_FMT";
    public static final String HISTORY_DYNASTY_DIED_FMT = "HISTORY_DYNASTY_DIED_FMT";
    public static final String HISTORY_DYNASTY_ABSORBED_FMT = "HISTORY_DYNASTY_ABSORBED_FMT";
    public static final String HISTORY_DYNASTY_RANK_UP_FMT = "HISTORY_DYNASTY_RANK_UP_FMT";
    public static final String HISTORY_CAPITAL_MOVED_FMT = "HISTORY_CAPITAL_MOVED_FMT";
    public static final String HISTORY_WAR_STARTED_FMT = "HISTORY_WAR_STARTED_FMT";
    public static final String HISTORY_WAR_ENDED_FMT = "HISTORY_WAR_ENDED_FMT";
    public static final String HISTORY_BATTLE_FMT = "HISTORY_BATTLE_FMT";
    public static final String HISTORY_BATTLE_CAPTURE_FMT = "HISTORY_BATTLE_CAPTURE_FMT";
    public static final String HISTORY_REBELLION_FORMED_FMT = "HISTORY_REBELLION_FORMED_FMT";
    public static final String HISTORY_REBELLION_FIGHT_FMT = "HISTORY_REBELLION_FIGHT_FMT";
    public static final String HISTORY_REBELLION_INDEPENDENCE_FMT = "HISTORY_REBELLION_INDEPENDENCE_FMT";
    public static final String HISTORY_NUPTIAL_FLIGHT_FMT = "HISTORY_NUPTIAL_FLIGHT_FMT";
    public static final String HISTORY_ASSIMILATION_COMPLETED_FMT = "HISTORY_ASSIMILATION_COMPLETED_FMT";
    public static final String HISTORY_CAUSE_NO_QUEEN = "HISTORY_CAUSE_NO_QUEEN";
    public static final String HISTORY_CAUSE_ZERO_ANTS = "HISTORY_CAUSE_ZERO_ANTS";
    public static final String HISTORY_CAUSE_ALL_COLONIES_DEAD = "HISTORY_CAUSE_ALL_COLONIES_DEAD";
    public static final String HISTORY_CAUSE_EXTINCT = "HISTORY_CAUSE_EXTINCT";
    public static final String HISTORY_CAUSE_EXTINCT_DEHYDRATION = "HISTORY_CAUSE_EXTINCT_DEHYDRATION";
    public static final String HISTORY_CAUSE_EXTINCT_EXHAUSTION = "HISTORY_CAUSE_EXTINCT_EXHAUSTION";
    public static final String COL_CATEGORY = "COL_CATEGORY";
    public static final String COL_PROPERTY = "COL_PROPERTY";
    public static final String COL_VALUE = "COL_VALUE";
    public static final String COL_SCOPE = "COL_SCOPE";
    public static final String COL_METRIC = "COL_METRIC";
    public static final String COL_RESOURCE = "COL_RESOURCE";
    public static final String COL_CURRENT = "COL_CURRENT";
    public static final String COL_CAPACITY = "COL_CAPACITY";
    public static final String COL_SOURCES = "COL_SOURCES";
    public static final String COL_PROD_DAY = "COL_PROD_DAY";
    public static final String COL_CONS_DAY = "COL_CONS_DAY";
    public static final String COL_NET = "COL_NET";
    public static final String COL_TYPE = "COL_TYPE";
    public static final String COL_ROLE = "COL_ROLE";
    public static final String COL_COUNT = "COL_COUNT";
    public static final String COL_ACTIVITY = "COL_ACTIVITY";
    public static final String COL_ASSIGNED = "COL_ASSIGNED";
    public static final String COL_RATE_CAP = "COL_RATE_CAP";
    public static final String COL_COV_OUT = "COL_COV_OUT";
    public static final String COL_STAT = "COL_STAT";
    public static final String COL_BASE_VAL = "COL_BASE_VAL";
    public static final String COL_DESCRIPTION = "COL_DESCRIPTION";
    public static final String COL_CAUSE = "COL_CAUSE";
    public static final String COL_TOTAL = "COL_TOTAL";
    public static final String COL_CARETAKERS = "COL_CARETAKERS";
    public static final String COL_AVG_AGE = "COL_AVG_AGE";
    public static final String STAT_STATUS_NO_HEX = "STAT_STATUS_NO_HEX";
    public static final String STAT_COORDS = "STAT_COORDS";
    public static final String STAT_LOCAL_WEATHER = "STAT_LOCAL_WEATHER";
    public static final String STAT_USING_GLOBAL = "STAT_USING_GLOBAL";
    public static final String STAT_BASE_TEMP = "STAT_BASE_TEMP";
    public static final String STAT_HUMIDITY_LEVEL = "STAT_HUMIDITY_LEVEL";
    public static final String STAT_ABUNDANCES = "STAT_ABUNDANCES";
    public static final String STAT_NEIGHBORS = "STAT_NEIGHBORS";
    public static final String STAT_EDGE_WORLD = "STAT_EDGE_WORLD";
    public static final String STAT_UNKNOWN = "STAT_UNKNOWN";
    public static final String STAT_DYNASTY = "STAT_DYNASTY";
    public static final String STAT_GLOBAL_POP = "STAT_GLOBAL_POP";
    public static final String STAT_GLOBAL_QUEENS = "STAT_GLOBAL_QUEENS";
    public static final String STAT_SPECIES_SCIENTIFIC = "STAT_SPECIES_SCIENTIFIC";
    public static final String STAT_AGE = "STAT_AGE";
    public static final String STAT_DAYS_SUFFIX = "STAT_DAYS_SUFFIX";
    public static final String STAT_AVG_AGE = "STAT_AVG_AGE";
    public static final String STAT_QUEEN_STATUS = "STAT_QUEEN_STATUS";
    public static final String STAT_AUTOMATION = "STAT_AUTOMATION";
    public static final String STAT_AUTO_BUILD = "STAT_AUTO_BUILD";
    public static final String STAT_AUTO_TUNNELS = "STAT_AUTO_TUNNELS";
    public static final String STAT_AUTO_LOGISTICS = "STAT_AUTO_LOGISTICS";
    public static final String DYNASTY_DEFAULT_AUTO_TUNNELS = "DYNASTY_DEFAULT_AUTO_TUNNELS";
    public static final String DYNASTY_DEFAULT_AUTO_TUNNELS_TOOLTIP = "DYNASTY_DEFAULT_AUTO_TUNNELS_TOOLTIP";
    public static final String DYNASTY_DEFAULT_AUTO_LOGISTICS = "DYNASTY_DEFAULT_AUTO_LOGISTICS";
    public static final String DYNASTY_DEFAULT_AUTO_LOGISTICS_TOOLTIP = "DYNASTY_DEFAULT_AUTO_LOGISTICS_TOOLTIP";
    public static final String DYNASTY_AUTO_DIPLOMACY = "DYNASTY_AUTO_DIPLOMACY";
    public static final String DYNASTY_AUTO_DIPLOMACY_TOOLTIP = "DYNASTY_AUTO_DIPLOMACY_TOOLTIP";
    public static final String LOYALTY_MODIFIER_DIPLOMAT_MISSION = "LOYALTY_MODIFIER_DIPLOMAT_MISSION";
    public static final String DIPLO_MODIFIER_DIPLOMAT_MISSION = "DIPLO_MODIFIER_DIPLOMAT_MISSION";
    public static final String STAT_DATE_TIME = "STAT_DATE_TIME";
    public static final String STAT_TIME_DAY = "STAT_TIME_DAY";
    public static final String STAT_MOON_PHASE = "STAT_MOON_PHASE";
    public static final String STAT_ENVIRONMENT = "STAT_ENVIRONMENT";
    public static final String STAT_NO_DYNASTY = "STAT_NO_DYNASTY";
    public static final String STAT_CAPITAL = "STAT_CAPITAL";
    public static final String STAT_TOTAL_COLONIES = "STAT_TOTAL_COLONIES";
    public static final String STAT_NUPTIAL_FLIGHTS = "STAT_NUPTIAL_FLIGHTS";
    public static final String STAT_DEFEATED_SPECIES = "STAT_DEFEATED_SPECIES";
    public static final String STAT_UPGRADES_RES = "STAT_UPGRADES_RES";
    public static final String STAT_ASSIM_COMP = "STAT_ASSIM_COMP";
    public static final String STAT_BUILDINGS_BUILT = "STAT_BUILDINGS_BUILT";
    public static final String STAT_STORED_POINTS = "STAT_STORED_POINTS";
    public static final String STAT_GLOBAL_RATE = "STAT_GLOBAL_RATE";
    public static final String STAT_PTS_DAY_FORMAT = "STAT_PTS_DAY_FORMAT";
    public static final String STAT_MORTALITY = "STAT_MORTALITY";
    public static final String STAT_GLOBAL_DEATHS = "STAT_GLOBAL_DEATHS";
    public static final String STAT_TOTAL_FOOD = "STAT_TOTAL_FOOD";
    public static final String STAT_MOD_FOOD_OVERHEAD = "STAT_MOD_FOOD_OVERHEAD";
    public static final String STAT_ADULTS = "STAT_ADULTS";
    public static final String STAT_JUVENILES = "STAT_JUVENILES";
    public static final String STAT_COLONY_TOTAL = "STAT_COLONY_TOTAL";
    public static final String STAT_DYNASTY_TOTAL = "STAT_DYNASTY_TOTAL";
    public static final String STAT_NO_DEATHS = "STAT_NO_DEATHS";
    public static final String STAT_GENETIC_INTEGRITY = "STAT_GENETIC_INTEGRITY";

    public static final String UNIT_STAT_HEALTH = "UNIT_STAT_HEALTH";
    public static final String UNIT_STAT_HEALTH_DESC = "UNIT_STAT_HEALTH_DESC";
    public static final String UNIT_STAT_DEFENSE = "UNIT_STAT_DEFENSE";
    public static final String UNIT_STAT_DEFENSE_DESC = "UNIT_STAT_DEFENSE_DESC";
    public static final String UNIT_STAT_EVASION = "UNIT_STAT_EVASION";
    public static final String UNIT_STAT_EVASION_DESC = "UNIT_STAT_EVASION_DESC";
    public static final String UNIT_STAT_ATTACK = "UNIT_STAT_ATTACK";
    public static final String UNIT_STAT_ATTACK_DESC = "UNIT_STAT_ATTACK_DESC";
    public static final String UNIT_STAT_SPEED = "UNIT_STAT_SPEED";
    public static final String UNIT_STAT_SPEED_DESC = "UNIT_STAT_SPEED_DESC";
    public static final String UNIT_STAT_REGEN = "UNIT_STAT_REGEN";
    public static final String UNIT_STAT_REGEN_DESC = "UNIT_STAT_REGEN_DESC";
    public static final String UNIT_STAT_TEMP_RES = "UNIT_STAT_TEMP_RES";
    public static final String UNIT_STAT_TEMP_RES_DESC = "UNIT_STAT_TEMP_RES_DESC";
    public static final String UNIT_STAT_CONSUMPTION = "UNIT_STAT_CONSUMPTION";
    public static final String UNIT_STAT_CONSUMPTION_DESC = "UNIT_STAT_CONSUMPTION_DESC";
    public static final String UNIT_STAT_DETECTION = "UNIT_STAT_DETECTION";
    public static final String UNIT_STAT_DETECTION_DESC = "UNIT_STAT_DETECTION_DESC";
    public static final String UNIT_STAT_IMMUNITY = "UNIT_STAT_IMMUNITY";
    public static final String UNIT_STAT_IMMUNITY_DESC = "UNIT_STAT_IMMUNITY_DESC";

    public static final String DIALOG_ROLES_TITLE = "DIALOG_ROLES_TITLE";
    public static final String ROLE_TOTAL_PREFIX = "ROLE_TOTAL_PREFIX";
    public static final String ROLE_ASSIGNED_PREFIX = "ROLE_ASSIGNED_PREFIX";
    public static final String ROLE_UNASSIGNED_PREFIX = "ROLE_UNASSIGNED_PREFIX";
    public static final String ROLE_ERROR_OVER_ASSIGNED = "ROLE_ERROR_OVER_ASSIGNED";
    public static final String ROLE_WAR_ECONOMY_TOGGLE = "ROLE_WAR_ECONOMY_TOGGLE";
    public static final String ROLE_WAR_ECONOMY_TOGGLE_TIP = "ROLE_WAR_ECONOMY_TOGGLE_TIP";
    public static final String ROLE_COPY_PEACE_TO_WAR = "ROLE_COPY_PEACE_TO_WAR";
    public static final String ROLE_AVAILABLE_MODS_PREFIX = "ROLE_AVAILABLE_MODS_PREFIX";
    public static final String ROLE_MOD_ALLOW_TIP = "ROLE_MOD_ALLOW_TIP";
    public static final String COLONY_AT_PEACE = "COLONY_AT_PEACE";
    public static final String COLONY_AT_WAR = "COLONY_AT_WAR";

    public static final String DIALOG_MAP_TITLE = "DIALOG_MAP_TITLE";
    public static final String MAP_HOME_BUTTON = "MAP_HOME_BUTTON";
    public static final String MAP_LEGEND_TITLE = "MAP_LEGEND_TITLE";
    public static final String MAP_CLICK_VIEW_CAPITAL = "MAP_CLICK_VIEW_CAPITAL";
    public static final String MAP_YOU_PLAYER = "MAP_YOU_PLAYER";
    public static final String MAP_POPULATION_FORMAT = "MAP_POPULATION_FORMAT";
    public static final String MAP_TOOLTIP_DYNASTY_CAPITAL = "MAP_TOOLTIP_DYNASTY_CAPITAL";
    public static final String MAP_TOOLTIP_BIOME = "MAP_TOOLTIP_BIOME";
    public static final String MAP_TOOLTIP_COLONY_NAME = "MAP_TOOLTIP_COLONY_NAME";
    public static final String MAP_TOOLTIP_RANK = "MAP_TOOLTIP_RANK";
    public static final String MAP_TOOLTIP_SPECIES = "MAP_TOOLTIP_SPECIES";
    public static final String MAP_TOOLTIP_DYNASTY = "MAP_TOOLTIP_DYNASTY";
    public static final String MAP_TOOLTIP_DYNASTY_RANK = "MAP_TOOLTIP_DYNASTY_RANK";
    public static final String MAP_TOOLTIP_EMPTY = "MAP_TOOLTIP_EMPTY";
    public static final String MAP_TOOLTIP_HEIGHT = "MAP_TOOLTIP_HEIGHT";
    public static final String MAP_DYNASTY_DIPLO_FORMAT = "MAP_DYNASTY_DIPLO_FORMAT";
    public static final String MAP_SORT_BY_POPULATION = "MAP_SORT_BY_POPULATION";
    public static final String MAP_SORT_BY_DIPLOMACY = "MAP_SORT_BY_DIPLOMACY";
    public static final String MAP_SORT_BY_MILITARY = "MAP_SORT_BY_MILITARY";
    public static final String MAP_LEGEND_SHOW = "MAP_LEGEND_SHOW";
    public static final String MAP_LEGEND_HIDE = "MAP_LEGEND_HIDE";
    public static final String MAP_ACTIVE_WARS_TITLE_FMT = "MAP_ACTIVE_WARS_TITLE_FMT";
    public static final String MAP_ACTIVE_WAR_PAIR_FMT = "MAP_ACTIVE_WAR_PAIR_FMT";
    public static final String MAP_ACTIVE_WARS_SHOW = "MAP_ACTIVE_WARS_SHOW";
    public static final String MAP_ACTIVE_WARS_HIDE = "MAP_ACTIVE_WARS_HIDE";
    public static final String MAP_ACTIVE_WAR_OPEN = "MAP_ACTIVE_WAR_OPEN";
    public static final String MAP_LAYERS = "MAP_LAYERS";
    public static final String MAP_LAYERS_TT = "MAP_LAYERS_TT";
    public static final String MAP_LAYER_BORDERS = "MAP_LAYER_BORDERS";
    public static final String MAP_LAYER_RIVERS = "MAP_LAYER_RIVERS";
    public static final String MAP_LAYER_MERIDIAN = "MAP_LAYER_MERIDIAN";
    public static final String MAP_LAYER_EQUATOR = "MAP_LAYER_EQUATOR";
    public static final String MAP_LAYER_BIOME_ICONS = "MAP_LAYER_BIOME_ICONS";
    public static final String MAP_LAYER_COLONY_RANKS = "MAP_LAYER_COLONY_RANKS";
    public static final String MAP_LAYER_TRADES = "MAP_LAYER_TRADES";
    public static final String MAP_LAYER_TUNNELS = "MAP_LAYER_TUNNELS";
    public static final String MAP_LAYER_BATTLES = "MAP_LAYER_BATTLES";
    public static final String MAP_LAYER_GEOGRAPHIC_NAMES = "MAP_LAYER_GEOGRAPHIC_NAMES";
    public static final String MAP_LAYER_GROUP_DYNASTIC = "MAP_LAYER_GROUP_DYNASTIC";
    public static final String MAP_LAYER_GROUP_GEOGRAPHICAL = "MAP_LAYER_GROUP_GEOGRAPHICAL";
    public static final String MAP_LAYER_GROUP_LABELS = "MAP_LAYER_GROUP_LABELS";
    public static final String MAP_LAYER_CAPITALS = "MAP_LAYER_CAPITALS";
    public static final String MAP_LAYER_LABEL_CONTINENTS = "MAP_LAYER_LABEL_CONTINENTS";
    public static final String MAP_LAYER_LABEL_ICE_CAPS = "MAP_LAYER_LABEL_ICE_CAPS";
    public static final String MAP_LAYER_LABEL_ARCHIPELAGOS = "MAP_LAYER_LABEL_ARCHIPELAGOS";
    public static final String MAP_LAYER_LABEL_OCEANS = "MAP_LAYER_LABEL_OCEANS";
    public static final String MAP_LAYER_LABEL_TRENCHES = "MAP_LAYER_LABEL_TRENCHES";
    public static final String MAP_LAYER_LABEL_MOUNTAINS = "MAP_LAYER_LABEL_MOUNTAINS";
    public static final String MAP_LAYER_LABEL_VALLEYS = "MAP_LAYER_LABEL_VALLEYS";
    public static final String MAP_LAYER_LABEL_LAKES = "MAP_LAYER_LABEL_LAKES";
    public static final String MAP_LAYER_LABEL_RIVERS = "MAP_LAYER_LABEL_RIVERS";
    public static final String MAP_LAYER_LABEL_PENINSULAS = "MAP_LAYER_LABEL_PENINSULAS";
    public static final String MAP_LAYER_ALL = "MAP_LAYER_ALL";
    public static final String MAP_LAYER_DAY_NIGHT = "MAP_LAYER_DAY_NIGHT";
    public static final String MAP_LAYER_WEATHER = "MAP_LAYER_WEATHER";
    public static final String MAP_CONQUER_COLONY = "MAP_CONQUER_COLONY";
    public static final String MAP_CONQUER_COLONY_TT = "MAP_CONQUER_COLONY_TT";
    public static final String MAP_CONQUER_COLONY_SELECT_TT = "MAP_CONQUER_COLONY_SELECT_TT";
    public static final String MAP_POSSESS_COLONY = "MAP_POSSESS_COLONY";
    public static final String MAP_POSSESS_COLONY_TT = "MAP_POSSESS_COLONY_TT";
    public static final String MAP_POSSESS_COLONY_SELECT_TT = "MAP_POSSESS_COLONY_SELECT_TT";
    public static final String MAP_POSSESS_COLONY_CONFIRM_TITLE = "MAP_POSSESS_COLONY_CONFIRM_TITLE";
    public static final String MAP_POSSESS_COLONY_CONFIRM_MSG = "MAP_POSSESS_COLONY_CONFIRM_MSG";
    public static final String MAP_DEPOSSESS_COLONY = "MAP_DEPOSSESS_COLONY";
    public static final String MAP_DEPOSSESS_COLONY_TT = "MAP_DEPOSSESS_COLONY_TT";
    public static final String MAP_DEPOSSESS_COLONY_CONFIRM_TITLE = "MAP_DEPOSSESS_COLONY_CONFIRM_TITLE";
    public static final String MAP_DEPOSSESS_COLONY_CONFIRM_MSG = "MAP_DEPOSSESS_COLONY_CONFIRM_MSG";
    public static final String MAP_ZOOM_IN_TT = "MAP_ZOOM_IN_TT";
    public static final String MAP_ZOOM_OUT_TT = "MAP_ZOOM_OUT_TT";

    public static final String DIALOG_WAR_TITLE = "DIALOG_WAR_TITLE";
    public static final String DIALOG_BATTLE_TITLE = "DIALOG_BATTLE_TITLE";
    public static final String TAB_WARS = "TAB_WARS";
    public static final String TAB_WAR_ACTIVE = "TAB_WAR_ACTIVE";
    public static final String TAB_WAR_HISTORY = "TAB_WAR_HISTORY";
    public static final String WAR_NAME_FMT = "WAR_NAME_FMT";
    public static final String WAR_ORDINAL_1 = "WAR_ORDINAL_1";
    public static final String WAR_ORDINAL_2 = "WAR_ORDINAL_2";
    public static final String WAR_ORDINAL_3 = "WAR_ORDINAL_3";
    public static final String WAR_ORDINAL_4 = "WAR_ORDINAL_4";
    public static final String WAR_ORDINAL_5 = "WAR_ORDINAL_5";
    public static final String WAR_ORDINAL_N_FMT = "WAR_ORDINAL_N_FMT";
    public static final String COLONY_NAME_DEFAULT_THEME = "COLONY_NAME_DEFAULT_THEME";
    public static final String COLONY_NAME_ORDINAL_N_FMT = "COLONY_NAME_ORDINAL_N_FMT";
    public static final String WAR_WORLD_MONTH_FMT = "WAR_WORLD_MONTH_FMT";
    public static final String WORLD_DATE_FMT = "WORLD_DATE_FMT";
    public static final String WAR_COL_NAME = "WAR_COL_NAME";
    public static final String WAR_COL_OPPONENT = "WAR_COL_OPPONENT";
    public static final String WAR_COL_DECLARED_BY = "WAR_COL_DECLARED_BY";
    public static final String WAR_COL_STARTED = "WAR_COL_STARTED";
    public static final String WAR_COL_ENDED = "WAR_COL_ENDED";
    public static final String WAR_COL_DURATION = "WAR_COL_DURATION";
    public static final String WAR_COL_STANDING = "WAR_COL_STANDING";
    public static final String WAR_COL_CONCLUSION = "WAR_COL_CONCLUSION";
    public static final String WAR_COL_WINNER = "WAR_COL_WINNER";
    public static final String WAR_EMPTY = "WAR_EMPTY";
    public static final String WAR_ALL_EMPTY = "WAR_ALL_EMPTY";
    public static final String WAR_SHOW_ALL_ACTIVE = "WAR_SHOW_ALL_ACTIVE";
    public static final String WAR_SHOW_ALL_ACTIVE_TIP = "WAR_SHOW_ALL_ACTIVE_TIP";
    public static final String WAR_SHOW_ALL_HISTORIC = "WAR_SHOW_ALL_HISTORIC";
    public static final String WAR_SHOW_ALL_HISTORIC_TIP = "WAR_SHOW_ALL_HISTORIC_TIP";
    public static final String WAR_HISTORY_EMPTY = "WAR_HISTORY_EMPTY";
    public static final String WAR_ALL_HISTORY_EMPTY = "WAR_ALL_HISTORY_EMPTY";
    public static final String WAR_ONGOING = "WAR_ONGOING";
    public static final String WAR_DECLARED_BY_YOU = "WAR_DECLARED_BY_YOU";
    public static final String WAR_STANDING_WINNING = "WAR_STANDING_WINNING";
    public static final String WAR_STANDING_LOSING = "WAR_STANDING_LOSING";
    public static final String WAR_STANDING_EVEN = "WAR_STANDING_EVEN";
    public static final String WAR_STANDING_LEADER_FMT = "WAR_STANDING_LEADER_FMT";
    public static final String WAR_WINNER_YOU = "WAR_WINNER_YOU";
    public static final String WAR_WINNER_NONE = "WAR_WINNER_NONE";
    public static final String WAR_CONCLUSION_UNKNOWN = "WAR_CONCLUSION_UNKNOWN";
    public static final String WAR_CONCLUSION_PEACE_TREATY = "WAR_CONCLUSION_PEACE_TREATY";
    public static final String WAR_CONCLUSION_DEFEAT = "WAR_CONCLUSION_DEFEAT";
    public static final String WAR_CONCLUSION_ABSOLUTE_VICTORY = "WAR_CONCLUSION_ABSOLUTE_VICTORY";
    public static final String WAR_INHERITED_ASSIMILATIONS_FMT = "WAR_INHERITED_ASSIMILATIONS_FMT";
    public static final String WAR_COL_PROGRESS = "WAR_COL_PROGRESS";
    public static final String WAR_PROGRESS_FMT = "WAR_PROGRESS_FMT";
    public static final String WAR_ACTION_FALLBACK = "WAR_ACTION_FALLBACK";
    public static final String WAR_FALLBACK_CONFIRM_FMT = "WAR_FALLBACK_CONFIRM_FMT";
    public static final String WAR_ACTION_WITHDRAW_HEX = "WAR_ACTION_WITHDRAW_HEX";
    public static final String WAR_WITHDRAW_HEX_CONFIRM_FMT = "WAR_WITHDRAW_HEX_CONFIRM_FMT";
    public static final String WAR_STAGE_HEX_BAIT_FMT = "WAR_STAGE_HEX_BAIT_FMT";
    public static final String WAR_STAGE_CAPTURED_FMT = "WAR_STAGE_CAPTURED_FMT";
    public static final String WAR_STAGE_DEFENDER_HELD_FMT = "WAR_STAGE_DEFENDER_HELD_FMT";
    public static final String WAR_STAGE_FORFEITED_FMT = "WAR_STAGE_FORFEITED_FMT";
    public static final String WAR_STAGE_REDEPLOY_FMT = "WAR_STAGE_REDEPLOY_FMT";
    public static final String WAR_STAGE_CLASH_FMT = "WAR_STAGE_CLASH_FMT";
    public static final String WAR_STAGE_WON_TITLE = "WAR_STAGE_WON_TITLE";
    public static final String WAR_STAGE_LOST_TITLE = "WAR_STAGE_LOST_TITLE";
    public static final String WAR_CAPITAL_COLONIZED_CAPTURES_FMT = "WAR_CAPITAL_COLONIZED_CAPTURES_FMT";
    public static final String WAR_QUEEN_FROM_CAPITAL_FMT = "WAR_QUEEN_FROM_CAPITAL_FMT";
    public static final String WAR_ACTION_GO_TO_CAPITAL = "WAR_ACTION_GO_TO_CAPITAL";
    public static final String WAR_ACTION_DIPLOMACY = "WAR_ACTION_DIPLOMACY";
    public static final String WAR_ACTION_WAR_ROLES = "WAR_ACTION_WAR_ROLES";
    public static final String WAR_ACTION_OFFER_PEACE = "WAR_ACTION_OFFER_PEACE";
    public static final String WAR_ACTION_ACCEPT_PEACE = "WAR_ACTION_ACCEPT_PEACE";
    public static final String WAR_ACTION_DECLINE_PEACE = "WAR_ACTION_DECLINE_PEACE";
    public static final String WAR_ACTION_VIEW_BATTLE = "WAR_ACTION_VIEW_BATTLE";
    public static final String BATTLE_NOT_AVAILABLE = "BATTLE_NOT_AVAILABLE";
    public static final String BATTLE_LOCATION_FMT = "BATTLE_LOCATION_FMT";
    public static final String BATTLE_POWER_FMT = "BATTLE_POWER_FMT";
    public static final String BATTLE_FORCES_FMT = "BATTLE_FORCES_FMT";
    public static final String BATTLE_PHASE_CLASH = "BATTLE_PHASE_CLASH";
    public static final String BATTLE_PHASE_RESERVE = "BATTLE_PHASE_RESERVE";
    public static final String BATTLE_PHASE_REDEPLOY = "BATTLE_PHASE_REDEPLOY";
    public static final String BATTLE_REDEPLOY_FMT = "BATTLE_REDEPLOY_FMT";
    public static final String DIALOG_CONVOY_TITLE = "DIALOG_CONVOY_TITLE";
    public static final String CONVOY_ACTION_VIEW = "CONVOY_ACTION_VIEW";
    public static final String CONVOY_ACTION_VIEW_LEG_FMT = "CONVOY_ACTION_VIEW_LEG_FMT";
    public static final String CONVOY_NOT_AVAILABLE = "CONVOY_NOT_AVAILABLE";
    public static final String CONVOY_ROUTE_FMT = "CONVOY_ROUTE_FMT";
    public static final String CONVOY_PROGRESS_FMT = "CONVOY_PROGRESS_FMT";
    public static final String CONVOY_FORCES_FMT = "CONVOY_FORCES_FMT";
    public static final String WAR_OFFER_PEACE_CONFIRM_FMT = "WAR_OFFER_PEACE_CONFIRM_FMT";
    public static final String WAR_ACCEPT_PEACE_CONFIRM_FMT = "WAR_ACCEPT_PEACE_CONFIRM_FMT";
    public static final String WAR_PEACE_OFFERED_TITLE = "WAR_PEACE_OFFERED_TITLE";
    public static final String WAR_PEACE_OFFERED_MSG_FMT = "WAR_PEACE_OFFERED_MSG_FMT";
    public static final String WAR_PEACE_ACCEPTED_TITLE = "WAR_PEACE_ACCEPTED_TITLE";
    public static final String WAR_PEACE_ACCEPTED_MSG_FMT = "WAR_PEACE_ACCEPTED_MSG_FMT";
    public static final String WAR_ERROR_CANNOT_OFFER_PEACE = "WAR_ERROR_CANNOT_OFFER_PEACE";

    public static final String DIALOG_DYNASTY_TITLE = "DIALOG_DYNASTY_TITLE";
    public static final String TAB_OVERVIEW = "TAB_OVERVIEW";
    public static final String TAB_DIPLOMACY = "TAB_DIPLOMACY";
    public static final String TAB_LOGISTICS = "TAB_LOGISTICS";
    public static final String DYNASTY_MANAGE_LOGISTICS = "DYNASTY_MANAGE_LOGISTICS";
    public static final String DYNASTY_DIRECTION = "DYNASTY_DIRECTION";
    public static final String DYNASTY_NEIGHBOR = "DYNASTY_NEIGHBOR";
    public static final String DYNASTY_TUNNEL_STATUS = "DYNASTY_TUNNEL_STATUS";
    public static final String DYNASTY_OUTGOING = "DYNASTY_OUTGOING";
    public static final String DYNASTY_INCOMING = "DYNASTY_INCOMING";
    public static final String DYNASTY_ACTIONS = "DYNASTY_ACTIONS";
    public static final String DYNASTY_TRANSIT_FORMAT = "DYNASTY_TRANSIT_FORMAT";
    public static final String DYNASTY_BUILD_TUNNEL = "DYNASTY_BUILD_TUNNEL";
    public static final String DYNASTY_BUILD_BRIDGE = "DYNASTY_BUILD_BRIDGE";
    public static final String DYNASTY_TUNNEL_SPONSORING = "DYNASTY_TUNNEL_SPONSORING";
    public static final String DYNASTY_BUILT = "DYNASTY_BUILT";
    public static final String DYNASTY_PROGRESS_PERCENT = "DYNASTY_PROGRESS_PERCENT";
    public static final String DYNASTY_ERROR_NO_ENGINEERS = "DYNASTY_ERROR_NO_ENGINEERS";
    public static final String DYNASTY_ERROR_LABOR_REQUIRED = "DYNASTY_ERROR_LABOR_REQUIRED";
    public static final String DYNASTY_ERROR_ASSIGN_BORERS = "DYNASTY_ERROR_ASSIGN_BORERS";
    public static final String DYNASTY_MANAGE_TRADE_TITLE = "DYNASTY_MANAGE_TRADE_TITLE";
    public static final String DYNASTY_MANAGE_TRADE_MSG = "DYNASTY_MANAGE_TRADE_MSG";
    public static final String DYNASTY_MODIFY = "DYNASTY_MODIFY";
    public static final String DYNASTY_CANCEL_ROUTE = "DYNASTY_CANCEL_ROUTE";
    public static final String DYNASTY_ERROR_LOCATE = "DYNASTY_ERROR_LOCATE";
    public static final String DYNASTY_SORT_BY = "DYNASTY_SORT_BY";
    public static final String DYNASTY_DEFAULT_AUTO_BUILD = "DYNASTY_DEFAULT_AUTO_BUILD";
    public static final String DYNASTY_DEFAULT_AUTO_BUILD_TOOLTIP = "DYNASTY_DEFAULT_AUTO_BUILD_TOOLTIP";
    public static final String DYNASTY_DEFAULT_AUTOMATION = "DYNASTY_DEFAULT_AUTOMATION";
    public static final String DYNASTY_DEFAULT_AUTOMATION_TOOLTIP = "DYNASTY_DEFAULT_AUTOMATION_TOOLTIP";
    public static final String DYNASTY_SATELLITE = "DYNASTY_SATELLITE";
    public static final String STAT_LOYALTY = "STAT_LOYALTY";
    public static final String STAT_MILITARY_POWER = "STAT_MILITARY_POWER";
    public static final String STAT_MILITARY_POWER_DESC = "STAT_MILITARY_POWER_DESC";
    public static final String STAT_COMBAT_CAPACITY = "STAT_COMBAT_CAPACITY";
    public static final String STAT_COMBAT_CAPACITY_DESC = "STAT_COMBAT_CAPACITY_DESC";
    public static final String STAT_ACTIVE_MILITARY_POWER = "STAT_ACTIVE_MILITARY_POWER";
    public static final String STAT_ACTIVE_MILITARY_POWER_DESC = "STAT_ACTIVE_MILITARY_POWER_DESC";
    public static final String STAT_RESERVE_MILITARY_POWER = "STAT_RESERVE_MILITARY_POWER";
    public static final String STAT_RESERVE_MILITARY_POWER_DESC = "STAT_RESERVE_MILITARY_POWER_DESC";
    public static final String STAT_ASSIGNED_CARRIERS = "STAT_ASSIGNED_CARRIERS";
    public static final String STAT_ASSIGNED_CARRIERS_DESC = "STAT_ASSIGNED_CARRIERS_DESC";
    public static final String STAT_DAILY_REINFORCEMENT_RATE = "STAT_DAILY_REINFORCEMENT_RATE";
    public static final String STAT_DAILY_REINFORCEMENT_RATE_DESC = "STAT_DAILY_REINFORCEMENT_RATE_DESC";
    public static final String STAT_DAILY_REINFORCEMENT_ALLOWANCE = "STAT_DAILY_REINFORCEMENT_ALLOWANCE";
    public static final String STAT_DAILY_REINFORCEMENT_ALLOWANCE_DESC = "STAT_DAILY_REINFORCEMENT_ALLOWANCE_DESC";
    public static final String DYNASTY_SORT_MILITARY_HIGH = "DYNASTY_SORT_MILITARY_HIGH";
    public static final String DYNASTY_SORT_MILITARY_LOW = "DYNASTY_SORT_MILITARY_LOW";
    public static final String DYNASTY_SORT_REPUTATION_HIGH = "DYNASTY_SORT_REPUTATION_HIGH";
    public static final String DYNASTY_SORT_DISTANCE_NEAR = "DYNASTY_SORT_DISTANCE_NEAR";
    public static final String DYNASTY_SORT_DISTANCE_FAR = "DYNASTY_SORT_DISTANCE_FAR";
    public static final String DYNASTY_SEARCH = "DYNASTY_SEARCH";
    public static final String DYNASTY_SEARCH_TOOLTIP = "DYNASTY_SEARCH_TOOLTIP";
    public static final String COLONY_SEARCH_TOOLTIP = "COLONY_SEARCH_TOOLTIP";
    public static final String MAP_LEGEND_MILITARY = "MAP_LEGEND_MILITARY";
    public static final String MAP_TOOLTIP_MILITARY_POWER = "MAP_TOOLTIP_MILITARY_POWER";
    public static final String MAP_TOOLTIP_DYNASTY_MILITARY_POWER = "MAP_TOOLTIP_DYNASTY_MILITARY_POWER";
    public static final String HELP_EMPIRE_MILITARY_POWER = "HELP_EMPIRE_MILITARY_POWER";
    public static final String HELP_MILITARY_POWER_BODY = "HELP_MILITARY_POWER_BODY";
    public static final String DYNASTY_REPUTATION = "DYNASTY_REPUTATION";
    public static final String DIPLOMATIC_REPUTATION = "DIPLOMATIC_REPUTATION";
    public static final String DYNASTY_REPUTATION_STANCE = "DYNASTY_REPUTATION_STANCE";
    public static final String SCORE_TIER_FORMAT = "SCORE_TIER_FORMAT";
    public static final String DYNASTY_STATUS = "DYNASTY_STATUS";
    public static final String DYNASTY_7_DAYS = "DYNASTY_7_DAYS";
    public static final String DYNASTY_RENAME_TITLE = "DYNASTY_RENAME_TITLE";

    public static final String TRADE_ESTABLISH_TITLE = "TRADE_ESTABLISH_TITLE";
    public static final String TRADE_MODIFY_TITLE = "TRADE_MODIFY_TITLE";
    public static final String TRADE_CAPACITY_FORMAT = "TRADE_CAPACITY_FORMAT";
    public static final String TRADE_SPEED_FORMAT = "TRADE_SPEED_FORMAT";
    public static final String TRADE_TIME_FORMAT = "TRADE_TIME_FORMAT";
    public static final String TRADE_SECURITY_FORMAT = "TRADE_SECURITY_FORMAT";
    public static final String TRADE_ROUTE_PREFIX = "TRADE_ROUTE_PREFIX";
    public static final String TRADE_CARGO_LOAD = "TRADE_CARGO_LOAD";
    public static final String TRADE_CARGO_RETURN = "TRADE_CARGO_RETURN";
    public static final String TRADE_PERSONNEL = "TRADE_PERSONNEL";
    public static final String TRADE_COURIERS = "TRADE_COURIERS";
    public static final String TRADE_TRANSPORTS = "TRADE_TRANSPORTS";
    public static final String TRADE_ESCORTS = "TRADE_ESCORTS";
    public static final String TRADE_FLYERS = "TRADE_FLYERS";
    public static final String TRADE_METHOD = "TRADE_METHOD";
    public static final String TRADE_RECURRENT = "TRADE_RECURRENT";
    public static final String TRADE_SHOW_ALL_CONNECTIONS = "TRADE_SHOW_ALL_CONNECTIONS";
    public static final String TRADE_SHOW_ALL_CONNECTIONS_TIP = "TRADE_SHOW_ALL_CONNECTIONS_TIP";
    public static final String TRADE_ALL_DYNASTY_CONNECTIONS = "TRADE_ALL_DYNASTY_CONNECTIONS";
    public static final String TRADE_BILATERAL = "TRADE_BILATERAL";
    public static final String TRADE_CONFIRM = "TRADE_CONFIRM";
    public static final String TRADE_UPDATE = "TRADE_UPDATE";
    public static final String TRADE_OPTIMIZE = "TRADE_OPTIMIZE";
    public static final String TRADE_MAKE_TWO_WAY = "TRADE_MAKE_TWO_WAY";
    public static final String TRADE_TWO_WAY_REQUIRES_INCOMING = "TRADE_TWO_WAY_REQUIRES_INCOMING";
    public static final String TRADE_OPTIMIZE_REQUIRES_INCOMING = "TRADE_OPTIMIZE_REQUIRES_INCOMING";
    public static final String TRADE_ERROR_OVER_CAP = "TRADE_ERROR_OVER_CAP";
    public static final String TRADE_ERROR_NO_ANTS = "TRADE_ERROR_NO_ANTS";
    public static final String TRADE_ERROR_NO_LOAD = "TRADE_ERROR_NO_LOAD";
    public static final String TRADE_OPTIMIZE_MSG = "TRADE_OPTIMIZE_MSG";
    public static final String TRADE_ERROR_EMPTY = "TRADE_ERROR_EMPTY";
    public static final String TRADE_ERROR_NO_PERSONNEL = "TRADE_ERROR_NO_PERSONNEL";
    public static final String TRADE_ERROR_NO_METHOD = "TRADE_ERROR_NO_METHOD";
    public static final String TRADE_QUEUED_MSG = "TRADE_QUEUED_MSG";
    public static final String TRADE_ERROR_START = "TRADE_ERROR_START";

    public static final String ALERT_STARVATION_RISK = "ALERT_STARVATION_RISK";
    public static final String ALERT_NEW_RESEARCH = "ALERT_NEW_RESEARCH";
    public static final String ALERT_CAN_BUILD_FMT = "ALERT_CAN_BUILD_FMT";
    public static final String ALERT_BODY_PILE_FMT = "ALERT_BODY_PILE_FMT";
    public static final String ALERT_NUPTIAL_FLIGHT = "ALERT_NUPTIAL_FLIGHT";
    public static final String ALERT_BUILT_PREFIX = "ALERT_BUILT_PREFIX";
    public static final String ALERT_COMPOST_RECYCLED_PREFIX = "ALERT_COMPOST_RECYCLED_PREFIX";
    public static final String ALERT_COMPOST_BODIES_SUFFIX = "ALERT_COMPOST_BODIES_SUFFIX";
    public static final String ALERT_DETAIL_DEATH = "ALERT_DETAIL_DEATH";
    public static final String ALERT_DETAIL_DEAD = "ALERT_DETAIL_DEAD";
    public static final String ALERT_DETAIL_STARVE = "ALERT_DETAIL_STARVE";
    public static final String ALERT_DETAIL_RESEARCH = "ALERT_DETAIL_RESEARCH";
    public static final String ALERT_DETAIL_BUILD = "ALERT_DETAIL_BUILD";
    public static final String ALERT_DETAIL_SUCC = "ALERT_DETAIL_SUCC";
    public static final String ALERT_DETAIL_COMP = "ALERT_DETAIL_COMP";
    public static final String ALERT_DETAIL_NUPTIAL = "ALERT_DETAIL_NUPTIAL";
    public static final String ALERT_DETAIL_REBEL = "ALERT_DETAIL_REBEL";
    public static final String ALERT_DETAIL_WAR = "ALERT_DETAIL_WAR";
    public static final String ALERT_DETAIL_TRADE = "ALERT_DETAIL_TRADE";
    public static final String ALERT_DETAIL_DYN = "ALERT_DETAIL_DYN";
    public static final String ALERT_DETAIL_WARN = "ALERT_DETAIL_WARN";
    public static final String ALERT_DETAIL_FAIL = "ALERT_DETAIL_FAIL";
    public static final String ALERT_DETAIL_AUTO = "ALERT_DETAIL_AUTO";
    public static final String ALERT_DETAIL_PROMO = "ALERT_DETAIL_PROMO";
    public static final String ALERT_DETAIL_INFO = "ALERT_DETAIL_INFO";

    public static final String ASSIMILATION_DIALOG_SUCCESS_TITLE = "ASSIMILATION_DIALOG_SUCCESS_TITLE";
    public static final String ASSIMILATION_DIALOG_SUCCESS_BODY = "ASSIMILATION_DIALOG_SUCCESS_BODY";

    public static final String UI_DIALOG_LOADING_TITLE = "UI_DIALOG_LOADING_TITLE";
    public static final String SAVE_DEFAULT_NAME_FMT = "SAVE_DEFAULT_NAME_FMT";
    public static final String SAVE_AUTOSAVE_NAME = "SAVE_AUTOSAVE_NAME";
    public static final String SAVE_ERROR_WRITE = "SAVE_ERROR_WRITE";
    public static final String SAVE_ERROR_WRITE_TITLE = "SAVE_ERROR_WRITE_TITLE";
    public static final String DYNASTY_PLAYER_NAME_FMT = "DYNASTY_PLAYER_NAME_FMT";
    public static final String DYNASTY_WILD_NAME = "DYNASTY_WILD_NAME";
    public static final String DYNASTY_WILD_NAME_FMT = "DYNASTY_WILD_NAME_FMT";
    public static final String DYNASTY_TITLE_DYNASTY = "DYNASTY_TITLE_DYNASTY";
    public static final String DYNASTY_TITLE_CONGLOMERATE = "DYNASTY_TITLE_CONGLOMERATE";
    public static final String DYNASTY_TITLE_UNION = "DYNASTY_TITLE_UNION";
    public static final String DYNASTY_TITLE_SYNDICATE = "DYNASTY_TITLE_SYNDICATE";
    public static final String DYNASTY_TITLE_TECHNOCRACY = "DYNASTY_TITLE_TECHNOCRACY";
    public static final String DYNASTY_TITLE_EMPIRE = "DYNASTY_TITLE_EMPIRE";
    public static final String DYNASTY_TITLE_DOMINION = "DYNASTY_TITLE_DOMINION";
    public static final String CITY_TITLE_CITY = "CITY_TITLE_CITY";
    public static final String CITY_TITLE_BERG = "CITY_TITLE_BERG";
    public static final String CITY_TITLE_GRAD = "CITY_TITLE_GRAD";
    public static final String CITY_TITLE_BURG = "CITY_TITLE_BURG";
    public static final String CITY_TITLE_HAVEN = "CITY_TITLE_HAVEN";
    public static final String CITY_TITLE_NEST = "CITY_TITLE_NEST";
    public static final String CITY_TITLE_HOLD = "CITY_TITLE_HOLD";
    public static final String CITY_TITLE_FORD = "CITY_TITLE_FORD";
    public static final String CITY_TITLE_FORT = "CITY_TITLE_FORT";
    public static final String CITY_TITLE_CASTLE = "CITY_TITLE_CASTLE";
    public static final String CITY_TITLE_PRIME = "CITY_TITLE_PRIME";
    public static final String CITY_TITLE_NEW = "CITY_TITLE_NEW";
    public static final String DYNASTY_TITLE_NATION = "DYNASTY_TITLE_NATION";
    public static final String DYNASTY_TITLE_REPUBLIC = "DYNASTY_TITLE_REPUBLIC";
    public static final String DYNASTY_TITLE_FMT_DYNASTY = "DYNASTY_TITLE_FMT_DYNASTY";
    public static final String DYNASTY_TITLE_FMT_CONGLOMERATE = "DYNASTY_TITLE_FMT_CONGLOMERATE";
    public static final String DYNASTY_TITLE_FMT_UNION = "DYNASTY_TITLE_FMT_UNION";
    public static final String DYNASTY_TITLE_FMT_SYNDICATE = "DYNASTY_TITLE_FMT_SYNDICATE";
    public static final String DYNASTY_TITLE_FMT_TECHNOCRACY = "DYNASTY_TITLE_FMT_TECHNOCRACY";
    public static final String DYNASTY_TITLE_FMT_EMPIRE = "DYNASTY_TITLE_FMT_EMPIRE";
    public static final String DYNASTY_TITLE_FMT_DOMINION = "DYNASTY_TITLE_FMT_DOMINION";
    public static final String DYNASTY_TITLE_FMT_NATION = "DYNASTY_TITLE_FMT_NATION";
    public static final String DYNASTY_TITLE_FMT_REPUBLIC = "DYNASTY_TITLE_FMT_REPUBLIC";

    public static final String DYNASTY_THEME_PLAYER = "DYNASTY_THEME_PLAYER";
    public static final String DYNASTY_THEME_OMNI = "DYNASTY_THEME_OMNI";
    public static final String DYNASTY_THEME_ANT = "DYNASTY_THEME_ANT";
    public static final String DYNASTY_THEME_LEAF = "DYNASTY_THEME_LEAF";
    public static final String DYNASTY_THEME_PLANT = "DYNASTY_THEME_PLANT";
    public static final String DYNASTY_THEME_SEED = "DYNASTY_THEME_SEED";
    public static final String DYNASTY_THEME_PHARAOH = "DYNASTY_THEME_PHARAOH";
    public static final String DYNASTY_THEME_RUBY = "DYNASTY_THEME_RUBY";
    public static final String DYNASTY_THEME_TOPAZ = "DYNASTY_THEME_TOPAZ";
    public static final String DYNASTY_THEME_MARAUDER = "DYNASTY_THEME_MARAUDER";
    public static final String DYNASTY_THEME_SCORPION = "DYNASTY_THEME_SCORPION";
    public static final String DYNASTY_THEME_COCKROACH = "DYNASTY_THEME_COCKROACH";
    public static final String DYNASTY_THEME_TRAPJAW = "DYNASTY_THEME_TRAPJAW";
    public static final String DYNASTY_THEME_TRAP = "DYNASTY_THEME_TRAP";
    public static final String DYNASTY_THEME_JAW = "DYNASTY_THEME_JAW";
    public static final String DYNASTY_THEME_HONEYPOT = "DYNASTY_THEME_HONEYPOT";
    public static final String DYNASTY_THEME_HONEY = "DYNASTY_THEME_HONEY";
    public static final String DYNASTY_THEME_BEE = "DYNASTY_THEME_BEE";
    public static final String DYNASTY_THEME_TURTLE = "DYNASTY_THEME_TURTLE";
    public static final String DYNASTY_THEME_SHELL = "DYNASTY_THEME_SHELL";
    public static final String DYNASTY_THEME_TORTOISE = "DYNASTY_THEME_TORTOISE";
    public static final String DYNASTY_THEME_CARPENTER = "DYNASTY_THEME_CARPENTER";
    public static final String DYNASTY_THEME_WOOD = "DYNASTY_THEME_WOOD";
    public static final String DYNASTY_THEME_TREE = "DYNASTY_THEME_TREE";
    public static final String DYNASTY_THEME_WEAVER = "DYNASTY_THEME_WEAVER";
    public static final String DYNASTY_THEME_SILK = "DYNASTY_THEME_SILK";
    public static final String DYNASTY_THEME_SPIDER = "DYNASTY_THEME_SPIDER";
    public static final String DYNASTY_THEME_FLOODPLAIN = "DYNASTY_THEME_FLOODPLAIN";
    public static final String DYNASTY_THEME_RIVER = "DYNASTY_THEME_RIVER";
    public static final String DYNASTY_THEME_WATER = "DYNASTY_THEME_WATER";
    public static final String DYNASTY_THEME_FIRE = "DYNASTY_THEME_FIRE";
    public static final String DYNASTY_THEME_FLAME = "DYNASTY_THEME_FLAME";
    public static final String DYNASTY_THEME_BURN = "DYNASTY_THEME_BURN";
    public static final String DYNASTY_THEME_JET = "DYNASTY_THEME_JET";
    public static final String DYNASTY_THEME_TORNADO = "DYNASTY_THEME_TORNADO";
    public static final String DYNASTY_THEME_WIND = "DYNASTY_THEME_WIND";
    public static final String DYNASTY_THEME_BULLET = "DYNASTY_THEME_BULLET";
    public static final String DYNASTY_THEME_STING = "DYNASTY_THEME_STING";
    public static final String DYNASTY_THEME_PUNCH = "DYNASTY_THEME_PUNCH";
    public static final String DYNASTY_THEME_ARMY = "DYNASTY_THEME_ARMY";
    public static final String DYNASTY_THEME_SOLDIER = "DYNASTY_THEME_SOLDIER";
    public static final String DYNASTY_THEME_WARRIOR = "DYNASTY_THEME_WARRIOR";
    public static final String DYNASTY_THEME_GHOST = "DYNASTY_THEME_GHOST";
    public static final String DYNASTY_THEME_SHADOW = "DYNASTY_THEME_SHADOW";
    public static final String DYNASTY_THEME_PHANTOM = "DYNASTY_THEME_PHANTOM";
    public static final String DYNASTY_THEME_DRACULA = "DYNASTY_THEME_DRACULA";
    public static final String DYNASTY_THEME_VAMPIRE = "DYNASTY_THEME_VAMPIRE";
    public static final String DYNASTY_THEME_BLOOD = "DYNASTY_THEME_BLOOD";
    public static final String DYNASTY_THEME_SILVER = "DYNASTY_THEME_SILVER";
    public static final String DYNASTY_THEME_METAL = "DYNASTY_THEME_METAL";
    public static final String DYNASTY_THEME_GOLD = "DYNASTY_THEME_GOLD";
    public static final String DYNASTY_THEME_MARICOPA = "DYNASTY_THEME_MARICOPA";
    public static final String DYNASTY_THEME_VENOM = "DYNASTY_THEME_VENOM";
    public static final String DYNASTY_THEME_POISON = "DYNASTY_THEME_POISON";
    public static final String DYNASTY_THEME_EXPLODING = "DYNASTY_THEME_EXPLODING";
    public static final String DYNASTY_THEME_BOMB = "DYNASTY_THEME_BOMB";
    public static final String DYNASTY_THEME_EXPLOSION = "DYNASTY_THEME_EXPLOSION";
    public static final String DYNASTY_THEME_BULLDOG = "DYNASTY_THEME_BULLDOG";
    public static final String DYNASTY_THEME_DOG = "DYNASTY_THEME_DOG";
    public static final String DYNASTY_THEME_HOUND = "DYNASTY_THEME_HOUND";
    public static final String DYNASTY_THEME_SHINING = "DYNASTY_THEME_SHINING";
    public static final String DYNASTY_THEME_BLACK = "DYNASTY_THEME_BLACK";
    public static final String DYNASTY_THEME_DARK = "DYNASTY_THEME_DARK";
    public static final String DYNASTY_THEME_DESERT = "DYNASTY_THEME_DESERT";
    public static final String DYNASTY_THEME_SAND = "DYNASTY_THEME_SAND";
    public static final String DYNASTY_THEME_DIRT = "DYNASTY_THEME_DIRT";
    public static final String DYNASTY_THEME_LEAFCUTTER = "DYNASTY_THEME_LEAFCUTTER";
    public static final String DYNASTY_THEME_ROCK = "DYNASTY_THEME_ROCK";
    public static final String DYNASTY_THEME_IRON = "DYNASTY_THEME_IRON";
    public static final String DYNASTY_THEME_MUSHROOM = "DYNASTY_THEME_MUSHROOM";
    public static final String DYNASTY_THEME_MEAT = "DYNASTY_THEME_MEAT";
    public static final String DYNASTY_THEME_BUG = "DYNASTY_THEME_BUG";
    public static final String DYNASTY_THEME_STONE = "DYNASTY_THEME_STONE";
    public static final String DYNASTY_THEME_CLAY = "DYNASTY_THEME_CLAY";
    public static final String DYNASTY_THEME_STEEL = "DYNASTY_THEME_STEEL";
    public static final String DYNASTY_THEME_ICE = "DYNASTY_THEME_ICE";
    public static final String DYNASTY_THEME_STORM = "DYNASTY_THEME_STORM";
    public static final String DYNASTY_THEME_DUST = "DYNASTY_THEME_DUST";
    public static final String DYNASTY_THEME_VINE = "DYNASTY_THEME_VINE";
    public static final String DYNASTY_THEME_ROOT = "DYNASTY_THEME_ROOT";
    public static final String DYNASTY_THEME_POLLEN = "DYNASTY_THEME_POLLEN";
    public static final String DYNASTY_THEME_WEB = "DYNASTY_THEME_WEB";
    public static final String DYNASTY_THEME_NIGHT = "DYNASTY_THEME_NIGHT";
    public static final String DYNASTY_THEME_DAY = "DYNASTY_THEME_DAY";
    public static final String DYNASTY_THEME_COPPER = "DYNASTY_THEME_COPPER";
    public static final String DYNASTY_THEME_BRONZE = "DYNASTY_THEME_BRONZE";
    public static final String DYNASTY_THEME_EMERALD = "DYNASTY_THEME_EMERALD";
    public static final String DYNASTY_THEME_GREEN = "DYNASTY_THEME_GREEN";
    public static final String DYNASTY_THEME_ACID = "DYNASTY_THEME_ACID";
    public static final String DYNASTY_THEME_SAPPHIRE = "DYNASTY_THEME_SAPPHIRE";
    public static final String DYNASTY_THEME_QUARTZ = "DYNASTY_THEME_QUARTZ";
    public static final String DYNASTY_THEME_GRANITE = "DYNASTY_THEME_GRANITE";
    public static final String DYNASTY_THEME_SWAMP = "DYNASTY_THEME_SWAMP";
    public static final String DYNASTY_THEME_MARSH = "DYNASTY_THEME_MARSH";
    public static final String DYNASTY_THEME_OCEAN = "DYNASTY_THEME_OCEAN";
    public static final String DYNASTY_THEME_PEAK = "DYNASTY_THEME_PEAK";
    public static final String DYNASTY_THEME_VALLEY = "DYNASTY_THEME_VALLEY";
    public static final String DYNASTY_THEME_CAVE = "DYNASTY_THEME_CAVE";
    public static final String DYNASTY_THEME_FOREST = "DYNASTY_THEME_FOREST";
    public static final String DYNASTY_THEME_JUNGLE = "DYNASTY_THEME_JUNGLE";
    public static final String DYNASTY_THEME_MATABELE = "DYNASTY_THEME_MATABELE";
    public static final String DYNASTY_THEME_MEDIC = "DYNASTY_THEME_MEDIC";
    public static final String DYNASTY_THEME_SAVANNA = "DYNASTY_THEME_SAVANNA";
    public static final String DYNASTY_THEME_ACACIA = "DYNASTY_THEME_ACACIA";
    public static final String DYNASTY_THEME_THORN = "DYNASTY_THEME_THORN";
    public static final String DYNASTY_THEME_NECTAR = "DYNASTY_THEME_NECTAR";
    public static final String DYNASTY_THEME_SIBERIAN = "DYNASTY_THEME_SIBERIAN";
    public static final String DYNASTY_THEME_FROST = "DYNASTY_THEME_FROST";
    public static final String DYNASTY_THEME_TUNDRA = "DYNASTY_THEME_TUNDRA";
    public static final String DYNASTY_THEME_HARVESTER = "DYNASTY_THEME_HARVESTER";
    public static final String DYNASTY_THEME_GRAIN = "DYNASTY_THEME_GRAIN";
    public static final String DYNASTY_THEME_GRANARY = "DYNASTY_THEME_GRANARY";
    public static final String DYNASTY_THEME_ARGENTINE = "DYNASTY_THEME_ARGENTINE";
    public static final String DYNASTY_THEME_SUPERCOLONY = "DYNASTY_THEME_SUPERCOLONY";
    public static final String DYNASTY_THEME_PAMPA = "DYNASTY_THEME_PAMPA";
    public static final String SAVE_ENTER_DYNASTY_TITLE = "SAVE_ENTER_DYNASTY_TITLE";
    public static final String SAVE_DYNASTY_PREVIEW = "SAVE_DYNASTY_PREVIEW";
    public static final String SAVE_DYNASTY_CONFIRM = "SAVE_DYNASTY_CONFIRM";

    public static final String STAT_NEIGHBOR_NORTH = "STAT_NEIGHBOR_NORTH";
    public static final String STAT_NEIGHBOR_NORTH_WEST = "STAT_NEIGHBOR_NORTH_WEST";
    public static final String STAT_NEIGHBOR_NORTH_EAST = "STAT_NEIGHBOR_NORTH_EAST";
    public static final String STAT_NEIGHBOR_SOUTH = "STAT_NEIGHBOR_SOUTH";
    public static final String STAT_NEIGHBOR_SOUTH_WEST = "STAT_NEIGHBOR_SOUTH_WEST";
    public static final String STAT_NEIGHBOR_SOUTH_EAST = "STAT_NEIGHBOR_SOUTH_EAST";
    public static final String STAT_TABLE_SEPARATOR = "STAT_TABLE_SEPARATOR";
    public static final String STAT_HEX_COLONY_FMT = "STAT_HEX_COLONY_FMT";
    public static final String STAT_LABEL_ID = "STAT_LABEL_ID";
    public static final String STAT_LABEL_ERROR = "STAT_LABEL_ERROR";
    public static final String STAT_LABEL_PROGRESS = "STAT_LABEL_PROGRESS";
    public static final String STAT_GLOBAL_RESOURCE_FMT = "STAT_GLOBAL_RESOURCE_FMT";
    public static final String STAT_DEFEATED_UNKNOWN_FMT = "STAT_DEFEATED_UNKNOWN_FMT";
    public static final String STAT_JOB_FARMING = "STAT_JOB_FARMING";
    public static final String STAT_JOB_FARMERS_EFF_FMT = "STAT_JOB_FARMERS_EFF_FMT";
    public static final String STAT_RATE_CONVERT_DAY = "STAT_RATE_CONVERT_DAY";
    public static final String STAT_RATE_PWR_DAY = "STAT_RATE_PWR_DAY";
    public static final String STAT_RATE_RES_DAY = "STAT_RATE_RES_DAY";
    public static final String STAT_RATE_SCOUT_STATUS = "STAT_RATE_SCOUT_STATUS";
    public static final String STAT_RATE_RESEARCH_ASST_FMT = "STAT_RATE_RESEARCH_ASST_FMT";
    public static final String STAT_RATE_PTS_DAY_FMT = "STAT_RATE_PTS_DAY_FMT";
    public static final String STAT_JOB_EGG_LAYING = "STAT_JOB_EGG_LAYING";
    public static final String STAT_RATE_LAYERS_FMT = "STAT_RATE_LAYERS_FMT";
    public static final String STAT_RATE_EGGS_DAY = "STAT_RATE_EGGS_DAY";
    public static final String STAT_RATE_NURSES_FMT = "STAT_RATE_NURSES_FMT";
    public static final String STAT_RATE_CAP_SHORT = "STAT_RATE_CAP_SHORT";
    public static final String STAT_RATE_LOAD_FMT = "STAT_RATE_LOAD_FMT";
    public static final String STAT_RATE_GRAVERS_FMT = "STAT_RATE_GRAVERS_FMT";
    public static final String STAT_RATE_RANCHERS_FMT = "STAT_RATE_RANCHERS_FMT";
    public static final String STAT_RATE_APHIDS_FMT = "STAT_RATE_APHIDS_FMT";
    public static final String STAT_RATE_POLICE_FMT = "STAT_RATE_POLICE_FMT";
    public static final String STAT_RATE_PARASITE_ANTS_FMT = "STAT_RATE_PARASITE_ANTS_FMT";
    public static final String STAT_RATE_DET_DAY = "STAT_RATE_DET_DAY";
    public static final String STAT_NO_INSECTS = "STAT_NO_INSECTS";
    public static final String STAT_INSECT_CATCHERS_FMT = "STAT_INSECT_CATCHERS_FMT";
    public static final String STAT_INSECT_SLOWED_FMT = "STAT_INSECT_SLOWED_FMT";
    public static final String STAT_INSECT_POOL = "STAT_INSECT_POOL";
    public static final String STAT_INSECT_PARASITIC_CAP_FMT = "STAT_INSECT_PARASITIC_CAP_FMT";
    public static final String STAT_INSECT_PARASITIC_KILL_FMT = "STAT_INSECT_PARASITIC_KILL_FMT";
    public static final String STAT_OUTBREAK_PREV_FMT = "STAT_OUTBREAK_PREV_FMT";
    public static final String STAT_OUTBREAK_PREV_BLOCKED = "STAT_OUTBREAK_PREV_BLOCKED";
    public static final String STAT_OUTBREAK_PREV_PROJECTED_FMT = "STAT_OUTBREAK_PREV_PROJECTED_FMT";
    public static final String TOOLTIP_OUTBREAK_PREV_POLICE = "TOOLTIP_OUTBREAK_PREV_POLICE";
    public static final String TOOLTIP_OUTBREAK_PREV_SYMBIOTIC = "TOOLTIP_OUTBREAK_PREV_SYMBIOTIC";

    public static final String LOG_DEATH_OLD_AGE_FMT = "LOG_DEATH_OLD_AGE_FMT";
    public static final String LOG_DEATH_JUVENILES_LACK_CARE_FMT = "LOG_DEATH_JUVENILES_LACK_CARE_FMT";
    public static final String LOG_DEATH_COUNT_CAUSE_FMT = "LOG_DEATH_COUNT_CAUSE_FMT";
    public static final String LOG_CAUSE_OLD_AGE = "LOG_CAUSE_OLD_AGE";
    public static final String LOG_CAUSE_LACK_OF_CARE = "LOG_CAUSE_LACK_OF_CARE";
    public static final String LOG_CAUSE_DEHYDRATION = "LOG_CAUSE_DEHYDRATION";
    public static final String LOG_CAUSE_STARVATION = "LOG_CAUSE_STARVATION";
    public static final String LOG_CAUSE_CONTAMINATION = "LOG_CAUSE_CONTAMINATION";
    public static final String LOG_CAUSE_CONFLICT = "LOG_CAUSE_CONFLICT";
    public static final String LOG_CAUSE_ILLNESS = "LOG_CAUSE_ILLNESS";
    public static final String LOG_CAUSE_OTHER = "LOG_CAUSE_OTHER";
    public static final String LOG_CONTAMINATION_LEVEL_FMT = "LOG_CONTAMINATION_LEVEL_FMT";
    public static final String LOG_CONTAM_LEVEL_SMALL = "LOG_CONTAM_LEVEL_SMALL";
    public static final String LOG_CONTAM_LEVEL_MEDIUM = "LOG_CONTAM_LEVEL_MEDIUM";
    public static final String LOG_CONTAM_LEVEL_MASSIVE = "LOG_CONTAM_LEVEL_MASSIVE";
    public static final String LOG_PARASITE_ANT_SPREAD_FMT = "LOG_PARASITE_ANT_SPREAD_FMT";
    public static final String LOG_PARASITIC_MITE_SPREAD_FMT = "LOG_PARASITIC_MITE_SPREAD_FMT";
    public static final String LOG_DYNASTY_ABSORBED_FMT = "LOG_DYNASTY_ABSORBED_FMT";
    public static final String LOG_FAILURE_SATELLITE = "LOG_FAILURE_SATELLITE";
    public static final String LOG_SATELLITE_AT_FMT = "LOG_SATELLITE_AT_FMT";
    public static final String LOG_SATELLITES_ESTABLISHED_FMT = "LOG_SATELLITES_ESTABLISHED_FMT";
    public static final String LOG_SPREADING_FAILED = "LOG_SPREADING_FAILED";
    public static final String LOG_PARASITE_ANTS_ELIMINATED_FMT = "LOG_PARASITE_ANTS_ELIMINATED_FMT";
    public static final String LOG_CAUGHT_BUGS_SUMMARY_FMT = "LOG_CAUGHT_BUGS_SUMMARY_FMT";
    public static final String LOG_CAUGHT_BUG_BRED_FMT = "LOG_CAUGHT_BUG_BRED_FMT";
    public static final String LOG_PET_BUGS_ESCAPED_FMT = "LOG_PET_BUGS_ESCAPED_FMT";
    public static final String LOG_SYMBIOTIC_MITES_PREDATION_FMT = "LOG_SYMBIOTIC_MITES_PREDATION_FMT";
    public static final String LOG_NUPTIAL_QUEENS_FMT = "LOG_NUPTIAL_QUEENS_FMT";
    public static final String LOG_SUCCESS_ASSIMILATION_FMT = "LOG_SUCCESS_ASSIMILATION_FMT";
    public static final String LOG_SUCCESS_TUNNEL = "LOG_SUCCESS_TUNNEL";
    public static final String LOG_SUCCESS_BRIDGE = "LOG_SUCCESS_BRIDGE";
    public static final String LOG_FOUND_NEW_SOURCE_FMT = "LOG_FOUND_NEW_SOURCE_FMT";
    public static final String LOG_FOUND_SOURCE_FULL_FMT = "LOG_FOUND_SOURCE_FULL_FMT";
    public static final String LOG_SOURCE_EXHAUSTED_FMT = "LOG_SOURCE_EXHAUSTED_FMT";
    public static final String LOG_FORCE_FLIGHT_BLOCKED = "LOG_FORCE_FLIGHT_BLOCKED";
    public static final String LOG_PHEROMONE_STORM_STARTED_FMT = "LOG_PHEROMONE_STORM_STARTED_FMT";
    public static final String LOG_PHEROMONE_STORM_ENDED = "LOG_PHEROMONE_STORM_ENDED";
    public static final String LOG_CREATINE_DIET_STARTED_FMT = "LOG_CREATINE_DIET_STARTED_FMT";
    public static final String LOG_CREATINE_DIET_ENDED = "LOG_CREATINE_DIET_ENDED";
    public static final String LOG_WARNING_NO_QUEEN_FMT = "LOG_WARNING_NO_QUEEN_FMT";
    public static final String LOG_MATURATION_COMPLETE = "LOG_MATURATION_COMPLETE";
    public static final String LOG_TRADE_CANCELLED_FMT = "LOG_TRADE_CANCELLED_FMT";
    public static final String LOG_TRADE_ARRIVED_FMT = "LOG_TRADE_ARRIVED_FMT";
    public static final String LOG_TRADE_OVERFLOW_RETURN_FMT = "LOG_TRADE_OVERFLOW_RETURN_FMT";
    public static final String LOG_TRADE_CONVOY_RETURN_FMT = "LOG_TRADE_CONVOY_RETURN_FMT";
    public static final String LOG_TRADE_BILATERAL_RETURN_FMT = "LOG_TRADE_BILATERAL_RETURN_FMT";
    public static final String LOG_TRADE_ROUTE_CANCELLED_FMT = "LOG_TRADE_ROUTE_CANCELLED_FMT";
    public static final String LOG_TRADE_ESCORT_LOSS_FMT = "LOG_TRADE_ESCORT_LOSS_FMT";
    public static final String LOG_DIPLOMAT_MISSION_COLLAPSED_COLONY_FMT = "LOG_DIPLOMAT_MISSION_COLLAPSED_COLONY_FMT";
    public static final String LOG_DIPLOMAT_MISSION_COLLAPSED_DYNASTY_FMT = "LOG_DIPLOMAT_MISSION_COLLAPSED_DYNASTY_FMT";
    public static final String LOG_GENETIC_EXCHANGE_FMT = "LOG_GENETIC_EXCHANGE_FMT";
    public static final String LOG_AI_GENETIC_EXCHANGE_FMT = "LOG_AI_GENETIC_EXCHANGE_FMT";
    public static final String LOG_AUTOMATION_BUILD_FMT = "LOG_AUTOMATION_BUILD_FMT";
    public static final String LOG_AUTOMATION_TUNNEL_FMT = "LOG_AUTOMATION_TUNNEL_FMT";
    public static final String LOG_AUTOMATION_TRADE_FMT = "LOG_AUTOMATION_TRADE_FMT";
    public static final String LOG_AI_DIPLOMAT_COLONY_FMT = "LOG_AI_DIPLOMAT_COLONY_FMT";
    public static final String LOG_AI_DIPLOMAT_DYNASTY_FMT = "LOG_AI_DIPLOMAT_DYNASTY_FMT";
    public static final String LOG_AI_SPY_DYNASTY_FMT = "LOG_AI_SPY_DYNASTY_FMT";
    public static final String LOG_AUTO_DIPLOMAT_COLONY_FMT = "LOG_AUTO_DIPLOMAT_COLONY_FMT";
    public static final String LOG_AI_PACT_FMT = "LOG_AI_PACT_FMT";
    public static final String LOG_AI_DECLARE_WAR_FMT = "LOG_AI_DECLARE_WAR_FMT";
    public static final String LOG_LAST_COLONY_FALLEN = "LOG_LAST_COLONY_FALLEN";
    public static final String LOG_PROMOTION_CAPITAL_FMT = "LOG_PROMOTION_CAPITAL_FMT";
    public static final String LOG_DYNASTY_RESEARCHED_FMT = "LOG_DYNASTY_RESEARCHED_FMT";
    public static final String LOG_COMPOST_RECYCLED_FMT = "LOG_COMPOST_RECYCLED_FMT";

    public static final String DYNASTY_SORT_POP_HIGH = "DYNASTY_SORT_POP_HIGH";
    public static final String DYNASTY_SORT_POP_LOW = "DYNASTY_SORT_POP_LOW";
    public static final String DYNASTY_SORT_AGE_OLD = "DYNASTY_SORT_AGE_OLD";
    public static final String DYNASTY_SORT_AGE_NEW = "DYNASTY_SORT_AGE_NEW";
    public static final String DYNASTY_SORT_LOYALTY_HIGH = "DYNASTY_SORT_LOYALTY_HIGH";
    public static final String DYNASTY_SORT_LOYALTY_LOW = "DYNASTY_SORT_LOYALTY_LOW";

    public static final String DEATH_OPTIONS_RELOAD = "DEATH_OPTIONS_RELOAD";
    public static final String DEATH_OPTIONS_MENU = "DEATH_OPTIONS_MENU";
    public static final String DEATH_TITLE = "DEATH_TITLE";
    public static final String DEATH_MESSAGE = "DEATH_MESSAGE";
    public static final String DEATH_LOAD_FAILED_NEW_GAME = "DEATH_LOAD_FAILED_NEW_GAME";
    public static final String DEATH_LOAD_FAILED_TITLE = "DEATH_LOAD_FAILED_TITLE";
    public static final String DEATH_LOAD_FAILED_NO_AUTOSAVE = "DEATH_LOAD_FAILED_NO_AUTOSAVE";

    public static final String SAVE_EMPTY_SLOT = "SAVE_EMPTY_SLOT";
    public static final String SAVE_DAYS_FORMAT = "SAVE_DAYS_FORMAT";
    public static final String SAVE_ENTER_NAME = "SAVE_ENTER_NAME";
    public static final String SAVE_CREATE_TITLE = "SAVE_CREATE_TITLE";
    public static final String SAVE_ERROR_CREATE = "SAVE_ERROR_CREATE";
    public static final String SAVE_DELETE_CONFIRM = "SAVE_DELETE_CONFIRM";
    public static final String SAVE_DELETE_TITLE = "SAVE_DELETE_TITLE";
    public static final String SAVE_DELETE_ERROR = "SAVE_DELETE_ERROR";
    public static final String SAVE_ACHIEVEMENTS_WARN_TITLE = "SAVE_ACHIEVEMENTS_WARN_TITLE";
    public static final String SAVE_ACHIEVEMENTS_WARN_CREATE = "SAVE_ACHIEVEMENTS_WARN_CREATE";
    public static final String SAVE_ACHIEVEMENTS_WARN_LOAD = "SAVE_ACHIEVEMENTS_WARN_LOAD";
    public static final String SAVE_UPDATE_VERSION_PROMPT = "SAVE_UPDATE_VERSION_PROMPT";
    public static final String SAVE_UPDATE_VERSION_TITLE = "SAVE_UPDATE_VERSION_TITLE";
    public static final String SETTINGS_SANDBOX_WARN_IN_GAME = "SETTINGS_SANDBOX_WARN_IN_GAME";

    public static final String SETTINGS_LANGUAGE = "SETTINGS_LANGUAGE";
    public static final String SETTINGS_SCREEN_SIZE = "SETTINGS_SCREEN_SIZE";
    public static final String SETTINGS_FULLSCREEN = "SETTINGS_FULLSCREEN";
    public static final String SETTINGS_BORDERLESS = "SETTINGS_BORDERLESS";
    public static final String SETTINGS_AUTOSAVE = "SETTINGS_AUTOSAVE";
    public static final String SETTINGS_TURBO = "SETTINGS_TURBO";
    public static final String SETTINGS_EVERY_MONTH = "SETTINGS_EVERY_MONTH";
    public static final String SETTINGS_EVERY_3_MONTHS = "SETTINGS_EVERY_3_MONTHS";
    public static final String SETTINGS_EVERY_6_MONTHS = "SETTINGS_EVERY_6_MONTHS";
    public static final String SETTINGS_EVERY_YEAR = "SETTINGS_EVERY_YEAR";
    public static final String SETTINGS_SAVE_APPLY = "SETTINGS_SAVE_APPLY";
    public static final String SETTINGS_RESET_TAB = "SETTINGS_RESET_TAB";
    public static final String SETTINGS_SAVED_MSG = "SETTINGS_SAVED_MSG";
    
    public static final String SETTINGS_TAB_GENERAL = "SETTINGS_TAB_GENERAL";
    public static final String SETTINGS_TAB_VIDEO = "SETTINGS_TAB_VIDEO";
    public static final String SETTINGS_TAB_AUDIO = "SETTINGS_TAB_AUDIO";
    public static final String SETTINGS_TAB_ROLES = "SETTINGS_TAB_ROLES";
    public static final String SETTINGS_TAB_SANDBOX = "SETTINGS_TAB_SANDBOX";
    public static final String SETTINGS_TAB_CHEATS = "SETTINGS_TAB_CHEATS";
    public static final String SETTINGS_SANDBOX_NOTE = "SETTINGS_SANDBOX_NOTE";
    public static final String SETTINGS_SANDBOX_STAR_PREFIX = "SETTINGS_SANDBOX_STAR_PREFIX";
    public static final String SETTINGS_FREE_ABILITIES = "SETTINGS_FREE_ABILITIES";
    public static final String SETTINGS_INFINITE_RESEARCH = "SETTINGS_INFINITE_RESEARCH";
    public static final String SETTINGS_INSTANT_BUILDINGS = "SETTINGS_INSTANT_BUILDINGS";
    public static final String SETTINGS_ASSIMILATE_ALL = "SETTINGS_ASSIMILATE_ALL";
    public static final String SETTINGS_EASY_CONQUERING = "SETTINGS_EASY_CONQUERING";
    public static final String SETTINGS_INSTANT_INTEGRATION = "SETTINGS_INSTANT_INTEGRATION";
    public static final String SETTINGS_ANIMATE_WORLD_GEN = "SETTINGS_ANIMATE_WORLD_GEN";
    public static final String SETTINGS_MULTI_MAP_PREVIEW = "SETTINGS_MULTI_MAP_PREVIEW";
    public static final String MULTI_MAP_TITLE = "MULTI_MAP_TITLE";
    public static final String MULTI_MAP_REGENERATE = "MULTI_MAP_REGENERATE";
    public static final String MULTI_MAP_CLOSE = "MULTI_MAP_CLOSE";
    public static final String MULTI_MAP_COPY_BUTTON = "MULTI_MAP_COPY_BUTTON";
    public static final String MULTI_MAP_COPIED = "MULTI_MAP_COPIED";
    public static final String MULTI_MAP_SAVED_FMT = "MULTI_MAP_SAVED_FMT";
    public static final String MULTI_MAP_NO_SLOTS = "MULTI_MAP_NO_SLOTS";
    public static final String MULTI_MAP_PARAM_CONTINENTS = "MULTI_MAP_PARAM_CONTINENTS";
    public static final String MULTI_MAP_PARAM_ISLANDS = "MULTI_MAP_PARAM_ISLANDS";
    public static final String MULTI_MAP_PARAM_LAND_SHARE = "MULTI_MAP_PARAM_LAND_SHARE";
    public static final String MULTI_MAP_PARAM_ICECAP = "MULTI_MAP_PARAM_ICECAP";
    public static final String MULTI_MAP_PARAM_PLATES = "MULTI_MAP_PARAM_PLATES";
    public static final String MULTI_MAP_PARAM_RESET = "MULTI_MAP_PARAM_RESET";
    public static final String MULTI_MAP_PARAM_RANDOMIZE = "MULTI_MAP_PARAM_RANDOMIZE";
    public static final String MULTI_MAP_INSPECT_MAP = "MULTI_MAP_INSPECT_MAP";
    public static final String WORLDGEN_STEP_TITLE = "WORLDGEN_STEP_TITLE";
    public static final String WORLDGEN_STEP_SKIP = "WORLDGEN_STEP_SKIP";
    
    public static final String SETTINGS_DAYLIGHT_COLOR_OVERLAY = "SETTINGS_DAYLIGHT_COLOR_OVERLAY";
    public static final String SETTINGS_ARACHNOPHOBIA = "SETTINGS_ARACHNOPHOBIA";
    
    public static final String SETTINGS_PAUSE_FOCUS = "SETTINGS_PAUSE_FOCUS";
    public static final String SETTINGS_CONFIRM_QUIT = "SETTINGS_CONFIRM_QUIT";
    public static final String SETTINGS_ESCAPE_KEY_GAME_ACTIONS = "SETTINGS_ESCAPE_KEY_GAME_ACTIONS";
    public static final String SETTINGS_SHOW_TOOLTIPS = "SETTINGS_SHOW_TOOLTIPS";
    public static final String SETTINGS_DISABLE_POPUPS = "SETTINGS_DISABLE_POPUPS";
    
    public static final String SETTINGS_FUZZ_PARASITE_ANTS = "SETTINGS_FUZZ_PARASITE_ANTS";
    public static final String SETTINGS_SHOW_AUDIT_MENU = "SETTINGS_SHOW_AUDIT_MENU";
    public static final String SETTINGS_SHOW_FPS_COUNTER = "SETTINGS_SHOW_FPS_COUNTER";
    public static final String SETTINGS_FPS_OVERLAY = "SETTINGS_FPS_OVERLAY";
    public static final String SETTINGS_FPS_OVERLAY_WAITING = "SETTINGS_FPS_OVERLAY_WAITING";
    public static final String SETTINGS_OVERWORLD_AUTO_RECENTER = "SETTINGS_OVERWORLD_AUTO_RECENTER";
    public static final String SETTINGS_DARK_MODE = "SETTINGS_DARK_MODE";
    public static final String SETTINGS_FRAME_RATE = "SETTINGS_FRAME_RATE";
    public static final String SETTINGS_FRAME_RATE_UNCAPPED = "SETTINGS_FRAME_RATE_UNCAPPED";
    public static final String SETTINGS_DEFAULT_ROLE_WORKER = "SETTINGS_DEFAULT_ROLE_WORKER";
    public static final String SETTINGS_DEFAULT_ROLE_SOLDIER = "SETTINGS_DEFAULT_ROLE_SOLDIER";
    public static final String SETTINGS_DEFAULT_ROLE_MAJOR = "SETTINGS_DEFAULT_ROLE_MAJOR";
    public static final String SETTINGS_DEFAULT_ROLE_PRINCESS = "SETTINGS_DEFAULT_ROLE_PRINCESS";
    public static final String SETTINGS_DEFAULT_ROLE_QUEEN = "SETTINGS_DEFAULT_ROLE_QUEEN";
    
    public static final String SETTINGS_MASTER_VOL = "SETTINGS_MASTER_VOL";
    public static final String SETTINGS_MUSIC_VOL = "SETTINGS_MUSIC_VOL";
    public static final String SETTINGS_SFX_VOL = "SETTINGS_SFX_VOL";

    public static final String SETTINGS_LANGUAGE_TT = "SETTINGS_LANGUAGE_TT";
    public static final String SETTINGS_AUTOSAVE_TT = "SETTINGS_AUTOSAVE_TT";
    public static final String SETTINGS_TURBO_TT = "SETTINGS_TURBO_TT";
    public static final String SETTINGS_ARACHNOPHOBIA_TT = "SETTINGS_ARACHNOPHOBIA_TT";
    public static final String SETTINGS_PAUSE_FOCUS_TT = "SETTINGS_PAUSE_FOCUS_TT";
    public static final String SETTINGS_CONFIRM_QUIT_TT = "SETTINGS_CONFIRM_QUIT_TT";
    public static final String SETTINGS_ESCAPE_KEY_GAME_ACTIONS_TT = "SETTINGS_ESCAPE_KEY_GAME_ACTIONS_TT";
    public static final String SETTINGS_SHOW_TOOLTIPS_TT = "SETTINGS_SHOW_TOOLTIPS_TT";
    public static final String SETTINGS_DISABLE_POPUPS_TT = "SETTINGS_DISABLE_POPUPS_TT";
    public static final String SETTINGS_OVERWORLD_AUTO_RECENTER_TT = "SETTINGS_OVERWORLD_AUTO_RECENTER_TT";
    public static final String SETTINGS_FUZZ_PARASITE_ANTS_TT = "SETTINGS_FUZZ_PARASITE_ANTS_TT";
    public static final String SETTINGS_SHOW_AUDIT_MENU_TT = "SETTINGS_SHOW_AUDIT_MENU_TT";
    public static final String SETTINGS_SHOW_FPS_COUNTER_TT = "SETTINGS_SHOW_FPS_COUNTER_TT";
    public static final String SETTINGS_FREE_ABILITIES_TT = "SETTINGS_FREE_ABILITIES_TT";
    public static final String SETTINGS_INFINITE_RESEARCH_TT = "SETTINGS_INFINITE_RESEARCH_TT";
    public static final String SETTINGS_INSTANT_BUILDINGS_TT = "SETTINGS_INSTANT_BUILDINGS_TT";
    public static final String SETTINGS_ASSIMILATE_ALL_TT = "SETTINGS_ASSIMILATE_ALL_TT";
    public static final String SETTINGS_EASY_CONQUERING_TT = "SETTINGS_EASY_CONQUERING_TT";
    public static final String SETTINGS_INSTANT_INTEGRATION_TT = "SETTINGS_INSTANT_INTEGRATION_TT";
    public static final String SETTINGS_ANIMATE_WORLD_GEN_TT = "SETTINGS_ANIMATE_WORLD_GEN_TT";
    public static final String SETTINGS_MULTI_MAP_PREVIEW_TT = "SETTINGS_MULTI_MAP_PREVIEW_TT";
    public static final String SETTINGS_SCREEN_SIZE_TT = "SETTINGS_SCREEN_SIZE_TT";
    public static final String SETTINGS_FULLSCREEN_TT = "SETTINGS_FULLSCREEN_TT";
    public static final String SETTINGS_BORDERLESS_TT = "SETTINGS_BORDERLESS_TT";
    public static final String SETTINGS_DAYLIGHT_COLOR_OVERLAY_TT = "SETTINGS_DAYLIGHT_COLOR_OVERLAY_TT";
    public static final String SETTINGS_DARK_MODE_TT = "SETTINGS_DARK_MODE_TT";
    public static final String SETTINGS_FRAME_RATE_TT = "SETTINGS_FRAME_RATE_TT";
    public static final String SETTINGS_MASTER_VOL_TT = "SETTINGS_MASTER_VOL_TT";
    public static final String SETTINGS_MUSIC_VOL_TT = "SETTINGS_MUSIC_VOL_TT";
    public static final String SETTINGS_SFX_VOL_TT = "SETTINGS_SFX_VOL_TT";
    public static final String SETTINGS_DEFAULT_ROLE_WORKER_TT = "SETTINGS_DEFAULT_ROLE_WORKER_TT";
    public static final String SETTINGS_DEFAULT_ROLE_SOLDIER_TT = "SETTINGS_DEFAULT_ROLE_SOLDIER_TT";
    public static final String SETTINGS_DEFAULT_ROLE_MAJOR_TT = "SETTINGS_DEFAULT_ROLE_MAJOR_TT";
    public static final String SETTINGS_DEFAULT_ROLE_PRINCESS_TT = "SETTINGS_DEFAULT_ROLE_PRINCESS_TT";
    public static final String SETTINGS_DEFAULT_ROLE_QUEEN_TT = "SETTINGS_DEFAULT_ROLE_QUEEN_TT";
    
    public static final String WORLD_BIOME_PREFIX = "WORLD_BIOME_PREFIX";
    public static final String WORLD_TEMP_PREFIX = "WORLD_TEMP_PREFIX";
    public static final String WORLD_HUMIDITY_PREFIX = "WORLD_HUMIDITY_PREFIX";
    public static final String WORLD_NA = "WORLD_NA";

    public static final String BIOME_PLAINS = "BIOME_PLAINS";
    public static final String BIOME_FOREST = "BIOME_FOREST";
    public static final String BIOME_JUNGLE = "BIOME_JUNGLE";
    public static final String BIOME_SWAMP = "BIOME_SWAMP";
    public static final String BIOME_URBAN = "BIOME_URBAN";
    public static final String BIOME_TUNDRA = "BIOME_TUNDRA";
    public static final String BIOME_TAIGA = "BIOME_TAIGA";
    public static final String BIOME_DESERT = "BIOME_DESERT";
    public static final String BIOME_MOUNTAIN = "BIOME_MOUNTAIN";
    public static final String BIOME_VOLCANIC = "BIOME_VOLCANIC";
    public static final String BIOME_LAKE = "BIOME_LAKE";
    public static final String BIOME_OCEAN = "BIOME_OCEAN";
    public static final String BIOME_BEACH = "BIOME_BEACH";
    public static final String BIOME_CLIFFS = "BIOME_CLIFFS";
    public static final String BIOME_WETLANDS = "BIOME_WETLANDS";
    public static final String BIOME_MANGROVE = "BIOME_MANGROVE";
    public static final String BIOME_PRAIRIE = "BIOME_PRAIRIE";
    public static final String BIOME_BURNT_FOREST = "BIOME_BURNT_FOREST";
    public static final String BIOME_ICE_FIELD = "BIOME_ICE_FIELD";
    public static final String BIOME_DEEP_OCEAN = "BIOME_DEEP_OCEAN";
    public static final String BIOME_SHALLOW_OCEAN = "BIOME_SHALLOW_OCEAN";
    public static final String BIOME_PEAK = "BIOME_PEAK";
    public static final String BIOME_ABYSS = "BIOME_ABYSS";
    public static final String BIOME_BARREN = "BIOME_BARREN";
    public static final String BIOME_SAVANNA = "BIOME_SAVANNA";
    public static final String CONTINENT_LABEL = "CONTINENT_LABEL";
    public static final String CONTINENT_FMT = "CONTINENT_FMT";
    public static final String ARCHIPELAGO_LABEL = "ARCHIPELAGO_LABEL";
    public static final String ICE_CAP_LABEL = "ICE_CAP_LABEL";
    public static final String ICE_CAP_ARTICA = "ICE_CAP_ARTICA";
    public static final String ICE_CAP_ANTARTICA = "ICE_CAP_ANTARTICA";

    public static final String[] CONTINENT_NAMES = {
        "CONTINENT_NAME_FORMICA",
        "CONTINENT_NAME_TROPICA",
        "CONTINENT_NAME_PANGAEA",
        "CONTINENT_NAME_ATLANTIS",
        "CONTINENT_NAME_AVALON",
        "CONTINENT_NAME_HYPERBOREA",
        "CONTINENT_NAME_LEMURIA",
        "CONTINENT_NAME_ARCADIA",
        "CONTINENT_NAME_MYRMIDONIA",
        "CONTINENT_NAME_ELDORIA",
        "CONTINENT_NAME_SOLARIA",
        "CONTINENT_NAME_ZEPHYRIA",
        "CONTINENT_NAME_BOREALIA",
        "CONTINENT_NAME_TARTARIA",
        "CONTINENT_NAME_ELYSIUM",
        "CONTINENT_NAME_HESPERIA",
        "CONTINENT_NAME_GONDWANA",
        "CONTINENT_NAME_VALORIA",
        "CONTINENT_NAME_THULE",
        "CONTINENT_NAME_AETHELGARD",
        "CONTINENT_NAME_AMERICA",
        "CONTINENT_NAME_ASIA",
        "CONTINENT_NAME_AUSTRALIA",
        "CONTINENT_NAME_AFRICA"
    };

    public static final String[] ARCHIPELAGO_NAMES = {
        "ARCHIPELAGO_NAME_FIRE_ISLANDS",
        "ARCHIPELAGO_NAME_GOLD_ARCHIPELAGO",
        "ARCHIPELAGO_NAME_SILVER_ISLES",
        "ARCHIPELAGO_NAME_CORAL_ARCHIPELAGO",
        "ARCHIPELAGO_NAME_STORM_ISLANDS",
        "ARCHIPELAGO_NAME_EMERALD_ARCHIPELAGO",
        "ARCHIPELAGO_NAME_SUNKEN_ISLES",
        "ARCHIPELAGO_NAME_MOON_ARCHIPELAGO",
        "ARCHIPELAGO_NAME_PEARL_ISLANDS",
        "ARCHIPELAGO_NAME_OBSIDIAN_ARCHIPELAGO",
        "ARCHIPELAGO_NAME_DRAGON_ISLES",
        "ARCHIPELAGO_NAME_MIST_ARCHIPELAGO",
        "ARCHIPELAGO_NAME_WHISPERING_ISLES",
        "ARCHIPELAGO_NAME_AMBER_ARCHIPELAGO",
        "ARCHIPELAGO_NAME_SHADOW_ISLES",
        "ARCHIPELAGO_NAME_JADE_ISLES",
        "ARCHIPELAGO_NAME_WINDWARD_ISLES",
        "ARCHIPELAGO_NAME_CRYSTAL_ISLES",
        "ARCHIPELAGO_NAME_SAPPHIRE_ARCHIPELAGO",
        "ARCHIPELAGO_NAME_RUBY_ISLES",
        "ARCHIPELAGO_NAME_SERPENT_ISLES",
        "ARCHIPELAGO_NAME_STAR_ARCHIPELAGO",
        "ARCHIPELAGO_NAME_AZURE_ISLES",
        "ARCHIPELAGO_NAME_VOLCANIC_ISLES",
        "ARCHIPELAGO_NAME_IRON_ISLANDS",
        "ARCHIPELAGO_NAME_CLOUD_ISLES",
        "ARCHIPELAGO_NAME_FROST_ARCHIPELAGO",
        "ARCHIPELAGO_NAME_TWILIGHT_ISLES",
        "ARCHIPELAGO_NAME_ECHO_ARCHIPELAGO",
        "ARCHIPELAGO_NAME_HIDDEN_ISLES"
    };

    public static final String[] ISLAND_NAMES = {
        "ISLAND_NAME_FIRE_ISLAND",
        "ISLAND_NAME_GOLD_ISLAND",
        "ISLAND_NAME_SILVER_ISLE",
        "ISLAND_NAME_CORAL_ISLAND",
        "ISLAND_NAME_STORM_ISLAND",
        "ISLAND_NAME_EMERALD_ISLAND",
        "ISLAND_NAME_SUNKEN_ISLE",
        "ISLAND_NAME_MOON_ISLAND",
        "ISLAND_NAME_PEARL_ISLAND",
        "ISLAND_NAME_OBSIDIAN_ISLAND",
        "ISLAND_NAME_DRAGON_ISLE",
        "ISLAND_NAME_MIST_ISLAND",
        "ISLAND_NAME_WHISPERING_ISLE",
        "ISLAND_NAME_AMBER_ISLAND",
        "ISLAND_NAME_SHADOW_ISLE",
        "ISLAND_NAME_JADE_ISLE",
        "ISLAND_NAME_WINDWARD_ISLE",
        "ISLAND_NAME_CRYSTAL_ISLE",
        "ISLAND_NAME_SAPPHIRE_ISLAND",
        "ISLAND_NAME_RUBY_ISLE",
        "ISLAND_NAME_SERPENT_ISLE",
        "ISLAND_NAME_STAR_ISLAND",
        "ISLAND_NAME_AZURE_ISLE",
        "ISLAND_NAME_VOLCANIC_ISLE",
        "ISLAND_NAME_IRON_ISLAND",
        "ISLAND_NAME_CLOUD_ISLE",
        "ISLAND_NAME_FROST_ISLAND",
        "ISLAND_NAME_TWILIGHT_ISLE",
        "ISLAND_NAME_ECHO_ISLAND",
        "ISLAND_NAME_HIDDEN_ISLE"
    };

    public static final String[] RIVER_NAMES = {
        "FEATURE_NAME_RIVER_SILVER",
        "FEATURE_NAME_RIVER_WHISPERING",
        "FEATURE_NAME_RIVER_SERPENT",
        "FEATURE_NAME_RIVER_CRYSTAL",
        "FEATURE_NAME_RIVER_GOLDEN",
        "FEATURE_NAME_RIVER_EMERALD",
        "FEATURE_NAME_RIVER_COLD",
        "FEATURE_NAME_RIVER_SHADOW",
        "FEATURE_NAME_RIVER_SUN",
        "FEATURE_NAME_RIVER_WILD",
        "FEATURE_NAME_RIVER_MIST",
        "FEATURE_NAME_RIVER_BLUE",
        "FEATURE_NAME_RIVER_AMBER",
        "FEATURE_NAME_RIVER_JADE",
        "FEATURE_NAME_RIVER_ECHO",
        "FEATURE_NAME_RIVER_RAPID",
        "FEATURE_NAME_RIVER_MOON",
        "FEATURE_NAME_RIVER_TWILIGHT",
        "FEATURE_NAME_RIVER_IRON",
        "FEATURE_NAME_RIVER_CLEAR"
    };

    public static final String[] MOUNTAIN_RANGE_NAMES = {
        "FEATURE_NAME_MOUNTAIN_IRON_PEAKS",
        "FEATURE_NAME_MOUNTAIN_CRYSTAL_HEIGHTS",
        "FEATURE_NAME_MOUNTAIN_DRAGON_SPINE",
        "FEATURE_NAME_MOUNTAIN_MIST_RANGE",
        "FEATURE_NAME_MOUNTAIN_SHADOW_RIDGE",
        "FEATURE_NAME_MOUNTAIN_FROZEN_PEAKS",
        "FEATURE_NAME_MOUNTAIN_GOLDEN_RANGE",
        "FEATURE_NAME_MOUNTAIN_EMERALD_HEIGHTS",
        "FEATURE_NAME_MOUNTAIN_CLOUD_PEAKS",
        "FEATURE_NAME_MOUNTAIN_OBSIDIAN_RIDGE",
        "FEATURE_NAME_MOUNTAIN_THUNDER_PEAKS",
        "FEATURE_NAME_MOUNTAIN_SILVER_RANGE",
        "FEATURE_NAME_MOUNTAIN_ANCIENT_MOUNTAINS",
        "FEATURE_NAME_MOUNTAIN_STORM_HEIGHTS",
        "FEATURE_NAME_MOUNTAIN_SUN_PEAKS",
        "FEATURE_NAME_MOUNTAIN_ECHO_RIDGE",
        "FEATURE_NAME_MOUNTAIN_WIND_RANGE",
        "FEATURE_NAME_MOUNTAIN_SERPENT_SPINE",
        "FEATURE_NAME_MOUNTAIN_TWILIGHT_PEAKS",
        "FEATURE_NAME_MOUNTAIN_VOLCANIC_RIDGE"
    };

    public static final String[] VALLEY_NAMES = {
        "FEATURE_NAME_VALLEY_GREEN",
        "FEATURE_NAME_VALLEY_SHADOW",
        "FEATURE_NAME_VALLEY_SILENT",
        "FEATURE_NAME_VALLEY_MISTY",
        "FEATURE_NAME_VALLEY_GOLDEN",
        "FEATURE_NAME_VALLEY_LOST",
        "FEATURE_NAME_VALLEY_EMERALD",
        "FEATURE_NAME_VALLEY_HIDDEN",
        "FEATURE_NAME_VALLEY_SUN",
        "FEATURE_NAME_VALLEY_ECHO",
        "FEATURE_NAME_VALLEY_PEACEFUL",
        "FEATURE_NAME_VALLEY_WIND",
        "FEATURE_NAME_VALLEY_FORGOTTEN",
        "FEATURE_NAME_VALLEY_AMBER",
        "FEATURE_NAME_VALLEY_TWILIGHT",
        "FEATURE_NAME_VALLEY_DEEP",
        "FEATURE_NAME_VALLEY_BLOOMING",
        "FEATURE_NAME_VALLEY_WHISPERING",
        "FEATURE_NAME_VALLEY_SERPENT",
        "FEATURE_NAME_VALLEY_CRYSTAL"
    };

    public static final String[] LAKE_BASIN_NAMES = {
        "FEATURE_NAME_LAKE_CRYSTAL",
        "FEATURE_NAME_LAKE_MIRROR",
        "FEATURE_NAME_LAKE_SILVER",
        "FEATURE_NAME_LAKE_DEEP",
        "FEATURE_NAME_LAKE_MOON",
        "FEATURE_NAME_LAKE_EMERALD",
        "FEATURE_NAME_LAKE_STILL",
        "FEATURE_NAME_LAKE_SUNKEN",
        "FEATURE_NAME_LAKE_BLUE",
        "FEATURE_NAME_LAKE_MIST",
        "FEATURE_NAME_LAKE_GOLDEN",
        "FEATURE_NAME_LAKE_SHADOW",
        "FEATURE_NAME_LAKE_PEARL",
        "FEATURE_NAME_LAKE_ECHO",
        "FEATURE_NAME_LAKE_CLEAR",
        "FEATURE_NAME_LAKE_TWILIGHT",
        "FEATURE_NAME_LAKE_STAR",
        "FEATURE_NAME_LAKE_SACRED",
        "FEATURE_NAME_LAKE_OBSIDIAN",
        "FEATURE_NAME_LAKE_AMBER"
    };

    public static final String[] OCEAN_NAMES = {
        "FEATURE_NAME_OCEAN_ABYSSAL",
        "FEATURE_NAME_OCEAN_SAPPHIRE",
        "FEATURE_NAME_OCEAN_STORMY",
        "FEATURE_NAME_OCEAN_TRANQUIL",
        "FEATURE_NAME_OCEAN_AZURE",
        "FEATURE_NAME_OCEAN_VERDANT",
        "FEATURE_NAME_OCEAN_CORAL",
        "FEATURE_NAME_OCEAN_ENDLESS",
        "FEATURE_NAME_OCEAN_COLD",
        "FEATURE_NAME_OCEAN_SUNKEN",
        "FEATURE_NAME_OCEAN_MYSTIC",
        "FEATURE_NAME_OCEAN_TITAN"
    };

    public static final String[] PENINSULA_NAMES = {
        "FEATURE_NAME_PENINSULA_SERPENT",
        "FEATURE_NAME_PENINSULA_SPEAR",
        "FEATURE_NAME_PENINSULA_CRESCENT",
        "FEATURE_NAME_PENINSULA_TALON",
        "FEATURE_NAME_PENINSULA_DRAGON",
        "FEATURE_NAME_PENINSULA_SUN",
        "FEATURE_NAME_PENINSULA_WINDSWEPT",
        "FEATURE_NAME_PENINSULA_EMERALD",
        "FEATURE_NAME_PENINSULA_CLIFF",
        "FEATURE_NAME_PENINSULA_JAGGED",
        "FEATURE_NAME_PENINSULA_SILVER",
        "FEATURE_NAME_PENINSULA_GOLDEN"
    };

    public static final String[] TRENCH_NAMES = {
        "FEATURE_NAME_TRENCH_MARIANA",
        "FEATURE_NAME_TRENCH_ABYSSAL",
        "FEATURE_NAME_TRENCH_HADAL",
        "FEATURE_NAME_TRENCH_ECLIPSE",
        "FEATURE_NAME_TRENCH_VOID",
        "FEATURE_NAME_TRENCH_LEVIATHAN",
        "FEATURE_NAME_TRENCH_CHASM",
        "FEATURE_NAME_TRENCH_OBSIDIAN",
        "FEATURE_NAME_TRENCH_NEPTUNE",
        "FEATURE_NAME_TRENCH_KRAKEN",
        "FEATURE_NAME_TRENCH_MIDNIGHT",
        "FEATURE_NAME_TRENCH_TETHYS"
    };

    public static final String TEMP_FREEZING = "TEMP_FREEZING";
    public static final String TEMP_COLD = "TEMP_COLD";
    public static final String TEMP_CHILLY = "TEMP_CHILLY";
    public static final String TEMP_GOOD = "TEMP_GOOD";
    public static final String TEMP_WARM = "TEMP_WARM";
    public static final String TEMP_HOT = "TEMP_HOT";
    public static final String TEMP_BURNING = "TEMP_BURNING";

    public static final String HUMID_ARID = "HUMID_ARID";
    public static final String HUMID_DRY = "HUMID_DRY";
    public static final String HUMID_NORMAL = "HUMID_NORMAL";
    public static final String HUMID_HUMID = "HUMID_HUMID";
    public static final String HUMID_MOIST = "HUMID_MOIST";
    public static final String HUMID_SATURATED = "HUMID_SATURATED";

    public static final String RESOURCE_PLANT = "RESOURCE_PLANT";
    public static final String RESOURCE_FUNGI = "RESOURCE_FUNGI";
    public static final String RESOURCE_MEAT = "RESOURCE_MEAT";
    public static final String RESOURCE_WATER = "RESOURCE_WATER";
    public static final String RESOURCE_SYRUP = "RESOURCE_SYRUP";
    public static final String RESOURCE_RESIN = "RESOURCE_RESIN";
    public static final String RESOURCE_ROCK = "RESOURCE_ROCK";

    public static final String TIME_DAY = "TIME_DAY";
    public static final String TIME_DUSK = "TIME_DUSK";
    public static final String TIME_NIGHT = "TIME_NIGHT";
    public static final String TIME_DAWN = "TIME_DAWN";
    public static final String TIME_SOLAR_ECLIPSE = "TIME_SOLAR_ECLIPSE";
    public static final String TIME_LUNAR_ECLIPSE = "TIME_LUNAR_ECLIPSE";

    public static final String MOON_NEW = "MOON_NEW";
    public static final String MOON_WAXING_CRESCENT = "MOON_WAXING_CRESCENT";
    public static final String MOON_FIRST_QUARTER = "MOON_FIRST_QUARTER";
    public static final String MOON_WAXING_GIBBOUS = "MOON_WAXING_GIBBOUS";
    public static final String MOON_FULL = "MOON_FULL";
    public static final String MOON_WANING_GIBBOUS = "MOON_WANING_GIBBOUS";
    public static final String MOON_LAST_QUARTER = "MOON_LAST_QUARTER";
    public static final String MOON_WANING_CRESCENT = "MOON_WANING_CRESCENT";

    public static final String SEASON_SPRING = "SEASON_SPRING";
    public static final String SEASON_SUMMER = "SEASON_SUMMER";
    public static final String SEASON_AUTUMN = "SEASON_AUTUMN";
    public static final String SEASON_WINTER = "SEASON_WINTER";

    public static final String WEATHER_CLEAR = "WEATHER_CLEAR";
    public static final String WEATHER_RAIN = "WEATHER_RAIN";
    public static final String WEATHER_SNOW = "WEATHER_SNOW";
    public static final String WEATHER_HEAVY_RAIN = "WEATHER_HEAVY_RAIN";
    public static final String WEATHER_THUNDER = "WEATHER_THUNDER";
    public static final String WEATHER_HEAVY_SNOW = "WEATHER_HEAVY_SNOW";
    public static final String WEATHER_WIND = "WEATHER_WIND";
    public static final String WEATHER_HEAT = "WEATHER_HEAT";
    public static final String WEATHER_FOG = "WEATHER_FOG";
    public static final String WEATHER_FROG = "WEATHER_FROG";
    public static final String WEATHER_BLOOD = "WEATHER_BLOOD";
    public static final String WEATHER_SAND_STORM = "WEATHER_SAND_STORM";
    public static final String WEATHER_PYROCLASTIC_FOG = "WEATHER_PYROCLASTIC_FOG";
    public static final String WEATHER_ACID_RAIN = "WEATHER_ACID_RAIN";

    public static final String STATUS_ALIVE = "STATUS_ALIVE";
    public static final String STATUS_DEAD = "STATUS_DEAD";
    public static final String STATUS_ZOMBIFIED = "STATUS_ZOMBIFIED";

    public static final String MOVE_STATIC = "MOVE_STATIC";
    public static final String MOVE_WANDER = "MOVE_WANDER";
    public static final String MOVE_MARCH = "MOVE_MARCH";
    public static final String MOVE_SPEED = "MOVE_SPEED";
    public static final String MOVE_FLY = "MOVE_FLY";
    public static final String MOVE_PATROL = "MOVE_PATROL";

    public static final String CRITTER_CLASS_ANT = "CRITTER_CLASS_ANT";
    public static final String CRITTER_CLASS_INSECT = "CRITTER_CLASS_INSECT";
    public static final String CRITTER_CLASS_ARACHNID = "CRITTER_CLASS_ARACHNID";
    public static final String CRITTER_CLASS_REPTILE = "CRITTER_CLASS_REPTILE";
    public static final String CRITTER_CLASS_AMPHIBIAN = "CRITTER_CLASS_AMPHIBIAN";
    public static final String CRITTER_CLASS_BIRD = "CRITTER_CLASS_BIRD";
    public static final String CRITTER_CLASS_RODENT = "CRITTER_CLASS_RODENT";
    public static final String CRITTER_CLASS_MAMMAL = "CRITTER_CLASS_MAMMAL";
    public static final String CRITTER_CLASS_FUNGI = "CRITTER_CLASS_FUNGI";
    public static final String CRITTER_CLASS_PLANT = "CRITTER_CLASS_PLANT";
    public static final String CRITTER_CLASS_XENO = "CRITTER_CLASS_XENO";
    public static final String CRITTER_CLASS_MYRIAPOD = "CRITTER_CLASS_MYRIAPOD";

    public static final String BUG_ANT = "BUG_ANT";
    public static final String BUG_APHID = "BUG_APHID";
    public static final String BUG_PARASITE_ANT = "BUG_PARASITE_ANT";
    public static final String BUG_SYMBIOTIC_MITE = "BUG_SYMBIOTIC_MITE";
    public static final String BUG_DERMESTID = "BUG_DERMESTID";
    public static final String BUG_ANT_SCIENTIFIC = "BUG_ANT_SCIENTIFIC";
    public static final String BUG_APHID_SCIENTIFIC = "BUG_APHID_SCIENTIFIC";
    public static final String BUG_PARASITE_ANT_SCIENTIFIC = "BUG_PARASITE_ANT_SCIENTIFIC";
    public static final String BUG_SYMBIOTIC_MITE_SCIENTIFIC = "BUG_SYMBIOTIC_MITE_SCIENTIFIC";
    public static final String BUG_DERMESTID_SCIENTIFIC = "BUG_DERMESTID_SCIENTIFIC";
    public static final String BUG_PARASITIC_MITE = "BUG_PARASITIC_MITE";
    public static final String BUG_PARASITIC_MITE_SCIENTIFIC = "BUG_PARASITIC_MITE_SCIENTIFIC";
    public static final String BUG_COCKROACH = "BUG_COCKROACH";
    public static final String BUG_COCKROACH_SCIENTIFIC = "BUG_COCKROACH_SCIENTIFIC";
    public static final String BUG_BOMBARDIER = "BUG_BOMBARDIER";
    public static final String BUG_BOMBARDIER_SCIENTIFIC = "BUG_BOMBARDIER_SCIENTIFIC";
    public static final String BUG_ANT_LION = "BUG_ANT_LION";
    public static final String BUG_ANT_LION_SCIENTIFIC = "BUG_ANT_LION_SCIENTIFIC";
    public static final String BUG_SPIDER = "BUG_SPIDER";
    public static final String BUG_SPIDER_SCIENTIFIC = "BUG_SPIDER_SCIENTIFIC";
    public static final String BUG_TARANTULA = "BUG_TARANTULA";
    public static final String BUG_TARANTULA_SCIENTIFIC = "BUG_TARANTULA_SCIENTIFIC";

    public static final String CLASS_EGG = "CLASS_EGG";
    public static final String CLASS_LARVA = "CLASS_LARVA";
    public static final String CLASS_PUPA = "CLASS_PUPA";
    public static final String CLASS_WORKER = "CLASS_WORKER";
    public static final String CLASS_SOLDIER = "CLASS_SOLDIER";
    public static final String CLASS_MAJOR = "CLASS_MAJOR";
    public static final String CLASS_DRONE = "CLASS_DRONE";
    public static final String CLASS_PRINCESS = "CLASS_PRINCESS";
    public static final String CLASS_QUEEN = "CLASS_QUEEN";
    public static final String CLASS_DEAD = "CLASS_DEAD";
    public static final String CLASS_ZOMBIE = "CLASS_ZOMBIE";

    public static final String TYPE_EGG = "TYPE_EGG";
    public static final String TYPE_LARVA = "TYPE_LARVA";
    public static final String TYPE_PUPA = "TYPE_PUPA";
    public static final String TYPE_WORKER = "TYPE_WORKER";
    public static final String TYPE_SOLDIER = "TYPE_SOLDIER";
    public static final String TYPE_MAJOR = "TYPE_MAJOR";
    public static final String TYPE_DRONE = "TYPE_DRONE";
    public static final String TYPE_PRINCESS = "TYPE_PRINCESS";
    public static final String TYPE_QUEEN = "TYPE_QUEEN";
    public static final String TYPE_DEAD = "TYPE_DEAD";
    public static final String TYPE_ZOMBIE = "TYPE_ZOMBIE";

    public static final String ROLE_FORAGER = "ROLE_FORAGER";
    public static final String ROLE_NURSE = "ROLE_NURSE";
    public static final String ROLE_BUILDER = "ROLE_BUILDER";
    public static final String ROLE_SCOUT = "ROLE_SCOUT";
    public static final String ROLE_FARMER = "ROLE_FARMER";
    public static final String ROLE_RANCHER = "ROLE_RANCHER";
    public static final String ROLE_GRAVER = "ROLE_GRAVER";
    public static final String ROLE_MINER = "ROLE_MINER";
    public static final String ROLE_COURIER = "ROLE_COURIER";
    public static final String ROLE_POTTER = "ROLE_POTTER";
    public static final String ROLE_WARRIOR = "ROLE_WARRIOR";
    public static final String ROLE_DEFENDER = "ROLE_DEFENDER";
    public static final String ROLE_POLICE = "ROLE_POLICE";
    public static final String ROLE_BOMBER = "ROLE_BOMBER";
    public static final String ROLE_HUNTER = "ROLE_HUNTER";
    public static final String ROLE_BRUTE = "ROLE_BRUTE";
    public static final String ROLE_CARRIER = "ROLE_CARRIER";
    public static final String ROLE_ARTILLERY = "ROLE_ARTILLERY";
    public static final String ROLE_SIEGE = "ROLE_SIEGE";
    public static final String ROLE_BORER = "ROLE_BORER";
    public static final String ROLE_DRONE = "ROLE_DRONE";
    public static final String ROLE_BREEDER = "ROLE_BREEDER";
    public static final String ROLE_DIPLOMAT = "ROLE_DIPLOMAT";
    public static final String ROLE_SPY = "ROLE_SPY";
    public static final String ROLE_LAYER = "ROLE_LAYER";
    public static final String ROLE_RESEARCHER = "ROLE_RESEARCHER";
    public static final String ROLE_COMMANDER = "ROLE_COMMANDER";
    public static final String ROLE_CAPTAIN = "ROLE_CAPTAIN";
    public static final String ROLE_AIR_SUPPORT = "ROLE_AIR_SUPPORT";
    public static final String ROLE_AIR_BOMBER = "ROLE_AIR_BOMBER";
    public static final String ROLE_MILITIA = "ROLE_MILITIA";
    public static final String ROLE_CATCHER = "ROLE_CATCHER";
    public static final String ROLE_CRANE = "ROLE_CRANE";
    public static final String ROLE_TRANSPORT = "ROLE_TRANSPORT";
    public static final String ROLE_ASSISTANT = "ROLE_ASSISTANT";
    public static final String ROLE_ESCORT = "ROLE_ESCORT";
    public static final String ROLE_ENGINEER = "ROLE_ENGINEER";
    public static final String ROLE_SKYTRANS = "ROLE_SKYTRANS";
    public static final String ROLE_EXPLORER = "ROLE_EXPLORER";

    public static final String RANK_ANT = "RANK_ANT";
    public static final String RANK_COLONY = "RANK_COLONY";
    public static final String RANK_COUNTY = "RANK_COUNTY";
    public static final String RANK_DUCHY = "RANK_DUCHY";
    public static final String RANK_KINGDOM = "RANK_KINGDOM";
    public static final String RANK_EMPIRE = "RANK_EMPIRE";
    public static final String RANK_SUPER = "RANK_SUPER";
    public static final String RANK_ULTRA = "RANK_ULTRA";
    public static final String RANK_HYPER = "RANK_HYPER";
    public static final String RANK_MEGA = "RANK_MEGA";
    public static final String RANK_ULTIMATE = "RANK_ULTIMATE";
    public static final String RANK_SUPREME = "RANK_SUPREME";
    public static final String RANK_GIGA = "RANK_GIGA";

    public static final String TIER_0 = "TIER_0";
    public static final String TIER_1 = "TIER_1";
    public static final String TIER_2 = "TIER_2";
    public static final String TIER_3 = "TIER_3";
    public static final String TIER_4 = "TIER_4";
    public static final String TIER_5 = "TIER_5";
    public static final String TIER_6 = "TIER_6";
    public static final String TIER_7 = "TIER_7";
    public static final String TIER_8 = "TIER_8";
    public static final String TIER_9 = "TIER_9";
    public static final String TIER_10 = "TIER_10";
    public static final String TIER_11 = "TIER_11";

    public static final String REPUTATION_AGGRESSIVE = "REPUTATION_AGGRESSIVE";
    public static final String REPUTATION_WARY = "REPUTATION_WARY";
    public static final String REPUTATION_NEUTRAL = "REPUTATION_NEUTRAL";
    public static final String REPUTATION_CORDIAL = "REPUTATION_CORDIAL";
    public static final String REPUTATION_FRIENDLY = "REPUTATION_FRIENDLY";

    public static final String LOYALTY_REBELLIOUS = "LOYALTY_REBELLIOUS";
    public static final String LOYALTY_DISLOYAL = "LOYALTY_DISLOYAL";
    public static final String LOYALTY_COMPLACENT = "LOYALTY_COMPLACENT";
    public static final String LOYALTY_LOYAL = "LOYALTY_LOYAL";
    public static final String LOYALTY_MILITANT = "LOYALTY_MILITANT";

    public static final String DIPLO_MODIFIER_PACT = "DIPLO_MODIFIER_PACT";
    public static final String DIPLO_MODIFIER_BROKEN_PACT = "DIPLO_MODIFIER_BROKEN_PACT";
    public static final String DIPLO_MODIFIER_DECLINED_PACT = "DIPLO_MODIFIER_DECLINED_PACT";
    public static final String DIPLO_MODIFIER_WAR = "DIPLO_MODIFIER_WAR";
    public static final String DIPLO_MODIFIER_TRADE = "DIPLO_MODIFIER_TRADE";
    public static final String DIPLO_MODIFIER_TRADE_REQUEST = "DIPLO_MODIFIER_TRADE_REQUEST";
    public static final String DIPLO_MODIFIER_TRADE_OFFER = "DIPLO_MODIFIER_TRADE_OFFER";
    public static final String DIPLO_MODIFIER_BORDER_FRICTION = "DIPLO_MODIFIER_BORDER_FRICTION";
    public static final String DIPLO_MODIFIER_GRANTED_INDEPENDENCE = "DIPLO_MODIFIER_GRANTED_INDEPENDENCE";
    public static final String DIPLO_MODIFIER_WAS_AT_WAR = "DIPLO_MODIFIER_WAS_AT_WAR";
    public static final String DIPLO_MODIFIER_GENETIC_EXCHANGE = "DIPLO_MODIFIER_GENETIC_EXCHANGE";
    public static final String DIPLO_MODIFIER_WARMONGER = "DIPLO_MODIFIER_WARMONGER";
    public static final String DIPLO_MODIFIER_SAME_SPECIES = "DIPLO_MODIFIER_SAME_SPECIES";
    public static final String DIPLO_MODIFIER_CAUGHT_SPYING = "DIPLO_MODIFIER_CAUGHT_SPYING";
    public static final String DYNASTY_REBELLION_NAME_FMT = "DYNASTY_REBELLION_NAME_FMT";
    public static final String REBELLION_WAR_NAME_FMT = "REBELLION_WAR_NAME_FMT";
    public static final String ALERT_REBELLION_RISK_FMT = "ALERT_REBELLION_RISK_FMT";
    public static final String REBELLION_RESPONSE_TITLE = "REBELLION_RESPONSE_TITLE";
    public static final String REBELLION_RESPONSE_MSG_FMT = "REBELLION_RESPONSE_MSG_FMT";
    public static final String REBELLION_ACTION_FIGHT = "REBELLION_ACTION_FIGHT";
    public static final String REBELLION_ACTION_INDEPENDENCE = "REBELLION_ACTION_INDEPENDENCE";
    public static final String LOG_REBELLION_FORMED_FMT = "LOG_REBELLION_FORMED_FMT";
    public static final String LOG_REBELLION_COLONY_JOINED_FMT = "LOG_REBELLION_COLONY_JOINED_FMT";
    public static final String LOG_REBELLION_INDEPENDENCE_FMT = "LOG_REBELLION_INDEPENDENCE_FMT";
    public static final String GI_MODIFIER_PACT = "GI_MODIFIER_PACT";
    public static final String GI_MODIFIER_GENETIC_EXCHANGE = "GI_MODIFIER_GENETIC_EXCHANGE";
    public static final String GI_TOOLTIP_START = "GI_TOOLTIP_START";
    public static final String GI_MODIFIER_SATELLITE_COLONIES = "GI_MODIFIER_SATELLITE_COLONIES";
    public static final String GI_TOOLTIP_ASSIMILATION_FLOOR = "GI_TOOLTIP_ASSIMILATION_FLOOR";
    public static final String LOYALTY_MODIFIER_TRADE = "LOYALTY_MODIFIER_TRADE";
    public static final String LOYALTY_MODIFIER_TUNNEL = "LOYALTY_MODIFIER_TUNNEL";
    public static final String LOYALTY_MODIFIER_CAPITAL = "LOYALTY_MODIFIER_CAPITAL";
    public static final String LOYALTY_MODIFIER_PHEROMONE_STORM = "LOYALTY_MODIFIER_PHEROMONE_STORM";
    public static final String LOYALTY_MODIFIER_RECENTLY_CONQUERED = "LOYALTY_MODIFIER_RECENTLY_CONQUERED";
    public static final String LOYALTY_MODIFIER_RECENTLY_INTEGRATED = "LOYALTY_MODIFIER_RECENTLY_INTEGRATED";
    public static final String DIPLO_ACTION_FORM_PACT = "DIPLO_ACTION_FORM_PACT";
    public static final String DIPLO_ACTION_REQUEST_PACT = "DIPLO_ACTION_REQUEST_PACT";
    public static final String DIPLO_PACT_REQUEST_TITLE = "DIPLO_PACT_REQUEST_TITLE";
    public static final String DIPLO_PACT_REQUEST_MSG_FMT = "DIPLO_PACT_REQUEST_MSG_FMT";
    public static final String DIPLO_PACT_REQUEST_ACCEPT = "DIPLO_PACT_REQUEST_ACCEPT";
    public static final String DIPLO_PACT_REQUEST_DECLINE = "DIPLO_PACT_REQUEST_DECLINE";
    public static final String DIPLO_PACT_INCOMING_POLICY_SECTION = "DIPLO_PACT_INCOMING_POLICY_SECTION";
    public static final String DIPLO_PACT_INCOMING_POLICY_LABEL = "DIPLO_PACT_INCOMING_POLICY_LABEL";
    public static final String DIPLO_PACT_INCOMING_MANUAL = "DIPLO_PACT_INCOMING_MANUAL";
    public static final String DIPLO_PACT_INCOMING_AUTO_ACCEPT = "DIPLO_PACT_INCOMING_AUTO_ACCEPT";
    public static final String DIPLO_PACT_INCOMING_AUTO_DECLINE = "DIPLO_PACT_INCOMING_AUTO_DECLINE";
    public static final String DIPLO_PACT_REQUEST_SENT_FMT = "DIPLO_PACT_REQUEST_SENT_FMT";
    public static final String DIPLO_PACT_ACCEPTED_FMT = "DIPLO_PACT_ACCEPTED_FMT";
    public static final String DIPLO_PACT_DECLINED_FMT = "DIPLO_PACT_DECLINED_FMT";
    public static final String LOG_PACT_DECLINED_FMT = "LOG_PACT_DECLINED_FMT";
    public static final String DIPLO_ACTION_BREAK_PACT = "DIPLO_ACTION_BREAK_PACT";
    public static final String DIPLO_ACTION_DECLARE_WAR = "DIPLO_ACTION_DECLARE_WAR";
    public static final String DIPLO_WAR_DECLARE_CONFIRM_FMT = "DIPLO_WAR_DECLARE_CONFIRM_FMT";
    public static final String DIPLO_WAR_DECLARED_TITLE = "DIPLO_WAR_DECLARED_TITLE";
    public static final String DIPLO_WAR_DECLARED_MSG_FMT = "DIPLO_WAR_DECLARED_MSG_FMT";
    public static final String DIPLO_NPC_WAR_ALERT_FMT = "DIPLO_NPC_WAR_ALERT_FMT";
    public static final String DIPLO_INTEGRATION_VASSAL_WAR_ALERT_TITLE = "DIPLO_INTEGRATION_VASSAL_WAR_ALERT_TITLE";
    public static final String DIPLO_INTEGRATION_VASSAL_WAR_ALERT_FMT = "DIPLO_INTEGRATION_VASSAL_WAR_ALERT_FMT";
    public static final String DIPLO_INTEGRATION_COMPLETED_TITLE = "DIPLO_INTEGRATION_COMPLETED_TITLE";
    public static final String DIPLO_INTEGRATION_COMPLETED_MSG_FMT = "DIPLO_INTEGRATION_COMPLETED_MSG_FMT";
    public static final String DIPLO_ERROR_PACT_BLOCKS_WAR = "DIPLO_ERROR_PACT_BLOCKS_WAR";
    public static final String DIPLO_ERROR_WAR_COOLDOWN_FMT = "DIPLO_ERROR_WAR_COOLDOWN_FMT";
    public static final String DIPLO_ERROR_PACT_DECLINE_COOLDOWN_FMT = "DIPLO_ERROR_PACT_DECLINE_COOLDOWN_FMT";
    public static final String DIPLO_ERROR_TRADE_DECLINE_COOLDOWN_FMT = "DIPLO_ERROR_TRADE_DECLINE_COOLDOWN_FMT";
    public static final String DIPLO_ERROR_WAR_POPULATION_FMT = "DIPLO_ERROR_WAR_POPULATION_FMT";
    public static final String DIPLO_ERROR_WAR_ACTIVE_MILITARY = "DIPLO_ERROR_WAR_ACTIVE_MILITARY";
    public static final String DIPLO_ERROR_WAR_TARGET_ACTIVE_MILITARY_FMT = "DIPLO_ERROR_WAR_TARGET_ACTIVE_MILITARY_FMT";
    public static final String DIPLO_ERROR_WAR_NO_BORDER = "DIPLO_ERROR_WAR_NO_BORDER";
    public static final String DIPLO_ACTION_TRADE = "DIPLO_ACTION_TRADE";
    public static final String DIPLO_CATEGORY_DIPLOMATIC = "DIPLO_CATEGORY_DIPLOMATIC";
    public static final String DIPLO_CATEGORY_AGGRESSIVE = "DIPLO_CATEGORY_AGGRESSIVE";
    public static final String DIPLO_CATEGORY_SUBVERSIVE = "DIPLO_CATEGORY_SUBVERSIVE";
    public static final String DIPLO_ACTION_REQUEST_TRADE = "DIPLO_ACTION_REQUEST_TRADE";
    public static final String DIPLO_ACTION_SEND_DIPLOMATS = "DIPLO_ACTION_SEND_DIPLOMATS";
    public static final String DIPLO_ACTION_VISIT = "DIPLO_ACTION_VISIT";
    public static final String DIPLO_ACTION_SEND_SPIES = "DIPLO_ACTION_SEND_SPIES";
    public static final String DIPLO_ACTION_INTELLIGENCE = "DIPLO_ACTION_INTELLIGENCE";
    public static final String DIPLO_SEND_SPIES_TITLE = "DIPLO_SEND_SPIES_TITLE";
    public static final String DIPLO_ERROR_NO_SPIES = "DIPLO_ERROR_NO_SPIES";
    public static final String DIPLO_ERROR_NO_SPY_ROLE = "DIPLO_ERROR_NO_SPY_ROLE";
    public static final String INTEL_DOSSIER_TITLE = "INTEL_DOSSIER_TITLE";
    public static final String INTEL_CAP_NO_STEALTH_FMT = "INTEL_CAP_NO_STEALTH_FMT";
    public static final String INTEL_REDACTED = "INTEL_REDACTED";
    public static final String INTEL_LEVEL_FMT = "INTEL_LEVEL_FMT";
    public static final String INTEL_CI_FMT = "INTEL_CI_FMT";
    public static final String INTEL_SPIES_ASSIGNED_FMT = "INTEL_SPIES_ASSIGNED_FMT";
    public static final String INTEL_TIER_1 = "INTEL_TIER_1";
    public static final String INTEL_TIER_2 = "INTEL_TIER_2";
    public static final String INTEL_TIER_3 = "INTEL_TIER_3";
    public static final String INTEL_TIER_4 = "INTEL_TIER_4";
    public static final String INTEL_TIER_5 = "INTEL_TIER_5";
    public static final String INTEL_TIER_6 = "INTEL_TIER_6";
    public static final String INTEL_TIER_7 = "INTEL_TIER_7";
    public static final String INTEL_TIER_8 = "INTEL_TIER_8";
    public static final String INTEL_TIER_9 = "INTEL_TIER_9";
    public static final String INTEL_TIER_10 = "INTEL_TIER_10";
    public static final String LOG_SPY_THEFT_RP_FMT = "LOG_SPY_THEFT_RP_FMT";
    public static final String LOG_SPY_THEFT_RESOURCE_FMT = "LOG_SPY_THEFT_RESOURCE_FMT";
    public static final String LOG_SPY_CAUGHT_FMT = "LOG_SPY_CAUGHT_FMT";
    public static final String LOG_SPY_CAUGHT_OWN_FMT = "LOG_SPY_CAUGHT_OWN_FMT";
    public static final String ROLE_SPY_UPGRADE = "ROLE_SPY_UPGRADE";
    public static final String ROLE_SPY_FLAVOR = "ROLE_SPY_FLAVOR";
    public static final String ROLE_SPY_DESC = "ROLE_SPY_DESC";
    public static final String DIPLO_ACTION_GENETIC_EXCHANGE = "DIPLO_ACTION_GENETIC_EXCHANGE";
    public static final String DIPLO_ACTION_INTEGRATE = "DIPLO_ACTION_INTEGRATE";
    public static final String DIPLO_ACTION_CANCEL_INTEGRATION = "DIPLO_ACTION_CANCEL_INTEGRATION";
    public static final String DIPLO_INTEGRATION_PROGRESS_FMT = "DIPLO_INTEGRATION_PROGRESS_FMT";
    public static final String DIPLO_INTEGRATION_PROGRESS_TOOLTIP_FMT = "DIPLO_INTEGRATION_PROGRESS_TOOLTIP_FMT";
    public static final String DIPLO_ACTION_MANAGE_INTEGRATION_DIPLOMATS = "DIPLO_ACTION_MANAGE_INTEGRATION_DIPLOMATS";
    public static final String DIPLO_INTEGRATION_DIPLOMATS_PROMPT = "DIPLO_INTEGRATION_DIPLOMATS_PROMPT";
    public static final String DIPLO_INTEGRATION_STANCE = "DIPLO_INTEGRATION_STANCE";
    public static final String DIPLO_INTEGRATION_STARTED_FMT = "DIPLO_INTEGRATION_STARTED_FMT";
    public static final String DIPLO_INTEGRATION_INSTANT_FMT = "DIPLO_INTEGRATION_INSTANT_FMT";
    public static final String DIPLO_INTEGRATION_CANCEL_CONFIRM_FMT = "DIPLO_INTEGRATION_CANCEL_CONFIRM_FMT";
    public static final String DIPLO_ERROR_INTEGRATION_ACTIVE = "DIPLO_ERROR_INTEGRATION_ACTIVE";
    public static final String DIPLO_ERROR_INTEGRATION_TARGET_BUSY = "DIPLO_ERROR_INTEGRATION_TARGET_BUSY";
    public static final String DIPLO_ERROR_INTEGRATION_MILITARY = "DIPLO_ERROR_INTEGRATION_MILITARY";
    public static final String DIPLO_ERROR_INTEGRATION_REPUTATION = "DIPLO_ERROR_INTEGRATION_REPUTATION";
    public static final String DIPLO_ERROR_INTEGRATION_DIPLOMATS = "DIPLO_ERROR_INTEGRATION_DIPLOMATS";
    public static final String DIPLO_ERROR_INTEGRATION_BORDER = "DIPLO_ERROR_INTEGRATION_BORDER";
    public static final String DIPLO_ERROR_INTEGRATION_PACT = "DIPLO_ERROR_INTEGRATION_PACT";
    public static final String LOG_INTEGRATION_STARTED_FMT = "LOG_INTEGRATION_STARTED_FMT";
    public static final String LOG_INTEGRATION_COMPLETED_FMT = "LOG_INTEGRATION_COMPLETED_FMT";
    public static final String LOG_INTEGRATION_CANCELLED_FMT = "LOG_INTEGRATION_CANCELLED_FMT";
    public static final String LOG_INTEGRATION_CANCELLED_PLAYER_FMT = "LOG_INTEGRATION_CANCELLED_PLAYER_FMT";
    public static final String DIPLO_SEND_DIPLOMATS_TITLE = "DIPLO_SEND_DIPLOMATS_TITLE";
    public static final String DIPLO_SEND_DIPLOMATS_PROMPT = "DIPLO_SEND_DIPLOMATS_PROMPT";
    public static final String DIPLO_DIPLOMATS_CURRENT_FMT = "DIPLO_DIPLOMATS_CURRENT_FMT";
    public static final String DIPLO_DIPLOMATS_AVAILABLE_FMT = "DIPLO_DIPLOMATS_AVAILABLE_FMT";
    public static final String DIPLO_DIPLOMATS_LIMIT_FMT = "DIPLO_DIPLOMATS_LIMIT_FMT";
    public static final String DIPLO_DIPLOMATS_TARGET_COUNT = "DIPLO_DIPLOMATS_TARGET_COUNT";
    public static final String DIPLO_DIPLOMATS_EACH_FMT = "DIPLO_DIPLOMATS_EACH_FMT";
    public static final String DIPLO_DIPLOMATS_BONUS_PREVIEW_FMT = "DIPLO_DIPLOMATS_BONUS_PREVIEW_FMT";
    public static final String DIPLO_SEND_DIPLOMATS_FOR_FMT = "DIPLO_SEND_DIPLOMATS_FOR_FMT";
    public static final String DIPLO_SEND_DIPLOMATS_SUCCESS_DYNASTY = "DIPLO_SEND_DIPLOMATS_SUCCESS_DYNASTY";
    public static final String DIPLO_SEND_DIPLOMATS_SUCCESS_COLONY = "DIPLO_SEND_DIPLOMATS_SUCCESS_COLONY";
    public static final String DIPLO_ERROR_NO_DIPLOMATS = "DIPLO_ERROR_NO_DIPLOMATS";
    public static final String DIPLO_ERROR_NO_DIPLOMAT_ROLE = "DIPLO_ERROR_NO_DIPLOMAT_ROLE";
    public static final String DIPLO_ERROR_GENETIC_EXCHANGE_ACTIVE = "DIPLO_ERROR_GENETIC_EXCHANGE_ACTIVE";
    public static final String DIPLO_ERROR_GENETIC_EXCHANGE_DRONES = "DIPLO_ERROR_GENETIC_EXCHANGE_DRONES";
    public static final String DIPLO_ERROR_GENETIC_EXCHANGE_BORDER = "DIPLO_ERROR_GENETIC_EXCHANGE_BORDER";
    public static final String DIPLO_ERROR_GENETIC_EXCHANGE_REP = "DIPLO_ERROR_GENETIC_EXCHANGE_REP";
    public static final String DIPLO_ERROR_REPUTATION_STABLE = "DIPLO_ERROR_REPUTATION_STABLE";
    public static final String DIPLO_ERROR_DIPLOMATS_AT_WAR = "DIPLO_ERROR_DIPLOMATS_AT_WAR";
    public static final String DIPLO_ERROR_LOYALTY_STABLE = "DIPLO_ERROR_LOYALTY_STABLE";
    public static final String DIPLO_ERROR_CORDIAL_REQUIRED = "DIPLO_ERROR_CORDIAL_REQUIRED";
    public static final String DIPLO_ERROR_CORDIAL_REQUIRED_REQUEST = "DIPLO_ERROR_CORDIAL_REQUIRED_REQUEST";
    public static final String DIPLO_ERROR_NEUTRAL_REQUIRED = "DIPLO_ERROR_NEUTRAL_REQUIRED";
    public static final String DIPLO_ERROR_LOYALTY_REQUIRED = "DIPLO_ERROR_LOYALTY_REQUIRED";
    public static final String DIPLO_ERROR_NO_BORDER = "DIPLO_ERROR_NO_BORDER";
    public static final String DIPLO_ERROR_ACTIVE_COLONY = "DIPLO_ERROR_ACTIVE_COLONY";
    public static final String DIPLO_ERROR_NO_COLONY = "DIPLO_ERROR_NO_COLONY";
    public static final String DIPLO_TRADE_REQUEST_SENT = "DIPLO_TRADE_REQUEST_SENT";
    public static final String DIPLO_TRADE_OFFER_SENT_FMT = "DIPLO_TRADE_OFFER_SENT_FMT";
    public static final String DIPLO_TRADE_ACCEPTED_FMT = "DIPLO_TRADE_ACCEPTED_FMT";
    public static final String DIPLO_TRADE_DECLINED_FMT = "DIPLO_TRADE_DECLINED_FMT";
    public static final String DIPLO_TRADE_PROPOSAL_TITLE = "DIPLO_TRADE_PROPOSAL_TITLE";
    public static final String DIPLO_TRADE_OFFER_MSG_FMT = "DIPLO_TRADE_OFFER_MSG_FMT";
    public static final String DIPLO_TRADE_REQUEST_MSG_FMT = "DIPLO_TRADE_REQUEST_MSG_FMT";
    public static final String DIPLO_TRADE_PROPOSAL_ACCEPT = "DIPLO_TRADE_PROPOSAL_ACCEPT";
    public static final String DIPLO_TRADE_PROPOSAL_DECLINE = "DIPLO_TRADE_PROPOSAL_DECLINE";
    public static final String DIPLO_ERROR_WARY_REQUIRED_OFFER = "DIPLO_ERROR_WARY_REQUIRED_OFFER";
    public static final String DIPLO_ERROR_NO_TRADE_CARGO = "DIPLO_ERROR_NO_TRADE_CARGO";
    public static final String TRADE_LOAD_ENTRY_FMT = "TRADE_LOAD_ENTRY_FMT";
    public static final String LOG_TRADE_PROPOSAL_ACCEPTED_FMT = "LOG_TRADE_PROPOSAL_ACCEPTED_FMT";
    public static final String LOG_TRADE_PROPOSAL_DECLINED_FMT = "LOG_TRADE_PROPOSAL_DECLINED_FMT";
    public static final String DIPLO_TOOLTIP_BASE = "DIPLO_TOOLTIP_BASE";
    public static final String DIPLO_TOOLTIP_EFFECTIVE = "DIPLO_TOOLTIP_EFFECTIVE";
    public static final String DIPLO_MODIFIER_LINE = "DIPLO_MODIFIER_LINE";
    public static final String DIPLO_MILITARY_STRENGTH = "DIPLO_MILITARY_STRENGTH";
    public static final String LOYALTY_TOOLTIP_BASE = "LOYALTY_TOOLTIP_BASE";
    public static final String LOYALTY_TOOLTIP_EFFECTIVE = "LOYALTY_TOOLTIP_EFFECTIVE";
    public static final String LOYALTY_MODIFIER_LINE = "LOYALTY_MODIFIER_LINE";
    public static final String LOYALTY_MODIFIER_MILITARY_VS_CAPITAL = "LOYALTY_MODIFIER_MILITARY_VS_CAPITAL";
    public static final String LOYALTY_MODIFIER_DISTANCE_FROM_CAPITAL = "LOYALTY_MODIFIER_DISTANCE_FROM_CAPITAL";
    public static final String LOYALTY_MODIFIER_DISTANCE_LINE = "LOYALTY_MODIFIER_DISTANCE_LINE";

    public static final String SPECIES_OMNI = "SPECIES_OMNI";
    public static final String SPECIES_OMNI_SCIENTIFIC = "SPECIES_OMNI_SCIENTIFIC";
    public static final String SPECIES_LEAFCUTTER = "SPECIES_LEAFCUTTER";
    public static final String SPECIES_LEAFCUTTER_SCIENTIFIC = "SPECIES_LEAFCUTTER_SCIENTIFIC";
    public static final String SPECIES_PHARAOH = "SPECIES_PHARAOH";
    public static final String SPECIES_PHARAOH_SCIENTIFIC = "SPECIES_PHARAOH_SCIENTIFIC";
    public static final String SPECIES_MARAUDER = "SPECIES_MARAUDER";
    public static final String SPECIES_MARAUDER_SCIENTIFIC = "SPECIES_MARAUDER_SCIENTIFIC";
    public static final String SPECIES_TRAPJAW = "SPECIES_TRAPJAW";
    public static final String SPECIES_TRAPJAW_SCIENTIFIC = "SPECIES_TRAPJAW_SCIENTIFIC";
    public static final String ASSIMILATED_TRAPJAW_FLAVOR = "ASSIMILATED_TRAPJAW_FLAVOR";
    public static final String ASSIMILATED_TRAPJAW_DESC = "ASSIMILATED_TRAPJAW_DESC";
    public static final String ASSIMILATION_TRAPJAW = "ASSIMILATION_TRAPJAW";
    public static final String ASSIMILATION_TRAPJAW_DESC = "ASSIMILATION_TRAPJAW_DESC";
    public static final String SPECIES_HONEYPOT = "SPECIES_HONEYPOT";
    public static final String SPECIES_HONEYPOT_SCIENTIFIC = "SPECIES_HONEYPOT_SCIENTIFIC";
    public static final String ASSIMILATED_HONEYPOT_FLAVOR = "ASSIMILATED_HONEYPOT_FLAVOR";
    public static final String ASSIMILATED_HONEYPOT_DESC = "ASSIMILATED_HONEYPOT_DESC";
    public static final String ASSIMILATION_HONEYPOT = "ASSIMILATION_HONEYPOT";
    public static final String ASSIMILATION_HONEYPOT_DESC = "ASSIMILATION_HONEYPOT_DESC";
    public static final String SPECIES_TURTLE = "SPECIES_TURTLE";
    public static final String SPECIES_TURTLE_SCIENTIFIC = "SPECIES_TURTLE_SCIENTIFIC";
    public static final String ASSIMILATED_DOORHEAD_FLAVOR = "ASSIMILATED_DOORHEAD_FLAVOR";
    public static final String ASSIMILATED_DOORHEAD_DESC = "ASSIMILATED_DOORHEAD_DESC";
    public static final String ASSIMILATION_DOORHEAD = "ASSIMILATION_DOORHEAD";
    public static final String ASSIMILATION_DOORHEAD_DESC = "ASSIMILATION_DOORHEAD_DESC";
    public static final String SPECIES_CARPENTER = "SPECIES_CARPENTER";
    public static final String SPECIES_CARPENTER_SCIENTIFIC = "SPECIES_CARPENTER_SCIENTIFIC";
    public static final String ASSIMILATED_WOODBURROW_FLAVOR = "ASSIMILATED_WOODBURROW_FLAVOR";
    public static final String ASSIMILATED_WOODBURROW_DESC = "ASSIMILATED_WOODBURROW_DESC";
    public static final String ASSIMILATION_WOODBURROW = "ASSIMILATION_WOODBURROW";
    public static final String ASSIMILATION_WOODBURROW_DESC = "ASSIMILATION_WOODBURROW_DESC";
    public static final String SPECIES_WEAVER = "SPECIES_WEAVER";
    public static final String SPECIES_WEAVER_SCIENTIFIC = "SPECIES_WEAVER_SCIENTIFIC";
    public static final String ASSIMILATED_SILKWEAVE_FLAVOR = "ASSIMILATED_SILKWEAVE_FLAVOR";
    public static final String ASSIMILATED_SILKWEAVE_DESC = "ASSIMILATED_SILKWEAVE_DESC";
    public static final String ASSIMILATION_SILKWEAVE = "ASSIMILATION_SILKWEAVE";
    public static final String ASSIMILATION_SILKWEAVE_DESC = "ASSIMILATION_SILKWEAVE_DESC";
    public static final String SPECIES_FLOODPLAIN = "SPECIES_FLOODPLAIN";
    public static final String SPECIES_FLOODPLAIN_SCIENTIFIC = "SPECIES_FLOODPLAIN_SCIENTIFIC";
    public static final String ASSIMILATED_RAFTING_FLAVOR = "ASSIMILATED_RAFTING_FLAVOR";
    public static final String ASSIMILATED_RAFTING_DESC = "ASSIMILATED_RAFTING_DESC";
    public static final String ASSIMILATION_RAFTING = "ASSIMILATION_RAFTING";
    public static final String ASSIMILATION_RAFTING_DESC = "ASSIMILATION_RAFTING_DESC";
    public static final String SPECIES_FIRE = "SPECIES_FIRE";
    public static final String SPECIES_FIRE_SCIENTIFIC = "SPECIES_FIRE_SCIENTIFIC";
    public static final String ASSIMILATED_FIREVENOM_FLAVOR = "ASSIMILATED_FIREVENOM_FLAVOR";
    public static final String ASSIMILATED_FIREVENOM_DESC = "ASSIMILATED_FIREVENOM_DESC";
    public static final String ASSIMILATION_FIREVENOM = "ASSIMILATION_FIREVENOM";
    public static final String ASSIMILATION_FIREVENOM_DESC = "ASSIMILATION_FIREVENOM_DESC";
    public static final String SPECIES_JET = "SPECIES_JET";
    public static final String SPECIES_JET_SCIENTIFIC = "SPECIES_JET_SCIENTIFIC";
    public static final String ASSIMILATED_JUMPING_FLAVOR = "ASSIMILATED_JUMPING_FLAVOR";
    public static final String ASSIMILATED_JUMPING_DESC = "ASSIMILATED_JUMPING_DESC";
    public static final String ASSIMILATION_JUMPING = "ASSIMILATION_JUMPING";
    public static final String ASSIMILATION_JUMPING_DESC = "ASSIMILATION_JUMPING_DESC";
    public static final String SPECIES_BULLET = "SPECIES_BULLET";
    public static final String SPECIES_BULLET_SCIENTIFIC = "SPECIES_BULLET_SCIENTIFIC";
    public static final String ASSIMILATED_STINGING_FLAVOR = "ASSIMILATED_STINGING_FLAVOR";
    public static final String ASSIMILATED_STINGING_DESC = "ASSIMILATED_STINGING_DESC";
    public static final String ASSIMILATION_STINGING = "ASSIMILATION_STINGING";
    public static final String ASSIMILATION_STINGING_DESC = "ASSIMILATION_STINGING_DESC";
    public static final String SPECIES_ARMY = "SPECIES_ARMY";
    public static final String SPECIES_ARMY_SCIENTIFIC = "SPECIES_ARMY_SCIENTIFIC";
    public static final String ASSIMILATED_SWARMING_FLAVOR = "ASSIMILATED_SWARMING_FLAVOR";
    public static final String ASSIMILATED_SWARMING_DESC = "ASSIMILATED_SWARMING_DESC";
    public static final String ASSIMILATION_SWARMING = "ASSIMILATION_SWARMING";
    public static final String ASSIMILATION_SWARMING_DESC = "ASSIMILATION_SWARMING_DESC";
    public static final String SPECIES_GHOST = "SPECIES_GHOST";
    public static final String SPECIES_GHOST_SCIENTIFIC = "SPECIES_GHOST_SCIENTIFIC";
    public static final String ASSIMILATED_STEALTH_FLAVOR = "ASSIMILATED_STEALTH_FLAVOR";
    public static final String ASSIMILATED_STEALTH_DESC = "ASSIMILATED_STEALTH_DESC";
    public static final String ASSIMILATION_STEALTH = "ASSIMILATION_STEALTH";
    public static final String ASSIMILATION_STEALTH_DESC = "ASSIMILATION_STEALTH_DESC";
    public static final String SPECIES_DRACULA = "SPECIES_DRACULA";
    public static final String SPECIES_DRACULA_SCIENTIFIC = "SPECIES_DRACULA_SCIENTIFIC";
    public static final String ASSIMILATED_FASTBITE_FLAVOR = "ASSIMILATED_FASTBITE_FLAVOR";
    public static final String ASSIMILATED_FASTBITE_DESC = "ASSIMILATED_FASTBITE_DESC";
    public static final String ASSIMILATION_FASTBITE = "ASSIMILATION_FASTBITE";
    public static final String ASSIMILATION_FASTBITE_DESC = "ASSIMILATION_FASTBITE_DESC";
    public static final String SPECIES_SILVER = "SPECIES_SILVER";
    public static final String SPECIES_SILVER_SCIENTIFIC = "SPECIES_SILVER_SCIENTIFIC";
    public static final String ASSIMILATED_HEATRESIST_FLAVOR = "ASSIMILATED_HEATRESIST_FLAVOR";
    public static final String ASSIMILATED_HEATRESIST_DESC = "ASSIMILATED_HEATRESIST_DESC";
    public static final String ASSIMILATION_HEATRESIST = "ASSIMILATION_HEATRESIST";
    public static final String ASSIMILATION_HEATRESIST_DESC = "ASSIMILATION_HEATRESIST_DESC";
    public static final String SPECIES_MARICOPA = "SPECIES_MARICOPA";
    public static final String SPECIES_MARICOPA_SCIENTIFIC = "SPECIES_MARICOPA_SCIENTIFIC";
    public static final String ASSIMILATED_DEADLYVENOM_FLAVOR = "ASSIMILATED_DEADLYVENOM_FLAVOR";
    public static final String ASSIMILATED_DEADLYVENOM_DESC = "ASSIMILATED_DEADLYVENOM_DESC";
    public static final String ASSIMILATION_DEADLYVENOM = "ASSIMILATION_DEADLYVENOM";
    public static final String ASSIMILATION_DEADLYVENOM_DESC = "ASSIMILATION_DEADLYVENOM_DESC";
    public static final String SPECIES_EXPLODING = "SPECIES_EXPLODING";
    public static final String SPECIES_EXPLODING_SCIENTIFIC = "SPECIES_EXPLODING_SCIENTIFIC";
    public static final String ASSIMILATED_SELFDESTRUCT_FLAVOR = "ASSIMILATED_SELFDESTRUCT_FLAVOR";
    public static final String ASSIMILATED_SELFDESTRUCT_DESC = "ASSIMILATED_SELFDESTRUCT_DESC";
    public static final String ASSIMILATION_SELFDESTRUCT = "ASSIMILATION_SELFDESTRUCT";
    public static final String ASSIMILATION_SELFDESTRUCT_DESC = "ASSIMILATION_SELFDESTRUCT_DESC";
    public static final String SPECIES_BULLDOG = "SPECIES_BULLDOG";
    public static final String SPECIES_BULLDOG_SCIENTIFIC = "SPECIES_BULLDOG_SCIENTIFIC";
    public static final String ASSIMILATED_FARSIGHT_FLAVOR = "ASSIMILATED_FARSIGHT_FLAVOR";
    public static final String ASSIMILATED_FARSIGHT_DESC = "ASSIMILATED_FARSIGHT_DESC";
    public static final String ASSIMILATION_FARSIGHT = "ASSIMILATION_FARSIGHT";
    public static final String ASSIMILATION_FARSIGHT_DESC = "ASSIMILATION_FARSIGHT_DESC";
    public static final String SPECIES_SHININGBLACK = "SPECIES_SHININGBLACK";
    public static final String SPECIES_SHININGBLACK_SCIENTIFIC = "SPECIES_SHININGBLACK_SCIENTIFIC";
    public static final String ASSIMILATED_HIVEBUILD_FLAVOR = "ASSIMILATED_HIVEBUILD_FLAVOR";
    public static final String ASSIMILATED_HIVEBUILD_DESC = "ASSIMILATED_HIVEBUILD_DESC";
    public static final String ASSIMILATION_HIVEBUILD = "ASSIMILATION_HIVEBUILD";
    public static final String ASSIMILATION_HIVEBUILD_DESC = "ASSIMILATION_HIVEBUILD_DESC";
    public static final String SPECIES_DESERT = "SPECIES_DESERT";
    public static final String SPECIES_DESERT_SCIENTIFIC = "SPECIES_DESERT_SCIENTIFIC";
    public static final String ASSIMILATED_LOCSENSE_FLAVOR = "ASSIMILATED_LOCSENSE_FLAVOR";
    public static final String ASSIMILATED_LOCSENSE_DESC = "ASSIMILATED_LOCSENSE_DESC";
    public static final String ASSIMILATION_LOCSENSE = "ASSIMILATION_LOCSENSE";
    public static final String ASSIMILATION_LOCSENSE_DESC = "ASSIMILATION_LOCSENSE_DESC";

    public static final String SPECIES_GREEN = "SPECIES_GREEN";
    public static final String SPECIES_GREEN_SCIENTIFIC = "SPECIES_GREEN_SCIENTIFIC";
    public static final String ASSIMILATED_ACIDSPIT_FLAVOR = "ASSIMILATED_ACIDSPIT_FLAVOR";
    public static final String ASSIMILATED_ACIDSPIT_DESC = "ASSIMILATED_ACIDSPIT_DESC";
    public static final String ASSIMILATION_ACIDSPIT = "ASSIMILATION_ACIDSPIT";
    public static final String ASSIMILATION_ACIDSPIT_DESC = "ASSIMILATION_ACIDSPIT_DESC";
    public static final String ASSIMILATED_ASSIMILATION_FLAVOR = "ASSIMILATED_ASSIMILATION_FLAVOR";
    public static final String ASSIMILATED_ASSIMILATION_DESC = "ASSIMILATED_ASSIMILATION_DESC";
    public static final String ASSIMILATION_OMNI = "ASSIMILATION_OMNI";
    public static final String ASSIMILATION_OMNI_DESC = "ASSIMILATION_OMNI_DESC";

    public static final String SPECIES_MATABELE = "SPECIES_MATABELE";
    public static final String SPECIES_MATABELE_SCIENTIFIC = "SPECIES_MATABELE_SCIENTIFIC";
    public static final String ASSIMILATED_MEDIC = "ASSIMILATED_MEDIC";
    public static final String ASSIMILATED_MEDIC_FLAVOR = "ASSIMILATED_MEDIC_FLAVOR";
    public static final String ASSIMILATED_MEDIC_DESC = "ASSIMILATED_MEDIC_DESC";
    public static final String ASSIMILATION_MEDIC = "ASSIMILATION_MEDIC";
    public static final String ASSIMILATION_MEDIC_DESC = "ASSIMILATION_MEDIC_DESC";

    public static final String SPECIES_ACACIA = "SPECIES_ACACIA";
    public static final String SPECIES_ACACIA_SCIENTIFIC = "SPECIES_ACACIA_SCIENTIFIC";
    public static final String ASSIMILATED_SYMBIOSIS = "ASSIMILATED_SYMBIOSIS";
    public static final String ASSIMILATED_SYMBIOSIS_FLAVOR = "ASSIMILATED_SYMBIOSIS_FLAVOR";
    public static final String ASSIMILATED_SYMBIOSIS_DESC = "ASSIMILATED_SYMBIOSIS_DESC";
    public static final String ASSIMILATION_SYMBIOSIS = "ASSIMILATION_SYMBIOSIS";
    public static final String ASSIMILATION_SYMBIOSIS_DESC = "ASSIMILATION_SYMBIOSIS_DESC";

    public static final String SPECIES_SIBERIAN = "SPECIES_SIBERIAN";
    public static final String SPECIES_SIBERIAN_SCIENTIFIC = "SPECIES_SIBERIAN_SCIENTIFIC";
    public static final String ASSIMILATED_COLDRESIST = "ASSIMILATED_COLDRESIST";
    public static final String ASSIMILATED_COLDRESIST_FLAVOR = "ASSIMILATED_COLDRESIST_FLAVOR";
    public static final String ASSIMILATED_COLDRESIST_DESC = "ASSIMILATED_COLDRESIST_DESC";
    public static final String ASSIMILATION_COLDRESIST = "ASSIMILATION_COLDRESIST";
    public static final String ASSIMILATION_COLDRESIST_DESC = "ASSIMILATION_COLDRESIST_DESC";

    public static final String SPECIES_HARVESTER = "SPECIES_HARVESTER";
    public static final String SPECIES_HARVESTER_SCIENTIFIC = "SPECIES_HARVESTER_SCIENTIFIC";
    public static final String ASSIMILATED_GRANARY = "ASSIMILATED_GRANARY";
    public static final String ASSIMILATED_GRANARY_FLAVOR = "ASSIMILATED_GRANARY_FLAVOR";
    public static final String ASSIMILATED_GRANARY_DESC = "ASSIMILATED_GRANARY_DESC";
    public static final String ASSIMILATION_GRANARY = "ASSIMILATION_GRANARY";
    public static final String ASSIMILATION_GRANARY_DESC = "ASSIMILATION_GRANARY_DESC";

    public static final String SPECIES_ARGENTINE = "SPECIES_ARGENTINE";
    public static final String SPECIES_ARGENTINE_SCIENTIFIC = "SPECIES_ARGENTINE_SCIENTIFIC";
    public static final String ASSIMILATED_SUPERCOLONY = "ASSIMILATED_SUPERCOLONY";
    public static final String ASSIMILATED_SUPERCOLONY_FLAVOR = "ASSIMILATED_SUPERCOLONY_FLAVOR";
    public static final String ASSIMILATED_SUPERCOLONY_DESC = "ASSIMILATED_SUPERCOLONY_DESC";
    public static final String ASSIMILATION_SUPERCOLONY = "ASSIMILATION_SUPERCOLONY";
    public static final String ASSIMILATION_SUPERCOLONY_DESC = "ASSIMILATION_SUPERCOLONY_DESC";

    public static final String METHOD_LAND = "METHOD_LAND";
    public static final String METHOD_AIR = "METHOD_AIR";
    public static final String METHOD_SEA = "METHOD_SEA";
    public static final String METHOD_TUNNEL = "METHOD_TUNNEL";

    public static final String EVENT_ECLIPSE_NUPTIAL = "EVENT_ECLIPSE_NUPTIAL";

    // -- GameUnlocks Keys --
    public static final String TYPE_EGG_FLAVOR = "TYPE_EGG_FLAVOR";
    public static final String TYPE_EGG_DESC = "TYPE_EGG_DESC";
    public static final String TYPE_WORKER_FLAVOR = "TYPE_WORKER_FLAVOR";
    public static final String TYPE_WORKER_DESC = "TYPE_WORKER_DESC";
    public static final String TYPE_SOLDIER_FLAVOR = "TYPE_SOLDIER_FLAVOR";
    public static final String TYPE_SOLDIER_DESC = "TYPE_SOLDIER_DESC";
    public static final String TYPE_MAJOR_FLAVOR = "TYPE_MAJOR_FLAVOR";
    public static final String TYPE_MAJOR_DESC = "TYPE_MAJOR_DESC";
    public static final String TYPE_PRINCESS_DRONE = "TYPE_PRINCESS_DRONE";
    public static final String TYPE_PRINCESS_FLAVOR = "TYPE_PRINCESS_FLAVOR";
    public static final String TYPE_PRINCESS_DESC = "TYPE_PRINCESS_DESC";
    public static final String TYPE_QUEEN_FLAVOR = "TYPE_QUEEN_FLAVOR";
    public static final String TYPE_QUEEN_DESC = "TYPE_QUEEN_DESC";

    public static final String ROLE_FORAGER_UPGRADE = "ROLE_FORAGER_UPGRADE";
    public static final String ROLE_FORAGER_FLAVOR = "ROLE_FORAGER_FLAVOR";
    public static final String ROLE_FORAGER_DESC = "ROLE_FORAGER_DESC";
    public static final String ROLE_NURSE_UPGRADE = "ROLE_NURSE_UPGRADE";
    public static final String ROLE_NURSE_FLAVOR = "ROLE_NURSE_FLAVOR";
    public static final String ROLE_NURSE_DESC = "ROLE_NURSE_DESC";
    public static final String ROLE_FARMER_UPGRADE = "ROLE_FARMER_UPGRADE";
    public static final String ROLE_FARMER_FLAVOR = "ROLE_FARMER_FLAVOR";
    public static final String ROLE_FARMER_DESC = "ROLE_FARMER_DESC";
    public static final String ROLE_GRAVER_UPGRADE = "ROLE_GRAVER_UPGRADE";
    public static final String ROLE_GRAVER_FLAVOR = "ROLE_GRAVER_FLAVOR";
    public static final String ROLE_GRAVER_DESC = "ROLE_GRAVER_DESC";
    public static final String ROLE_HUNTER_UPGRADE = "ROLE_HUNTER_UPGRADE";
    public static final String ROLE_HUNTER_FLAVOR = "ROLE_HUNTER_FLAVOR";
    public static final String ROLE_HUNTER_DESC = "ROLE_HUNTER_DESC";
    public static final String ROLE_LAYER_UPGRADE = "ROLE_LAYER_UPGRADE";
    public static final String ROLE_LAYER_FLAVOR = "ROLE_LAYER_FLAVOR";
    public static final String ROLE_LAYER_DESC = "ROLE_LAYER_DESC";
    public static final String ROLE_RANCHER_UPGRADE = "ROLE_RANCHER_UPGRADE";
    public static final String ROLE_RANCHER_FLAVOR = "ROLE_RANCHER_FLAVOR";
    public static final String ROLE_RANCHER_DESC = "ROLE_RANCHER_DESC";
    public static final String ROLE_RESEARCHER_UPGRADE = "ROLE_RESEARCHER_UPGRADE";
    public static final String ROLE_RESEARCHER_FLAVOR = "ROLE_RESEARCHER_FLAVOR";
    public static final String ROLE_RESEARCHER_DESC = "ROLE_RESEARCHER_DESC";
    public static final String ROLE_COMMANDER_UPGRADE = "ROLE_COMMANDER_UPGRADE";
    public static final String ROLE_COMMANDER_FLAVOR = "ROLE_COMMANDER_FLAVOR";
    public static final String ROLE_COMMANDER_DESC = "ROLE_COMMANDER_DESC";
    public static final String ROLE_CAPTAIN_UPGRADE = "ROLE_CAPTAIN_UPGRADE";
    public static final String ROLE_CAPTAIN_FLAVOR = "ROLE_CAPTAIN_FLAVOR";
    public static final String ROLE_CAPTAIN_DESC = "ROLE_CAPTAIN_DESC";
    public static final String ROLE_AIR_SUPPORT_UPGRADE = "ROLE_AIR_SUPPORT_UPGRADE";
    public static final String ROLE_AIR_SUPPORT_FLAVOR = "ROLE_AIR_SUPPORT_FLAVOR";
    public static final String ROLE_AIR_SUPPORT_DESC = "ROLE_AIR_SUPPORT_DESC";
    public static final String ROLE_AIR_BOMBER_UPGRADE = "ROLE_AIR_BOMBER_UPGRADE";
    public static final String ROLE_AIR_BOMBER_FLAVOR = "ROLE_AIR_BOMBER_FLAVOR";
    public static final String ROLE_AIR_BOMBER_DESC = "ROLE_AIR_BOMBER_DESC";
    public static final String ROLE_BUILDER_UPGRADE = "ROLE_BUILDER_UPGRADE";
    public static final String ROLE_BUILDER_FLAVOR = "ROLE_BUILDER_FLAVOR";
    public static final String ROLE_BUILDER_DESC = "ROLE_BUILDER_DESC";
    public static final String ROLE_SCOUT_UPGRADE = "ROLE_SCOUT_UPGRADE";
    public static final String ROLE_SCOUT_FLAVOR = "ROLE_SCOUT_FLAVOR";
    public static final String ROLE_SCOUT_DESC = "ROLE_SCOUT_DESC";
    public static final String ROLE_MINER_UPGRADE = "ROLE_MINER_UPGRADE";
    public static final String ROLE_MINER_FLAVOR = "ROLE_MINER_FLAVOR";
    public static final String ROLE_MINER_DESC = "ROLE_MINER_DESC";
    public static final String ROLE_POTTER_UPGRADE = "ROLE_POTTER_UPGRADE";
    public static final String ROLE_POTTER_FLAVOR = "ROLE_POTTER_FLAVOR";
    public static final String ROLE_POTTER_DESC = "ROLE_POTTER_DESC";
    public static final String ROLE_WARRIOR_UPGRADE = "ROLE_WARRIOR_UPGRADE";
    public static final String ROLE_WARRIOR_FLAVOR = "ROLE_WARRIOR_FLAVOR";
    public static final String ROLE_WARRIOR_DESC = "ROLE_WARRIOR_DESC";
    public static final String ROLE_DEFENDER_UPGRADE = "ROLE_DEFENDER_UPGRADE";
    public static final String ROLE_DEFENDER_FLAVOR = "ROLE_DEFENDER_FLAVOR";
    public static final String ROLE_DEFENDER_DESC = "ROLE_DEFENDER_DESC";
    public static final String ROLE_POLICE_UPGRADE = "ROLE_POLICE_UPGRADE";
    public static final String ROLE_POLICE_FLAVOR = "ROLE_POLICE_FLAVOR";
    public static final String ROLE_POLICE_DESC = "ROLE_POLICE_DESC";
    public static final String ROLE_BOMBER_UPGRADE = "ROLE_BOMBER_UPGRADE";
    public static final String ROLE_BOMBER_FLAVOR = "ROLE_BOMBER_FLAVOR";
    public static final String ROLE_BOMBER_DESC = "ROLE_BOMBER_DESC";
    public static final String ROLE_BRUTE_UPGRADE = "ROLE_BRUTE_UPGRADE";
    public static final String ROLE_BRUTE_FLAVOR = "ROLE_BRUTE_FLAVOR";
    public static final String ROLE_BRUTE_DESC = "ROLE_BRUTE_DESC";
    public static final String ROLE_CARRIER_UPGRADE = "ROLE_CARRIER_UPGRADE";
    public static final String ROLE_CARRIER_FLAVOR = "ROLE_CARRIER_FLAVOR";
    public static final String ROLE_CARRIER_DESC = "ROLE_CARRIER_DESC";
    public static final String ROLE_ARTILLERY_UPGRADE = "ROLE_ARTILLERY_UPGRADE";
    public static final String ROLE_ARTILLERY_FLAVOR = "ROLE_ARTILLERY_FLAVOR";
    public static final String ROLE_ARTILLERY_DESC = "ROLE_ARTILLERY_DESC";
    public static final String ROLE_SIEGE_UPGRADE = "ROLE_SIEGE_UPGRADE";
    public static final String ROLE_SIEGE_FLAVOR = "ROLE_SIEGE_FLAVOR";
    public static final String ROLE_SIEGE_DESC = "ROLE_SIEGE_DESC";
    public static final String ROLE_BREEDER_UPGRADE = "ROLE_BREEDER_UPGRADE";
    public static final String ROLE_BREEDER_FLAVOR = "ROLE_BREEDER_FLAVOR";
    public static final String ROLE_BREEDER_DESC = "ROLE_BREEDER_DESC";
    public static final String ROLE_DIPLOMAT_UPGRADE = "ROLE_DIPLOMAT_UPGRADE";
    public static final String ROLE_DIPLOMAT_FLAVOR = "ROLE_DIPLOMAT_FLAVOR";
    public static final String ROLE_DIPLOMAT_DESC = "ROLE_DIPLOMAT_DESC";
    public static final String ROLE_MILITIA_UPGRADE = "ROLE_MILITIA_UPGRADE";
    public static final String ROLE_MILITIA_FLAVOR = "ROLE_MILITIA_FLAVOR";
    public static final String ROLE_MILITIA_DESC = "ROLE_MILITIA_DESC";
    public static final String ROLE_CATCHER_UPGRADE = "ROLE_CATCHER_UPGRADE";
    public static final String ROLE_CATCHER_FLAVOR = "ROLE_CATCHER_FLAVOR";
    public static final String ROLE_CATCHER_DESC = "ROLE_CATCHER_DESC";
    public static final String ROLE_CRANE_UPGRADE = "ROLE_CRANE_UPGRADE";
    public static final String ROLE_CRANE_FLAVOR = "ROLE_CRANE_FLAVOR";
    public static final String ROLE_CRANE_DESC = "ROLE_CRANE_DESC";
    public static final String ROLE_ASSISTANT_UPGRADE = "ROLE_ASSISTANT_UPGRADE";
    public static final String ROLE_ASSISTANT_FLAVOR = "ROLE_ASSISTANT_FLAVOR";
    public static final String ROLE_ASSISTANT_DESC = "ROLE_ASSISTANT_DESC";
    public static final String ROLE_COURIER_UPGRADE = "ROLE_COURIER_UPGRADE";
    public static final String ROLE_COURIER_FLAVOR = "ROLE_COURIER_FLAVOR";
    public static final String ROLE_COURIER_DESC = "ROLE_COURIER_DESC";
    public static final String ROLE_BORER_UPGRADE = "ROLE_BORER_UPGRADE";
    public static final String ROLE_BORER_FLAVOR = "ROLE_BORER_FLAVOR";
    public static final String ROLE_BORER_DESC = "ROLE_BORER_DESC";
    public static final String ROLE_TRANSPORT_UPGRADE = "ROLE_TRANSPORT_UPGRADE";
    public static final String ROLE_TRANSPORT_FLAVOR = "ROLE_TRANSPORT_FLAVOR";
    public static final String ROLE_TRANSPORT_DESC = "ROLE_TRANSPORT_DESC";
    public static final String ROLE_ESCORT_UPGRADE = "ROLE_ESCORT_UPGRADE";
    public static final String ROLE_ESCORT_FLAVOR = "ROLE_ESCORT_FLAVOR";
    public static final String ROLE_ESCORT_DESC = "ROLE_ESCORT_DESC";
    public static final String ROLE_ENGINEER_UPGRADE = "ROLE_ENGINEER_UPGRADE";
    public static final String ROLE_ENGINEER_FLAVOR = "ROLE_ENGINEER_FLAVOR";
    public static final String ROLE_ENGINEER_DESC = "ROLE_ENGINEER_DESC";
    public static final String ROLE_SKYTRANS_UPGRADE = "ROLE_SKYTRANS_UPGRADE";
    public static final String ROLE_SKYTRANS_FLAVOR = "ROLE_SKYTRANS_FLAVOR";
    public static final String ROLE_SKYTRANS_DESC = "ROLE_SKYTRANS_DESC";
    public static final String ROLE_EXPLORER_UPGRADE = "ROLE_EXPLORER_UPGRADE";
    public static final String ROLE_EXPLORER_FLAVOR = "ROLE_EXPLORER_FLAVOR";
    public static final String ROLE_EXPLORER_DESC = "ROLE_EXPLORER_DESC";

    public static final String ABILITY_RESEARCH_FLAVOR = "ABILITY_RESEARCH_FLAVOR";
    public static final String ABILITY_RESEARCH_DESC = "ABILITY_RESEARCH_DESC";
    public static final String ABILITY_BUILD_FLAVOR = "ABILITY_BUILD_FLAVOR";
    public static final String ABILITY_BUILD_DESC = "ABILITY_BUILD_DESC";
    public static final String ABILITY_SPREAD_FLAVOR = "ABILITY_SPREAD_FLAVOR";
    public static final String ABILITY_SPREAD_DESC = "ABILITY_SPREAD_DESC";
    public static final String ABILITY_RESIN_FLAVOR = "ABILITY_RESIN_FLAVOR";
    public static final String ABILITY_RESIN_DESC = "ABILITY_RESIN_DESC";
    public static final String ABILITY_SYNERGY_FLAVOR = "ABILITY_SYNERGY_FLAVOR";
    public static final String ABILITY_SYNERGY_DESC = "ABILITY_SYNERGY_DESC";
    public static final String ABILITY_ASSIMILATION_FLAVOR = "ABILITY_ASSIMILATION_FLAVOR";
    public static final String ABILITY_ASSIMILATION_DESC = "ABILITY_ASSIMILATION_DESC";
    public static final String ABILITY_FORCED_FLIGHT_FLAVOR = "ABILITY_FORCED_FLIGHT_FLAVOR";
    public static final String ABILITY_DYNASTY_FLAVOR = "ABILITY_DYNASTY_FLAVOR";
    public static final String ABILITY_DYNASTY_DESC = "ABILITY_DYNASTY_DESC";
    public static final String ABILITY_TRADE_FLAVOR = "ABILITY_TRADE_FLAVOR";
    public static final String ABILITY_TRADE_DESC = "ABILITY_TRADE_DESC";
    public static final String ABILITY_SPREAD_2_FLAVOR = "ABILITY_SPREAD_2_FLAVOR";
    public static final String ABILITY_SPREAD_2_DESC = "ABILITY_SPREAD_2_DESC";
    public static final String ABILITY_AUTOMATION_FLAVOR = "ABILITY_AUTOMATION_FLAVOR";
    public static final String ABILITY_AUTOMATION_DESC = "ABILITY_AUTOMATION_DESC";
    public static final String ABILITY_AUTO_TUNNELS_FLAVOR = "ABILITY_AUTO_TUNNELS_FLAVOR";
    public static final String ABILITY_AUTO_TUNNELS_DESC = "ABILITY_AUTO_TUNNELS_DESC";
    public static final String ABILITY_AUTO_DIPLOMACY_FLAVOR = "ABILITY_AUTO_DIPLOMACY_FLAVOR";
    public static final String ABILITY_AUTO_DIPLOMACY_DESC = "ABILITY_AUTO_DIPLOMACY_DESC";
    public static final String ABILITY_AUTO_LOGISTICS_FLAVOR = "ABILITY_AUTO_LOGISTICS_FLAVOR";
    public static final String ABILITY_AUTO_LOGISTICS_DESC = "ABILITY_AUTO_LOGISTICS_DESC";
    public static final String ABILITY_SUBTYPE_HATCH_FLAVOR = "ABILITY_SUBTYPE_HATCH_FLAVOR";
    public static final String ABILITY_SUBTYPE_HATCH_DESC = "ABILITY_SUBTYPE_HATCH_DESC";
    public static final String ABILITY_TUNNELS_FLAVOR = "ABILITY_TUNNELS_FLAVOR";
    public static final String ABILITY_TUNNELS_DESC = "ABILITY_TUNNELS_DESC";
    public static final String ABILITY_BRIDGES_FLAVOR = "ABILITY_BRIDGES_FLAVOR";
    public static final String ABILITY_BRIDGES_DESC = "ABILITY_BRIDGES_DESC";
    public static final String ABILITY_BILATERAL_TRADE_FLAVOR = "ABILITY_BILATERAL_TRADE_FLAVOR";
    public static final String ABILITY_BILATERAL_TRADE_DESC = "ABILITY_BILATERAL_TRADE_DESC";
    public static final String ABILITY_MANAGEMENT_FLAVOR = "ABILITY_MANAGEMENT_FLAVOR";
    public static final String ABILITY_MANAGEMENT_DESC = "ABILITY_MANAGEMENT_DESC";
    public static final String ABILITY_MASS_FLIGHT_FLAVOR = "ABILITY_MASS_FLIGHT_FLAVOR";
    public static final String ABILITY_CLONING_FLAVOR = "ABILITY_CLONING_FLAVOR";
    public static final String ABILITY_CLONING_DESC = "ABILITY_CLONING_DESC";
    public static final String ABILITY_PARASITIC_MITE_ALERT_FLAVOR = "ABILITY_PARASITIC_MITE_ALERT_FLAVOR";
    public static final String ABILITY_PARASITIC_MITE_ALERT_DESC = "ABILITY_PARASITIC_MITE_ALERT_DESC";
    public static final String ABILITY_CATCH_SYMBIOTIC_MITE_FLAVOR = "ABILITY_CATCH_SYMBIOTIC_MITE_FLAVOR";
    public static final String ABILITY_CATCH_SYMBIOTIC_MITE_DESC = "ABILITY_CATCH_SYMBIOTIC_MITE_DESC";
    public static final String ABILITY_CATCH_DERMESTID_FLAVOR = "ABILITY_CATCH_DERMESTID_FLAVOR";
    public static final String ABILITY_CATCH_DERMESTID_DESC = "ABILITY_CATCH_DERMESTID_DESC";
    public static final String STAT_DIPLOMAT_PRESSURE_2 = "STAT_DIPLOMAT_PRESSURE_2";
    public static final String STAT_DIPLOMAT_PRESSURE_2_FLAVOR = "STAT_DIPLOMAT_PRESSURE_2_FLAVOR";
    public static final String STAT_DIPLOMAT_PRESSURE_2_DESC = "STAT_DIPLOMAT_PRESSURE_2_DESC";
    public static final String STAT_DIPLOMAT_PRESSURE_3 = "STAT_DIPLOMAT_PRESSURE_3";
    public static final String STAT_DIPLOMAT_PRESSURE_3_FLAVOR = "STAT_DIPLOMAT_PRESSURE_3_FLAVOR";
    public static final String STAT_DIPLOMAT_PRESSURE_3_DESC = "STAT_DIPLOMAT_PRESSURE_3_DESC";
    public static final String ABILITY_ABILITY_FLAVOR = "ABILITY_ABILITY_FLAVOR";
    public static final String ABILITY_ABILITY_DESC = "ABILITY_ABILITY_DESC";

    public static final String STAT_SKELETON_FLAVOR = "STAT_SKELETON_FLAVOR";
    public static final String STAT_SKELETON_DESC = "STAT_SKELETON_DESC";
    public static final String STAT_ACID_FLAVOR = "STAT_ACID_FLAVOR";
    public static final String STAT_ACID_DESC = "STAT_ACID_DESC";
    public static final String STAT_LONGEVITY_FLAVOR = "STAT_LONGEVITY_FLAVOR";
    public static final String STAT_LONGEVITY_DESC = "STAT_LONGEVITY_DESC";
    public static final String STAT_LONGEVITY_2_FLAVOR = "STAT_LONGEVITY_2_FLAVOR";
    public static final String STAT_LONGEVITY_2_DESC = "STAT_LONGEVITY_2_DESC";
    public static final String STAT_LONGEVITY_3_FLAVOR = "STAT_LONGEVITY_3_FLAVOR";
    public static final String STAT_LONGEVITY_3_DESC = "STAT_LONGEVITY_3_DESC";
    public static final String STAT_RESEARCH_1_FLAVOR = "STAT_RESEARCH_1_FLAVOR";
    public static final String STAT_RESEARCH_1_DESC = "STAT_RESEARCH_1_DESC";
    public static final String STAT_RESEARCH_2_FLAVOR = "STAT_RESEARCH_2_FLAVOR";
    public static final String STAT_RESEARCH_2_DESC = "STAT_RESEARCH_2_DESC";
    public static final String STAT_RESEARCH_3_FLAVOR = "STAT_RESEARCH_3_FLAVOR";
    public static final String STAT_RESEARCH_3_DESC = "STAT_RESEARCH_3_DESC";
    public static final String STAT_GROWTH_1_FLAVOR = "STAT_GROWTH_1_FLAVOR";
    public static final String STAT_GROWTH_1_DESC = "STAT_GROWTH_1_DESC";
    public static final String STAT_GROWTH_2_FLAVOR = "STAT_GROWTH_2_FLAVOR";
    public static final String STAT_GROWTH_2_DESC = "STAT_GROWTH_2_DESC";
    public static final String STAT_GROWTH_3_FLAVOR = "STAT_GROWTH_3_FLAVOR";
    public static final String STAT_GROWTH_3_DESC = "STAT_GROWTH_3_DESC";
    public static final String STAT_THIRST_1_FLAVOR = "STAT_THIRST_1_FLAVOR";
    public static final String STAT_THIRST_1_DESC = "STAT_THIRST_1_DESC";
    public static final String STAT_THIRST_2_FLAVOR = "STAT_THIRST_2_FLAVOR";
    public static final String STAT_THIRST_2_DESC = "STAT_THIRST_2_DESC";
    public static final String STAT_LOGISTICS_1_FLAVOR = "STAT_LOGISTICS_1_FLAVOR";
    public static final String STAT_LOGISTICS_1_DESC = "STAT_LOGISTICS_1_DESC";
    public static final String STAT_PASSIVE_1_FLAVOR = "STAT_PASSIVE_1_FLAVOR";
    public static final String STAT_PASSIVE_1_DESC = "STAT_PASSIVE_1_DESC";
    public static final String STAT_LAYING_1_FLAVOR = "STAT_LAYING_1_FLAVOR";
    public static final String STAT_LAYING_1_DESC = "STAT_LAYING_1_DESC";
    public static final String STAT_LAYING_2_FLAVOR = "STAT_LAYING_2_FLAVOR";
    public static final String STAT_LAYING_2_DESC = "STAT_LAYING_2_DESC";
    public static final String STAT_LAYING_3_FLAVOR = "STAT_LAYING_3_FLAVOR";
    public static final String STAT_LAYING_3_DESC = "STAT_LAYING_3_DESC";
    public static final String STAT_SCOUTING_1_FLAVOR = "STAT_SCOUTING_1_FLAVOR";
    public static final String STAT_SCOUTING_1_DESC = "STAT_SCOUTING_1_DESC";
    public static final String STAT_SCOUTING_2_FLAVOR = "STAT_SCOUTING_2_FLAVOR";
    public static final String STAT_SCOUTING_2_DESC = "STAT_SCOUTING_2_DESC";
    public static final String STAT_SCOUTING_3_FLAVOR = "STAT_SCOUTING_3_FLAVOR";
    public static final String STAT_SCOUTING_3_DESC = "STAT_SCOUTING_3_DESC";
    public static final String STAT_FARMING_1_FLAVOR = "STAT_FARMING_1_FLAVOR";
    public static final String STAT_FARMING_1_DESC = "STAT_FARMING_1_DESC";
    public static final String STAT_FARMING_2_FLAVOR = "STAT_FARMING_2_FLAVOR";
    public static final String STAT_FARMING_2_DESC = "STAT_FARMING_2_DESC";
    public static final String STAT_FARMING_3_FLAVOR = "STAT_FARMING_3_FLAVOR";
    public static final String STAT_FARMING_3_DESC = "STAT_FARMING_3_DESC";
    public static final String STAT_CARNIVORY_1 = "STAT_CARNIVORY_1";
    public static final String STAT_CARNIVORY_1_FLAVOR = "STAT_CARNIVORY_1_FLAVOR";
    public static final String STAT_CARNIVORY_1_DESC = "STAT_CARNIVORY_1_DESC";
    public static final String STAT_CARNIVORY_2 = "STAT_CARNIVORY_2";
    public static final String STAT_CARNIVORY_2_FLAVOR = "STAT_CARNIVORY_2_FLAVOR";
    public static final String STAT_CARNIVORY_2_DESC = "STAT_CARNIVORY_2_DESC";
    public static final String STAT_CARNIVORY_3 = "STAT_CARNIVORY_3";
    public static final String STAT_CARNIVORY_3_FLAVOR = "STAT_CARNIVORY_3_FLAVOR";
    public static final String STAT_CARNIVORY_3_DESC = "STAT_CARNIVORY_3_DESC";
    public static final String STAT_CONTAMINATION_1_FLAVOR = "STAT_CONTAMINATION_1_FLAVOR";
    public static final String STAT_CONTAMINATION_1_DESC = "STAT_CONTAMINATION_1_DESC";
    public static final String STAT_CONTAMINATION_2_FLAVOR = "STAT_CONTAMINATION_2_FLAVOR";
    public static final String STAT_CONTAMINATION_2_DESC = "STAT_CONTAMINATION_2_DESC";
    public static final String STAT_CONTAMINATION_3_FLAVOR = "STAT_CONTAMINATION_3_FLAVOR";
    public static final String STAT_CONTAMINATION_3_DESC = "STAT_CONTAMINATION_3_DESC";
    public static final String STAT_SYMBIOTIC_MITE_1_FLAVOR = "STAT_SYMBIOTIC_MITE_1_FLAVOR";
    public static final String STAT_SYMBIOTIC_MITE_1_DESC = "STAT_SYMBIOTIC_MITE_1_DESC";
    public static final String STAT_DERMESTID_1_FLAVOR = "STAT_DERMESTID_1_FLAVOR";
    public static final String STAT_DERMESTID_1_DESC = "STAT_DERMESTID_1_DESC";
    public static final String STAT_GRAVING_1_FLAVOR = "STAT_GRAVING_1_FLAVOR";
    public static final String STAT_GRAVING_1_DESC = "STAT_GRAVING_1_DESC";
    public static final String STAT_GRAVING_2_FLAVOR = "STAT_GRAVING_2_FLAVOR";
    public static final String STAT_GRAVING_2_DESC = "STAT_GRAVING_2_DESC";
    public static final String STAT_GRAVING_3_FLAVOR = "STAT_GRAVING_3_FLAVOR";
    public static final String STAT_GRAVING_3_DESC = "STAT_GRAVING_3_DESC";
    public static final String STAT_POLICING_1_FLAVOR = "STAT_POLICING_1_FLAVOR";
    public static final String STAT_POLICING_1_DESC = "STAT_POLICING_1_DESC";
    public static final String STAT_POLICING_2_FLAVOR = "STAT_POLICING_2_FLAVOR";
    public static final String STAT_POLICING_2_DESC = "STAT_POLICING_2_DESC";
    public static final String STAT_POLICING_3_FLAVOR = "STAT_POLICING_3_FLAVOR";
    public static final String STAT_POLICING_3_DESC = "STAT_POLICING_3_DESC";
    public static final String STAT_HEX_SUSTAIN_FLAVOR = "STAT_HEX_SUSTAIN_FLAVOR";
    public static final String STAT_HEX_SUSTAIN_DESC = "STAT_HEX_SUSTAIN_DESC";
    public static final String STAT_WORKER_SPEED_2_FLAVOR = "STAT_WORKER_SPEED_2_FLAVOR";
    public static final String STAT_WORKER_SPEED_2_DESC = "STAT_WORKER_SPEED_2_DESC";
    public static final String STAT_HEALTH_1_FLAVOR = "STAT_HEALTH_1_FLAVOR";
    public static final String STAT_HEALTH_1_DESC = "STAT_HEALTH_1_DESC";
    public static final String STAT_ATTACK_1_FLAVOR = "STAT_ATTACK_1_FLAVOR";
    public static final String STAT_ATTACK_1_DESC = "STAT_ATTACK_1_DESC";
    public static final String STAT_DEFENSE_1_FLAVOR = "STAT_DEFENSE_1_FLAVOR";
    public static final String STAT_DEFENSE_1_DESC = "STAT_DEFENSE_1_DESC";
    public static final String STAT_HEALTH_2_FLAVOR = "STAT_HEALTH_2_FLAVOR";
    public static final String STAT_HEALTH_2_DESC = "STAT_HEALTH_2_DESC";
    public static final String STAT_ATTACK_2_FLAVOR = "STAT_ATTACK_2_FLAVOR";
    public static final String STAT_ATTACK_2_DESC = "STAT_ATTACK_2_DESC";
    public static final String STAT_DEFENSE_2_FLAVOR = "STAT_DEFENSE_2_FLAVOR";
    public static final String STAT_DEFENSE_2_DESC = "STAT_DEFENSE_2_DESC";
    public static final String STAT_ATTACK_SPEED_1_FLAVOR = "STAT_ATTACK_SPEED_1_FLAVOR";
    public static final String STAT_ATTACK_SPEED_1_DESC = "STAT_ATTACK_SPEED_1_DESC";

    public static final String STAT_CAT_OVERWORLD = "STAT_CAT_OVERWORLD";
    public static final String STAT_HEX_DEPLETION = "STAT_HEX_DEPLETION";
    public static final String STAT_HEX_SOURCES_FOUND = "STAT_HEX_SOURCES_FOUND";
    public static final String STAT_HEX_MAX_EFFICIENCY_DISTANCE = "STAT_HEX_MAX_EFFICIENCY_DISTANCE";
    public static final String STAT_LOCAL_HEX_NOTE_CAT = "STAT_LOCAL_HEX_NOTE_CAT";
    public static final String STAT_LOCAL_HEX_DYNASTY_HINT = "STAT_LOCAL_HEX_DYNASTY_HINT";
    public static final String UNIT_STAT_WORKER_MARCH = "UNIT_STAT_WORKER_MARCH";
    public static final String UNIT_STAT_WORKER_MARCH_DESC = "UNIT_STAT_WORKER_MARCH_DESC";

    public static final String ASSIMILATED_FARMING_FLAVOR = "ASSIMILATED_FARMING_FLAVOR";
    public static final String ASSIMILATED_FARMING_DESC = "ASSIMILATED_FARMING_DESC";
    public static final String ASSIMILATED_MULTIQUEEN_FLAVOR = "ASSIMILATED_MULTIQUEEN_FLAVOR";
    public static final String ASSIMILATED_MULTIQUEEN_DESC = "ASSIMILATED_MULTIQUEEN_DESC";

    public static final String ROYAL_CHAMBER_0 = "ROYAL_CHAMBER_0";
    public static final String ROYAL_CHAMBER_0_DESC = "ROYAL_CHAMBER_0_DESC";
    public static final String EGG_CHAMBER_0 = "EGG_CHAMBER_0";
    public static final String EGG_CHAMBER_0_DESC = "EGG_CHAMBER_0_DESC";
    public static final String MUSHROOM_CHAMBER_0 = "MUSHROOM_CHAMBER_0";
    public static final String MUSHROOM_CHAMBER_0_DESC = "MUSHROOM_CHAMBER_0_DESC";
    public static final String PLANT_CHAMBER_0 = "PLANT_CHAMBER_0";
    public static final String PLANT_CHAMBER_0_DESC = "PLANT_CHAMBER_0_DESC";
    public static final String WATER_RESERVOIR_0 = "WATER_RESERVOIR_0";
    public static final String WATER_RESERVOIR_0_DESC = "WATER_RESERVOIR_0_DESC";
    public static final String MEAT_CHAMBER_0 = "MEAT_CHAMBER_0";
    public static final String MEAT_CHAMBER_0_DESC = "MEAT_CHAMBER_0_DESC";
    public static final String SYRUP_RESERVOIR_0 = "SYRUP_RESERVOIR_0";
    public static final String SYRUP_RESERVOIR_0_DESC = "SYRUP_RESERVOIR_0_DESC";
    public static final String ROCK_WAREHOUSE_0 = "ROCK_WAREHOUSE_0";
    public static final String ROCK_WAREHOUSE_0_DESC = "ROCK_WAREHOUSE_0_DESC";
    public static final String RESIN_RESERVOIR_0 = "RESIN_RESERVOIR_0";
    public static final String RESIN_RESERVOIR_0_DESC = "RESIN_RESERVOIR_0_DESC";

    public static final String ROYAL_CHAMBER_1 = "ROYAL_CHAMBER_1";
    public static final String ROYAL_CHAMBER_1_DESC = "ROYAL_CHAMBER_1_DESC";
    public static final String EGG_CHAMBER_1 = "EGG_CHAMBER_1";
    public static final String EGG_CHAMBER_1_DESC = "EGG_CHAMBER_1_DESC";
    public static final String MUSHROOM_CHAMBER_1 = "MUSHROOM_CHAMBER_1";
    public static final String MUSHROOM_CHAMBER_1_DESC = "MUSHROOM_CHAMBER_1_DESC";
    public static final String PLANT_CHAMBER_1 = "PLANT_CHAMBER_1";
    public static final String PLANT_CHAMBER_1_DESC = "PLANT_CHAMBER_1_DESC";
    public static final String WATER_RESERVOIR_1 = "WATER_RESERVOIR_1";
    public static final String WATER_RESERVOIR_1_DESC = "WATER_RESERVOIR_1_DESC";
    public static final String MEAT_CHAMBER_1 = "MEAT_CHAMBER_1";
    public static final String MEAT_CHAMBER_1_DESC = "MEAT_CHAMBER_1_DESC";
    public static final String SYRUP_RESERVOIR_1 = "SYRUP_RESERVOIR_1";
    public static final String SYRUP_RESERVOIR_1_DESC = "SYRUP_RESERVOIR_1_DESC";
    public static final String ROCK_WAREHOUSE_1 = "ROCK_WAREHOUSE_1";
    public static final String ROCK_WAREHOUSE_1_DESC = "ROCK_WAREHOUSE_1_DESC";
    public static final String RESIN_RESERVOIR_1 = "RESIN_RESERVOIR_1";
    public static final String RESIN_RESERVOIR_1_DESC = "RESIN_RESERVOIR_1_DESC";

    public static final String ROYAL_CHAMBER_2 = "ROYAL_CHAMBER_2";
    public static final String ROYAL_CHAMBER_2_DESC = "ROYAL_CHAMBER_2_DESC";
    public static final String EGG_CHAMBER_2 = "EGG_CHAMBER_2";
    public static final String EGG_CHAMBER_2_DESC = "EGG_CHAMBER_2_DESC";
    public static final String MUSHROOM_CHAMBER_2 = "MUSHROOM_CHAMBER_2";
    public static final String MUSHROOM_CHAMBER_2_DESC = "MUSHROOM_CHAMBER_2_DESC";
    public static final String PLANT_CHAMBER_2 = "PLANT_CHAMBER_2";
    public static final String PLANT_CHAMBER_2_DESC = "PLANT_CHAMBER_2_DESC";
    public static final String WATER_RESERVOIR_2 = "WATER_RESERVOIR_2";
    public static final String WATER_RESERVOIR_2_DESC = "WATER_RESERVOIR_2_DESC";
    public static final String MEAT_CHAMBER_2 = "MEAT_CHAMBER_2";
    public static final String MEAT_CHAMBER_2_DESC = "MEAT_CHAMBER_2_DESC";
    public static final String SYRUP_RESERVOIR_2 = "SYRUP_RESERVOIR_2";
    public static final String SYRUP_RESERVOIR_2_DESC = "SYRUP_RESERVOIR_2_DESC";
    public static final String ROCK_WAREHOUSE_2 = "ROCK_WAREHOUSE_2";
    public static final String ROCK_WAREHOUSE_2_DESC = "ROCK_WAREHOUSE_2_DESC";
    public static final String RESIN_RESERVOIR_2 = "RESIN_RESERVOIR_2";
    public static final String RESIN_RESERVOIR_2_DESC = "RESIN_RESERVOIR_2_DESC";

    public static final String ROYAL_CHAMBER_3 = "ROYAL_CHAMBER_3";
    public static final String ROYAL_CHAMBER_3_DESC = "ROYAL_CHAMBER_3_DESC";
    public static final String EGG_CHAMBER_3 = "EGG_CHAMBER_3";
    public static final String EGG_CHAMBER_3_DESC = "EGG_CHAMBER_3_DESC";
    public static final String MUSHROOM_CHAMBER_3 = "MUSHROOM_CHAMBER_3";
    public static final String MUSHROOM_CHAMBER_3_DESC = "MUSHROOM_CHAMBER_3_DESC";
    public static final String PLANT_CHAMBER_3 = "PLANT_CHAMBER_3";
    public static final String PLANT_CHAMBER_3_DESC = "PLANT_CHAMBER_3_DESC";
    public static final String WATER_RESERVOIR_3 = "WATER_RESERVOIR_3";
    public static final String WATER_RESERVOIR_3_DESC = "WATER_RESERVOIR_3_DESC";
    public static final String MEAT_CHAMBER_3 = "MEAT_CHAMBER_3";
    public static final String MEAT_CHAMBER_3_DESC = "MEAT_CHAMBER_3_DESC";
    public static final String SYRUP_RESERVOIR_3 = "SYRUP_RESERVOIR_3";
    public static final String SYRUP_RESERVOIR_3_DESC = "SYRUP_RESERVOIR_3_DESC";
    public static final String ROCK_WAREHOUSE_3 = "ROCK_WAREHOUSE_3";
    public static final String ROCK_WAREHOUSE_3_DESC = "ROCK_WAREHOUSE_3_DESC";
    public static final String RESIN_RESERVOIR_3 = "RESIN_RESERVOIR_3";
    public static final String RESIN_RESERVOIR_3_DESC = "RESIN_RESERVOIR_3_DESC";

    public static final String ROYAL_CHAMBER_4 = "ROYAL_CHAMBER_4";
    public static final String ROYAL_CHAMBER_4_DESC = "ROYAL_CHAMBER_4_DESC";
    public static final String EGG_CHAMBER_4 = "EGG_CHAMBER_4";
    public static final String EGG_CHAMBER_4_DESC = "EGG_CHAMBER_4_DESC";
    public static final String MUSHROOM_CHAMBER_4 = "MUSHROOM_CHAMBER_4";
    public static final String MUSHROOM_CHAMBER_4_DESC = "MUSHROOM_CHAMBER_4_DESC";
    public static final String PLANT_CHAMBER_4 = "PLANT_CHAMBER_4";
    public static final String PLANT_CHAMBER_4_DESC = "PLANT_CHAMBER_4_DESC";
    public static final String WATER_RESERVOIR_4 = "WATER_RESERVOIR_4";
    public static final String WATER_RESERVOIR_4_DESC = "WATER_RESERVOIR_4_DESC";
    public static final String MEAT_CHAMBER_4 = "MEAT_CHAMBER_4";
    public static final String MEAT_CHAMBER_4_DESC = "MEAT_CHAMBER_4_DESC";
    public static final String SYRUP_RESERVOIR_4 = "SYRUP_RESERVOIR_4";
    public static final String SYRUP_RESERVOIR_4_DESC = "SYRUP_RESERVOIR_4_DESC";
    public static final String ROCK_WAREHOUSE_4 = "ROCK_WAREHOUSE_4";
    public static final String ROCK_WAREHOUSE_4_DESC = "ROCK_WAREHOUSE_4_DESC";
    public static final String RESIN_RESERVOIR_4 = "RESIN_RESERVOIR_4";
    public static final String RESIN_RESERVOIR_4_DESC = "RESIN_RESERVOIR_4_DESC";

    public static final String ROYAL_CHAMBER_5 = "ROYAL_CHAMBER_5";
    public static final String ROYAL_CHAMBER_5_DESC = "ROYAL_CHAMBER_5_DESC";
    public static final String EGG_CHAMBER_5 = "EGG_CHAMBER_5";
    public static final String EGG_CHAMBER_5_DESC = "EGG_CHAMBER_5_DESC";
    public static final String MUSHROOM_CHAMBER_5 = "MUSHROOM_CHAMBER_5";
    public static final String MUSHROOM_CHAMBER_5_DESC = "MUSHROOM_CHAMBER_5_DESC";
    public static final String PLANT_CHAMBER_5 = "PLANT_CHAMBER_5";
    public static final String PLANT_CHAMBER_5_DESC = "PLANT_CHAMBER_5_DESC";
    public static final String WATER_RESERVOIR_5 = "WATER_RESERVOIR_5";
    public static final String WATER_RESERVOIR_5_DESC = "WATER_RESERVOIR_5_DESC";
    public static final String MEAT_CHAMBER_5 = "MEAT_CHAMBER_5";
    public static final String MEAT_CHAMBER_5_DESC = "MEAT_CHAMBER_5_DESC";
    public static final String SYRUP_RESERVOIR_5 = "SYRUP_RESERVOIR_5";
    public static final String SYRUP_RESERVOIR_5_DESC = "SYRUP_RESERVOIR_5_DESC";
    public static final String ROCK_WAREHOUSE_5 = "ROCK_WAREHOUSE_5";
    public static final String ROCK_WAREHOUSE_5_DESC = "ROCK_WAREHOUSE_5_DESC";
    public static final String RESIN_RESERVOIR_5 = "RESIN_RESERVOIR_5";
    public static final String RESIN_RESERVOIR_5_DESC = "RESIN_RESERVOIR_5_DESC";


    public static final String EGG_CHAMBER_3_SILK = "EGG_CHAMBER_3_SILK";
    public static final String EGG_CHAMBER_3_SILK_DESC = "EGG_CHAMBER_3_SILK_DESC";
    public static final String MUSHROOM_CHAMBER_3_SILK = "MUSHROOM_CHAMBER_3_SILK";
    public static final String MUSHROOM_CHAMBER_3_SILK_DESC = "MUSHROOM_CHAMBER_3_SILK_DESC";
    public static final String PLANT_CHAMBER_3_SILK = "PLANT_CHAMBER_3_SILK";
    public static final String PLANT_CHAMBER_3_SILK_DESC = "PLANT_CHAMBER_3_SILK_DESC";
    public static final String WATER_RESERVOIR_3_SILK = "WATER_RESERVOIR_3_SILK";
    public static final String WATER_RESERVOIR_3_SILK_DESC = "WATER_RESERVOIR_3_SILK_DESC";
    public static final String MEAT_CHAMBER_3_SILK = "MEAT_CHAMBER_3_SILK";
    public static final String MEAT_CHAMBER_3_SILK_DESC = "MEAT_CHAMBER_3_SILK_DESC";
    public static final String SYRUP_RESERVOIR_3_SILK = "SYRUP_RESERVOIR_3_SILK";
    public static final String SYRUP_RESERVOIR_3_SILK_DESC = "SYRUP_RESERVOIR_3_SILK_DESC";
    public static final String ROCK_WAREHOUSE_3_SILK = "ROCK_WAREHOUSE_3_SILK";
    public static final String ROCK_WAREHOUSE_3_SILK_DESC = "ROCK_WAREHOUSE_3_SILK_DESC";
    public static final String RESIN_RESERVOIR_3_SILK = "RESIN_RESERVOIR_3_SILK";
    public static final String RESIN_RESERVOIR_3_SILK_DESC = "RESIN_RESERVOIR_3_SILK_DESC";
    public static final String MUSHROOM_MOUND_2 = "MUSHROOM_MOUND_2";
    public static final String MUSHROOM_MOUND_2_DESC = "MUSHROOM_MOUND_2_DESC";
    public static final String MUSHROOM_MOUND_4 = "MUSHROOM_MOUND_4";
    public static final String MUSHROOM_MOUND_4_DESC = "MUSHROOM_MOUND_4_DESC";
    public static final String PLANT_MOUND_2 = "PLANT_MOUND_2";
    public static final String PLANT_MOUND_2_DESC = "PLANT_MOUND_2_DESC";
    public static final String PLANT_MOUND_4 = "PLANT_MOUND_4";
    public static final String PLANT_MOUND_4_DESC = "PLANT_MOUND_4_DESC";
    public static final String WATER_MOUND_2 = "WATER_MOUND_2";
    public static final String WATER_MOUND_2_DESC = "WATER_MOUND_2_DESC";
    public static final String WATER_MOUND_4 = "WATER_MOUND_4";
    public static final String WATER_MOUND_4_DESC = "WATER_MOUND_4_DESC";
    public static final String MEAT_MOUND_2 = "MEAT_MOUND_2";
    public static final String MEAT_MOUND_2_DESC = "MEAT_MOUND_2_DESC";
    public static final String MEAT_MOUND_4 = "MEAT_MOUND_4";
    public static final String MEAT_MOUND_4_DESC = "MEAT_MOUND_4_DESC";
    public static final String SYRUP_MOUND_2 = "SYRUP_MOUND_2";
    public static final String SYRUP_MOUND_2_DESC = "SYRUP_MOUND_2_DESC";
    public static final String SYRUP_MOUND_4 = "SYRUP_MOUND_4";
    public static final String SYRUP_MOUND_4_DESC = "SYRUP_MOUND_4_DESC";
    public static final String ROCK_MOUND_2 = "ROCK_MOUND_2";
    public static final String ROCK_MOUND_2_DESC = "ROCK_MOUND_2_DESC";
    public static final String ROCK_MOUND_4 = "ROCK_MOUND_4";
    public static final String ROCK_MOUND_4_DESC = "ROCK_MOUND_4_DESC";
    public static final String RESIN_MOUND_2 = "RESIN_MOUND_2";
    public static final String RESIN_MOUND_2_DESC = "RESIN_MOUND_2_DESC";
    public static final String RESIN_MOUND_4 = "RESIN_MOUND_4";
    public static final String RESIN_MOUND_4_DESC = "RESIN_MOUND_4_DESC";

    public static final String PASSIVE_LAB = "PASSIVE_LAB";
    public static final String PASSIVE_LAB_DESC = "PASSIVE_LAB_DESC";
    public static final String PASSIVE_WATER = "PASSIVE_WATER";
    public static final String PASSIVE_WATER_DESC = "PASSIVE_WATER_DESC";
    public static final String PASSIVE_PROTEIN = "PASSIVE_PROTEIN";
    public static final String PASSIVE_PROTEIN_DESC = "PASSIVE_PROTEIN_DESC";
    public static final String PASSIVE_WEB = PASSIVE_PROTEIN;
    public static final String PASSIVE_WEB_DESC = PASSIVE_PROTEIN_DESC;
    public static final String PASSIVE_APHID = "PASSIVE_APHID";
    public static final String PASSIVE_APHID_DESC = "PASSIVE_APHID_DESC";
    public static final String PASSIVE_NURSE = "PASSIVE_NURSE";
    public static final String PASSIVE_NURSE_DESC = "PASSIVE_NURSE_DESC";
    public static final String PASSIVE_FARM = "PASSIVE_FARM";
    public static final String PASSIVE_FARM_DESC = "PASSIVE_FARM_DESC";
    public static final String PASSIVE_GRAVE = "PASSIVE_GRAVE";
    public static final String PASSIVE_GRAVE_DESC = "PASSIVE_GRAVE_DESC";
    public static final String BUILDING_COMPOSTER = "BUILDING_COMPOSTER";
    public static final String BUILDING_COMPOSTER_DESC = "BUILDING_COMPOSTER_DESC";

    public static final String ASSIMILATION_LEAFCUTTER = "ASSIMILATION_LEAFCUTTER";
    public static final String ASSIMILATION_LEAFCUTTER_DESC = "ASSIMILATION_LEAFCUTTER_DESC";
    public static final String ASSIMILATION_PHARAOH = "ASSIMILATION_PHARAOH";
    public static final String ASSIMILATION_PHARAOH_DESC = "ASSIMILATION_PHARAOH_DESC";
    public static final String ASSIMILATION_MARAUDER = "ASSIMILATION_MARAUDER";
    public static final String ASSIMILATION_MARAUDER_DESC = "ASSIMILATION_MARAUDER_DESC";

    // -- HelpPanel Keys --
    public static final String HELP_TAB_WELCOME = "HELP_TAB_WELCOME";
    public static final String HELP_TAB_STARTED = "HELP_TAB_STARTED";
    public static final String HELP_TAB_DYNASTY = "HELP_TAB_DYNASTY";
    public static final String HELP_TAB_HOTKEYS = "HELP_TAB_HOTKEYS";
    public static final String HELP_TAB_TUTORIALS = "HELP_TAB_TUTORIALS";
    public static final String HELP_TAB_SPECIES = "HELP_TAB_SPECIES";
    public static final String HELP_TAB_TYPES = "HELP_TAB_TYPES";
    public static final String HELP_TAB_SUBTYPES = "HELP_TAB_SUBTYPES";
    public static final String HELP_SUBTYPES_INTRO = "HELP_SUBTYPES_INTRO";
    public static final String HELP_TAB_BUGS = "HELP_TAB_BUGS";
    public static final String HELP_TAB_ANT_ROLES = "HELP_TAB_ANT_ROLES";
    public static final String HELP_TAB_EMPIRE = "HELP_TAB_EMPIRE";
    public static final String HELP_TAB_UPGRADES = "HELP_TAB_UPGRADES";
    public static final String HELP_TAB_BUILDINGS = "HELP_TAB_BUILDINGS";
    public static final String HELP_TAB_ASSIMILATIONS = "HELP_TAB_ASSIMILATIONS";
    public static final String HELP_TAB_SYNERGIES = "HELP_TAB_SYNERGIES";
    public static final String HELP_TAB_COMBAT = "HELP_TAB_COMBAT";
    public static final String HELP_COMBAT_INTRO = "HELP_COMBAT_INTRO";
    public static final String HELP_COMBAT_SKILLS = "HELP_COMBAT_SKILLS";
    public static final String HELP_COMBAT_BATTLE_LINES = "HELP_COMBAT_BATTLE_LINES";
    public static final String HELP_COMBAT_WAR_PHASES = "HELP_COMBAT_WAR_PHASES";
    public static final String HELP_COMBAT_WAR_STANDING = "HELP_COMBAT_WAR_STANDING";
    public static final String HELP_COMBAT_UNIT_STATS = "HELP_COMBAT_UNIT_STATS";
    public static final String HELP_COMBAT_REINFORCEMENT = "HELP_COMBAT_REINFORCEMENT";
    public static final String HELP_COMBAT_REINFORCEMENT_BODY = "HELP_COMBAT_REINFORCEMENT_BODY";
    public static final String HELP_COMBAT_HEX_DEFENSE = "HELP_COMBAT_HEX_DEFENSE";
    public static final String HELP_COMBAT_HEX_DEFENSE_INTRO = "HELP_COMBAT_HEX_DEFENSE_INTRO";
    public static final String HELP_SKILL_ACCURACY_FMT = "HELP_SKILL_ACCURACY_FMT";
    public static final String HELP_SKILL_DAMAGE_FMT = "HELP_SKILL_DAMAGE_FMT";
    public static final String HELP_SKILL_TARGETS_FMT = "HELP_SKILL_TARGETS_FMT";
    public static final String HELP_SKILL_SACRIFICES_SELF = "HELP_SKILL_SACRIFICES_SELF";
    public static final String HELP_SKILL_BATTLE_LINE_FMT = "HELP_SKILL_BATTLE_LINE_FMT";
    public static final String HELP_SKILL_BOOST_REGEN_EFFECT = "HELP_SKILL_BOOST_REGEN_EFFECT";
    public static final String HELP_SKILL_SHIELDING_EFFECT = "HELP_SKILL_SHIELDING_EFFECT";
    public static final String HELP_SKILL_PASSIVE_LANE_DAMAGE_FMT = "HELP_SKILL_PASSIVE_LANE_DAMAGE_FMT";
    public static final String HELP_RANK_UNLOCKS_UPGRADE = "HELP_RANK_UNLOCKS_UPGRADE";
    public static final String HELP_BATTLE_LINE_ACCURACY_FMT = "HELP_BATTLE_LINE_ACCURACY_FMT";
    public static final String HELP_BATTLE_LINE_ROLES_FMT = "HELP_BATTLE_LINE_ROLES_FMT";
    public static final String HELP_BATTLE_LINE_ROLES_NONE = "HELP_BATTLE_LINE_ROLES_NONE";
    public static final String HELP_WAR_PHASE_CLASH_DESC = "HELP_WAR_PHASE_CLASH_DESC";
    public static final String HELP_WAR_PHASE_RESERVE_DESC = "HELP_WAR_PHASE_RESERVE_DESC";
    public static final String HELP_WAR_PHASE_REDEPLOY_DESC = "HELP_WAR_PHASE_REDEPLOY_DESC";
    public static final String HELP_WAR_STANDING_WINNING_DESC = "HELP_WAR_STANDING_WINNING_DESC";
    public static final String HELP_WAR_STANDING_LOSING_DESC = "HELP_WAR_STANDING_LOSING_DESC";
    public static final String HELP_WAR_STANDING_EVEN_DESC = "HELP_WAR_STANDING_EVEN_DESC";
    public static final String HELP_TAB_WORLD = "HELP_TAB_WORLD";
    public static final String HELP_TAB_UI = "HELP_TAB_UI";
    public static final String HELP_UI_INTRO = "HELP_UI_INTRO";
    public static final String HELP_UI_BAR_TITLE = "HELP_UI_BAR_TITLE";
    public static final String HELP_UI_MUSIC_TITLE = "HELP_UI_MUSIC_TITLE";
    public static final String HELP_UI_SPEEDS_TITLE = "HELP_UI_SPEEDS_TITLE";
    public static final String HELP_UI_SPEED_PAUSED = "HELP_UI_SPEED_PAUSED";
    public static final String HELP_UI_SPEED_MS = "HELP_UI_SPEED_MS";

    public static final String HELP_WELCOME_STORY = "HELP_WELCOME_STORY";
    public static final String HELP_START_INFO = "HELP_START_INFO";
    public static final String HELP_OVERWORLD_GATHERING = "HELP_OVERWORLD_GATHERING";
    public static final String HELP_DYNASTY_INFO = "HELP_DYNASTY_INFO";
    public static final String HELP_EMPIRE_TRADE = "HELP_EMPIRE_TRADE";
    public static final String HELP_EMPIRE_LOYALTY = "HELP_EMPIRE_LOYALTY";
    public static final String HELP_EMPIRE_REPUTATION = "HELP_EMPIRE_REPUTATION";
    public static final String HELP_EMPIRE_INTELLIGENCE = "HELP_EMPIRE_INTELLIGENCE";
    public static final String HELP_INTELLIGENCE_BODY = "HELP_INTELLIGENCE_BODY";
    public static final String HELP_EMPIRE_MOVEMENT = "HELP_EMPIRE_MOVEMENT";
    public static final String HELP_EMPIRE_RANKS = "HELP_EMPIRE_RANKS";
    public static final String HELP_RANK_MIN_POPULATION = "HELP_RANK_MIN_POPULATION";
    public static final String HELP_RANK_UNLOCKS_TIER = "HELP_RANK_UNLOCKS_TIER";
    public static final String HELP_TIER_MIN_SCORE = "HELP_TIER_MIN_SCORE";
    public static final String HELP_LOYALTY_MODIFIERS_TITLE = "HELP_LOYALTY_MODIFIERS_TITLE";
    public static final String HELP_LOYALTY_MODIFIER_MILITARY = "HELP_LOYALTY_MODIFIER_MILITARY";
    public static final String HELP_LOYALTY_MODIFIER_DISTANCE = "HELP_LOYALTY_MODIFIER_DISTANCE";
    public static final String HELP_ROLE_ANT_TYPE = "HELP_ROLE_ANT_TYPE";

    public static final String METHOD_LAND_DESC = "METHOD_LAND_DESC";
    public static final String METHOD_AIR_DESC = "METHOD_AIR_DESC";
    public static final String METHOD_SEA_DESC = "METHOD_SEA_DESC";
    public static final String METHOD_TUNNEL_DESC = "METHOD_TUNNEL_DESC";

    public static final String MOVE_STATIC_DESC = "MOVE_STATIC_DESC";
    public static final String MOVE_WANDER_DESC = "MOVE_WANDER_DESC";
    public static final String MOVE_MARCH_DESC = "MOVE_MARCH_DESC";
    public static final String MOVE_SPEED_DESC = "MOVE_SPEED_DESC";
    public static final String MOVE_FLY_DESC = "MOVE_FLY_DESC";
    public static final String MOVE_PATROL_DESC = "MOVE_PATROL_DESC";

    public static final String HELP_SPECIES_SCIENTIFIC = "HELP_SPECIES_SCIENTIFIC";
    public static final String HELP_SPECIES_ASSIMILATION_FMT = "HELP_SPECIES_ASSIMILATION_FMT";

    public static final String HELP_RESOURCE_SOURCE_SMALL = "HELP_RESOURCE_SOURCE_SMALL";
    public static final String HELP_RESOURCE_SOURCE_MEDIUM = "HELP_RESOURCE_SOURCE_MEDIUM";
    public static final String HELP_RESOURCE_SOURCE_BIG = "HELP_RESOURCE_SOURCE_BIG";
    public static final String HELP_RESOURCE_SOURCE_HUGE = "HELP_RESOURCE_SOURCE_HUGE";

    public static final String HOTKEY_PAUSE = "HOTKEY_PAUSE";
    public static final String HOTKEY_SPEED = "HOTKEY_SPEED";
    public static final String HOTKEY_VIEW = "HOTKEY_VIEW";
    public static final String HOTKEY_ESC = "HOTKEY_ESC";
    public static final String HOTKEY_ROLES = "HOTKEY_ROLES";
    public static final String HOTKEY_P = "HOTKEY_P";
    public static final String HOTKEY_UPGRADES = "HOTKEY_UPGRADES";
    public static final String HOTKEY_ABILITIES = "HOTKEY_ABILITIES";
    public static final String HOTKEY_H = "HOTKEY_H";
    public static final String HOTKEY_DYNASTY = "HOTKEY_DYNASTY";
    public static final String HOTKEY_M = "HOTKEY_M";
    public static final String HOTKEY_X = "HOTKEY_X";

    public static final String HELP_TYPE_EGG_DESC = "HELP_TYPE_EGG_DESC";
    public static final String HELP_TYPE_LARVA_DESC = "HELP_TYPE_LARVA_DESC";
    public static final String HELP_TYPE_PUPA_DESC = "HELP_TYPE_PUPA_DESC";
    public static final String HELP_TYPE_WORKER_DESC = "HELP_TYPE_WORKER_DESC";
    public static final String HELP_TYPE_SOLDIER_DESC = "HELP_TYPE_SOLDIER_DESC";
    public static final String HELP_TYPE_MAJOR_DESC = "HELP_TYPE_MAJOR_DESC";
    public static final String HELP_TYPE_PRINCESS_DESC = "HELP_TYPE_PRINCESS_DESC";
    public static final String HELP_TYPE_DRONE_DESC = "HELP_TYPE_DRONE_DESC";
    public static final String HELP_TYPE_QUEEN_DESC = "HELP_TYPE_QUEEN_DESC";

    public static final String HELP_BUG_ANT_DESC = "HELP_BUG_ANT_DESC";
    public static final String HELP_BUG_APHID_DESC = "HELP_BUG_APHID_DESC";
    public static final String HELP_BUG_SYMBIOTIC_MITE_DESC = "HELP_BUG_SYMBIOTIC_MITE_DESC";
    public static final String HELP_BUG_DERMESTID_DESC = "HELP_BUG_DERMESTID_DESC";
    public static final String HELP_BUG_PARASITE_ANT_DESC = "HELP_BUG_PARASITE_ANT_DESC";
    public static final String HELP_BUG_PARASITIC_MITE_DESC = "HELP_BUG_PARASITIC_MITE_DESC";
    public static final String HELP_BUG_COCKROACH_DESC = "HELP_BUG_COCKROACH_DESC";
    public static final String HELP_BUG_BOMBARDIER_DESC = "HELP_BUG_BOMBARDIER_DESC";
    public static final String HELP_BUG_ANT_LION_DESC = "HELP_BUG_ANT_LION_DESC";
    public static final String HELP_BUG_SPIDER_DESC = "HELP_BUG_SPIDER_DESC";
    public static final String HELP_BUG_TARANTULA_DESC = "HELP_BUG_TARANTULA_DESC";

    public static final String HELP_BIOMES_TITLE = "HELP_BIOMES_TITLE";
    public static final String HELP_BIOME_TEMP = "HELP_BIOME_TEMP";
    public static final String HELP_BIOME_HUMID = "HELP_BIOME_HUMID";
    public static final String HELP_BIOME_HEIGHT = "HELP_BIOME_HEIGHT";
    public static final String HELP_WORLD_INFO_TITLE = "HELP_WORLD_INFO_TITLE";
    public static final String HELP_SEASONS = "HELP_SEASONS";
    public static final String HELP_WEATHER = "HELP_WEATHER";
    public static final String HELP_TIME_DAY = "HELP_TIME_DAY";
    public static final String HELP_MOON = "HELP_MOON";
    public static final String HELP_TEMP = "HELP_TEMP";
    public static final String HELP_HUMID = "HELP_HUMID";
    public static final String HELP_SELECT_ITEM = "HELP_SELECT_ITEM";
    public static final String HELP_BUILD_BASE_COST = "HELP_BUILD_BASE_COST";

    public static final String HELP_TUTORIAL_TITLE = "HELP_TUTORIAL_TITLE";
    public static final String HELP_TUTORIAL_TIPS = "HELP_TUTORIAL_TIPS";
    public static final String HELP_TUTORIAL_THREATS = "HELP_TUTORIAL_THREATS";
    public static final String HELP_TUTORIAL_DYNASTY = "HELP_TUTORIAL_DYNASTY";
    
    public static final String HOTKEY_PAUSE_LABEL = "HOTKEY_PAUSE_LABEL";
    public static final String HOTKEY_ESC_LABEL = "HOTKEY_ESC_LABEL";
    public static final String HOTKEY_VIEW_LABEL = "HOTKEY_VIEW_LABEL";
    public static final String HOTKEY_ROLES_LABEL = "HOTKEY_ROLES_LABEL";
    public static final String HOTKEY_UPGRADES_LABEL = "HOTKEY_UPGRADES_LABEL";
    public static final String HOTKEY_P_LABEL = "HOTKEY_P_LABEL";
    public static final String HOTKEY_ABILITIES_LABEL = "HOTKEY_ABILITIES_LABEL";
    public static final String HOTKEY_H_LABEL = "HOTKEY_H_LABEL";
    public static final String HOTKEY_DYNASTY_LABEL = "HOTKEY_DYNASTY_LABEL";
    public static final String HOTKEY_M_LABEL = "HOTKEY_M_LABEL";
    public static final String HOTKEY_X_LABEL = "HOTKEY_X_LABEL";

    public static final String HELP_SKIP_TUTORIAL = "HELP_SKIP_TUTORIAL";
    public static final String HELP_FINISH = "HELP_FINISH";

    // -- Trigger unlock dialogs --
    public static final String TRIGGER_CLONING_TITLE = "TRIGGER_CLONING_TITLE";
    public static final String TRIGGER_CLONING_MSG = "TRIGGER_CLONING_MSG";
    public static final String TRIGGER_RANK_COUNTY_TITLE = "TRIGGER_RANK_COUNTY_TITLE";
    public static final String TRIGGER_RANK_COUNTY_MSG = "TRIGGER_RANK_COUNTY_MSG";
    public static final String TRIGGER_RANK_DUCHY_TITLE = "TRIGGER_RANK_DUCHY_TITLE";
    public static final String TRIGGER_RANK_DUCHY_MSG = "TRIGGER_RANK_DUCHY_MSG";
    public static final String TRIGGER_RANK_KINGDOM_TITLE = "TRIGGER_RANK_KINGDOM_TITLE";
    public static final String TRIGGER_RANK_KINGDOM_MSG = "TRIGGER_RANK_KINGDOM_MSG";
    public static final String TRIGGER_RANK_SUPER_TITLE = "TRIGGER_RANK_SUPER_TITLE";
    public static final String TRIGGER_RANK_SUPER_MSG = "TRIGGER_RANK_SUPER_MSG";
    public static final String TRIGGER_RANK_ULTRA_TITLE = "TRIGGER_RANK_ULTRA_TITLE";
    public static final String TRIGGER_RANK_ULTRA_MSG = "TRIGGER_RANK_ULTRA_MSG";
    public static final String TRIGGER_RANK_HYPER_TITLE = "TRIGGER_RANK_HYPER_TITLE";
    public static final String TRIGGER_RANK_HYPER_MSG = "TRIGGER_RANK_HYPER_MSG";
    public static final String TRIGGER_RANK_MEGA_TITLE = "TRIGGER_RANK_MEGA_TITLE";
    public static final String TRIGGER_RANK_MEGA_MSG = "TRIGGER_RANK_MEGA_MSG";
    public static final String TRIGGER_RANK_ULTIMATE_TITLE = "TRIGGER_RANK_ULTIMATE_TITLE";
    public static final String TRIGGER_RANK_ULTIMATE_MSG = "TRIGGER_RANK_ULTIMATE_MSG";
    public static final String TRIGGER_RANK_SUPREME_TITLE = "TRIGGER_RANK_SUPREME_TITLE";
    public static final String TRIGGER_RANK_SUPREME_MSG = "TRIGGER_RANK_SUPREME_MSG";
    public static final String TRIGGER_RANK_GIGA_TITLE = "TRIGGER_RANK_GIGA_TITLE";
    public static final String TRIGGER_RANK_GIGA_MSG = "TRIGGER_RANK_GIGA_MSG";
    public static final String TRIGGER_RESEARCHER_ROLE_TITLE = "TRIGGER_RESEARCHER_ROLE_TITLE";
    public static final String TRIGGER_RESEARCHER_ROLE_MSG = "TRIGGER_RESEARCHER_ROLE_MSG";
    public static final String TRIGGER_GRAVER_ROLE_TITLE = "TRIGGER_GRAVER_ROLE_TITLE";
    public static final String TRIGGER_GRAVER_ROLE_MSG = "TRIGGER_GRAVER_ROLE_MSG";
    public static final String TRIGGER_RESEARCH_ABILITY_TITLE = "TRIGGER_RESEARCH_ABILITY_TITLE";
    public static final String TRIGGER_RESEARCH_ABILITY_MSG = "TRIGGER_RESEARCH_ABILITY_MSG";
    public static final String TRIGGER_BUILD_ABILITY_TITLE = "TRIGGER_BUILD_ABILITY_TITLE";
    public static final String TRIGGER_BUILD_ABILITY_MSG = "TRIGGER_BUILD_ABILITY_MSG";
    public static final String TRIGGER_HUNTER_ROLE_TITLE = "TRIGGER_HUNTER_ROLE_TITLE";
    public static final String TRIGGER_HUNTER_ROLE_MSG = "TRIGGER_HUNTER_ROLE_MSG";
    public static final String TRIGGER_BREEDER_ROLE_TITLE = "TRIGGER_BREEDER_ROLE_TITLE";
    public static final String TRIGGER_BREEDER_ROLE_MSG = "TRIGGER_BREEDER_ROLE_MSG";
    public static final String TRIGGER_BRUTE_ROLE_TITLE = "TRIGGER_BRUTE_ROLE_TITLE";
    public static final String TRIGGER_BRUTE_ROLE_MSG = "TRIGGER_BRUTE_ROLE_MSG";
    public static final String TRIGGER_COMMANDER_ROLE_TITLE = "TRIGGER_COMMANDER_ROLE_TITLE";
    public static final String TRIGGER_COMMANDER_ROLE_MSG = "TRIGGER_COMMANDER_ROLE_MSG";
    public static final String TRIGGER_SPREAD_ABILITY_TITLE = "TRIGGER_SPREAD_ABILITY_TITLE";
    public static final String TRIGGER_SPREAD_ABILITY_MSG = "TRIGGER_SPREAD_ABILITY_MSG";
    public static final String TRIGGER_SCOUT_ROLE_TITLE = "TRIGGER_SCOUT_ROLE_TITLE";
    public static final String TRIGGER_SCOUT_ROLE_MSG = "TRIGGER_SCOUT_ROLE_MSG";
    public static final String TRIGGER_HUNTS_ABILITY_TITLE = "TRIGGER_HUNTS_ABILITY_TITLE";
    public static final String TRIGGER_HUNTS_ABILITY_MSG = "TRIGGER_HUNTS_ABILITY_MSG";
    public static final String TRIGGER_MINER_ROLE_TITLE = "TRIGGER_MINER_ROLE_TITLE";
    public static final String TRIGGER_MINER_ROLE_MSG = "TRIGGER_MINER_ROLE_MSG";
    public static final String TRIGGER_EXPLORER_ROLE_TITLE = "TRIGGER_EXPLORER_ROLE_TITLE";
    public static final String TRIGGER_EXPLORER_ROLE_MSG = "TRIGGER_EXPLORER_ROLE_MSG";
    public static final String TRIGGER_POLICE_ROLE_TITLE = "TRIGGER_POLICE_ROLE_TITLE";
    public static final String TRIGGER_POLICE_ROLE_MSG = "TRIGGER_POLICE_ROLE_MSG";
    public static final String TRIGGER_PARASITIC_MITE_TITLE = "TRIGGER_PARASITIC_MITE_TITLE";
    public static final String TRIGGER_PARASITIC_MITE_MSG = "TRIGGER_PARASITIC_MITE_MSG";
    public static final String TRIGGER_MASS_FLIGHT_TITLE = "TRIGGER_MASS_FLIGHT_TITLE";
    public static final String TRIGGER_MASS_FLIGHT_MSG = "TRIGGER_MASS_FLIGHT_MSG";
    public static final String TRIGGER_DYNASTY_ABILITY_TITLE = "TRIGGER_DYNASTY_ABILITY_TITLE";
    public static final String TRIGGER_DYNASTY_ABILITY_MSG = "TRIGGER_DYNASTY_ABILITY_MSG";
    public static final String TRIGGER_TRADE_ABILITY_TITLE = "TRIGGER_TRADE_ABILITY_TITLE";
    public static final String TRIGGER_TRADE_ABILITY_MSG = "TRIGGER_TRADE_ABILITY_MSG";
    public static final String TRIGGER_MANAGEMENT_ABILITY_TITLE = "TRIGGER_MANAGEMENT_ABILITY_TITLE";
    public static final String TRIGGER_MANAGEMENT_ABILITY_MSG = "TRIGGER_MANAGEMENT_ABILITY_MSG";
    public static final String TRIGGER_SPREAD_2_ABILITY_TITLE = "TRIGGER_SPREAD_2_ABILITY_TITLE";
    public static final String TRIGGER_SPREAD_2_ABILITY_MSG = "TRIGGER_SPREAD_2_ABILITY_MSG";
    public static final String TRIGGER_AUTOMATION_ABILITY_TITLE = "TRIGGER_AUTOMATION_ABILITY_TITLE";
    public static final String TRIGGER_AUTOMATION_ABILITY_MSG = "TRIGGER_AUTOMATION_ABILITY_MSG";
    public static final String TRIGGER_AUTO_TUNNELS_TITLE = "TRIGGER_AUTO_TUNNELS_TITLE";
    public static final String TRIGGER_AUTO_TUNNELS_MSG = "TRIGGER_AUTO_TUNNELS_MSG";
    public static final String TRIGGER_AUTO_DIPLOMACY_TITLE = "TRIGGER_AUTO_DIPLOMACY_TITLE";
    public static final String TRIGGER_AUTO_DIPLOMACY_MSG = "TRIGGER_AUTO_DIPLOMACY_MSG";
    public static final String TRIGGER_AUTO_LOGISTICS_TITLE = "TRIGGER_AUTO_LOGISTICS_TITLE";
    public static final String TRIGGER_AUTO_LOGISTICS_MSG = "TRIGGER_AUTO_LOGISTICS_MSG";
    public static final String TRIGGER_PROGRESS_HINT_RECURRENT_ROUTES = "TRIGGER_PROGRESS_HINT_RECURRENT_ROUTES";
    public static final String TRIGGER_PROGRESS_METRIC_RECURRENT_ROUTES = "TRIGGER_PROGRESS_METRIC_RECURRENT_ROUTES";
    public static final String TRIGGER_BILATERAL_TRADE_TITLE = "TRIGGER_BILATERAL_TRADE_TITLE";
    public static final String TRIGGER_BILATERAL_TRADE_MSG = "TRIGGER_BILATERAL_TRADE_MSG";
    public static final String TRIGGER_COURIER_ROLE_TITLE = "TRIGGER_COURIER_ROLE_TITLE";
    public static final String TRIGGER_COURIER_ROLE_MSG = "TRIGGER_COURIER_ROLE_MSG";
    public static final String TRIGGER_BORER_ROLE_TITLE = "TRIGGER_BORER_ROLE_TITLE";
    public static final String TRIGGER_BORER_ROLE_MSG = "TRIGGER_BORER_ROLE_MSG";
    public static final String TRIGGER_ASSIMILATION_ABILITY_TITLE = "TRIGGER_ASSIMILATION_ABILITY_TITLE";
    public static final String TRIGGER_ASSIMILATION_ABILITY_MSG = "TRIGGER_ASSIMILATION_ABILITY_MSG";
    public static final String TRIGGER_SUBTYPE_HATCH_TITLE = "TRIGGER_SUBTYPE_HATCH_TITLE";
    public static final String TRIGGER_SUBTYPE_HATCH_MSG = "TRIGGER_SUBTYPE_HATCH_MSG";
    public static final String TRIGGER_OPERATIONS_ABILITY_TITLE = "TRIGGER_OPERATIONS_ABILITY_TITLE";
    public static final String TRIGGER_OPERATIONS_ABILITY_MSG = "TRIGGER_OPERATIONS_ABILITY_MSG";

    public static final String HELP_HUNTS_INVASIONS_INTRO = "HELP_HUNTS_INVASIONS_INTRO";
    public static final String HELP_UI_MAP_LAYERS = "HELP_UI_MAP_LAYERS";
    public static final String HELP_UI_MAP_LAYERS_DESC = "HELP_UI_MAP_LAYERS_DESC";
    public static final String HELP_BUILDINGS_SPECIAL_TITLE = "HELP_BUILDINGS_SPECIAL_TITLE";
    public static final String HELP_BUILDINGS_SPECIAL_BODY = "HELP_BUILDINGS_SPECIAL_BODY";
    public static final String HELP_ANT_AGING_TITLE = "HELP_ANT_AGING_TITLE";
    public static final String HELP_ANT_AGING_DESC = "HELP_ANT_AGING_DESC";
    public static final String HELP_COMBAT_WATER_CROSSING = "HELP_COMBAT_WATER_CROSSING";
    public static final String HELP_COMBAT_WATER_CROSSING_BODY = "HELP_COMBAT_WATER_CROSSING_BODY";
    public static final String HELP_COMBAT_CARRIER_DESC = "HELP_COMBAT_CARRIER_DESC";

    public static final String MAP_MODE_BUTTON = "MAP_MODE_BUTTON";
    public static final String MAP_MODE_BUTTON_TT = "MAP_MODE_BUTTON_TT";
    public static final String MAP_MODE_BIOME = "MAP_MODE_BIOME";
    public static final String MAP_MODE_HEIGHT = "MAP_MODE_HEIGHT";
    public static final String MAP_MODE_TECTONIC_PLATES = "MAP_MODE_TECTONIC_PLATES";
    public static final String MAP_TOOLTIP_PLATE = "MAP_TOOLTIP_PLATE";
    public static final String SAVED_MAP_CHOOSE_MODE_TITLE = "SAVED_MAP_CHOOSE_MODE_TITLE";
    public static final String SAVED_MAP_CHOOSE_MODE_MSG = "SAVED_MAP_CHOOSE_MODE_MSG";
    public static final String SAVED_MAP_GENERATE_NEW = "SAVED_MAP_GENERATE_NEW";
    public static final String SAVED_MAP_LOAD_SAVED = "SAVED_MAP_LOAD_SAVED";
    public static final String SAVED_MAP_GALLERY_TITLE = "SAVED_MAP_GALLERY_TITLE";
    public static final String SAVED_MAP_PAGE_FMT = "SAVED_MAP_PAGE_FMT";
    public static final String SAVED_MAP_SELECT = "SAVED_MAP_SELECT";
    public static final String SAVED_MAP_PROMPT_NAME = "SAVED_MAP_PROMPT_NAME";
    public static final String SAVED_MAP_EMPTY_GALLERY = "SAVED_MAP_EMPTY_GALLERY";
    public static final String SAVED_MAP_CONFIRM_DELETE = "SAVED_MAP_CONFIRM_DELETE";
    public static final String MAP_TOOLTIP_GEOGRAPHIC_FEATURE = "MAP_TOOLTIP_GEOGRAPHIC_FEATURE";
    public static final String GEOGRAPHIC_FEATURE_RIVER = "GEOGRAPHIC_FEATURE_RIVER";
    public static final String GEOGRAPHIC_FEATURE_MOUNTAIN_RANGE = "GEOGRAPHIC_FEATURE_MOUNTAIN_RANGE";
    public static final String GEOGRAPHIC_FEATURE_VALLEY = "GEOGRAPHIC_FEATURE_VALLEY";
    public static final String GEOGRAPHIC_FEATURE_LAKE_BASIN = "GEOGRAPHIC_FEATURE_LAKE_BASIN";
    public static final String SAVED_MAP_DELETE = "SAVED_MAP_DELETE";
    public static final String SAVED_MAP_CLEAR_ALL = "SAVED_MAP_CLEAR_ALL";
    public static final String SAVED_MAP_CONFIRM_CLEAR_ALL = "SAVED_MAP_CONFIRM_CLEAR_ALL";
    public static final String GEOGRAPHIC_FEATURE_OCEAN = "GEOGRAPHIC_FEATURE_OCEAN";
    public static final String GEOGRAPHIC_FEATURE_PENINSULA = "GEOGRAPHIC_FEATURE_PENINSULA";
    public static final String GEOGRAPHIC_FEATURE_ARCHIPELAGO = "GEOGRAPHIC_FEATURE_ARCHIPELAGO";
    public static final String GEOGRAPHIC_FEATURE_ICE_CAP = "GEOGRAPHIC_FEATURE_ICE_CAP";
    public static final String GEOGRAPHIC_FEATURE_CONTINENT = "GEOGRAPHIC_FEATURE_CONTINENT";
    public static final String GEOGRAPHIC_FEATURE_TRENCH = "GEOGRAPHIC_FEATURE_TRENCH";
    public static final String GEOGRAPHIC_FEATURE_SEA = "GEOGRAPHIC_FEATURE_SEA";
    public static final String GEOGRAPHIC_FEATURE_REGION = "GEOGRAPHIC_FEATURE_REGION";
    public static final String SAVE_SPECTATOR_MODE = "SAVE_SPECTATOR_MODE";
    public static final String UI_SPEED_HYPER_TURBO = "UI_SPEED_HYPER_TURBO";
    public static final String MAP_WORLD_LOGS_TITLE_FMT = "MAP_WORLD_LOGS_TITLE_FMT";
    public static final String MAP_WORLD_LOGS_SHOW = "MAP_WORLD_LOGS_SHOW";
    public static final String MAP_WORLD_LOGS_HIDE = "MAP_WORLD_LOGS_HIDE";
    public static final String DIET_FUNGIVOROUS = "DIET_FUNGIVOROUS";
    public static final String DIET_CARNIVOROUS = "DIET_CARNIVOROUS";
    public static final String DIET_OMNIVOROUS = "DIET_OMNIVOROUS";
    public static final String SAVE_ENTER_DIET = "SAVE_ENTER_DIET";
    public static final String ABILITY_OMNIVORE = "ABILITY_OMNIVORE";
    public static final String ABILITY_OMNIVORE_FLAVOR = "ABILITY_OMNIVORE_FLAVOR";
    public static final String ABILITY_OMNIVORE_DESC = "ABILITY_OMNIVORE_DESC";
    public static final String TRIGGER_OMNIVORE_TITLE = "TRIGGER_OMNIVORE_TITLE";
    public static final String TRIGGER_OMNIVORE_MSG = "TRIGGER_OMNIVORE_MSG";
    public static final String HELP_SPECIES_DIET = "HELP_SPECIES_DIET";
    public static final String MAP_FOG_OF_WAR_TITLE = "MAP_FOG_OF_WAR_TITLE";
    public static final String MAP_FOG_OF_WAR_DESC = "MAP_FOG_OF_WAR_DESC";
    public static final String MAP_TOOLTIP_FOG_OF_WAR = "MAP_TOOLTIP_FOG_OF_WAR";
    public static final String DIPLO_ACTION_SHARE_KNOWLEDGE = "DIPLO_ACTION_SHARE_KNOWLEDGE";
    public static final String DIPLO_ACTION_SHARE_KNOWLEDGE_CONFIRM = "DIPLO_ACTION_SHARE_KNOWLEDGE_CONFIRM";
    public static final String DIPLO_ACTION_SHARE_KNOWLEDGE_SUCCESS = "DIPLO_ACTION_SHARE_KNOWLEDGE_SUCCESS";
    public static final String DIPLO_ACTION_SHARE_KNOWLEDGE_ALREADY = "DIPLO_ACTION_SHARE_KNOWLEDGE_ALREADY";
    public static final String DIPLO_ACTION_STEAL_INTELLIGENCE = "DIPLO_ACTION_STEAL_INTELLIGENCE";
    public static final String DIPLO_ACTION_STEAL_INTELLIGENCE_CONFIRM = "DIPLO_ACTION_STEAL_INTELLIGENCE_CONFIRM";
    public static final String DIPLO_ACTION_STEAL_INTELLIGENCE_SUCCESS = "DIPLO_ACTION_STEAL_INTELLIGENCE_SUCCESS";
    public static final String DIPLO_ACTION_STEAL_INTELLIGENCE_DETECTED = "DIPLO_ACTION_STEAL_INTELLIGENCE_DETECTED";
    public static final String DIPLO_ACTION_STEAL_INTELLIGENCE_NO_SPIES = "DIPLO_ACTION_STEAL_INTELLIGENCE_NO_SPIES";
    public static final String DIPLO_UNKNOWN_DYNASTY = "DIPLO_UNKNOWN_DYNASTY";
    public static final String DIPLO_UNKNOWN_DYNASTY_ACTION_DISABLED = "DIPLO_UNKNOWN_DYNASTY_ACTION_DISABLED";
    public static final String ALERT_SCOUT_DISCOVERED_HEX = "ALERT_SCOUT_DISCOVERED_HEX";
    public static final String SETTINGS_CHEAT_FOG_OF_WAR = "SETTINGS_CHEAT_FOG_OF_WAR";
    public static final String SETTINGS_CHEAT_FOG_OF_WAR_TT = "SETTINGS_CHEAT_FOG_OF_WAR_TT";
    public static final String MAP_FOG_CHEAT_REVEALED = "MAP_FOG_CHEAT_REVEALED";
    public static final String MAP_FOG_CHEAT_HIDDEN = "MAP_FOG_CHEAT_HIDDEN";
    public static final String MAP_FOG_CHEAT_TOOLTIP = "MAP_FOG_CHEAT_TOOLTIP";
    public static final String LOG_CAUSE_DISASTER = "LOG_CAUSE_DISASTER";
    public static final String ALERT_DETAIL_DISASTER = "ALERT_DETAIL_DISASTER";
    public static final String HISTORY_FILTER_DISASTER = "HISTORY_FILTER_DISASTER";
    public static final String HISTORY_DISASTER_FMT = "HISTORY_DISASTER_FMT";
    public static final String DISASTER_EARTHQUAKE = "DISASTER_EARTHQUAKE";
    public static final String DISASTER_EARTHQUAKE_DESC = "DISASTER_EARTHQUAKE_DESC";
    public static final String DISASTER_TSUNAMI = "DISASTER_TSUNAMI";
    public static final String DISASTER_TSUNAMI_DESC = "DISASTER_TSUNAMI_DESC";
    public static final String DISASTER_TORNADO = "DISASTER_TORNADO";
    public static final String DISASTER_TORNADO_DESC = "DISASTER_TORNADO_DESC";
    public static final String DISASTER_METEOR = "DISASTER_METEOR";
    public static final String DISASTER_METEOR_DESC = "DISASTER_METEOR_DESC";
    public static final String DISASTER_VOLCANO = "DISASTER_VOLCANO";
    public static final String DISASTER_VOLCANO_DESC = "DISASTER_VOLCANO_DESC";
    public static final String DISASTER_WILDFIRE = "DISASTER_WILDFIRE";
    public static final String DISASTER_WILDFIRE_DESC = "DISASTER_WILDFIRE_DESC";
    public static final String DISASTER_ICE_COLLAPSE = "DISASTER_ICE_COLLAPSE";
    public static final String DISASTER_ICE_COLLAPSE_DESC = "DISASTER_ICE_COLLAPSE_DESC";
    public static final String DISASTER_OCEAN_FREEZE = "DISASTER_OCEAN_FREEZE";
    public static final String DISASTER_OCEAN_FREEZE_DESC = "DISASTER_OCEAN_FREEZE_DESC";
    public static final String LOG_DISASTER_EARTHQUAKE_FMT = "LOG_DISASTER_EARTHQUAKE_FMT";
    public static final String LOG_DISASTER_TSUNAMI_FMT = "LOG_DISASTER_TSUNAMI_FMT";
    public static final String LOG_DISASTER_TORNADO_FMT = "LOG_DISASTER_TORNADO_FMT";
    public static final String LOG_DISASTER_METEOR_FMT = "LOG_DISASTER_METEOR_FMT";
    public static final String LOG_DISASTER_VOLCANO_FMT = "LOG_DISASTER_VOLCANO_FMT";
    public static final String LOG_DISASTER_WILDFIRE_FMT = "LOG_DISASTER_WILDFIRE_FMT";
    public static final String LOG_DISASTER_ICE_COLLAPSE_FMT = "LOG_DISASTER_ICE_COLLAPSE_FMT";
    public static final String LOG_DISASTER_OCEAN_FREEZE_FMT = "LOG_DISASTER_OCEAN_FREEZE_FMT";
    public static final String LOG_SOURCES_LOST_DISASTER = "LOG_SOURCES_LOST_DISASTER";
    public static final String HELP_DISASTERS_TITLE = "HELP_DISASTERS_TITLE";
    public static final String HELP_DISASTERS_BODY = "HELP_DISASTERS_BODY";
    public static final String SETTINGS_CHEAT_RANDOM_DISASTER = "SETTINGS_CHEAT_RANDOM_DISASTER";
    public static final String SETTINGS_CHEAT_RANDOM_DISASTER_TT = "SETTINGS_CHEAT_RANDOM_DISASTER_TT";
    public static final String MAP_DISASTER_CHEAT = "MAP_DISASTER_CHEAT";
    public static final String MAP_DISASTER_CHEAT_TT = "MAP_DISASTER_CHEAT_TT";
    public static final String SETTINGS_CHEAT_RANDOM_WAR = "SETTINGS_CHEAT_RANDOM_WAR";
    public static final String SETTINGS_CHEAT_RANDOM_WAR_TT = "SETTINGS_CHEAT_RANDOM_WAR_TT";
    public static final String MAP_WAR_CHEAT = "MAP_WAR_CHEAT";
    public static final String MAP_WAR_CHEAT_TT = "MAP_WAR_CHEAT_TT";
    public static final String SETTINGS_CHEAT_RANDOM_WEATHER = "SETTINGS_CHEAT_RANDOM_WEATHER";
    public static final String SETTINGS_CHEAT_RANDOM_WEATHER_TT = "SETTINGS_CHEAT_RANDOM_WEATHER_TT";
    public static final String MAP_WEATHER_CHEAT = "MAP_WEATHER_CHEAT";
    public static final String MAP_WEATHER_CHEAT_TT = "MAP_WEATHER_CHEAT_TT";
    public static final String LOG_BIOME_TRANSFORM_FMT = "LOG_BIOME_TRANSFORM_FMT";
    public static final String LOG_OVERHARVEST_DEPLETION_FMT = "LOG_OVERHARVEST_DEPLETION_FMT";
    public static final String LOG_BIOME_RECOVERY_FMT = "LOG_BIOME_RECOVERY_FMT";
    public static final String REASON_OVERHARVESTING = "REASON_OVERHARVESTING";
    public static final String REASON_RECOVERY = "REASON_RECOVERY";
    public static final String UI_WORLD_MAKING = "UI_WORLD_MAKING";
    public static final String UI_WORLD_MAKING_DESC = "UI_WORLD_MAKING_DESC";
    public static final String UI_WORLD_BUILDER = "UI_WORLD_BUILDER";
    public static final String UI_WORLD_BUILDER_DESC = "UI_WORLD_BUILDER_DESC";
    public static final String UI_WORLD_ALGORITHM = "UI_WORLD_ALGORITHM";
    public static final String UI_WORLD_ALGORITHM_DESC = "UI_WORLD_ALGORITHM_DESC";
    public static final String UI_WORLD_STAGE_SETUP = "UI_WORLD_STAGE_SETUP";
    public static final String UI_WORLD_STAGE_PLATES = "UI_WORLD_STAGE_PLATES";
    public static final String UI_WORLD_STAGE_LAND = "UI_WORLD_STAGE_LAND";
    public static final String UI_WORLD_STAGE_BIOMES = "UI_WORLD_STAGE_BIOMES";
    public static final String UI_WORLD_STAGE_LABELS = "UI_WORLD_STAGE_LABELS";
    public static final String UI_WORLD_STAGE_DYNASTIES = "UI_WORLD_STAGE_DYNASTIES";
    public static final String UI_WORLD_AUTO_GENERATE = "UI_WORLD_AUTO_GENERATE";
    public static final String UI_WORLD_SAVE_MAP = "UI_WORLD_SAVE_MAP";
    public static final String UI_WORLD_SAVE_SUCCESS = "UI_WORLD_SAVE_SUCCESS";
    public static final String UI_WORLD_TOOL_BRUSH = "UI_WORLD_TOOL_BRUSH";
    public static final String UI_WORLD_TOOL_FILL = "UI_WORLD_TOOL_FILL";
    public static final String UI_WORLD_TOOL_ERASER = "UI_WORLD_TOOL_ERASER";
    public static final String UI_WORLD_TOOL_PICKER = "UI_WORLD_TOOL_PICKER";
    public static final String UI_WORLD_BRUSH_SIZE = "UI_WORLD_BRUSH_SIZE";
    public static final String UI_WORLD_WIDTH = "UI_WORLD_WIDTH";
    public static final String UI_WORLD_HEIGHT = "UI_WORLD_HEIGHT";
    public static final String UI_WORLD_ICE_CAPS = "UI_WORLD_ICE_CAPS";
    public static final String UI_WORLD_ICE_CAP_LIMIT = "UI_WORLD_ICE_CAP_LIMIT";
    public static final String UI_WORLD_NAME = "UI_WORLD_NAME";
    public static final String UI_WORLD_STAGE_FAULTS = "UI_WORLD_STAGE_FAULTS";
    public static final String UI_FAULT_CONVERGENT = "UI_FAULT_CONVERGENT";
    public static final String UI_FAULT_DIVERGENT = "UI_FAULT_DIVERGENT";
    public static final String UI_FAULT_TRANSFORM = "UI_FAULT_TRANSFORM";
    public static final String UI_INTENSITY = "UI_INTENSITY";
    public static final String UI_UNDO = "UI_UNDO";
    public static final String MAP_LAYER_DISASTERS = "MAP_LAYER_DISASTERS";
    public static final String MAP_MODE_DYNASTIC = "MAP_MODE_DYNASTIC";
    public static final String UI_WORLD_SIZE = "UI_WORLD_SIZE";
    public static final String UI_ELEVATION_RAISE = "UI_ELEVATION_RAISE";
    public static final String UI_ELEVATION_LOWER = "UI_ELEVATION_LOWER";
    public static final String UI_WORLD_TOOL_LINE = "UI_WORLD_TOOL_LINE";
    public static final String UI_WORLD_RESET_STEP = "UI_WORLD_RESET_STEP";
    public static final String UI_WORLD_CONFIRM_SAVE_CLOSE = "UI_WORLD_CONFIRM_SAVE_CLOSE";
    public static final String UI_BATTLE_SIMULATOR = "UI_BATTLE_SIMULATOR";
    public static final String BATTLE_SIM_ATTACKER = "BATTLE_SIM_ATTACKER";
    public static final String BATTLE_SIM_DEFENDER = "BATTLE_SIM_DEFENDER";
    public static final String BATTLE_SIM_CONDITIONS = "BATTLE_SIM_CONDITIONS";
    public static final String BATTLE_SIM_MODE = "BATTLE_SIM_MODE";
    public static final String BATTLE_SIM_MODE_BORDER = "BATTLE_SIM_MODE_BORDER";
    public static final String BATTLE_SIM_MODE_HEX = "BATTLE_SIM_MODE_HEX";
    public static final String BATTLE_SIM_MODE_FULL_STAGE = "BATTLE_SIM_MODE_FULL_STAGE";
    public static final String BATTLE_SIM_RIVER = "BATTLE_SIM_RIVER";
    public static final String BATTLE_SIM_SPECIES = "BATTLE_SIM_SPECIES";
    public static final String BATTLE_SIM_BIOME = "BATTLE_SIM_BIOME";
    public static final String BATTLE_SIM_UNITS = "BATTLE_SIM_UNITS";
    public static final String BATTLE_SIM_UPGRADES = "BATTLE_SIM_UPGRADES";
    public static final String BATTLE_SIM_SELECT_ALL = "BATTLE_SIM_SELECT_ALL";
    public static final String BATTLE_SIM_CLEAR_ALL = "BATTLE_SIM_CLEAR_ALL";
    public static final String BATTLE_SIM_START = "BATTLE_SIM_START";
    public static final String BATTLE_SIM_RESET_DEFAULTS = "BATTLE_SIM_RESET_DEFAULTS";
    public static final String BATTLE_SIM_COPY_ATK_TO_DEF = "BATTLE_SIM_COPY_ATK_TO_DEF";
    public static final String BATTLE_SIM_MODIFICATIONS = "BATTLE_SIM_MODIFICATIONS";
    public static final String BATTLE_SIM_RANDOMIZE = "BATTLE_SIM_RANDOMIZE";
    public static final String BATTLE_SIM_VICTORY_TITLE = "BATTLE_SIM_VICTORY_TITLE";
    public static final String BATTLE_SIM_VICTORY_FMT = "BATTLE_SIM_VICTORY_FMT";
    public static final String BATTLE_SIM_DRAW = "BATTLE_SIM_DRAW";
    public static final String BATTLE_SIM_RUSH = "BATTLE_SIM_RUSH";
    public static final String BATTLE_SIM_TAB_ARMY_VS_ARMY = "BATTLE_SIM_TAB_ARMY_VS_ARMY";
    public static final String BATTLE_SIM_TAB_ARMY_VS_CRITTER = "BATTLE_SIM_TAB_ARMY_VS_CRITTER";
    public static final String BATTLE_SIM_ARMY = "BATTLE_SIM_ARMY";
    public static final String BATTLE_SIM_CRITTER = "BATTLE_SIM_CRITTER";
    public static final String BATTLE_SIM_RANK_PRESET = "BATTLE_SIM_RANK_PRESET";
    public static final String BATTLE_SIM_ATTACKER_WIN_CHANCE_FMT = "BATTLE_SIM_ATTACKER_WIN_CHANCE_FMT";
    public static final String ICON_SOCIALISM = "ICON_SOCIALISM";
    public static final String ICON_GROWTH = "ICON_GROWTH";
    public static final String ICON_COUNTER_INTELLIGENCE = "ICON_COUNTER_INTELLIGENCE";
    public static final String ICON_FOOD_CONSUMPTION = "ICON_FOOD_CONSUMPTION";
    public static final String ICON_FOOD_PRODUCTION = "ICON_FOOD_PRODUCTION";
    public static final String ICON_NET_FOOD = "ICON_NET_FOOD";
    public static final String SAVE_BIOME_RANDOM = "SAVE_BIOME_RANDOM";
    public static final String SAVE_BIOME_RANDOM_TT = "SAVE_BIOME_RANDOM_TT";
    public static final String SAVE_RANDOMIZE_ALL = "SAVE_RANDOMIZE_ALL";
    public static final String SAVE_RANDOMIZE_ALL_TT = "SAVE_RANDOMIZE_ALL_TT";
    public static final String SETTINGS_ALLOW_NON_OMNI_ASSIMILATION = "SETTINGS_ALLOW_NON_OMNI_ASSIMILATION";
    public static final String SETTINGS_ALLOW_NON_OMNI_ASSIMILATION_TT = "SETTINGS_ALLOW_NON_OMNI_ASSIMILATION_TT";
    public static final String DYNASTY_EXCLUDE_DEAD = "DYNASTY_EXCLUDE_DEAD";
    public static final String DYNASTY_EXCLUDE_DEAD_TT = "DYNASTY_EXCLUDE_DEAD_TT";
    public static final String STAT_SEASON = "STAT_SEASON";
    public static final String STAT_WEATHER = "STAT_WEATHER";
    public static final String SETTINGS_RESET_SETUP = "SETTINGS_RESET_SETUP";
    public static final String HELP_TEMP_MAX_FMT = "HELP_TEMP_MAX_FMT";
    public static final String UI_HOURS_FMT = "UI_HOURS_FMT";
    public static final String UI_PREVIOUS = "UI_PREVIOUS";
    public static final String UI_LOADING = "UI_LOADING";
    public static final String MULTI_MAP_PARAM_CONTINENTS_TT = "MULTI_MAP_PARAM_CONTINENTS_TT";
    public static final String MULTI_MAP_PARAM_ISLANDS_TT = "MULTI_MAP_PARAM_ISLANDS_TT";
    public static final String MULTI_MAP_PARAM_ICECAP_TT = "MULTI_MAP_PARAM_ICECAP_TT";
    public static final String MULTI_MAP_PARAM_PLATES_TT = "MULTI_MAP_PARAM_PLATES_TT";
    public static final String MULTI_MAP_PARAM_RANDOMIZE_TT = "MULTI_MAP_PARAM_RANDOMIZE_TT";
    public static final String MULTI_MAP_GENERATING = "MULTI_MAP_GENERATING";
    public static final String MULTI_MAP_GENERATING_COUNT_FMT = "MULTI_MAP_GENERATING_COUNT_FMT";
    public static final String MULTI_MAP_GENERATED_PROGRESS_FMT = "MULTI_MAP_GENERATED_PROGRESS_FMT";
    public static final String MULTI_MAP_GENERATED_DONE_FMT = "MULTI_MAP_GENERATED_DONE_FMT";
    public static final String MULTI_MAP_DEFAULT_NAME_FMT = "MULTI_MAP_DEFAULT_NAME_FMT";
    public static final String MULTI_MAP_WORLD_NAME_FMT = "MULTI_MAP_WORLD_NAME_FMT";
    public static final String MULTI_MAP_STATS_FMT = "MULTI_MAP_STATS_FMT";
    public static final String SAVED_MAP_STATS_FMT = "SAVED_MAP_STATS_FMT";
    public static final String WORLD_BUILDER_CAT_AQUATIC = "WORLD_BUILDER_CAT_AQUATIC";
    public static final String WORLD_BUILDER_CAT_TEMPERATE = "WORLD_BUILDER_CAT_TEMPERATE";
    public static final String WORLD_BUILDER_CAT_COLD = "WORLD_BUILDER_CAT_COLD";
    public static final String WORLD_BUILDER_CAT_ARID = "WORLD_BUILDER_CAT_ARID";
    public static final String WORLD_BUILDER_DEFAULT_NAME = "WORLD_BUILDER_DEFAULT_NAME";
    public static final String WORLD_BUILDER_DIMENSIONS_FMT = "WORLD_BUILDER_DIMENSIONS_FMT";
    public static final String WORLD_BUILDER_PRESET_TINY = "WORLD_BUILDER_PRESET_TINY";
    public static final String WORLD_BUILDER_PRESET_SMALL = "WORLD_BUILDER_PRESET_SMALL";
    public static final String WORLD_BUILDER_PRESET_MEDIUM = "WORLD_BUILDER_PRESET_MEDIUM";
    public static final String WORLD_BUILDER_PRESET_LARGE = "WORLD_BUILDER_PRESET_LARGE";
    public static final String WORLD_BUILDER_PRESET_HUGE = "WORLD_BUILDER_PRESET_HUGE";
    public static final String WORLD_BUILDER_APPLY_GRID = "WORLD_BUILDER_APPLY_GRID";
    public static final String WORLD_BUILDER_STATUS_INIT_GRID_FMT = "WORLD_BUILDER_STATUS_INIT_GRID_FMT";
    public static final String WORLD_BUILDER_STATUS_NO_UNDO = "WORLD_BUILDER_STATUS_NO_UNDO";
    public static final String WORLD_BUILDER_STATUS_UNDID_FMT = "WORLD_BUILDER_STATUS_UNDID_FMT";
    public static final String WORLD_BUILDER_STATUS_NO_BASELINE = "WORLD_BUILDER_STATUS_NO_BASELINE";
    public static final String WORLD_BUILDER_STATUS_RESET_BASELINE = "WORLD_BUILDER_STATUS_RESET_BASELINE";
    public static final String WORLD_BUILDER_FAULT_TYPE_LABEL = "WORLD_BUILDER_FAULT_TYPE_LABEL";
    public static final String WORLD_BUILDER_CLEAR_FAULTS = "WORLD_BUILDER_CLEAR_FAULTS";
    public static final String WORLD_BUILDER_BIOMES_LABEL = "WORLD_BUILDER_BIOMES_LABEL";
    public static final String WORLD_BUILDER_REFRESH_RIVERS = "WORLD_BUILDER_REFRESH_RIVERS";
    public static final String WORLD_BUILDER_REFRESH_RIVERS_TT = "WORLD_BUILDER_REFRESH_RIVERS_TT";
    public static final String WORLD_BUILDER_DYNASTIES_LABEL = "WORLD_BUILDER_DYNASTIES_LABEL";
    public static final String WORLD_BUILDER_PLACE_CAPITAL = "WORLD_BUILDER_PLACE_CAPITAL";
    public static final String WORLD_BUILDER_CLAIM_TERRITORY = "WORLD_BUILDER_CLAIM_TERRITORY";
    public static final String WORLD_BUILDER_REMOVE = "WORLD_BUILDER_REMOVE";
    public static final String WORLD_BUILDER_STATUS_GEN_PLATES = "WORLD_BUILDER_STATUS_GEN_PLATES";
    public static final String WORLD_BUILDER_STATUS_GEN_LAND = "WORLD_BUILDER_STATUS_GEN_LAND";
    public static final String WORLD_BUILDER_STATUS_GEN_BIOMES = "WORLD_BUILDER_STATUS_GEN_BIOMES";
    public static final String WORLD_BUILDER_STATUS_GEN_DYNASTIES = "WORLD_BUILDER_STATUS_GEN_DYNASTIES";
    public static final String WORLD_BUILDER_STATUS_REFRESH_RIVERS = "WORLD_BUILDER_STATUS_REFRESH_RIVERS";
    public static final String WORLD_BUILDER_STATUS_SAVED_FMT = "WORLD_BUILDER_STATUS_SAVED_FMT";
    public static final String WORLD_BUILDER_ERR_SAVE_FMT = "WORLD_BUILDER_ERR_SAVE_FMT";
    public static final String WORLD_BUILDER_ERR_LAUNCH_FMT = "WORLD_BUILDER_ERR_LAUNCH_FMT";
    public static final String WORLD_BUILDER_CAPITAL_FMT = "WORLD_BUILDER_CAPITAL_FMT";
    public static final String WORLD_BUILDER_OUTPOST_FMT = "WORLD_BUILDER_OUTPOST_FMT";
    public static final String WORLD_BUILDER_LABELS_LABEL = "WORLD_BUILDER_LABELS_LABEL";
    public static final String WORLD_BUILDER_LABEL_NEW = "WORLD_BUILDER_LABEL_NEW";
    public static final String WORLD_BUILDER_LABEL_RENAME = "WORLD_BUILDER_LABEL_RENAME";
    public static final String WORLD_BUILDER_LABEL_DELETE = "WORLD_BUILDER_LABEL_DELETE";
    public static final String WORLD_BUILDER_LABEL_NAME_PROMPT = "WORLD_BUILDER_LABEL_NAME_PROMPT";
    public static final String WORLD_BUILDER_LABEL_NONE = "WORLD_BUILDER_LABEL_NONE";
    public static final String WORLD_BUILDER_STATUS_GEN_LABELS = "WORLD_BUILDER_STATUS_GEN_LABELS";
    public static final String WORLD_BUILDER_STATUS_SELECT_LABEL = "WORLD_BUILDER_STATUS_SELECT_LABEL";
    public static final String WORLDGEN_STEP_PROGRESS_FMT = "WORLDGEN_STEP_PROGRESS_FMT";
    public static final String WORLDGEN_STEP_INIT = "WORLDGEN_STEP_INIT";
    public static final String WORLDGEN_STEP_ALLOCATE = "WORLDGEN_STEP_ALLOCATE";
    public static final String WORLDGEN_STEP_LINK = "WORLDGEN_STEP_LINK";
    public static final String WORLDGEN_STEP_PLATES = "WORLDGEN_STEP_PLATES";
    public static final String WORLDGEN_STEP_FAULTS = "WORLDGEN_STEP_FAULTS";
    public static final String WORLDGEN_STEP_CONTINENTS = "WORLDGEN_STEP_CONTINENTS";
    public static final String WORLDGEN_STEP_ENCLOSED_LAKES = "WORLDGEN_STEP_ENCLOSED_LAKES";
    public static final String WORLDGEN_STEP_COASTAL = "WORLDGEN_STEP_COASTAL";
    public static final String WORLDGEN_STEP_INLAND_LAKES = "WORLDGEN_STEP_INLAND_LAKES";
    public static final String WORLDGEN_STEP_BIOMES = "WORLDGEN_STEP_BIOMES";
    public static final String WORLDGEN_STEP_ISLANDS = "WORLDGEN_STEP_ISLANDS";
    public static final String WORLDGEN_STEP_LANDMASSES = "WORLDGEN_STEP_LANDMASSES";
    public static final String WORLDGEN_STEP_QUOTAS = "WORLDGEN_STEP_QUOTAS";
    public static final String WORLDGEN_STEP_RIVERS = "WORLDGEN_STEP_RIVERS";
    public static final String WORLDGEN_STEP_DYNASTIES = "WORLDGEN_STEP_DYNASTIES";
    public static final String WORLDGEN_STEP_GEN_COMPLETE = "WORLDGEN_STEP_GEN_COMPLETE";
    public static final String WORLDGEN_STEP_FINALIZE = "WORLDGEN_STEP_FINALIZE";
    public static final String MAP_MODE_TIMEZONES = "MAP_MODE_TIMEZONES";
    public static final String MAP_TOOLTIP_TIMEZONE = "MAP_TOOLTIP_TIMEZONE";
    public static final String MAP_TOOLTIP_LOCAL_TIME = "MAP_TOOLTIP_LOCAL_TIME";
    public static final String STAT_TIMEZONE = "STAT_TIMEZONE";
    public static final String STATS_TAB_COLONY_LOG = "STATS_TAB_COLONY_LOG";
    public static final String COLONY_LOG_COL_COLONY = "COLONY_LOG_COL_COLONY";
    public static final String COLONY_LOG_EMPTY = "COLONY_LOG_EMPTY";
    public static final String ABILITY_ACTIVE_MONTHS_FMT = "ABILITY_ACTIVE_MONTHS_FMT";
    public static final String ABILITY_ERROR_NO_ELIGIBLE_COLONIES = "ABILITY_ERROR_NO_ELIGIBLE_COLONIES";
    public static final String ABILITY_MASS_FLIGHT_READY_FMT = "ABILITY_MASS_FLIGHT_READY_FMT";
    public static final String ALERT_RIGHT_CLICK_DISMISS = "ALERT_RIGHT_CLICK_DISMISS";
    public static final String TRIGGER_BATCH_TITLE = "TRIGGER_BATCH_TITLE";
    public static final String SETTINGS_SKIP_TUTORIALS = "SETTINGS_SKIP_TUTORIALS";
    public static final String SETTINGS_SKIP_TUTORIALS_TT = "SETTINGS_SKIP_TUTORIALS_TT";
    public static final String SETTINGS_CHEAT_REVEAL_GLOSSARY = "SETTINGS_CHEAT_REVEAL_GLOSSARY";
    public static final String SETTINGS_CHEAT_REVEAL_GLOSSARY_TT = "SETTINGS_CHEAT_REVEAL_GLOSSARY_TT";
    public static final String SETTINGS_RESET_GLOSSARY = "SETTINGS_RESET_GLOSSARY";
    public static final String SETTINGS_RESET_GLOSSARY_CONFIRM = "SETTINGS_RESET_GLOSSARY_CONFIRM";
    public static final String HELP_REPLAY_TUTORIAL = "HELP_REPLAY_TUTORIAL";
    public static final String HELP_TUTORIAL_STEP_FMT = "HELP_TUTORIAL_STEP_FMT";
    public static final String HELP_TUTORIAL_PAGE_STORY = "HELP_TUTORIAL_PAGE_STORY";
    public static final String HELP_TUTORIAL_PAGE_SURVIVAL = "HELP_TUTORIAL_PAGE_SURVIVAL";
    public static final String HELP_TUTORIAL_PAGE_THREATS = "HELP_TUTORIAL_PAGE_THREATS";
    public static final String HELP_TUTORIAL_PAGE_COMBAT_ABILITIES = "HELP_TUTORIAL_PAGE_COMBAT_ABILITIES";
    public static final String HELP_TUTORIAL_PAGE_DYNASTY = "HELP_TUTORIAL_PAGE_DYNASTY";
    public static final String HELP_TUTORIAL_COMBAT_ABILITIES = "HELP_TUTORIAL_COMBAT_ABILITIES";
    public static final String HOTKEY_G = "HOTKEY_G";
    public static final String CHEAT_GLOSSARY_REVEALED_TITLE = "CHEAT_GLOSSARY_REVEALED_TITLE";
    public static final String CHEAT_GLOSSARY_REVEALED_MSG = "CHEAT_GLOSSARY_REVEALED_MSG";
    public static final String HELP_UNDISCOVERED_TITLE = "HELP_UNDISCOVERED_TITLE";
    public static final String HELP_DISCOVERY_PROGRESS_FMT = "HELP_DISCOVERY_PROGRESS_FMT";
    public static final String HELP_DISCOVERY_REVEAL_ALL_BADGE = "HELP_DISCOVERY_REVEAL_ALL_BADGE";
    public static final String HELP_SEARCH_LABEL = "HELP_SEARCH_LABEL";
    public static final String HELP_FILTER_ALL = "HELP_FILTER_ALL";
    public static final String HELP_FILTER_DISCOVERED = "HELP_FILTER_DISCOVERED";
    public static final String HELP_FILTER_UNDISCOVERED = "HELP_FILTER_UNDISCOVERED";
    public static final String HELP_HINT_SPECIES = "HELP_HINT_SPECIES";
    public static final String HELP_HINT_ASSIMILATION = "HELP_HINT_ASSIMILATION";
    public static final String HELP_HINT_ANT_CLASS = "HELP_HINT_ANT_CLASS";
    public static final String HELP_HINT_ANT_MOD = "HELP_HINT_ANT_MOD";
    public static final String HELP_HINT_CRITTER = "HELP_HINT_CRITTER";
    public static final String HELP_HINT_ANT_ROLE = "HELP_HINT_ANT_ROLE";
    public static final String HELP_HINT_RANK = "HELP_HINT_RANK";
    public static final String HELP_HINT_TRADE_METHOD = "HELP_HINT_TRADE_METHOD";
    public static final String HELP_HINT_LOYALTY_MODIFIER = "HELP_HINT_LOYALTY_MODIFIER";
    public static final String HELP_HINT_UPGRADE = "HELP_HINT_UPGRADE";
    public static final String HELP_HINT_BUILDING = "HELP_HINT_BUILDING";
    public static final String HELP_HINT_SYNERGY = "HELP_HINT_SYNERGY";
    public static final String HELP_HINT_SKILL = "HELP_HINT_SKILL";
    public static final String HELP_HINT_RESOURCE = "HELP_HINT_RESOURCE";
    public static final String HELP_HINT_BIOME = "HELP_HINT_BIOME";
    public static final String HELP_HINT_WEATHER = "HELP_HINT_WEATHER";
    public static final String HELP_HINT_DISASTER = "HELP_HINT_DISASTER";
    public static final String SPOTLIGHT_TOUR_VIEWPORT_TITLE = "SPOTLIGHT_TOUR_VIEWPORT_TITLE";
    public static final String SPOTLIGHT_TOUR_VIEWPORT_BODY = "SPOTLIGHT_TOUR_VIEWPORT_BODY";
    public static final String SPOTLIGHT_TOUR_COLONY_TITLE = "SPOTLIGHT_TOUR_COLONY_TITLE";
    public static final String SPOTLIGHT_TOUR_COLONY_BODY = "SPOTLIGHT_TOUR_COLONY_BODY";
    public static final String SPOTLIGHT_TOUR_WORLD_TITLE = "SPOTLIGHT_TOUR_WORLD_TITLE";
    public static final String SPOTLIGHT_TOUR_WORLD_BODY = "SPOTLIGHT_TOUR_WORLD_BODY";
    public static final String SPOTLIGHT_TOUR_ALERTS_TITLE = "SPOTLIGHT_TOUR_ALERTS_TITLE";
    public static final String SPOTLIGHT_TOUR_ALERTS_BODY = "SPOTLIGHT_TOUR_ALERTS_BODY";
    public static final String SPOTLIGHT_TOUR_MINIMAP_TITLE = "SPOTLIGHT_TOUR_MINIMAP_TITLE";
    public static final String SPOTLIGHT_TOUR_MINIMAP_BODY = "SPOTLIGHT_TOUR_MINIMAP_BODY";
    public static final String SPOTLIGHT_TOUR_CONTROLS_TITLE = "SPOTLIGHT_TOUR_CONTROLS_TITLE";
    public static final String SPOTLIGHT_TOUR_CONTROLS_BODY = "SPOTLIGHT_TOUR_CONTROLS_BODY";
    public static final String SPOTLIGHT_TOUR_MENU_TITLE = "SPOTLIGHT_TOUR_MENU_TITLE";
    public static final String SPOTLIGHT_TOUR_MENU_BODY = "SPOTLIGHT_TOUR_MENU_BODY";
    public static final String SPOTLIGHT_CONTINUE = "SPOTLIGHT_CONTINUE";
    public static final String SPOTLIGHT_DISMISS_ALL = "SPOTLIGHT_DISMISS_ALL";
    public static final String SPOTLIGHT_VIEW_IN_HELP = "SPOTLIGHT_VIEW_IN_HELP";
    public static final String SPOTLIGHT_HOTKEY_FMT = "SPOTLIGHT_HOTKEY_FMT";
    public static final String SPOTLIGHT_NEW_BADGE = "SPOTLIGHT_NEW_BADGE";
    public static final String SPOTLIGHT_OPEN_ACTION_FMT = "SPOTLIGHT_OPEN_ACTION_FMT";
    public static final String SPOTLIGHT_OPEN_ACTION_KEY_FMT = "SPOTLIGHT_OPEN_ACTION_KEY_FMT";
    public static final String SPOTLIGHT_UNLOCK_ALERT_FMT = "SPOTLIGHT_UNLOCK_ALERT_FMT";
    public static final String SPOTLIGHT_UNLOCK_NUDGE_FMT = "SPOTLIGHT_UNLOCK_NUDGE_FMT";
    public static final String MENU_HELP = "MENU_HELP";
    public static final String DIALOG_TUT_ROLES_BASE_TITLE = "DIALOG_TUT_ROLES_BASE_TITLE";
    public static final String DIALOG_TUT_ROLES_BASE_BODY = "DIALOG_TUT_ROLES_BASE_BODY";
    public static final String DIALOG_TUT_ROLES_COMBAT_TITLE = "DIALOG_TUT_ROLES_COMBAT_TITLE";
    public static final String DIALOG_TUT_ROLES_COMBAT_BODY = "DIALOG_TUT_ROLES_COMBAT_BODY";
    public static final String DIALOG_TUT_ROLES_ROYALS_TITLE = "DIALOG_TUT_ROLES_ROYALS_TITLE";
    public static final String DIALOG_TUT_ROLES_ROYALS_BODY = "DIALOG_TUT_ROLES_ROYALS_BODY";
    public static final String DIALOG_TUT_ROLES_WAR_ECONOMY_TITLE = "DIALOG_TUT_ROLES_WAR_ECONOMY_TITLE";
    public static final String DIALOG_TUT_ROLES_WAR_ECONOMY_BODY = "DIALOG_TUT_ROLES_WAR_ECONOMY_BODY";
    public static final String DIALOG_TUT_HATCH_BASE_TITLE = "DIALOG_TUT_HATCH_BASE_TITLE";
    public static final String DIALOG_TUT_HATCH_BASE_BODY = "DIALOG_TUT_HATCH_BASE_BODY";
    public static final String DIALOG_TUT_HATCH_SUBTYPES_TITLE = "DIALOG_TUT_HATCH_SUBTYPES_TITLE";
    public static final String DIALOG_TUT_HATCH_SUBTYPES_BODY = "DIALOG_TUT_HATCH_SUBTYPES_BODY";
    public static final String DIALOG_TUT_UPGRADES_RESEARCH_TITLE = "DIALOG_TUT_UPGRADES_RESEARCH_TITLE";
    public static final String DIALOG_TUT_UPGRADES_RESEARCH_BODY = "DIALOG_TUT_UPGRADES_RESEARCH_BODY";
    public static final String DIALOG_TUT_UPGRADES_BUILD_TITLE = "DIALOG_TUT_UPGRADES_BUILD_TITLE";
    public static final String DIALOG_TUT_UPGRADES_BUILD_BODY = "DIALOG_TUT_UPGRADES_BUILD_BODY";
    public static final String DIALOG_TUT_UPGRADES_ASSIMILATION_TITLE = "DIALOG_TUT_UPGRADES_ASSIMILATION_TITLE";
    public static final String DIALOG_TUT_UPGRADES_ASSIMILATION_BODY = "DIALOG_TUT_UPGRADES_ASSIMILATION_BODY";
    public static final String DIALOG_TUT_UPGRADES_SYNERGY_TITLE = "DIALOG_TUT_UPGRADES_SYNERGY_TITLE";
    public static final String DIALOG_TUT_UPGRADES_SYNERGY_BODY = "DIALOG_TUT_UPGRADES_SYNERGY_BODY";
    public static final String DIALOG_TUT_ABILITIES_BASE_TITLE = "DIALOG_TUT_ABILITIES_BASE_TITLE";
    public static final String DIALOG_TUT_ABILITIES_BASE_BODY = "DIALOG_TUT_ABILITIES_BASE_BODY";
    public static final String DIALOG_TUT_ABILITIES_BUFFS_TITLE = "DIALOG_TUT_ABILITIES_BUFFS_TITLE";
    public static final String DIALOG_TUT_ABILITIES_BUFFS_BODY = "DIALOG_TUT_ABILITIES_BUFFS_BODY";
    public static final String DIALOG_TUT_CRITTERS_BASE_TITLE = "DIALOG_TUT_CRITTERS_BASE_TITLE";
    public static final String DIALOG_TUT_CRITTERS_BASE_BODY = "DIALOG_TUT_CRITTERS_BASE_BODY";
    public static final String DIALOG_TUT_CRITTERS_INVASIONS_TITLE = "DIALOG_TUT_CRITTERS_INVASIONS_TITLE";
    public static final String DIALOG_TUT_CRITTERS_INVASIONS_BODY = "DIALOG_TUT_CRITTERS_INVASIONS_BODY";
    public static final String DIALOG_TUT_CRITTERS_PETS_TITLE = "DIALOG_TUT_CRITTERS_PETS_TITLE";
    public static final String DIALOG_TUT_CRITTERS_PETS_BODY = "DIALOG_TUT_CRITTERS_PETS_BODY";
    public static final String DIALOG_TUT_DYNASTY_BASE_TITLE = "DIALOG_TUT_DYNASTY_BASE_TITLE";
    public static final String DIALOG_TUT_DYNASTY_BASE_BODY = "DIALOG_TUT_DYNASTY_BASE_BODY";
    public static final String DIALOG_TUT_DYNASTY_TRADE_TITLE = "DIALOG_TUT_DYNASTY_TRADE_TITLE";
    public static final String DIALOG_TUT_DYNASTY_TRADE_BODY = "DIALOG_TUT_DYNASTY_TRADE_BODY";
    public static final String DIALOG_TUT_DYNASTY_AUTOMATION_TITLE = "DIALOG_TUT_DYNASTY_AUTOMATION_TITLE";
    public static final String DIALOG_TUT_DYNASTY_AUTOMATION_BODY = "DIALOG_TUT_DYNASTY_AUTOMATION_BODY";
    public static final String DIALOG_TUT_DYNASTY_WARS_TITLE = "DIALOG_TUT_DYNASTY_WARS_TITLE";
    public static final String DIALOG_TUT_DYNASTY_WARS_BODY = "DIALOG_TUT_DYNASTY_WARS_BODY";
    public static final String DIALOG_TUT_MAP_BASE_TITLE = "DIALOG_TUT_MAP_BASE_TITLE";
    public static final String DIALOG_TUT_MAP_BASE_BODY = "DIALOG_TUT_MAP_BASE_BODY";
    public static final String DIALOG_TUT_MAP_EXPANSION_TITLE = "DIALOG_TUT_MAP_EXPANSION_TITLE";
    public static final String DIALOG_TUT_MAP_EXPANSION_BODY = "DIALOG_TUT_MAP_EXPANSION_BODY";
    public static final String DIALOG_TUT_MAP_TUNNELS_TITLE = "DIALOG_TUT_MAP_TUNNELS_TITLE";
    public static final String DIALOG_TUT_MAP_TUNNELS_BODY = "DIALOG_TUT_MAP_TUNNELS_BODY";
    public static final String DIALOG_TUT_STATS_BASE_TITLE = "DIALOG_TUT_STATS_BASE_TITLE";
    public static final String DIALOG_TUT_STATS_BASE_BODY = "DIALOG_TUT_STATS_BASE_BODY";
    public static final String SAVE_WORLD_PREVIEW = "SAVE_WORLD_PREVIEW";
    public static final String SAVE_WORLD_RANDOMIZE = "SAVE_WORLD_RANDOMIZE";
    public static final String SAVE_WORLD_GENERATE = "SAVE_WORLD_GENERATE";
    public static final String SAVE_WORLD_BACK_TO_PARAMS = "SAVE_WORLD_BACK_TO_PARAMS";
    public static final String SAVE_WORLD_CHOOSE_MAP = "SAVE_WORLD_CHOOSE_MAP";
    public static final String SAVE_WORLD_NO_MAP_SELECTED = "SAVE_WORLD_NO_MAP_SELECTED";
    public static final String SAVE_WORLD_PARAMS_TITLE = "SAVE_WORLD_PARAMS_TITLE";
    public static final String SAVE_WORLD_PREVIEW_TITLE = "SAVE_WORLD_PREVIEW_TITLE";
    public static final String SAVE_WORLD_REGENERATE = "SAVE_WORLD_REGENERATE";
    public static final String SAVE_WORLD_ACCEPT = "SAVE_WORLD_ACCEPT";
    public static final String SETTINGS_AUTO_SAVE_GENERATED_MAPS = "SETTINGS_AUTO_SAVE_GENERATED_MAPS";
    public static final String SETTINGS_AUTO_SAVE_GENERATED_MAPS_TT = "SETTINGS_AUTO_SAVE_GENERATED_MAPS_TT";
    public static final String SETTINGS_CHEAT_HEX_ENV_PICKER = "SETTINGS_CHEAT_HEX_ENV_PICKER";
    public static final String SETTINGS_CHEAT_HEX_ENV_PICKER_TT = "SETTINGS_CHEAT_HEX_ENV_PICKER_TT";
    public static final String PANEL_CHEAT_HEX_ENV = "PANEL_CHEAT_HEX_ENV";
    public static final String CHEAT_WEATHER_LABEL = "CHEAT_WEATHER_LABEL";
    public static final String CHEAT_DISASTER_LABEL = "CHEAT_DISASTER_LABEL";
    public static final String CHEAT_DISASTER_NONE = "CHEAT_DISASTER_NONE";
    public static final String STATS_TAB_GLOBAL = "STATS_TAB_GLOBAL";
    public static final String STAT_GLOBAL_CAT_TIME = "STAT_GLOBAL_CAT_TIME";
    public static final String STAT_GLOBAL_CAT_GAMES = "STAT_GLOBAL_CAT_GAMES";
    public static final String STAT_GLOBAL_CAT_COMBAT = "STAT_GLOBAL_CAT_COMBAT";
    public static final String STAT_GLOBAL_CAT_RECORDS = "STAT_GLOBAL_CAT_RECORDS";
    public static final String STAT_GLOBAL_PLAYTIME = "STAT_GLOBAL_PLAYTIME";
    public static final String STAT_GLOBAL_DAYS_PLAYED = "STAT_GLOBAL_DAYS_PLAYED";
    public static final String STAT_GLOBAL_GAMES_STARTED = "STAT_GLOBAL_GAMES_STARTED";
    public static final String STAT_GLOBAL_GAMES_FINISHED = "STAT_GLOBAL_GAMES_FINISHED";
    public static final String STAT_GLOBAL_GAMES_WON = "STAT_GLOBAL_GAMES_WON";
    public static final String STAT_GLOBAL_GAMES_LOST = "STAT_GLOBAL_GAMES_LOST";
    public static final String STAT_GLOBAL_MAPS_CREATED = "STAT_GLOBAL_MAPS_CREATED";
    public static final String STAT_GLOBAL_COLONIES_FOUNDED = "STAT_GLOBAL_COLONIES_FOUNDED";
    public static final String STAT_GLOBAL_WARS_WON = "STAT_GLOBAL_WARS_WON";
    public static final String STAT_GLOBAL_WARS_LOST = "STAT_GLOBAL_WARS_LOST";
    public static final String STAT_GLOBAL_HUNTS_WON = "STAT_GLOBAL_HUNTS_WON";
    public static final String STAT_GLOBAL_INVASIONS_DEFENDED = "STAT_GLOBAL_INVASIONS_DEFENDED";
    public static final String STAT_GLOBAL_SIM_BATTLES = "STAT_GLOBAL_SIM_BATTLES";
    public static final String STAT_GLOBAL_HIGHEST_POP = "STAT_GLOBAL_HIGHEST_POP";
    public static final String STAT_GLOBAL_MOST_COLONIES = "STAT_GLOBAL_MOST_COLONIES";
}
