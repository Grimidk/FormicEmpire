package com.grimidk.formicempire.classes.interfaces.game.managers;

import com.grimidk.formicempire.classes.constants.critter.Species;
import com.grimidk.formicempire.classes.constants.unlocks.Building;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.invasion.InvasionAlert;
import com.grimidk.formicempire.classes.entities.services.dynasty.DynastyRebellionService;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.i18n.ColonyLogPrefixes;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.managers.TradeManager;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;
import com.grimidk.formicempire.classes.interfaces.game.gamepanels.AlertPanel;
import com.grimidk.formicempire.classes.interfaces.game.gamepanels.AlertPanel.Alert;
import com.grimidk.formicempire.classes.interfaces.game.gamepanels.AlertPanel.Alert.Severity;
import com.grimidk.formicempire.classes.interfaces.game.rendering.OverworldAtmosphereRenderer;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.SwingUtilities;

public class AlertManager {
    private static final Pattern LEADING_NUMBER = Pattern.compile("(\\d+)");

    private Dynasty dynasty;
    private final AlertPanel panel;
    private final List<Alert> activeAlerts = new ArrayList<>();
    private final Set<String> dismissedPersistentKeys = new HashSet<>();
    private boolean gamePaused;

    private final int durationDefault = 10000;

    public AlertManager(Dynasty dynasty, AlertPanel panel) {
        this.dynasty = dynasty;
        this.panel = panel;
    }

    public AlertManager(Colony playerColony, AlertPanel panel) {
        this(playerColony != null ? playerColony.getDynasty() : null, panel);
    }

    public void setDynasty(Dynasty dynasty) {
        this.dynasty = dynasty;
    }

    public void setGamePaused(boolean paused) {
        this.gamePaused = paused;
        for (Alert alert : activeAlerts) {
            alert.setGamePaused(paused);
        }
    }

    public void postUnlockAlert(String key, String message, String tooltip, Icon icon, boolean persistent) {
        if (key == null || message == null || message.isBlank()) {
            return;
        }
        dismissedPersistentKeys.remove(key);
        Icon scaledIcon = (icon instanceof ImageIcon img) ? iconOf(img) : (icon != null ? icon : iconForKey("INFO"));
        for (Alert existing : activeAlerts) {
            if (key.equals(existing.key)) {
                existing.message = message;
                existing.tooltip = tooltip != null ? tooltip : message;
                existing.icon = scaledIcon;
                existing.severity = Severity.ACTIONABLE;
                existing.persistent = persistent;
                existing.clickable = true;
                if (!persistent) {
                    existing.bumpExpiry(15000L);
                }
                refreshPanel();
                return;
            }
        }
        Alert alert = new Alert(key, message, scaledIcon, tooltip != null ? tooltip : message, 15000L);
        alert.severity = Severity.ACTIONABLE;
        alert.persistent = persistent;
        alert.clickable = true;
        alert.setGamePaused(gamePaused);
        activeAlerts.add(alert);
        refreshPanel();
    }

    public void dismissAlert(String key) {
        if (key == null) {
            return;
        }
        boolean removedPersistent = false;
        Iterator<Alert> it = activeAlerts.iterator();
        while (it.hasNext()) {
            Alert alert = it.next();
            if (key.equals(alert.key)) {
                if (alert.persistent) {
                    removedPersistent = true;
                }
                it.remove();
            }
        }
        if (removedPersistent) {
            dismissedPersistentKeys.add(key);
        }
        refreshPanel();
    }

    private void refreshPanel() {
        sortActiveAlerts();
        SwingUtilities.invokeLater(() -> panel.updateAlerts(new ArrayList<>(activeAlerts)));
    }

    private void sortActiveAlerts() {
        activeAlerts.sort(Comparator.comparingInt(
                a -> a.severity != null ? a.severity.ordinal() : Severity.INFO.ordinal()));
    }

    private boolean isPlayerDynastyReady() {
        return dynasty != null && dynasty.isPlayer() && !dynasty.isDefeated();
    }

    private List<Colony> playerColonies() {
        if (!isPlayerDynastyReady()) {
            return List.of();
        }
        return dynasty.getColonies();
    }

