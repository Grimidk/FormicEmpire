package com.grimidk.formicempire.classes.infrasctructure.managers;

import com.grimidk.formicempire.classes.constants.critter.Skill;
import com.grimidk.formicempire.classes.constants.critter.Species;
import com.grimidk.formicempire.classes.constants.critter.ant.AntClass;
import com.grimidk.formicempire.classes.constants.critter.ant.AntMod;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModSlot;
import com.grimidk.formicempire.classes.constants.critter.ant.AntRole;
import com.grimidk.formicempire.classes.constants.critter.ant.AntSpecies;
import com.grimidk.formicempire.classes.constants.dynasty.Rank;
import com.grimidk.formicempire.classes.constants.dynasty.TradeMethod;
import com.grimidk.formicempire.classes.constants.dynasty.colony.ColonyLoyaltyModifier;
import com.grimidk.formicempire.classes.constants.misc.ResourceType;
import com.grimidk.formicempire.classes.constants.unlocks.Assimilation;
import com.grimidk.formicempire.classes.constants.unlocks.Building;
import com.grimidk.formicempire.classes.constants.unlocks.Synergy;
import com.grimidk.formicempire.classes.constants.unlocks.Upgrade;
import com.grimidk.formicempire.classes.constants.world.Biome;
import com.grimidk.formicempire.classes.constants.world.DisasterType;
import com.grimidk.formicempire.classes.constants.world.Weather;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.dynasty.Trade;
import com.grimidk.formicempire.classes.entities.hunt.KnownHuntTarget;
import com.grimidk.formicempire.classes.entities.invasion.InvasionAlert;
import com.grimidk.formicempire.classes.entities.services.dynasty.DynastySynergyService;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.entities.world.ResourceSource;
import com.grimidk.formicempire.classes.infrasctructure.Engine;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

public class GlossaryDiscoveryService {

    public enum Category {
        ANT_SPECIES("antSpecies"),
        ASSIMILATION("assimilations"),
        ANT_CLASS("antClasses"),
        ANT_MOD("antMods"),
        CRITTER_SPECIES("critterSpecies"),
        ANT_ROLE("antRoles"),
        RANK("ranks"),
        TRADE_METHOD("tradeMethods"),
        LOYALTY_MODIFIER("loyaltyModifiers"),
        UPGRADE("upgrades"),
        BUILDING("buildings"),
        SYNERGY("synergies"),
        SKILL("skills"),
        RESOURCE("resources"),
        BIOME("biomes"),
        WEATHER("weathers"),
        DISASTER("disasters");

        private final String jsonKey;

        Category(String jsonKey) {
            this.jsonKey = jsonKey;
        }

        public String getJsonKey() {
            return jsonKey;
        }

        public static Category fromJsonKey(String key) {
            if (key == null) {
                return null;
            }
            for (Category c : values()) {
                if (c.jsonKey.equals(key)) {
                    return c;
                }
            }
            return null;
        }
    }

    private final Map<Category, Set<Integer>> discovered = new EnumMap<>(Category.class);
    private final Set<String> seenTutorials = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean dirty = new AtomicBoolean(false);
    private final AtomicLong version = new AtomicLong(0L);

    public GlossaryDiscoveryService() {
        for (Category c : Category.values()) {
            discovered.put(c, ConcurrentHashMap.newKeySet());
        }
        seedStarters(false);
    }

    public boolean discover(Category category, int id) {
        if (category == null || id <= 0) {
            return false;
        }
        Set<Integer> ids = discovered.get(category);
        if (ids.add(id)) {
            dirty.set(true);
            version.incrementAndGet();
            return true;
        }
        return false;
    }

    public boolean isDiscovered(Category category, int id) {
        return isDiscovered(category, id, false);
    }

    public boolean isDiscovered(Category category, int id, boolean revealAll) {
        if (revealAll) {
            return true;
        }
        if (category == null) {
            return false;
        }
        return isStarter(category, id) || discovered.get(category).contains(id);
    }

    public Set<Integer> snapshotIds(Category category) {
        if (category == null) {
            return Collections.emptySet();
        }
        return new HashSet<>(discovered.get(category));
    }

    public Map<Category, Set<Integer>> snapshotAllIds() {
        Map<Category, Set<Integer>> snapshot = new EnumMap<>(Category.class);
        for (Category c : Category.values()) {
            snapshot.put(c, new HashSet<>(discovered.get(c)));
        }
        return snapshot;
    }

