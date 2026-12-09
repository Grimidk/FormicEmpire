package com.grimidk.formicempire.classes.infrasctructure.managers;

import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.infrasctructure.World;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.LongSupplier;

public class GlobalStatsService {

    public record Snapshot(
            long totalPlaytimeSeconds,
            long totalInGameDaysPlayed,
            long gamesStarted,
            long gamesFinished,
            long gamesWon,
            long gamesLost,
            long mapsCreated,
            long coloniesFounded,
            long warsWon,
            long warsLost,
            long huntsWon,
            long invasionsDefended,
            long simulatorBattlesRun,
            long highestDynastyPopulation,
            long mostColoniesHeld) {
    }

    private final LongSupplier clockMillis;
    private final AtomicBoolean dirty = new AtomicBoolean(false);

    private long totalPlaytimeSeconds;
    private long totalInGameDaysPlayed;
    private long gamesStarted;
    private long gamesFinished;
    private long gamesWon;
    private long gamesLost;
    private long mapsCreated;
    private long coloniesFounded;
    private long warsWon;
    private long warsLost;
    private long huntsWon;
    private long invasionsDefended;
    private long simulatorBattlesRun;
    private long highestDynastyPopulation;
    private long mostColoniesHeld;
    private long activeSessionStartMs = -1L;

    public GlobalStatsService() {
        this(System::currentTimeMillis);
    }

    GlobalStatsService(LongSupplier clockMillis) {
        this.clockMillis = clockMillis != null ? clockMillis : System::currentTimeMillis;
    }

    public static String formatPlaytime(long totalSeconds) {
        long clamped = Math.max(0L, totalSeconds);
        long hours = clamped / 3600L;
        long minutes = (clamped % 3600L) / 60L;
        long seconds = clamped % 60L;
        if (hours > 0L) {
            return hours + "h " + minutes + "m " + seconds + "s";
        }
        if (minutes > 0L) {
            return minutes + "m " + seconds + "s";
        }
        return seconds + "s";
    }

    public synchronized void startSessionClock() {
        if (activeSessionStartMs < 0L) {
            activeSessionStartMs = clockMillis.getAsLong();
        }
    }

    public synchronized void checkpointSessionClock() {
        if (activeSessionStartMs < 0L) {
            return;
        }
        long now = clockMillis.getAsLong();
        long elapsedSeconds = Math.max(0L, (now - activeSessionStartMs) / 1000L);
        if (elapsedSeconds > 0L) {
            totalPlaytimeSeconds += elapsedSeconds;
            activeSessionStartMs += elapsedSeconds * 1000L;
            dirty.set(true);
        } else if (now < activeSessionStartMs) {
            activeSessionStartMs = now;
        }
    }

    public synchronized void stopSessionClock() {
        checkpointSessionClock();
        activeSessionStartMs = -1L;
    }

    public synchronized long getTotalPlaytimeSeconds() {
        if (activeSessionStartMs < 0L) {
            return totalPlaytimeSeconds;
        }
        long elapsedSeconds = Math.max(0L, (clockMillis.getAsLong() - activeSessionStartMs) / 1000L);
        return totalPlaytimeSeconds + elapsedSeconds;
    }

    public synchronized void recordInGameDayPlayed() {
        totalInGameDaysPlayed++;
        dirty.set(true);
    }

    public synchronized void recordGameStarted() {
        gamesStarted++;
        dirty.set(true);
    }

    public synchronized void recordGameWon() {
        gamesWon++;
        gamesFinished++;
        dirty.set(true);
    }

    public synchronized void recordGameLost() {
        gamesLost++;
        gamesFinished++;
        dirty.set(true);
    }

    public synchronized void recordMapCreated() {
        mapsCreated++;
        dirty.set(true);
    }

    public synchronized void recordColonyFounded() {
        coloniesFounded++;
        dirty.set(true);
    }

    public synchronized void recordWarWon() {
        warsWon++;
        dirty.set(true);
    }

    public synchronized void recordWarLost() {
        warsLost++;
        dirty.set(true);
    }

    public synchronized void recordHuntWon() {
        huntsWon++;
        dirty.set(true);
    }

    public synchronized void recordInvasionDefended() {
        invasionsDefended++;
        dirty.set(true);
    }

    public synchronized void recordSimulatorBattleRun() {
        simulatorBattlesRun++;
        dirty.set(true);
    }

    public synchronized void recordDynastyPopulation(long population) {
        long clamped = Math.max(0L, population);
        if (clamped > highestDynastyPopulation) {
            highestDynastyPopulation = clamped;
            dirty.set(true);
        }
    }