    private List<Colony> coloniesCapitalFirst() {
        List<Colony> colonies = playerColonies();
        if (colonies.isEmpty()) {
            return colonies;
        }
        Colony capital = dynasty.getCapital();
        if (capital == null || colonies.get(0) == capital) {
            return colonies;
        }
        List<Colony> ordered = new ArrayList<>(colonies.size());
        ordered.add(capital);
        for (Colony colony : colonies) {
            if (colony != capital) {
                ordered.add(colony);
            }
        }
        return ordered;
    }

    private boolean multiColony() {
        return playerColonies().size() > 1;
    }

    private String withColonyContext(String base, Colony colony) {
        if (colony == null || !multiColony()) {
            return base;
        }
        return base + " — " + colony.getName();
    }

    private static String stripPrefix(String msg, String prefix) {
        if (!msg.startsWith(prefix)) {
            return msg;
        }
        String rest = msg.substring(prefix.length());
        if (rest.startsWith(" ")) {
            return rest.substring(1);
        }
        return rest;
    }

    private static Icon iconOf(ImageIcon source) {
        return AlertPanel.scaleAlertIcon(source);
    }

    private static Icon iconForKey(String key) {
        switch (key) {
            case "DEATH":
            case "DEAD":
                return iconOf(GameConstants.STATUS_DEAD.getIcon());
            case "STARVE":
                return iconOf(GameConstants.ICON_STAT_NET_FOOD);
            case "RESEARCH":
                return iconOf(GameConstants.ICON_RESEARCH);
            case "BUILD":
            case "SUCC":
                return iconOf(GameUnlocks.ABILITY_BUILD.getIcon());
            case "COMP":
                return iconOf(GameConstants.ROOM_PASSIVE_COMPOSTER);
            case "REBEL":
                return iconOf(GameConstants.ICON_STAT_LOYALTY);
            case "WAR":
                return iconOf(GameConstants.ICON_STAT_MILITARY_POWER);
            case "HUNT":
            case "HUNT_OK":
            case "HUNT_FAIL":
                return iconOf(GameConstants.ROLE_SCOUT.getIcon());
            case "INVASION":
            case "INVASION_OK":
            case "INVASION_FAIL":
                return iconOf(GameConstants.TYPE_ANT_LION.getIcon());
            case "TRADE":
                return iconOf(GameConstants.ICON_TRADE);
            case "NUPTIAL":
            case "PROMO":
                return iconOf(GameConstants.CLASS_QUEEN.getIcon());
            case "WARN":
                return iconOf(GameConstants.REPUTATION_WARY.getIcon());
            case "FAIL":
                return iconOf(GameConstants.REPUTATION_AGGRESSIVE.getIcon());
            case "DYN":
                return iconOf(GameConstants.ICON_STAT_REPUTATION);
            case "AUTO":
                return iconOf(GameConstants.ICON_AUTOMATION);
            case "DISASTER":
                ImageIcon disasterIcon = GameConstants.DISASTER_EARTHQUAKE.getIcon();
                if (disasterIcon != null && disasterIcon != GameConstants.ICON_UNKNOWN
                        && OverworldAtmosphereRenderer.hasVisiblePixels(disasterIcon.getImage())) {
                    return iconOf(disasterIcon);
                }
                return iconOf(GameConstants.REPUTATION_AGGRESSIVE.getIcon());
            case "INFO":
            default:
                return iconOf(GameConstants.REPUTATION_NEUTRAL.getIcon());
        }
    }

    private static String firstNumberFormatted(String text) {
        if (text == null) {
            return null;
        }
        Matcher matcher = LEADING_NUMBER.matcher(text);
        if (!matcher.find()) {
            return null;
        }
        try {
            return AssetStyles.formatNumber(Long.parseLong(matcher.group(1)));
        } catch (NumberFormatException ignored) {
            return matcher.group(1);
        }
    }

    public void checkStatus() {
        if (!isPlayerDynastyReady()) {
            return;
        }
        Iterator<Alert> it = activeAlerts.iterator();
        while (it.hasNext()) {
            Alert alert = it.next();
            if (!alert.persistent && alert.isExpired()) {
                it.remove();
            }
        }

        for (Colony colony : playerColonies()) {
            List<String> events = colony.consumeEvents();
            for (String msg : events) {
                ingestLogEvent(msg, colony);
            }
        }

        checkPendingInvasions();
        checkResourceWarning();
        checkAvailableResearch();
        checkAvailableBuildings();
        checkBodyPile();

        refreshPanel();
    }