    public boolean isTutorialSeen(String pageId) {
        if (pageId == null || pageId.isBlank()) {
            return false;
        }
        return seenTutorials.contains(pageId);
    }

    public boolean markTutorialSeen(String pageId) {
        if (pageId == null || pageId.isBlank()) {
            return false;
        }
        if (seenTutorials.add(pageId)) {
            dirty.set(true);
            version.incrementAndGet();
            return true;
        }
        return false;
    }

    public boolean markTutorialsSeen(Collection<String> pageIds) {
        if (pageIds == null || pageIds.isEmpty()) {
            return false;
        }
        boolean changed = false;
        for (String pageId : pageIds) {
            if (pageId != null && !pageId.isBlank() && seenTutorials.add(pageId)) {
                changed = true;
            }
        }
        if (changed) {
            dirty.set(true);
            version.incrementAndGet();
        }
        return changed;
    }

    public Set<String> snapshotSeenTutorials() {
        return new HashSet<>(seenTutorials);
    }

    public void replaceAll(Map<Category, Set<Integer>> loaded) {
        replaceAll(loaded, Collections.emptySet());
    }

    public void replaceAll(Map<Category, Set<Integer>> loaded, Collection<String> loadedSeenTutorials) {
        for (Category c : Category.values()) {
            discovered.get(c).clear();
        }
        if (loaded != null) {
            for (Map.Entry<Category, Set<Integer>> entry : loaded.entrySet()) {
                Category c = entry.getKey();
                Set<Integer> ids = entry.getValue();
                if (c != null && ids != null) {
                    discovered.get(c).addAll(ids);
                }
            }
        }
        seenTutorials.clear();
        if (loadedSeenTutorials != null) {
            for (String pageId : loadedSeenTutorials) {
                if (pageId != null && !pageId.isBlank()) {
                    seenTutorials.add(pageId);
                }
            }
        }
        seedStarters(false);
        dirty.set(false);
        version.incrementAndGet();
    }

    public void clearAll() {
        for (Category c : Category.values()) {
            discovered.get(c).clear();
        }
        seenTutorials.clear();
        seedStarters(true);
        dirty.set(true);
        version.incrementAndGet();
    }

    public boolean discoverAll() {
        boolean changed = false;
        for (AntSpecies s : GameConstants.getSpecies()) {
            changed |= discoverSilent(Category.ANT_SPECIES, s.getId());
            if (s.getAssimilation() != null) {
                changed |= discoverSilent(Category.ASSIMILATION, s.getAssimilation().getId());
            }
        }
        for (Assimilation a : GameUnlocks.getAssimilations()) {
            changed |= discoverSilent(Category.ASSIMILATION, a.getId());
        }
        for (AntClass c : GameConstants.getAntClasses()) {
            if (c != GameConstants.CLASS_DEAD && c != GameConstants.CLASS_ZOMBIE) {
                changed |= discoverSilent(Category.ANT_CLASS, c.getId());
            }
        }
        for (AntModSlot slot : GameConstants.getConfigurableModSlots()) {
            for (AntMod mod : GameConstants.getModsForSlot(slot)) {
                if (!mod.isNone()) {
                    changed |= discoverSilent(Category.ANT_MOD, mod.getId());
                }
            }
        }
        for (Species s : GameConstants.getCritterSpecies()) {
            changed |= discoverSilent(Category.CRITTER_SPECIES, s.getId());
        }
        for (AntRole role : GameConstants.getAntRoles()) {
            changed |= discoverSilent(Category.ANT_ROLE, role.getId());
        }
        for (Rank rank : GameConstants.getColonyRanks()) {
            changed |= discoverSilent(Category.RANK, rank.getId());
        }
        for (TradeMethod m : GameConstants.getTradeMethods()) {
            changed |= discoverSilent(Category.TRADE_METHOD, m.getId());
        }
        for (ColonyLoyaltyModifier m : GameConstants.getColonyLoyaltyModifiers()) {
            changed |= discoverSilent(Category.LOYALTY_MODIFIER, m.getId());
        }
        for (Upgrade u : GameUnlocks.getUpgrades()) {
            changed |= discoverSilent(Category.UPGRADE, u.getId());
        }
        for (Building b : GameUnlocks.getBuildings()) {
            changed |= discoverSilent(Category.BUILDING, b.getId());
        }
        for (Synergy s : GameUnlocks.getSynergies()) {
            changed |= discoverSilent(Category.SYNERGY, s.getId());
        }
        for (Skill skill : GameConstants.getSkills()) {
            changed |= discoverSilent(Category.SKILL, skill.getId());
        }
        for (ResourceType r : GameConstants.getResources()) {
            changed |= discoverSilent(Category.RESOURCE, r.getId());
        }
        for (Biome b : GameConstants.getBiomes()) {
            changed |= discoverSilent(Category.BIOME, b.getId());
        }
        for (Weather w : GameConstants.getWeathers()) {
            changed |= discoverSilent(Category.WEATHER, w.getId());
        }
        for (DisasterType d : GameConstants.getDisasterTypes()) {
            changed |= discoverSilent(Category.DISASTER, d.getId());
        }
        if (changed) {
            dirty.set(true);
            version.incrementAndGet();
        }
        return changed;
    }

