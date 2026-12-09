package com.grimidk.formicempire.classes.infrasctructure.managers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.grimidk.formicempire.classes.constants.misc.ResourceType;
import com.grimidk.formicempire.classes.entities.critter.Ant;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.dynasty.Trade;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;

class TradeManagerTest {

    private static Hex hexWithColony(int id, int q, int r, Dynasty dynasty) {
        Hex hex = new Hex();
        hex.setQ(q);
        hex.setR(r);
        Colony colony = new Colony(id, "C" + id, dynasty.isPlayer());
        dynasty.addColony(colony);
        hex.setColony(colony);
        colony.setHostHex(hex);
        return hex;
    }

    @Test
    void addRemoveClearAndDeduplicationPreserveInsertionOrder() {
        Dynasty d = new Dynasty(1, "D", false, GameConstants.SPECIES_OMNI);
        Hex h1 = hexWithColony(1, 0, 0, d);
        Hex h2 = hexWithColony(2, 1, 0, d);
        Hex h3 = hexWithColony(3, 2, 0, d);

        Trade t1 = new Trade(h1, h2, Map.of(GameConstants.RESOURCE_PLANT, 10.0), null,
                Map.of(GameConstants.CLASS_WORKER, 1), false, false, GameConstants.METHOD_LAND);
        Trade t2 = new Trade(h1, h3, Map.of(GameConstants.RESOURCE_WATER, 10.0), null,
                Map.of(GameConstants.CLASS_WORKER, 1), false, false, GameConstants.METHOD_LAND);

        TradeManager manager = new TradeManager();
        manager.addTrade(null);
        manager.addTrade(t1);
        manager.addTrade(t2);
        manager.addTrade(t1);

        assertEquals(List.of(t1, t2), manager.getActiveTrades());

        manager.removeTrade(t1);
        assertEquals(List.of(t2), manager.getActiveTrades());

        manager.clearActiveTrades();
        assertTrue(manager.getActiveTrades().isEmpty());
    }

    @Test
    void runTicksDeliveryAndRemovesCompletedAndInactiveTrades() {
        Dynasty d = new Dynasty(2, "D", false, GameConstants.SPECIES_OMNI);
        Hex originHex = hexWithColony(10, 0, 0, d);
        Hex destHex = hexWithColony(11, 1, 0, d);
        Colony origin = originHex.getColony();
        Colony dest = destHex.getColony();
        for (int i = 0; i < 20; i++) {
            origin.getWorkers().add(new Ant(origin, GameConstants.CLASS_WORKER));
        }
        origin.setPlants(2000.0);
        dest.setPlants(0.0);

        Trade inactive = new Trade(originHex, destHex, Map.of(GameConstants.RESOURCE_PLANT, 50.0), null,
                Map.of(GameConstants.CLASS_WORKER, 1), false, false, GameConstants.METHOD_LAND);
        inactive.setActive(false);

        Trade active = new Trade(originHex, destHex,
                Map.<ResourceType, Double>of(GameConstants.RESOURCE_PLANT, 1000.0), null,
                Map.of(GameConstants.CLASS_WORKER, 10), false, false, GameConstants.METHOD_TUNNEL);
        assertTrue(active.startTrip());

        TradeManager manager = new TradeManager();
        manager.addTrade(inactive);
        manager.addTrade(active);

        int maxTicks = active.getTotalHours() * 3 + 10;
        for (int i = 0; i < maxTicks && !manager.getActiveTrades().isEmpty(); i++) {
            manager.run();
        }

        assertFalse(active.isActive());
        assertTrue(manager.getActiveTrades().isEmpty());
        assertTrue(dest.getPlantsPrecise() > 0.0);
    }

    @Test
    void deliverLoadReturnsOverflowToOriginWhenDestinationFull() {
        Dynasty d = new Dynasty(3, "D", false, GameConstants.SPECIES_OMNI);
        d.unlockUpgrade(GameUnlocks.ASSIMILATED_LOCSENSE);
        Hex originHex = hexWithColony(20, 0, 0, d);
        Hex destHex = hexWithColony(21, 1, 0, d);
        Colony origin = originHex.getColony();
        Colony dest = destHex.getColony();
        for (int i = 0; i < 15; i++) {
            origin.getWorkers().add(new Ant(origin, GameConstants.CLASS_WORKER));
        }
        origin.setPlants(2000.0);
        double destCap = dest.getPlantsCapacity();
        dest.setPlants(destCap);

        Trade active = new Trade(originHex, destHex,
                Map.<ResourceType, Double>of(GameConstants.RESOURCE_PLANT, 500.0), null,
                Map.of(GameConstants.CLASS_WORKER, 10), false, false, GameConstants.METHOD_LAND);
        assertTrue(active.startTrip());
        double afterPickup = origin.getPlantsPrecise();
        assertEquals(1500.0, afterPickup, 0.01);

        TradeManager manager = new TradeManager();
        manager.addTrade(active);
        int ticks = active.getRemainingHours();
        for (int i = 0; i < ticks; i++) {
            manager.run();
        }

        assertEquals(destCap, dest.getPlantsPrecise(), 0.01);
        assertTrue(origin.getPlantsPrecise() > afterPickup);
    }
}