    public void checkRebellionRisk(World world, TradeManager tradeManager) {
        if (!isPlayerDynastyReady() || world == null) {
            return;
        }
        for (Colony candidate : dynasty.getColonies()) {
            if (candidate.isCapital()) {
                continue;
            }
            if (DynastyRebellionService.isRebellionRisk(candidate, tradeManager, world)) {
                String name = candidate.getName();
                syncPersistentAlert(
                        "REBEL",
                        true,
                        name,
                        LanguageStrings.format(LanguageStrings.ALERT_REBELLION_RISK_FMT, name),
                        iconForKey("REBEL"),
                        candidate.getId());
                return;
            }
        }
        syncPersistentAlert("REBEL", false, null, null, null, -1);
    }

    public void ingestLogEvent(String msg) {
        ingestLogEvent(msg, null);
    }

    public void ingestLogEvent(String msg, Colony sourceColony) {
        if (msg == null || msg.isEmpty()) {
            return;
        }
        int targetColonyId = sourceColony != null ? sourceColony.getId() : -1;
        if (msg.startsWith(ColonyLogPrefixes.DEATH)) {
            String body = stripPrefix(msg, ColonyLogPrefixes.DEATH);
            String count = firstNumberFormatted(body);
            addTransientAlert("DEATH", count != null ? count : body, withColonyContext(body, sourceColony),
                    iconForKey("DEATH"), durationDefault, targetColonyId);
        } else if (msg.startsWith(ColonyLogPrefixes.WARNING)) {
            String body = stripPrefix(msg, ColonyLogPrefixes.WARNING);
            addTransientAlert("WARN", body, withColonyContext(body, sourceColony),
                    iconForKey("WARN"), durationDefault, targetColonyId);
        } else if (msg.startsWith(ColonyLogPrefixes.SUCCESS)) {
            String body = stripPrefix(msg, ColonyLogPrefixes.SUCCESS);
            addTransientAlert("SUCC", body, withColonyContext(body, sourceColony),
                    iconForKey("SUCC"), durationDefault, targetColonyId);
        } else if (msg.startsWith(ColonyLogPrefixes.COMPOST)) {
            String body = stripPrefix(msg, ColonyLogPrefixes.COMPOST);
            String count = firstNumberFormatted(body);
            addTransientAlert("COMP", count != null ? count : body, withColonyContext(body, sourceColony),
                    iconForKey("COMP"), durationDefault, targetColonyId);
        } else if (msg.startsWith(ColonyLogPrefixes.NUPTIAL)) {
            String body = stripPrefix(msg, ColonyLogPrefixes.NUPTIAL);
            String count = firstNumberFormatted(body);
            String shortMsg = count != null
                    ? count
                    : LanguageStrings.get(LanguageStrings.ALERT_NUPTIAL_FLIGHT);
            addTransientAlert("NUPTIAL", shortMsg, withColonyContext(body, sourceColony),
                    iconForKey("NUPTIAL"), durationDefault, targetColonyId);
        } else if (msg.startsWith(ColonyLogPrefixes.TRADE)) {
            String body = stripPrefix(msg, ColonyLogPrefixes.TRADE);
            addTransientAlert("TRADE", body, withColonyContext(body, sourceColony),
                    iconForKey("TRADE"), durationDefault, targetColonyId);
        } else if (msg.startsWith(ColonyLogPrefixes.DYNASTY)) {
            String body = stripPrefix(msg, ColonyLogPrefixes.DYNASTY);
            addTransientAlert("DYN", body, withColonyContext(body, sourceColony),
                    iconForKey("DYN"), durationDefault, targetColonyId);
        } else if (msg.startsWith(ColonyLogPrefixes.WAR)) {
            String body = stripPrefix(msg, ColonyLogPrefixes.WAR);
            addTransientAlert("WAR", body, withColonyContext(body, sourceColony),
                    iconForKey("WAR"), durationDefault, targetColonyId);
        } else if (msg.startsWith(ColonyLogPrefixes.FAILURE)) {
            String body = stripPrefix(msg, ColonyLogPrefixes.FAILURE);
            addTransientAlert("FAIL", body, withColonyContext(body, sourceColony),
                    iconForKey("FAIL"), durationDefault, targetColonyId);
        } else if (msg.startsWith(ColonyLogPrefixes.AUTOMATION)) {
            String body = stripPrefix(msg, ColonyLogPrefixes.AUTOMATION);
            addTransientAlert("AUTO", body, withColonyContext(body, sourceColony),
                    iconForKey("AUTO"), durationDefault, targetColonyId);
        } else if (msg.startsWith(ColonyLogPrefixes.PROMOTION)) {
            String body = stripPrefix(msg, ColonyLogPrefixes.PROMOTION);
            addTransientAlert("PROMO", body, withColonyContext(body, sourceColony),
                    iconForKey("PROMO"), durationDefault, targetColonyId);
        } else if (msg.startsWith(ColonyLogPrefixes.INVASION_SUCCESS)) {
            String body = stripPrefix(msg, ColonyLogPrefixes.INVASION_SUCCESS);
            addTransientAlert("INVASION_OK", body, withColonyContext(body, sourceColony),
                    iconForKey("INVASION_OK"), durationDefault, targetColonyId);
        } else if (msg.startsWith(ColonyLogPrefixes.INVASION_FAILURE)) {
            String body = stripPrefix(msg, ColonyLogPrefixes.INVASION_FAILURE);
            addTransientAlert("INVASION_FAIL", body, withColonyContext(body, sourceColony),
                    iconForKey("INVASION_FAIL"), durationDefault, targetColonyId);
        } else if (msg.startsWith(ColonyLogPrefixes.INVASION)) {
            String body = stripPrefix(msg, ColonyLogPrefixes.INVASION);
            addTransientAlert("INVASION", body, withColonyContext(body, sourceColony),
                    iconForKey("INVASION"), durationDefault, targetColonyId);
        } else if (msg.startsWith(ColonyLogPrefixes.HUNT_SUCCESS)) {
            String body = stripPrefix(msg, ColonyLogPrefixes.HUNT_SUCCESS);
            addTransientAlert("HUNT_OK", body, withColonyContext(body, sourceColony),
                    iconForKey("HUNT_OK"), durationDefault, targetColonyId);
        } else if (msg.startsWith(ColonyLogPrefixes.HUNT_FAILURE)) {
            String body = stripPrefix(msg, ColonyLogPrefixes.HUNT_FAILURE);
            addTransientAlert("HUNT_FAIL", body, withColonyContext(body, sourceColony),
                    iconForKey("HUNT_FAIL"), durationDefault, targetColonyId);
        } else if (msg.startsWith(ColonyLogPrefixes.HUNT)) {
            String body = stripPrefix(msg, ColonyLogPrefixes.HUNT);
            addTransientAlert("HUNT", body, withColonyContext(body, sourceColony),
                    iconForKey("HUNT"), durationDefault, targetColonyId);
        } else if (msg.startsWith(ColonyLogPrefixes.DISASTER)) {
            String body = stripPrefix(msg, ColonyLogPrefixes.DISASTER);
            addTransientAlert("DISASTER", body, withColonyContext(body, sourceColony),
                    iconForKey("DISASTER"), durationDefault, targetColonyId);
        } else if (msg.startsWith(ColonyLogPrefixes.INFO)) {
            String body = stripPrefix(msg, ColonyLogPrefixes.INFO);
            addTransientAlert("INFO", body, withColonyContext(body, sourceColony),
                    iconForKey("INFO"), durationDefault, targetColonyId);
        } else {
            addTransientAlert("INFO", msg, withColonyContext(msg, sourceColony),
                    iconForKey("INFO"), durationDefault, targetColonyId);
        }
    }