    private boolean discoverSilent(Category category, int id) {
        return category != null && id > 0 && discovered.get(category).add(id);
    }

    public boolean isDirty() {
        return dirty.get();
    }

    public void clearDirty() {
        dirty.set(false);
    }

    public long getVersion() {
        return version.get();
    }

    public static boolean isStarter(Category category, int id) {
        if (category == null) {
            return false;
        }
        return switch (category) {
            case ANT_SPECIES -> id == GameConstants.SPECIES_OMNI.getId();
            case ANT_CLASS -> id == GameConstants.CLASS_EGG.getId()
                    || id == GameConstants.CLASS_LARVA.getId()
                    || id == GameConstants.CLASS_PUPA.getId()
                    || id == GameConstants.CLASS_WORKER.getId()
                    || id == GameConstants.CLASS_QUEEN.getId();
            case CRITTER_SPECIES -> id == GameConstants.TYPE_ANT.getId();
            case ANT_ROLE -> id == GameConstants.ROLE_FORAGER.getId()
                    || id == GameConstants.ROLE_NURSE.getId()
                    || id == GameConstants.ROLE_FARMER.getId()
                    || id == GameConstants.ROLE_LAYER.getId();
            case RANK -> id == GameConstants.RANK_COLONY.getId();
            case TRADE_METHOD -> id == GameConstants.METHOD_LAND.getId();
            case SKILL -> id == GameConstants.SKILL_BASIC_BITE.getId();
            case RESOURCE -> id == GameConstants.RESOURCE_PLANT.getId()
                    || id == GameConstants.RESOURCE_WATER.getId()
                    || id == GameConstants.RESOURCE_FUNGI.getId()
                    || id == GameConstants.RESOURCE_MEAT.getId();
            case WEATHER -> id == GameConstants.WEATHER_CLEAR.getId()
                    || id == GameConstants.WEATHER_RAIN.getId();
            case UPGRADE -> id == GameUnlocks.TYPE_EGG.getId()
                    || id == GameUnlocks.TYPE_WORKER.getId()
                    || id == GameUnlocks.TYPE_QUEEN.getId()
                    || id == GameUnlocks.ROLE_FORAGER.getId()
                    || id == GameUnlocks.ROLE_NURSE.getId()
                    || id == GameUnlocks.ROLE_FARMER.getId()
                    || id == GameUnlocks.ROLE_LAYER.getId()
                    || id == GameUnlocks.STAT_LONGEVITY.getId();
            case BUILDING -> id == GameUnlocks.ROYAL_CHAMBER_0.getId()
                    || id == GameUnlocks.EGG_CHAMBER_0.getId()
                    || id == GameUnlocks.MUSHROOM_CHAMBER_0.getId()
                    || id == GameUnlocks.PLANT_CHAMBER_0.getId()
                    || id == GameUnlocks.WATER_RESERVOIR_0.getId();
            default -> false;
        };
    }

    public int countDiscoverableTotal() {
        return countEntries(true);
    }

    public int countDiscoveredTotal(boolean revealAll) {
        return countEntries(revealAll);
    }