    public synchronized void recordDynastyColonies(long colonyCount) {
        long clamped = Math.max(0L, colonyCount);
        if (clamped > mostColoniesHeld) {
            mostColoniesHeld = clamped;
            dirty.set(true);
        }
    }

    public void syncFromWorld(World world) {
        if (world == null || !world.tracksGlobalStats()) {
            return;
        }
        List<Dynasty> dynasties = world.getDynastys();
        if (dynasties == null || dynasties.isEmpty()) {
            return;
        }
        Dynasty player = null;
        int rivalCount = 0;
        boolean allRivalsDefeated = true;
        for (Dynasty dynasty : dynasties) {
            if (dynasty == null) {
                continue;
            }
            if (dynasty.isPlayer()) {
                player = dynasty;
            } else {
                rivalCount++;
                if (!dynasty.isDefeated()) {
                    allRivalsDefeated = false;
                }
            }
        }
        if (player == null) {
            return;
        }

        long totalPopulation = 0L;
        List<Colony> colonies = player.getColonies();
        int colonyCount = colonies != null ? colonies.size() : 0;
        if (colonies != null) {
            for (Colony colony : colonies) {
                if (colony != null) {
                    totalPopulation += Math.max(0, colony.getAntTotal());
                }
            }
        }
        recordDynastyPopulation(totalPopulation);
        recordDynastyColonies(colonyCount);

        if (!world.isGlobalOutcomeRecorded()) {
            if (player.isDefeated()) {
                world.setGlobalOutcomeRecorded(true);
                recordGameLost();
            } else if (rivalCount > 0 && allRivalsDefeated) {
                world.setGlobalOutcomeRecorded(true);
                recordGameWon();
            }
        }
    }

    public synchronized Snapshot snapshot() {
        return new Snapshot(
                getTotalPlaytimeSeconds(),
                totalInGameDaysPlayed,
                gamesStarted,
                gamesFinished,
                gamesWon,
                gamesLost,
                mapsCreated,
                coloniesFounded,
                warsWon,
                warsLost,
                huntsWon,
                invasionsDefended,
                simulatorBattlesRun,
                highestDynastyPopulation,
                mostColoniesHeld);
    }

    public synchronized void replaceAll(Snapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        this.totalPlaytimeSeconds = Math.max(0L, snapshot.totalPlaytimeSeconds());
        this.totalInGameDaysPlayed = Math.max(0L, snapshot.totalInGameDaysPlayed());
        this.gamesStarted = Math.max(0L, snapshot.gamesStarted());
        this.gamesFinished = Math.max(0L, snapshot.gamesFinished());
        this.gamesWon = Math.max(0L, snapshot.gamesWon());
        this.gamesLost = Math.max(0L, snapshot.gamesLost());
        this.mapsCreated = Math.max(0L, snapshot.mapsCreated());
        this.coloniesFounded = Math.max(0L, snapshot.coloniesFounded());
        this.warsWon = Math.max(0L, snapshot.warsWon());
        this.warsLost = Math.max(0L, snapshot.warsLost());
        this.huntsWon = Math.max(0L, snapshot.huntsWon());
        this.invasionsDefended = Math.max(0L, snapshot.invasionsDefended());
        this.simulatorBattlesRun = Math.max(0L, snapshot.simulatorBattlesRun());
        this.highestDynastyPopulation = Math.max(0L, snapshot.highestDynastyPopulation());
        this.mostColoniesHeld = Math.max(0L, snapshot.mostColoniesHeld());
        this.dirty.set(false);
    }

    public boolean isDirty() {
        return dirty.get();
    }

    public void clearDirty() {
        dirty.set(false);
    }

    public synchronized void resetAll() {
        this.totalPlaytimeSeconds = 0L;
        this.totalInGameDaysPlayed = 0L;
        this.gamesStarted = 0L;
        this.gamesFinished = 0L;
        this.gamesWon = 0L;
        this.gamesLost = 0L;
        this.mapsCreated = 0L;
        this.coloniesFounded = 0L;
        this.warsWon = 0L;
        this.warsLost = 0L;
        this.huntsWon = 0L;
        this.invasionsDefended = 0L;
        this.simulatorBattlesRun = 0L;
        this.highestDynastyPopulation = 0L;
        this.mostColoniesHeld = 0L;
        this.activeSessionStartMs = -1L;
        this.dirty.set(false);
    }
}