    private static String detailKeyFor(String alertKey) {
        switch (alertKey) {
            case "DEATH":
                return LanguageStrings.ALERT_DETAIL_DEATH;
            case "DEAD":
                return LanguageStrings.ALERT_DETAIL_DEAD;
            case "STARVE":
                return LanguageStrings.ALERT_DETAIL_STARVE;
            case "RESEARCH":
                return LanguageStrings.ALERT_DETAIL_RESEARCH;
            case "BUILD":
                return LanguageStrings.ALERT_DETAIL_BUILD;
            case "SUCC":
                return LanguageStrings.ALERT_DETAIL_SUCC;
            case "COMP":
                return LanguageStrings.ALERT_DETAIL_COMP;
            case "NUPTIAL":
                return LanguageStrings.ALERT_DETAIL_NUPTIAL;
            case "REBEL":
                return LanguageStrings.ALERT_DETAIL_REBEL;
            case "WAR":
                return LanguageStrings.ALERT_DETAIL_WAR;
            case "HUNT":
                return LanguageStrings.ALERT_DETAIL_HUNT;
            case "HUNT_OK":
                return LanguageStrings.ALERT_DETAIL_HUNT_SUCCESS;
            case "HUNT_FAIL":
                return LanguageStrings.ALERT_DETAIL_HUNT_FAILURE;
            case "INVASION":
                return LanguageStrings.ALERT_DETAIL_INVASION;
            case "INVASION_OK":
                return LanguageStrings.ALERT_DETAIL_INVASION_SUCCESS;
            case "INVASION_FAIL":
                return LanguageStrings.ALERT_DETAIL_INVASION_FAILURE;
            case "TRADE":
                return LanguageStrings.ALERT_DETAIL_TRADE;
            case "DYN":
                return LanguageStrings.ALERT_DETAIL_DYN;
            case "WARN":
                return LanguageStrings.ALERT_DETAIL_WARN;
            case "FAIL":
                return LanguageStrings.ALERT_DETAIL_FAIL;
            case "AUTO":
                return LanguageStrings.ALERT_DETAIL_AUTO;
            case "PROMO":
                return LanguageStrings.ALERT_DETAIL_PROMO;
            case "DISASTER":
                return LanguageStrings.ALERT_DETAIL_DISASTER;
            case "INFO":
            default:
                return LanguageStrings.ALERT_DETAIL_INFO;
        }
    }