    private int countEntries(boolean countAllAsDiscovered) {
        int total = 0;
        boolean all = countAllAsDiscovered;

        for (AntSpecies s : GameConstants.getSpecies()) {
            if (all || isDiscovered(Category.ANT_SPECIES, s.getId())) {
                total++;
            }
            if (s.getAssimilation() != null
                    && (all || isDiscovered(Category.ASSIMILATION, s.getAssimilation().getId()))) {
                total++;
            }
        }
        for (AntClass c : GameConstants.getAntClasses()) {
            if (c == GameConstants.CLASS_DEAD || c == GameConstants.CLASS_ZOMBIE) {
                continue;
            }
            if (all || isDiscovered(Category.ANT_CLASS, c.getId())) {
                total++;
            }
        }
        for (AntModSlot slot : GameConstants.getConfigurableModSlots()) {
            for (AntMod mod : GameConstants.getModsForSlot(slot)) {
                if (!mod.isNone() && (all || isDiscovered(Category.ANT_MOD, mod.getId()))) {
                    total++;
                }
            }
        }
        for (Species s : GameConstants.getCritterSpecies()) {
            if (all || isDiscovered(Category.CRITTER_SPECIES, s.getId())) {
                total++;
            }
        }
        for (AntRole role : GameConstants.getAntRoles()) {
            if (all || isDiscovered(Category.ANT_ROLE, role.getId())) {
                total++;
            }
        }
        for (Rank rank : GameConstants.getColonyRanks()) {
            if (all || isDiscovered(Category.RANK, rank.getId())) {
                total++;
            }
        }
        for (TradeMethod m : GameConstants.getTradeMethods()) {
            if (all || isDiscovered(Category.TRADE_METHOD, m.getId())) {
                total++;
            }
        }
        for (ColonyLoyaltyModifier m : GameConstants.getColonyLoyaltyModifiers()) {
            if (all || isDiscovered(Category.LOYALTY_MODIFIER, m.getId())) {
                total++;
            }
        }
        for (Upgrade u : GameUnlocks.getUpgrades()) {
            if (all || isDiscovered(Category.UPGRADE, u.getId())) {
                total++;
            }
        }
        for (Building b : GameUnlocks.getBuildings()) {
            if (all || isDiscovered(Category.BUILDING, b.getId())) {
                total++;
            }
        }
        for (Synergy s : GameUnlocks.getSynergies()) {
            if (all || isDiscovered(Category.SYNERGY, s.getId())) {
                total++;
            }
        }
        for (Skill skill : GameConstants.getSkills()) {
            if (all || isDiscovered(Category.SKILL, skill.getId())) {
                total++;
            }
        }
        for (ResourceType r : GameConstants.getResources()) {
            if (all || isDiscovered(Category.RESOURCE, r.getId())) {
                total++;
            }
        }
        for (Biome b : GameConstants.getBiomes()) {
            if (all || isDiscovered(Category.BIOME, b.getId())) {
                total++;
            }
        }
        for (Weather w : GameConstants.getWeathers()) {
            if (all || isDiscovered(Category.WEATHER, w.getId())) {
                total++;
            }
        }
        for (DisasterType d : GameConstants.getDisasterTypes()) {
            if (all || isDiscovered(Category.DISASTER, d.getId())) {
                total++;
            }
        }
        return total;
    }

    public void discoverFromUpgrade(Upgrade upgrade) {
        if (upgrade == null) {
            return;
        }
        discover(Category.UPGRADE, upgrade.getId());
        AntRole mappedRole = GameUnlocks.getRoleForUpgrade(upgrade);
        if (mappedRole != null) {
            discover(Category.ANT_ROLE, mappedRole.getId());
        }
        if (upgrade == GameUnlocks.TYPE_SOLDIER) {
            discover(Category.ANT_CLASS, GameConstants.CLASS_SOLDIER.getId());
        } else if (upgrade == GameUnlocks.TYPE_MAJOR) {
            discover(Category.ANT_CLASS, GameConstants.CLASS_MAJOR.getId());
        } else if (upgrade == GameUnlocks.TYPE_PRINCESS) {
            discover(Category.ANT_CLASS, GameConstants.CLASS_PRINCESS.getId());
            discover(Category.ANT_CLASS, GameConstants.CLASS_DRONE.getId());
            discover(Category.ANT_ROLE, GameConstants.ROLE_DRONE.getId());
        } else if (upgrade == GameUnlocks.ABILITY_TUNNELS) {
            discover(Category.TRADE_METHOD, GameConstants.METHOD_TUNNEL.getId());
        } else if (upgrade == GameUnlocks.ROLE_SKYTRANS) {
            discover(Category.TRADE_METHOD, GameConstants.METHOD_AIR.getId());
        } else if (upgrade == GameUnlocks.ABILITY_BRIDGES) {
            discover(Category.TRADE_METHOD, GameConstants.METHOD_SEA.getId());
        }

        for (AntModSlot slot : GameConstants.getConfigurableModSlots()) {
            for (AntMod mod : GameConstants.getModsForSlot(slot)) {
                if (!mod.isNone() && upgrade.equals(mod.getRequiredUpgrade())) {
                    discover(Category.ANT_MOD, mod.getId());
                    if (mod.getGrantedSkill() != null) {
                        discover(Category.SKILL, mod.getGrantedSkill().getId());
                    }
                }
            }
        }
        for (Assimilation assimilation : GameUnlocks.getAssimilations()) {
            if (upgrade.equals(assimilation.getReward())) {
                discover(Category.ASSIMILATION, assimilation.getId());
            }
        }
        for (Synergy synergy : GameUnlocks.getSynergies()) {
            if (upgrade.equals(synergy.getReward())) {
                discover(Category.SYNERGY, synergy.getId());
            }
        }
    }

