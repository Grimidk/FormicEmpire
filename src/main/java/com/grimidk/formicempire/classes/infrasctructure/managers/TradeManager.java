package com.grimidk.formicempire.classes.infrasctructure.managers;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.grimidk.formicempire.classes.entities.dynasty.Trade;

public class TradeManager implements Runnable {

    private final Object lock = new Object();
    private final Set<Trade> activeTrades;

    public TradeManager() {
        this.activeTrades = new LinkedHashSet<>();
    }

    public void addTrade(Trade trade) {
        if (trade != null) {
            synchronized (lock) {
                activeTrades.add(trade);
            }
        }
    }

    public void removeTrade(Trade trade) {
        if (trade != null) {
            synchronized (lock) {
                activeTrades.remove(trade);
            }
        }
    }

    public List<Trade> getActiveTrades() {
        synchronized (lock) {
            return new ArrayList<>(activeTrades);
        }
    }

    public void clearActiveTrades() {
        synchronized (lock) {
            activeTrades.clear();
        }
    }

    @Override
    public void run() {
        updateTrades();
    }

    private void updateTrades() {
        List<Trade> snapshot;
        synchronized (lock) {
            if (activeTrades.isEmpty()) {
                return;
            }
            snapshot = new ArrayList<>(activeTrades);
        }
        List<Trade> toRemove = null;
        for (Trade trade : snapshot) {
            if (trade.isActive()) {
                trade.tick();
                if (!trade.isActive()) {
                    if (toRemove == null) {
                        toRemove = new ArrayList<>();
                    }
                    toRemove.add(trade);
                }
            } else {
                if (toRemove == null) {
                    toRemove = new ArrayList<>();
                }
                toRemove.add(trade);
            }
        }
        if (toRemove != null) {
            synchronized (lock) {
                for (Trade dead : toRemove) {
                    activeTrades.remove(dead);
                }
            }
        }
    }
}