    private static String escapeHtml(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        return text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    private static Severity severityForKey(String alertKey) {
        if (alertKey == null) {
            return Severity.INFO;
        }
        return switch (alertKey) {
            case "INVASION", "STARVE", "REBEL", "DISASTER" -> Severity.CRITICAL;
            case "WAR", "INVASION_FAIL", "HUNT_FAIL", "FAIL", "WARN", "DEAD", "DEATH" -> Severity.WARNING;
            case "RESEARCH", "BUILD", "HUNT", "TRADE", "NUPTIAL" -> Severity.ACTIONABLE;
            default -> Severity.INFO;
        };
    }

    private static String composeTooltip(String alertKey, String detail) {
        String category = LanguageStrings.get(detailKeyFor(alertKey));
        String cleanedDetail = detail == null ? "" : detail.trim();
        String dismissHint = escapeHtml(LanguageStrings.get(LanguageStrings.ALERT_RIGHT_CLICK_DISMISS));
        if (cleanedDetail.isEmpty() || cleanedDetail.equals(category)) {
            return "<html>" + escapeHtml(category) + "<br><i>" + dismissHint + "</i></html>";
        }
        return "<html>" + escapeHtml(category) + "<br>" + escapeHtml(cleanedDetail)
                + "<br><i>" + dismissHint + "</i></html>";
    }

    private void addTransientAlert(String key, String msg, String detail, Icon icon, long duration,
            int targetColonyId) {
        upsertAlert(key, msg, detail, icon, duration, false, targetColonyId);
    }

    private void syncPersistentAlert(String key, boolean active, String msg, String detail, Icon icon,
            int targetColonyId) {
        if (!active) {
            dismissedPersistentKeys.remove(key);
            Iterator<Alert> it = activeAlerts.iterator();
            while (it.hasNext()) {
                Alert existing = it.next();
                if (existing.key.equals(key) && existing.persistent) {
                    it.remove();
                }
            }
            return;
        }
        if (dismissedPersistentKeys.contains(key)) {
            return;
        }
        upsertAlert(key, msg, detail, icon, durationDefault, true, targetColonyId);
    }

    private void upsertAlert(String key, String msg, String detail, Icon icon, long duration,
            boolean persistent, int targetColonyId) {
        String tooltip = composeTooltip(key, detail);
        Severity severity = severityForKey(key);
        for (int i = 0; i < activeAlerts.size(); i++) {
            Alert existing = activeAlerts.get(i);
            if (!existing.key.equals(key)) {
                continue;
            }
            existing.message = msg;
            existing.tooltip = tooltip;
            existing.icon = icon;
            existing.severity = severity;
            existing.persistent = persistent;
            existing.targetColonyId = targetColonyId;
            existing.clickable = true;
            existing.bumpExpiry(duration);
            existing.setGamePaused(gamePaused);
            sortActiveAlerts();
            return;
        }
        Alert created = new Alert(key, msg, icon, tooltip, duration);
        created.severity = severity;
        created.persistent = persistent;
        created.targetColonyId = targetColonyId;
        created.clickable = true;
        created.setGamePaused(gamePaused);
        activeAlerts.add(0, created);
        sortActiveAlerts();
    }

    public boolean hasActiveAlert(String key) {
        for (Alert alert : activeAlerts) {
            if (alert.key.equals(key)) {
                return true;
            }
        }
        return false;
    }

    Alert findAlert(String key) {
        for (Alert alert : activeAlerts) {
            if (alert.key.equals(key)) {
                return alert;
            }
        }
        return null;
    }

    List<Alert> getActiveAlertsSnapshot() {
        return new ArrayList<>(activeAlerts);
    }

    private static boolean isStarving(Colony colony) {
        int production = colony.getTotalProduction();
        int consumption = colony.getTotalConsumption();
        return consumption > production && colony.getMushrooms() < consumption * 24L;
    }

    private void checkPendingInvasions() {
        for (Colony colony : coloniesCapitalFirst()) {
            for (InvasionAlert alert : colony.getInvasionAlerts()) {
                if (alert == null || alert.isDefenseDispatched()) {
                    continue;
                }
                Species species = alert.getSpecies();
                String critterName = species != null
                        ? species.getName()
                        : LanguageStrings.get(LanguageStrings.BUG_ANT_LION);
                Icon icon = (species != null && species.getIcon() != null)
                        ? iconOf(species.getIcon())
                        : iconForKey("INVASION");
                String scopeLabel = alert.getScope() == InvasionAlert.Scope.DYNASTY
                        ? LanguageStrings.get(LanguageStrings.INVASION_SCOPE_DYNASTY)
                        : LanguageStrings.get(LanguageStrings.INVASION_SCOPE_COLONY);
                String detail = withColonyContext(
                        LanguageStrings.format(LanguageStrings.LOG_INVASION_ALERT_FMT,
                                critterName,
                                scopeLabel,
                                GameNumbers.INVASION_RESPONSE_HOURS),
                        colony);
                syncPersistentAlert("INVASION", true, critterName, detail, icon, colony.getId());
                return;
            }
        }
        syncPersistentAlert("INVASION", false, null, null, null, -1);
    }

    private void checkResourceWarning() {
        for (Colony colony : coloniesCapitalFirst()) {
            if (isStarving(colony)) {
                String msg = LanguageStrings.get(LanguageStrings.ALERT_STARVATION_RISK);
                syncPersistentAlert("STARVE", true, msg, withColonyContext(msg, colony),
                        iconForKey("STARVE"), colony.getId());
                return;
            }
        }
        syncPersistentAlert("STARVE", false, null, null, null, -1);
    }

    private void checkAvailableResearch() {
        for (Colony colony : coloniesCapitalFirst()) {
            if (colony.hasAffordableResearch()) {
                String msg = LanguageStrings.get(LanguageStrings.ALERT_NEW_RESEARCH);
                syncPersistentAlert("RESEARCH", true, msg, withColonyContext(msg, colony),
                        iconForKey("RESEARCH"), colony.getId());
                return;
            }
        }
        syncPersistentAlert("RESEARCH", false, null, null, null, -1);
    }

    private void checkAvailableBuildings() {
        for (Colony colony : coloniesCapitalFirst()) {
            Building building = colony.getAffordableBuildingForAlert();
            if (building != null) {
                String name = building.getName();
                Icon icon = building.getIcon() != null
                        ? iconOf(building.getIcon())
                        : iconForKey("BUILD");
                syncPersistentAlert("BUILD", true, name,
                        withColonyContext(
                                LanguageStrings.format(LanguageStrings.ALERT_CAN_BUILD_FMT, name),
                                colony),
                        icon, colony.getId());
                return;
            }
        }
        syncPersistentAlert("BUILD", false, null, null, null, -1);
    }

    private void checkBodyPile() {
        for (Colony colony : coloniesCapitalFirst()) {
            int deadCount = colony.getDeadAnts().size();
            if (deadCount >= 500) {
                String count = AssetStyles.formatNumber(deadCount);
                syncPersistentAlert("DEAD", true, count,
                        withColonyContext(
                                LanguageStrings.format(LanguageStrings.ALERT_BODY_PILE_FMT, count),
                                colony),
                        iconForKey("DEAD"), colony.getId());
                return;
            }
        }
        syncPersistentAlert("DEAD", false, null, null, null, -1);
    }
}