    public void syncFromWorld(World world) {
        if (world == null) {
            return;
        }
        if (world.getWeather() != null) {
            discover(Category.WEATHER, world.getWeather().getId());
        }
        Dynasty player = world.findPlayerDynasty();
        if (player == null) {
            return;
        }

        if (player.getSpecies() != null) {
            discover(Category.ANT_SPECIES, player.getSpecies().getId());
        }
        if (player.getRank() != null) {
            int maxRankId = player.getRank().getId();
            for (Rank rank : GameConstants.getColonyRanks()) {
                if (rank.getId() <= maxRankId) {
                    discover(Category.RANK, rank.getId());
                }
            }
        }
        for (Upgrade upgrade : player.getUnlockedUpgrades()) {
            discoverFromUpgrade(upgrade);
        }
        for (Assimilation assimilation : player.getCompletedAssimilations()) {
            if (assimilation != null) {
                discover(Category.ASSIMILATION, assimilation.getId());
                for (AntSpecies species : GameConstants.getSpecies()) {
                    if (assimilation.equals(species.getAssimilation())) {
                        discover(Category.ANT_SPECIES, species.getId());
                    }
                }
            }
        }
        for (Skill skill : player.getUnlockedSkills()) {
            if (skill != null) {
                discover(Category.SKILL, skill.getId());
            }
        }
        for (Synergy synergy : GameUnlocks.getSynergies()) {
            if (DynastySynergyService.hasAchieved(player, synergy)
                    || DynastySynergyService.isActive(player, synergy)) {
                discover(Category.SYNERGY, synergy.getId());
            }
        }
        if (!player.getTunnels().isEmpty()) {
            discover(Category.TRADE_METHOD, GameConstants.METHOD_TUNNEL.getId());
        }
        if (!player.getBridges().isEmpty()) {
            discover(Category.TRADE_METHOD, GameConstants.METHOD_SEA.getId());
        }

        Collection<Dynasty> dynasties = world.getDynastys();
        if (dynasties != null) {
            for (Dynasty other : dynasties) {
                if (other != null && other != player && other.getSpecies() != null
                        && player.hasDiscoveredDynasty(other, world)) {
                    discover(Category.ANT_SPECIES, other.getSpecies().getId());
                }
            }
        }

        Engine eng = world.getEngine();
        if (eng != null && eng.getTradeManager() != null) {
            for (Trade trade : eng.getTradeManager().getActiveTrades()) {
                if (trade == null || trade.getMethod() == null) {
                    continue;
                }
                Hex originHex = trade.getOrigin();
                Hex destHex = trade.getDestination();
                Colony origin = originHex != null ? originHex.getColony() : null;
                Colony dest = destHex != null ? destHex.getColony() : null;
                boolean involvesPlayer = (origin != null && origin.getDynasty() == player)
                        || (dest != null && dest.getDynasty() == player);
                if (involvesPlayer) {
                    discover(Category.TRADE_METHOD, trade.getMethod().getId());
                }
            }
        }

        if (world.getHexes() != null) {
            for (Hex hex : world.getHexes()) {
                if (hex == null || !player.isHexKnown(hex)) {
                    continue;
                }
                if (hex.getBiome() != null) {
                    discover(Category.BIOME, hex.getBiome().getId());
                }
                if (hex.getLocalWeather() != null) {
                    discover(Category.WEATHER, hex.getLocalWeather().getId());
                }
                if (hex.getDisasterType() != null) {
                    discover(Category.DISASTER, hex.getDisasterType().getId());
                }
            }
        }

        for (Colony colony : player.getColonies()) {
            if (colony == null) {
                continue;
            }
            for (Building building : colony.getUnlockedBuildings()) {
                if (building != null) {
                    discover(Category.BUILDING, building.getId());
                }
            }
            discoverColonyPopulation(colony);
            discoverColonyRoles(colony);
            discoverColonyResources(colony);
            discoverColonyCritters(colony);
            discoverColonyLoyaltyModifiers(colony, world, eng);
        }
    }

    private void discoverColonyPopulation(Colony colony) {
        if (!colony.getEggs().isEmpty()) discover(Category.ANT_CLASS, GameConstants.CLASS_EGG.getId());
        if (!colony.getLarvae().isEmpty()) discover(Category.ANT_CLASS, GameConstants.CLASS_LARVA.getId());
        if (!colony.getPupae().isEmpty()) discover(Category.ANT_CLASS, GameConstants.CLASS_PUPA.getId());
        if (!colony.getWorkers().isEmpty()) discover(Category.ANT_CLASS, GameConstants.CLASS_WORKER.getId());
        if (!colony.getSoldiers().isEmpty()) discover(Category.ANT_CLASS, GameConstants.CLASS_SOLDIER.getId());
        if (!colony.getMajors().isEmpty()) discover(Category.ANT_CLASS, GameConstants.CLASS_MAJOR.getId());
        if (!colony.getDrones().isEmpty()) discover(Category.ANT_CLASS, GameConstants.CLASS_DRONE.getId());
        if (!colony.getPrincesses().isEmpty()) discover(Category.ANT_CLASS, GameConstants.CLASS_PRINCESS.getId());
        if (!colony.getQueens().isEmpty()) discover(Category.ANT_CLASS, GameConstants.CLASS_QUEEN.getId());
    }

    private void discoverColonyRoles(Colony colony) {
        for (AntRole role : GameConstants.getAntRoles()) {
            if (colony.getAssignedRoleCount(role) > 0) {
                discover(Category.ANT_ROLE, role.getId());
            }
        }
    }

    private void discoverColonyResources(Colony colony) {
        if (colony.getPlants() > 0) discover(Category.RESOURCE, GameConstants.RESOURCE_PLANT.getId());
        if (colony.getWater() > 0) discover(Category.RESOURCE, GameConstants.RESOURCE_WATER.getId());
        if (colony.getMushrooms() > 0) discover(Category.RESOURCE, GameConstants.RESOURCE_FUNGI.getId());
        if (colony.getProtein() > 0) discover(Category.RESOURCE, GameConstants.RESOURCE_MEAT.getId());
        if (colony.getMinerals() > 0) discover(Category.RESOURCE, GameConstants.RESOURCE_ROCK.getId());
        if (colony.getResins() > 0) discover(Category.RESOURCE, GameConstants.RESOURCE_RESIN.getId());
        if (colony.getSyrups() > 0) discover(Category.RESOURCE, GameConstants.RESOURCE_SYRUP.getId());

        if (colony.getLocationService() != null && colony.getLocationService().getDiscoveredSources() != null) {
            for (ResourceSource source : colony.getLocationService().getDiscoveredSources()) {
                if (source != null && source.getResourceType() != null) {
                    discover(Category.RESOURCE, source.getResourceType().getId());
                }
            }
        }
    }

    private void discoverColonyCritters(Colony colony) {
        if (colony.getAphids() > 0) discover(Category.CRITTER_SPECIES, GameConstants.TYPE_APHID.getId());
        if (colony.getSymbioticMites() > 0) discover(Category.CRITTER_SPECIES, GameConstants.TYPE_SYMBIOTIC_MITE.getId());
        if (colony.getDermestids() > 0) discover(Category.CRITTER_SPECIES, GameConstants.TYPE_DERMESTID.getId());
        if (colony.getParasiteAnts() > 0) discover(Category.CRITTER_SPECIES, GameConstants.TYPE_PARASITE_ANT.getId());
        if (colony.getParasiticMites() > 0) discover(Category.CRITTER_SPECIES, GameConstants.TYPE_PARASITIC_MITE.getId());

        for (KnownHuntTarget target : colony.getKnownHuntTargets()) {
            if (target != null && target.getSpeciesId() > 0) {
                discover(Category.CRITTER_SPECIES, target.getSpeciesId());
            }
        }
        for (InvasionAlert alert : colony.getInvasionAlerts()) {
            if (alert != null && alert.getSpeciesId() > 0) {
                discover(Category.CRITTER_SPECIES, alert.getSpeciesId());
            }
        }
    }

    private void discoverColonyLoyaltyModifiers(Colony colony, World world, Engine engine) {
        boolean isCapitalColony = colony.getDynasty() != null
                ? colony.getDynasty().getCapital() == colony
                : colony.isCapital();
        if (isCapitalColony) {
            discover(Category.LOYALTY_MODIFIER, GameConstants.LOYALTY_MODIFIER_CAPITAL.getId());
        }
        if (colony.hasCompleteTunnel(world)) {
            discover(Category.LOYALTY_MODIFIER, GameConstants.LOYALTY_MODIFIER_TUNNEL.getId());
        }
        TradeManager tm = engine != null ? engine.getTradeManager() : null;
        if (tm != null && colony.participatesInActiveTrade(tm, world)) {
            discover(Category.LOYALTY_MODIFIER, GameConstants.LOYALTY_MODIFIER_TRADE.getId());
        }
        for (String key : colony.copyLoyaltyModifierRemainingDays().keySet()) {
            ColonyLoyaltyModifier modifier = GameConstants.getColonyLoyaltyModifierByKey(key);
            if (modifier != null) {
                discover(Category.LOYALTY_MODIFIER, modifier.getId());
            }
        }
    }

    private void seedStarters(boolean markDirty) {
        for (AntSpecies s : GameConstants.getSpecies()) {
            if (isStarter(Category.ANT_SPECIES, s.getId())) {
                addStarter(Category.ANT_SPECIES, s.getId(), markDirty);
            }
        }
        for (AntClass c : GameConstants.getAntClasses()) {
            if (isStarter(Category.ANT_CLASS, c.getId())) {
                addStarter(Category.ANT_CLASS, c.getId(), markDirty);
            }
        }
        for (Species s : GameConstants.getCritterSpecies()) {
            if (isStarter(Category.CRITTER_SPECIES, s.getId())) {
                addStarter(Category.CRITTER_SPECIES, s.getId(), markDirty);
            }
        }
        for (AntRole r : GameConstants.getAntRoles()) {
            if (isStarter(Category.ANT_ROLE, r.getId())) {
                addStarter(Category.ANT_ROLE, r.getId(), markDirty);
            }
        }
        for (Rank r : GameConstants.getColonyRanks()) {
            if (isStarter(Category.RANK, r.getId())) {
                addStarter(Category.RANK, r.getId(), markDirty);
            }
        }
        for (TradeMethod m : GameConstants.getTradeMethods()) {
            if (isStarter(Category.TRADE_METHOD, m.getId())) {
                addStarter(Category.TRADE_METHOD, m.getId(), markDirty);
            }
        }
        for (Skill s : GameConstants.getSkills()) {
            if (isStarter(Category.SKILL, s.getId())) {
                addStarter(Category.SKILL, s.getId(), markDirty);
            }
        }
        for (ResourceType r : GameConstants.getResources()) {
            if (isStarter(Category.RESOURCE, r.getId())) {
                addStarter(Category.RESOURCE, r.getId(), markDirty);
            }
        }
        for (Weather w : GameConstants.getWeathers()) {
            if (isStarter(Category.WEATHER, w.getId())) {
                addStarter(Category.WEATHER, w.getId(), markDirty);
            }
        }
        for (Upgrade u : GameUnlocks.getUpgrades()) {
            if (isStarter(Category.UPGRADE, u.getId())) {
                addStarter(Category.UPGRADE, u.getId(), markDirty);
            }
        }
        for (Building b : GameUnlocks.getBuildings()) {
            if (isStarter(Category.BUILDING, b.getId())) {
                addStarter(Category.BUILDING, b.getId(), markDirty);
            }
        }
    }

    private void addStarter(Category category, int id, boolean markDirty) {
        if (discovered.get(category).add(id) && markDirty) {
            dirty.set(true);
        }
    }
}
