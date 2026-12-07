package com.grimidk.formicempire.classes.infrasctructure.registries;

import com.grimidk.formicempire.classes.infrasctructure.assets.AntSpriteCompositor;
import com.grimidk.formicempire.classes.infrasctructure.assets.CritterSpriteCompositor;
import com.grimidk.formicempire.classes.infrasctructure.assets.GameSpritePreloader;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.constants.critter.BugRole;
import com.grimidk.formicempire.classes.constants.critter.CritterClass;
import com.grimidk.formicempire.classes.constants.critter.Skill;
import com.grimidk.formicempire.classes.constants.critter.Species;
import com.grimidk.formicempire.classes.constants.critter.ant.AntClass;
import com.grimidk.formicempire.classes.constants.critter.ant.AntMod;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModProfile;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModSlot;
import com.grimidk.formicempire.classes.constants.critter.ant.AntClass;
import com.grimidk.formicempire.classes.constants.critter.ant.AntMod;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModProfile;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModSlot;
import com.grimidk.formicempire.classes.constants.critter.ant.AntRole;
import com.grimidk.formicempire.classes.constants.critter.ant.AntSpeciesPalette;
import com.grimidk.formicempire.classes.constants.critter.ant.AntStatus;
import com.grimidk.formicempire.classes.constants.critter.ant.MoveStatus;
import com.grimidk.formicempire.classes.constants.critter.ant.SpeciesDiet;
import com.grimidk.formicempire.classes.constants.dynasty.colony.CityTitle;
import com.grimidk.formicempire.classes.constants.dynasty.colony.ColonyLoyalty;
import com.grimidk.formicempire.classes.constants.dynasty.colony.ColonyLoyaltyModifier;
import com.grimidk.formicempire.classes.constants.dynasty.Rank;
import com.grimidk.formicempire.classes.constants.dynasty.DynastyTitle;
import com.grimidk.formicempire.classes.constants.dynasty.DiplomaticReputation;
import com.grimidk.formicempire.classes.constants.dynasty.DiplomaticReputationModifier;
import com.grimidk.formicempire.classes.constants.dynasty.BattleLine;
import com.grimidk.formicempire.classes.constants.dynasty.WarStagePhase;
import com.grimidk.formicempire.classes.constants.dynasty.WarStanding;
import com.grimidk.formicempire.classes.constants.misc.GameSpeed;
import com.grimidk.formicempire.classes.constants.dynasty.GeneticIntegrityModifier;
import com.grimidk.formicempire.classes.constants.misc.ResourceType;
import com.grimidk.formicempire.classes.constants.critter.ant.AntSpecies;
import com.grimidk.formicempire.classes.constants.misc.Tier;
import com.grimidk.formicempire.classes.constants.dynasty.TradeMethod;
import com.grimidk.formicempire.classes.constants.unlocks.Upgrade;
import com.grimidk.formicempire.classes.constants.world.Biome;
import com.grimidk.formicempire.classes.constants.world.BiomeRarity;
import com.grimidk.formicempire.classes.constants.world.ClimateZone;
import com.grimidk.formicempire.classes.constants.world.DisasterType;
import com.grimidk.formicempire.classes.constants.world.Humidity;
import com.grimidk.formicempire.classes.constants.world.HydrologyLevel;
import com.grimidk.formicempire.classes.constants.world.MoonPhase;
import com.grimidk.formicempire.classes.constants.world.Season;
import com.grimidk.formicempire.classes.constants.world.Temperature;
import com.grimidk.formicempire.classes.constants.world.TimeOfDay;
import com.grimidk.formicempire.classes.constants.world.Weather;
import com.grimidk.formicempire.classes.interfaces.ui.AssetStyles;

import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.ImageIcon;

public final class GameConstants {
    private GameConstants() {}

    private static final Map<String, ImageIcon> iconCache = new HashMap<>();

    private static ImageIcon loadIcon(String path) {
        if (iconCache.containsKey(path)) return iconCache.get(path);
        
        URL resourceUrl = Thread.currentThread().getContextClassLoader().getResource(path);
        if (resourceUrl == null) {
            System.err.println("CRITICAL ERROR: Resource not found: " + path);
            boolean isSprite = path != null && (path.startsWith("sprites/") || path.contains("sprite") || path.contains("backgrounds/"));
            String fallbackPath = isSprite ? "icons/social/Help.png" : "icons/misc/Unknown.png";
            URL fallback = Thread.currentThread().getContextClassLoader().getResource(fallbackPath);
            if (fallback == null) {
                fallback = Thread.currentThread().getContextClassLoader().getResource("icons/misc/Unknown.png");
            }
            if (fallback == null) {
                return null;
            }
            ImageIcon todo = new ImageIcon(fallback);
            GameSpritePreloader.ensureLoaded(todo);
            iconCache.put(path, todo);
            return todo;
        }
        ImageIcon icon = new ImageIcon(resourceUrl);
        GameSpritePreloader.ensureLoaded(icon);
        iconCache.put(path, icon);
        return icon;
    }

    private static ImageIcon loadOptionalIcon(String path) {
        if (iconCache.containsKey(path)) return iconCache.get(path);
        URL resourceUrl = Thread.currentThread().getContextClassLoader().getResource(path);
        if (resourceUrl == null) {
            return null;
        }
        ImageIcon icon = new ImageIcon(resourceUrl);
        GameSpritePreloader.ensureLoaded(icon);
        iconCache.put(path, icon);
        return icon;
    }

    // --- Building room overlay sprites ---
    public static final ImageIcon ROOM_ROYAL_L0 = loadIcon("sprites/buildings/rooms/RoyalL0.png");
    public static final ImageIcon ROOM_ROYAL_L1 = loadIcon("sprites/buildings/rooms/RoyalL1.png");
    public static final ImageIcon ROOM_ROYAL_L2 = loadIcon("sprites/buildings/rooms/RoyalL2.png");
    public static final ImageIcon ROOM_ROYAL_L3 = loadIcon("sprites/buildings/rooms/RoyalL3.png");
    public static final ImageIcon ROOM_ROYAL_L4 = loadIcon("sprites/buildings/rooms/RoyalL4.png");
    public static final ImageIcon ROOM_ROYAL_L5 = loadIcon("sprites/buildings/rooms/RoyalL5.png");
    public static final ImageIcon ROOM_EGG_L0 = loadIcon("sprites/buildings/rooms/EggL0.png");
    public static final ImageIcon ROOM_EGG_L1 = loadIcon("sprites/buildings/rooms/EggL1.png");
    public static final ImageIcon ROOM_EGG_L2 = loadIcon("sprites/buildings/rooms/EggL2.png");
    public static final ImageIcon ROOM_EGG_L3 = loadIcon("sprites/buildings/rooms/EggL3.png");
    public static final ImageIcon ROOM_EGG_L4 = loadIcon("sprites/buildings/rooms/EggL4.png");
    public static final ImageIcon ROOM_EGG_L5 = loadIcon("sprites/buildings/rooms/EggL5.png");
    public static final ImageIcon ROOM_MUSHROOM_L0 = loadIcon("sprites/buildings/rooms/MushroomL0.png");
    public static final ImageIcon ROOM_MUSHROOM_L1 = loadIcon("sprites/buildings/rooms/MushroomL1.png");
    public static final ImageIcon ROOM_MUSHROOM_L2 = loadIcon("sprites/buildings/rooms/MushroomL2.png");
    public static final ImageIcon ROOM_MUSHROOM_L3 = loadIcon("sprites/buildings/rooms/MushroomL3.png");
    public static final ImageIcon ROOM_MUSHROOM_L4 = loadIcon("sprites/buildings/rooms/MushroomL4.png");
    public static final ImageIcon ROOM_MUSHROOM_L5 = loadIcon("sprites/buildings/rooms/MushroomL5.png");
    public static final ImageIcon ROOM_PLANT_L0 = loadIcon("sprites/buildings/rooms/PlantL0.png");
    public static final ImageIcon ROOM_PLANT_L1 = loadIcon("sprites/buildings/rooms/PlantL1.png");
    public static final ImageIcon ROOM_PLANT_L2 = loadIcon("sprites/buildings/rooms/PlantL2.png");
    public static final ImageIcon ROOM_PLANT_L3 = loadIcon("sprites/buildings/rooms/PlantL3.png");
    public static final ImageIcon ROOM_PLANT_L4 = loadIcon("sprites/buildings/rooms/PlantL4.png");
    public static final ImageIcon ROOM_PLANT_L5 = loadIcon("sprites/buildings/rooms/PlantL5.png");
    public static final ImageIcon ROOM_WATER_L0 = loadIcon("sprites/buildings/rooms/WaterL0.png");
    public static final ImageIcon ROOM_WATER_L1 = loadIcon("sprites/buildings/rooms/WaterL1.png");
    public static final ImageIcon ROOM_WATER_L2 = loadIcon("sprites/buildings/rooms/WaterL2.png");
    public static final ImageIcon ROOM_WATER_L3 = loadIcon("sprites/buildings/rooms/WaterL3.png");
    public static final ImageIcon ROOM_WATER_L4 = loadIcon("sprites/buildings/rooms/WaterL4.png");
    public static final ImageIcon ROOM_WATER_L5 = loadIcon("sprites/buildings/rooms/WaterL5.png");
    public static final ImageIcon ROOM_MEAT_L0 = loadIcon("sprites/buildings/rooms/MeatL0.png");
    public static final ImageIcon ROOM_MEAT_L1 = loadIcon("sprites/buildings/rooms/MeatL1.png");
    public static final ImageIcon ROOM_MEAT_L2 = loadIcon("sprites/buildings/rooms/MeatL2.png");
    public static final ImageIcon ROOM_MEAT_L3 = loadIcon("sprites/buildings/rooms/MeatL3.png");
    public static final ImageIcon ROOM_MEAT_L4 = loadIcon("sprites/buildings/rooms/MeatL4.png");
    public static final ImageIcon ROOM_MEAT_L5 = loadIcon("sprites/buildings/rooms/MeatL5.png");
    public static final ImageIcon ROOM_SYRUP_L0 = loadIcon("sprites/buildings/rooms/SyrupL0.png");
    public static final ImageIcon ROOM_SYRUP_L1 = loadIcon("sprites/buildings/rooms/SyrupL1.png");
    public static final ImageIcon ROOM_SYRUP_L2 = loadIcon("sprites/buildings/rooms/SyrupL2.png");
    public static final ImageIcon ROOM_SYRUP_L3 = loadIcon("sprites/buildings/rooms/SyrupL3.png");
    public static final ImageIcon ROOM_SYRUP_L4 = loadIcon("sprites/buildings/rooms/SyrupL4.png");
    public static final ImageIcon ROOM_SYRUP_L5 = loadIcon("sprites/buildings/rooms/SyrupL5.png");
    public static final ImageIcon ROOM_ROCK_L0 = loadIcon("sprites/buildings/rooms/RockL0.png");
    public static final ImageIcon ROOM_ROCK_L1 = loadIcon("sprites/buildings/rooms/RockL1.png");
    public static final ImageIcon ROOM_ROCK_L2 = loadIcon("sprites/buildings/rooms/RockL2.png");
    public static final ImageIcon ROOM_ROCK_L3 = loadIcon("sprites/buildings/rooms/RockL3.png");
    public static final ImageIcon ROOM_ROCK_L4 = loadIcon("sprites/buildings/rooms/RockL4.png");
    public static final ImageIcon ROOM_ROCK_L5 = loadIcon("sprites/buildings/rooms/RockL5.png");
    public static final ImageIcon ROOM_RESIN_L0 = loadIcon("sprites/buildings/rooms/ResinL0.png");
    public static final ImageIcon ROOM_RESIN_L1 = loadIcon("sprites/buildings/rooms/ResinL1.png");
    public static final ImageIcon ROOM_RESIN_L2 = loadIcon("sprites/buildings/rooms/ResinL2.png");
    public static final ImageIcon ROOM_RESIN_L3 = loadIcon("sprites/buildings/rooms/ResinL3.png");
    public static final ImageIcon ROOM_RESIN_L4 = loadIcon("sprites/buildings/rooms/ResinL4.png");
    public static final ImageIcon ROOM_RESIN_L5 = loadIcon("sprites/buildings/rooms/ResinL5.png");
    public static final ImageIcon ROOM_PASSIVE_LAB = loadIcon("sprites/buildings/rooms/PassiveLab.png");
    public static final ImageIcon ROOM_PASSIVE_WATER = loadIcon("sprites/buildings/rooms/PassiveWater.png");
    public static final ImageIcon ROOM_PASSIVE_APHID = loadIcon("sprites/buildings/rooms/PassiveAphid.png");
    public static final ImageIcon ROOM_PASSIVE_NURSE = loadIcon("sprites/buildings/rooms/PassiveNurse.png");
    public static final ImageIcon ROOM_PASSIVE_FARM = loadIcon("sprites/buildings/rooms/PassiveFarm.png");
    public static final ImageIcon ROOM_PASSIVE_GRAVE = loadIcon("sprites/buildings/rooms/PassiveGrave.png");
    public static final ImageIcon ROOM_PASSIVE_COMPOSTER = loadIcon("sprites/buildings/rooms/PassiveComposter.png");
    public static final ImageIcon ROOM_PASSIVE_PROTEIN = loadIcon("sprites/buildings/rooms/PassiveWeb.png");
    public static final ImageIcon ROOM_PASSIVE_WEB = ROOM_PASSIVE_PROTEIN;
    public static final ImageIcon ROOM_MUSHROOM_MOUND_2 = loadIcon("sprites/buildings/rooms/MushroomMound2.png");
    public static final ImageIcon ROOM_MUSHROOM_MOUND_4 = loadIcon("sprites/buildings/rooms/MushroomMound4.png");
    public static final ImageIcon ROOM_PLANT_MOUND_2 = loadIcon("sprites/buildings/rooms/PlantMound2.png");
    public static final ImageIcon ROOM_PLANT_MOUND_4 = loadIcon("sprites/buildings/rooms/PlantMound4.png");
    public static final ImageIcon ROOM_WATER_MOUND_2 = loadIcon("sprites/buildings/rooms/WaterMound2.png");
    public static final ImageIcon ROOM_WATER_MOUND_4 = loadIcon("sprites/buildings/rooms/WaterMound4.png");
    public static final ImageIcon ROOM_MEAT_MOUND_2 = loadIcon("sprites/buildings/rooms/MeatMound2.png");
    public static final ImageIcon ROOM_MEAT_MOUND_4 = loadIcon("sprites/buildings/rooms/MeatMound4.png");
    public static final ImageIcon ROOM_SYRUP_MOUND_2 = loadIcon("sprites/buildings/rooms/SyrupMound2.png");
    public static final ImageIcon ROOM_SYRUP_MOUND_4 = loadIcon("sprites/buildings/rooms/SyrupMound4.png");
    public static final ImageIcon ROOM_ROCK_MOUND_2 = loadIcon("sprites/buildings/rooms/RockMound2.png");
    public static final ImageIcon ROOM_ROCK_MOUND_4 = loadIcon("sprites/buildings/rooms/RockMound4.png");
    public static final ImageIcon ROOM_RESIN_MOUND_2 = loadIcon("sprites/buildings/rooms/ResinMound2.png");
    public static final ImageIcon ROOM_RESIN_MOUND_4 = loadIcon("sprites/buildings/rooms/ResinMound4.png");

    // --- Convoy view tiles ---
    public static final ImageIcon CONVOY_TILE_SEA = loadIcon("backgrounds/convoy/SeaConvoyTile.png");
    public static final ImageIcon CONVOY_TILE_UNDERGROUND = loadIcon("backgrounds/convoy/UndergroundConvoyTile.png");
    public static final ImageIcon CONVOY_TILE_SKY = loadIcon("backgrounds/convoy/SkyConvoyTile.png");

    public static final ImageIcon TUNNEL_SPRITE = loadIcon("sprites/buildings/TunnelSprite.png");

    public static ImageIcon getCritterSprite(Species species) {
        return getCritterSprite(species, 1);
    }

    public static ImageIcon getCritterSprite(Species species, int legFrame) {
        return getCritterSprite(species, legFrame, 1);
    }

    public static ImageIcon getCritterSprite(Species species, int legFrame, int antennaFrame) {
        if (species == null) {
            return SPRITE_UNKNOWN;
        }
        if (species.hasComposedSprite()) {
            ImageIcon composed = CritterSpriteCompositor.getSprite(species, legFrame, antennaFrame);
            if (composed != null && composed != ICON_UNKNOWN) {
                return composed;
            }
        }
        ImageIcon sprite = species.getSprite();
        if (sprite != null && sprite != ICON_UNKNOWN) {
            return sprite;
        }
        return SPRITE_UNKNOWN != null ? SPRITE_UNKNOWN : ICON_UNKNOWN;
    }

    public static ImageIcon getAntSprite(AntClass type, AntSpecies species) {
        return getAntSprite(type, species, AntModProfile.standard());
    }

    public static ImageIcon getAntSprite(AntClass type, AntSpecies species, AntModProfile profile) {
        return getAntSprite(type, species, profile, 1, 1, 1, 1, false);
    }

    public static ImageIcon getAntSprite(
            AntClass type,
            AntSpecies species,
            AntModProfile profile,
            int legFrame,
            int jawFrame,
            int wingFrame) {
        return getAntSprite(type, species, profile, legFrame, jawFrame, wingFrame, 1, false);
    }

    public static ImageIcon getAntSprite(
            AntClass type,
            AntSpecies species,
            AntModProfile profile,
            int legFrame,
            int jawFrame,
            int wingFrame,
            int antennaFrame,
            boolean parasiticMites) {
        if (type == null) {
            return SPRITE_UNKNOWN;
        }
        if (type == CLASS_EGG || type == CLASS_LARVA || type == CLASS_PUPA || type == CLASS_DEAD || type == CLASS_ZOMBIE) {
            ImageIcon icon = loadIcon("sprites/ants/" + type.getSpriteName());
            return icon != null ? icon : (SPRITE_UNKNOWN != null ? SPRITE_UNKNOWN : ICON_UNKNOWN);
        }
        AntSpecies resolveSpecies = species != null ? species : SPECIES_OMNI;
        if (resolveSpecies.getPalette() != null) {
            ImageIcon icon = AntSpriteCompositor.getSprite(
                    type, resolveSpecies, profile, legFrame, jawFrame, wingFrame, antennaFrame, parasiticMites);
            if (icon != null) {
                return icon;
            }
        }
        return getBackupAntSprite(type);
    }

    public static ImageIcon getBackupAntSprite(AntClass type) {
        if (type == CLASS_WORKER) return loadIcon("sprites/backups/BackupWorker.png");
        if (type == CLASS_SOLDIER) return loadIcon("sprites/backups/BackupSoldier.png");
        if (type == CLASS_MAJOR) return loadIcon("sprites/backups/BackupMajor.png");
        if (type == CLASS_DRONE) return loadIcon("sprites/backups/BackupDrone.png");
        if (type == CLASS_PRINCESS) return loadIcon("sprites/backups/BackupPrincess.png");
        if (type == CLASS_QUEEN) return loadIcon("sprites/backups/BackupQueen.png");
        return SPRITE_UNKNOWN != null ? SPRITE_UNKNOWN : ICON_UNKNOWN;
    }

    private static AntSpeciesPalette palette(
            String headColor,
            String torsoColor,
            String abdomenColor,
            String wingPrimaryColor,
            String wingSecondaryColor,
            String droneColor,
            String droneWingPrimaryColor,
            String droneWingSecondaryColor,
            String honeypotColor) {
        return new AntSpeciesPalette(
                headColor, torsoColor, abdomenColor,
                wingPrimaryColor, wingSecondaryColor,
                droneColor, droneWingPrimaryColor, droneWingSecondaryColor,
                honeypotColor);
    }

    public static ImageIcon getRepresentativeAntSprite(AntSpecies species) {
        AntClass type = CLASS_WORKER;
        AntModProfile profile = AntModProfile.standard();

        if (species != null && species.getBaseUpgrades().contains(GameUnlocks.TYPE_MAJOR)) {
            type = CLASS_MAJOR;
        }

        AntMod traitMod = findSpeciesTraitMod(species);
        if (traitMod != null) {
            profile = profileWithMod(traitMod);
            if (traitMod.getAttackMult() > 1f) {
                type = CLASS_SOLDIER;
            } else {
                type = CLASS_WORKER;
            }
        }

        return getAntSprite(type, species, profile);
    }

    private static AntMod findSpeciesTraitMod(AntSpecies species) {
        if (species == null) {
            return null;
        }
        for (AntMod mod : antMods) {
            if (mod == null || mod.isNone() || mod.getRequiredUpgrade() == null) {
                continue;
            }
            if (species.getBaseUpgrades().contains(mod.getRequiredUpgrade())) {
                return mod;
            }
        }
        return null;
    }

    private static AntModProfile profileWithMod(AntMod mod) {
        int head = AntMod.DIGIT_NONE;
        int torso = AntMod.DIGIT_NONE;
        int abdomen = AntMod.DIGIT_NONE;
        int other = AntMod.DIGIT_NONE;
        switch (mod.getSlot()) {
            case HEAD -> head = mod.getDigit();
            case TORSO -> torso = mod.getDigit();
            case ABDOMEN -> abdomen = mod.getDigit();
            case OTHER -> other = mod.getDigit();
        }
        return AntModProfile.of(head, torso, abdomen, other);
    }

    public static ImageIcon getAssimilatedDroneSprite(AntSpecies species) {
        if (species == null || !hasAssimilatedDroneSprite(species)) {
            return null;
        }
        return loadIcon("sprites/ants/zero-drones/" + species.getZeroDroneSpriteFileName());
    }

    public static boolean hasAssimilatedDroneSprite(AntSpecies species) {
        if (species == null) {
            return false;
        }
        String path = "sprites/ants/zero-drones/" + species.getZeroDroneSpriteFileName();
        return Thread.currentThread().getContextClassLoader().getResource(path) != null;
    }

    private static Set<Upgrade> defaultSpeciesUpgrades(Upgrade speciesTrait) {
        return defaultSpeciesUpgrades(speciesTrait, DIET_FUNGIVOROUS);
    }

    private static Set<Upgrade> defaultSpeciesUpgrades(Upgrade speciesTrait, SpeciesDiet diet) {
        if (diet != null && diet.getId() == 2) {
            return Set.of(
                    GameUnlocks.TYPE_EGG, GameUnlocks.TYPE_QUEEN, GameUnlocks.TYPE_WORKER,
                    GameUnlocks.TYPE_SOLDIER, GameUnlocks.ROLE_FORAGER, GameUnlocks.ROLE_HUNTER,
                    GameUnlocks.ROLE_NURSE, GameUnlocks.ROLE_LAYER, GameUnlocks.STAT_SKELETON,
                    GameUnlocks.STAT_ACID, GameUnlocks.STAT_LONGEVITY, speciesTrait);
        }
        return Set.of(
                GameUnlocks.TYPE_EGG, GameUnlocks.TYPE_QUEEN, GameUnlocks.TYPE_WORKER,
                GameUnlocks.ROLE_FORAGER, GameUnlocks.ROLE_FARMER, GameUnlocks.ROLE_NURSE,
                GameUnlocks.ROLE_LAYER, GameUnlocks.STAT_SKELETON, GameUnlocks.STAT_ACID,
                GameUnlocks.STAT_LONGEVITY, speciesTrait);
    }

    private static final List<Biome> biomes = new ArrayList<>();
    private static final List<SpeciesDiet> speciesDiets = new ArrayList<>();
    private static final List<ResourceType> resources = new ArrayList<>();
    private static final List<TimeOfDay> timesOfDay = new ArrayList<>();
    private static final List<MoonPhase> moonPhases = new ArrayList<>();
    private static final List<Season> seasons = new ArrayList<>();
    private static final List<Weather> weathers = new ArrayList<>();
    private static final List<DisasterType> disasterTypes = new ArrayList<>();
    private static final List<AntStatus> antStatuses = new ArrayList<>();
    private static final List<MoveStatus> moveStatuses = new ArrayList<>();
    private static final List<CritterClass> critterClasses = new ArrayList<>();
    private static final List<Skill> skills = new ArrayList<>();
    private static final List<Species> critterSpecies = new ArrayList<>();
    private static final List<AntClass> antClasses = new ArrayList<>();
    private static final List<AntMod> antMods = new ArrayList<>();
    private static final List<AntRole> antRoles = new ArrayList<>();
    private static final List<Rank> colonyRanks = new ArrayList<>();
    private static final List<GameSpeed> gameSpeeds = new ArrayList<>();
    private static final List<DiplomaticReputation> diplomaticReputations = new ArrayList<>();
    private static final List<DiplomaticReputationModifier> diplomaticReputationModifiers = new ArrayList<>();
    private static final List<GeneticIntegrityModifier> geneticIntegrityModifiers = new ArrayList<>();
    private static final List<ColonyLoyalty> colonyLoyalties = new ArrayList<>();
    private static final List<ColonyLoyaltyModifier> colonyLoyaltyModifiers = new ArrayList<>();
    private static final List<DynastyTitle> dynastyTitles = new ArrayList<>();
    private static final List<CityTitle> cityTitles = new ArrayList<>();
    private static final List<AntSpecies> species = new ArrayList<>();
    private static final List<TradeMethod> tradeMethods = new ArrayList<>();
    private static final List<WarStagePhase> warStagePhases = new ArrayList<>();
    private static final List<WarStanding> warStandings = new ArrayList<>();
    private static final List<BattleLine> battleLines = new ArrayList<>();
    private static final List<Humidity> humidity = new ArrayList<>();
    private static final List<Temperature> temperature = new ArrayList<>();
    private static final List<ImageIcon> misc = new ArrayList<>();
    private static final List<Tier> tiers = new ArrayList<>();

    // --- Misc Icons ---
    public static final ImageIcon ICON_SOCIALISM = loadIcon("icons/misc/Socialism.png");
    static { misc.add(ICON_SOCIALISM); }
    public static final ImageIcon ICON_APHID = loadIcon("icons/critters/insect/hemiptera/aphid/Aphid.png");
    static { misc.add(ICON_APHID); }
    public static final ImageIcon ICON_SYMBIOTIC_MITE = loadIcon("icons/critters/arachnid/soilMite/SoilMite.png");
    static { misc.add(ICON_SYMBIOTIC_MITE); }
    public static final ImageIcon ICON_DERMESTID = loadIcon("icons/critters/insect/coleoptera/dermestid/Dermestid.png");
    static { misc.add(ICON_DERMESTID); }
    public static final ImageIcon ICON_PARASITIC_MITE = loadIcon("icons/critters/arachnid/parasiticMite/ParasiticMite.png");
    static { misc.add(ICON_PARASITIC_MITE); }
    public static final ImageIcon ICON_RESEARCH = loadIcon("icons/misc/Research.png");
    static { misc.add(ICON_RESEARCH); }
    public static final ImageIcon ICON_TRADE = loadIcon("icons/misc/Trade.png");
    static { misc.add(ICON_TRADE); }
    public static final ImageIcon ICON_AUTOMATION = loadIcon("icons/misc/Automation.png");
    static { misc.add(ICON_AUTOMATION); }
    public static final ImageIcon ICON_ATTACK = loadIcon("icons/misc/Attack.png");
    static { misc.add(ICON_ATTACK); }
    public static final ImageIcon ICON_DEFENSE = loadIcon("icons/misc/Defense.png");
    static { misc.add(ICON_DEFENSE); }
    public static final ImageIcon ICON_HEALTH = loadIcon("icons/misc/Health.png");
    static { misc.add(ICON_HEALTH); }
    public static final ImageIcon ICON_GROWTH = loadIcon("icons/misc/Growth.png");
    static { misc.add(ICON_GROWTH); }
    public static final ImageIcon ICON_RAFT = loadIcon("icons/misc/Raft.png");
    static { misc.add(ICON_RAFT); }
    public static final ImageIcon ICON_UNKNOWN = loadIcon("icons/misc/Unknown.png");
    static { misc.add(ICON_UNKNOWN); }
    public static final ImageIcon SPRITE_UNKNOWN = loadIcon("icons/social/Help.png");
    static { misc.add(SPRITE_UNKNOWN); }
    public static final ImageIcon ICON_STAT_LOYALTY = loadIcon("icons/misc/Loyalty.png");
    static { misc.add(ICON_STAT_LOYALTY); }
    public static final ImageIcon ICON_STAT_REPUTATION = loadIcon("icons/misc/Reputation.png");
    static { misc.add(ICON_STAT_REPUTATION); }
    public static final ImageIcon ICON_STAT_INTELLIGENCE = loadIcon("icons/misc/Intelligence.png");
    static { misc.add(ICON_STAT_INTELLIGENCE); }
    public static final ImageIcon ICON_STAT_COUNTER_INTELLIGENCE = loadIcon("icons/misc/CounterIntelligence.png");
    static { misc.add(ICON_STAT_COUNTER_INTELLIGENCE); }
    public static final ImageIcon ICON_STAT_GENETIC_INTEGRITY = loadIcon("icons/misc/GeneticIntegrity.png");
    static { misc.add(ICON_STAT_GENETIC_INTEGRITY); }
    public static final ImageIcon ICON_STAT_MILITARY_POWER = loadIcon("icons/misc/MilitaryPower.png");
    static { misc.add(ICON_STAT_MILITARY_POWER); }
    public static final ImageIcon ICON_STAT_COMBAT_CAPACITY = loadIcon("icons/misc/CombatCapacity.png");
    static { misc.add(ICON_STAT_COMBAT_CAPACITY); }
    public static final ImageIcon ICON_STAT_POPULATION = loadIcon("icons/misc/Population.png");
    static { misc.add(ICON_STAT_POPULATION); }
    public static final ImageIcon ICON_STAT_FOOD_CONSUMPTION = loadIcon("icons/misc/FoodConsumption.png");
    static { misc.add(ICON_STAT_FOOD_CONSUMPTION); }
    public static final ImageIcon ICON_STAT_FOOD_PRODUCTION = loadIcon("icons/misc/FoodProduction.png");
    static { misc.add(ICON_STAT_FOOD_PRODUCTION); }
    public static final ImageIcon ICON_STAT_NET_FOOD = loadIcon("icons/misc/NetFood.png");
    static { misc.add(ICON_STAT_NET_FOOD); }

    // --- Temperatures ---
    public static final Temperature TEMP_FREEZING = new Temperature(1, LanguageStrings.TEMP_FREEZING, 5,
        loadIcon("icons/temp/Freezing.png"));
    static { temperature.add(TEMP_FREEZING); }
    public static final Temperature TEMP_COLD = new Temperature(2, LanguageStrings.TEMP_COLD, 15,
        loadIcon("icons/temp/Cold.png"));
    static { temperature.add(TEMP_COLD); }
    public static final Temperature TEMP_CHILLY = new Temperature(3, LanguageStrings.TEMP_CHILLY, 20,
        loadIcon("icons/temp/Chilly.png"));
    static { temperature.add(TEMP_CHILLY); }
    public static final Temperature TEMP_GOOD = new Temperature(4, LanguageStrings.TEMP_GOOD, 28,
        loadIcon("icons/temp/Good.png"));
    static { temperature.add(TEMP_GOOD); }
    public static final Temperature TEMP_WARM = new Temperature(5, LanguageStrings.TEMP_WARM, 35,
        loadIcon("icons/temp/Warm.png"));
    static { temperature.add(TEMP_WARM); }
    public static final Temperature TEMP_HOT = new Temperature(6, LanguageStrings.TEMP_HOT, 45,
        loadIcon("icons/temp/Hot.png"));
    static { temperature.add(TEMP_HOT); }    
    public static final Temperature TEMP_BURNING = new Temperature(7, LanguageStrings.TEMP_BURNING, 100,
        loadIcon("icons/temp/Burning.png"));
    static { temperature.add(TEMP_BURNING); }    

    // --- Humidity
    public static final Humidity HUMID_0 = new Humidity(1, LanguageStrings.HUMID_ARID, 0,
        loadIcon("icons/humid/Humid0.png"));
    static { humidity.add(HUMID_0); }    
    public static final Humidity HUMID_1 = new Humidity(2, LanguageStrings.HUMID_DRY, 1, 
        loadIcon("icons/humid/Humid1.png"));
    static { humidity.add(HUMID_1); }
    public static final Humidity HUMID_2 = new Humidity(3, LanguageStrings.HUMID_NORMAL, 2, 
        loadIcon("icons/humid/Humid2.png"));
    static { humidity.add(HUMID_2); }
    public static final Humidity HUMID_3 = new Humidity(4, LanguageStrings.HUMID_HUMID, 3, 
        loadIcon("icons/humid/Humid3.png"));
    static { humidity.add(HUMID_3); }
    public static final Humidity HUMID_4 = new Humidity(5, LanguageStrings.HUMID_MOIST, 4, 
        loadIcon("icons/humid/Humid4.png"));
    static { humidity.add(HUMID_4); }
    public static final Humidity HUMID_5 = new Humidity(6, LanguageStrings.HUMID_SATURATED, 5, 
        loadIcon("icons/humid/Humid5.png"));
    static { humidity.add(HUMID_5); }

    // --- Biomes ---
    public static final Biome BIOME_PLAINS = new Biome(1, LanguageStrings.BIOME_PLAINS, 25, 2, 1f, 1f, 0f, 0f, 0f, 1,
        "#A8C76A", loadIcon("icons/biomes/Plains.png"), loadIcon("backgrounds/biomes/PlainsTile.png"),
        BiomeRarity.COMMON, ClimateZone.TEMPERATE, false, HydrologyLevel.MODERATE, true, 4, 6);
    static { biomes.add(BIOME_PLAINS); }
    public static final Biome BIOME_FOREST = new Biome(2, LanguageStrings.BIOME_FOREST, 22, 3, 2f, 2f, 0.1f, 2f, 0.1f, 1,
        "#3D7A3D", loadIcon("icons/biomes/Forest.png"), loadIcon("backgrounds/biomes/ForestTile.png"),
        BiomeRarity.COMMON, ClimateZone.TEMPERATE, false, HydrologyLevel.MODERATE, true, 4, 6);
    static { biomes.add(BIOME_FOREST); }
    public static final Biome BIOME_JUNGLE = new Biome(3, LanguageStrings.BIOME_JUNGLE, 30, 4, 2.5f, 2.5f, 0.2f, 2.5f, 0.15f, 3,
        "#1E6B3C", loadIcon("icons/biomes/Jungle.png"), loadIcon("backgrounds/biomes/JungleTile.png"),
        BiomeRarity.COMMON, ClimateZone.TROPICAL, false, HydrologyLevel.WET, true, 4, 6);
    static { biomes.add(BIOME_JUNGLE); }
    public static final Biome BIOME_SWAMP = new Biome(4, LanguageStrings.BIOME_SWAMP, 26, 5, 1.5f, 1.5f, 0f, 1.5f, 0.08f, 2,
        "#5A6B3A", loadIcon("icons/biomes/Swamp.png"), loadIcon("backgrounds/biomes/SwampTile.png"),
        BiomeRarity.UNCOMMON, ClimateZone.TEMPERATE, false, HydrologyLevel.WET, true, 3, 5);
    static { biomes.add(BIOME_SWAMP); }
    public static final Biome BIOME_URBAN = new Biome(5, LanguageStrings.BIOME_URBAN, 28, 1, 0.5f, 0.5f, 0.5f, 0f, 0f, 2,
        "#8A8A8A", loadIcon("icons/biomes/Urban.png"), loadIcon("backgrounds/biomes/UrbanTile.png"),
        BiomeRarity.RARE, ClimateZone.ANY, false, HydrologyLevel.DRY, true, 4, 6);
    static { biomes.add(BIOME_URBAN); }
    public static final Biome BIOME_TUNDRA = new Biome(6, LanguageStrings.BIOME_TUNDRA, 5, 2, 0.2f, 0.2f, 0.3f, 0f, 0f, 4,
        "#D8E0E8", loadIcon("icons/biomes/Tundra.png"), loadIcon("backgrounds/biomes/TundraTile.png"),
        BiomeRarity.COMMON, ClimateZone.ARCTIC, false, HydrologyLevel.DRY, true, 4, 7);
    static { biomes.add(BIOME_TUNDRA); }
    public static final Biome BIOME_TAIGA = new Biome(7, LanguageStrings.BIOME_TAIGA, 12, 1, 0.4f, 0.3f, 0.5f, 1f, 0.05f, 3,
        "#4A6B5A", loadIcon("icons/biomes/Taiga.png"), loadIcon("backgrounds/biomes/TaigaTile.png"),
        BiomeRarity.COMMON, ClimateZone.SUBPOLAR, false, HydrologyLevel.MODERATE, true, 4, 7);
    static { biomes.add(BIOME_TAIGA); }
    public static final Biome BIOME_DESERT = new Biome(8, LanguageStrings.BIOME_DESERT, 45, 0, 0.05f, 0.02f, 1f, 0f, 0f, 4,
        "#E0C070", loadIcon("icons/biomes/Dessert.png"), loadIcon("backgrounds/biomes/DesertTile.png"),
        BiomeRarity.COMMON, ClimateZone.ARID, false, HydrologyLevel.ARID, true, 4, 6);
    static { biomes.add(BIOME_DESERT); }
    public static final Biome BIOME_MOUNTAIN = new Biome(9, LanguageStrings.BIOME_MOUNTAIN, 12, 1, 0.1f, 0.3f, 2f, 0f, 0f, 3,
        "#8B7D6B", loadIcon("icons/biomes/Mountain.png"), loadIcon("backgrounds/biomes/MountainTile.png"),
        BiomeRarity.UNCOMMON, ClimateZone.ANY, false, HydrologyLevel.DRY, true, 7, 8);
    static { biomes.add(BIOME_MOUNTAIN); }
    public static final Biome BIOME_VOLCANIC = new Biome(10, LanguageStrings.BIOME_VOLCANIC, 60, 0, 0.01f, 0.01f, 5f, 0f, 0f, 5,
        "#5A3030", loadIcon("icons/biomes/Volcanic.png"), loadIcon("backgrounds/biomes/VolcanicTile.png"),
        BiomeRarity.RARE, ClimateZone.ANY, false, HydrologyLevel.ARID, true, 5, 8);
    static { biomes.add(BIOME_VOLCANIC); }
    public static final Biome BIOME_LAKE = new Biome(11, LanguageStrings.BIOME_LAKE, 25, 5, 0.5f, 0.5f, 0f, 0f, 0f, 1,
        "#4A90A8", loadIcon("icons/biomes/Lake.png"), loadIcon("backgrounds/biomes/LakeTile.png"),
        BiomeRarity.UNCOMMON, ClimateZone.ANY, false, HydrologyLevel.AQUATIC, false, 3, 6);
    static { biomes.add(BIOME_LAKE); }
    public static final Biome BIOME_OCEAN = new Biome(12, LanguageStrings.BIOME_OCEAN, 20, 5, 0.2f, 0.2f, 0f, 0f, 0f, 2,
        "#1E4A6E", loadIcon("icons/biomes/Ocean.png"), loadIcon("backgrounds/biomes/OceanTile.png"),
        BiomeRarity.COMMON, ClimateZone.ANY, false, HydrologyLevel.AQUATIC, false, 1, 2);
    static { biomes.add(BIOME_OCEAN); }
    public static final Biome BIOME_BEACH = new Biome(13, LanguageStrings.BIOME_BEACH, 24, 3, 0.3f, 0.5f, 0.5f, 0f, 0f, 1,
        "#f7e26b", loadIcon("icons/biomes/Beach.png"), loadIcon("backgrounds/biomes/BeachTile.png"),
        BiomeRarity.COMMON, ClimateZone.TEMPERATE, true, HydrologyLevel.WET, true, 3, 4);
    static { biomes.add(BIOME_BEACH); }
    public static final Biome BIOME_CLIFFS = new Biome(14, LanguageStrings.BIOME_CLIFFS, 18, 2, 0.2f, 0.4f, 2.0f, 0f, 0f, 2,
        "#676767", loadIcon("icons/biomes/Cliffs.png"), loadIcon("backgrounds/biomes/CliffsTile.png"),
        BiomeRarity.UNCOMMON, ClimateZone.ANY, true, HydrologyLevel.MODERATE, true, 3, 6);
    static { biomes.add(BIOME_CLIFFS); }
    public static final Biome BIOME_WETLANDS = new Biome(15, LanguageStrings.BIOME_WETLANDS, 22, 5, 2.0f, 1.8f, 0f, 1.2f, 0.05f, 2,
        "#2f484e", loadIcon("icons/biomes/Wetlands.png"), loadIcon("backgrounds/biomes/WetlandsTile.png"),
        BiomeRarity.UNCOMMON, ClimateZone.TEMPERATE, false, HydrologyLevel.WET, true, 3, 5);
    static { biomes.add(BIOME_WETLANDS); }
    public static final Biome BIOME_MANGROVE = new Biome(16, LanguageStrings.BIOME_MANGROVE, 28, 5, 2.2f, 2.0f, 0.1f, 1.0f, 0.15f, 3,
        "#32100a", loadIcon("icons/biomes/Mangrove.png"), loadIcon("backgrounds/biomes/MangroveTile.png"),
        BiomeRarity.UNCOMMON, ClimateZone.TROPICAL, true, HydrologyLevel.WET, true, 3, 4);
    static { biomes.add(BIOME_MANGROVE); }
    public static final Biome BIOME_PRAIRIE = new Biome(17, LanguageStrings.BIOME_PRAIRIE, 20, 2, 1.2f, 1.2f, 0f, 0.1f, 0f, 1,
        "#a3ce27", loadIcon("icons/biomes/Prairie.png"), loadIcon("backgrounds/biomes/PrairieTile.png"),
        BiomeRarity.COMMON, ClimateZone.TEMPERATE, false, HydrologyLevel.DRY, true, 4, 6);
    static { biomes.add(BIOME_PRAIRIE); }
    public static final Biome BIOME_BURNT_FOREST = new Biome(18, LanguageStrings.BIOME_BURNT_FOREST, 35, 0, 0f, 0f, 1.0f, 0f, 0.4f, 4,
        "#493c2b", loadIcon("icons/biomes/BurntForest.png"), loadIcon("backgrounds/biomes/BurntForestTile.png"),
        BiomeRarity.RARE, ClimateZone.ANY, false, HydrologyLevel.ARID, false, 4, 6);
    static { biomes.add(BIOME_BURNT_FOREST); }
    public static final Biome BIOME_ICE_FIELD = new Biome(19, LanguageStrings.BIOME_ICE_FIELD, -15, 1, 0f, 0.05f, 0.2f, 0f, 0f, 5,
        "#b2dcef", loadIcon("icons/biomes/IceField.png"), loadIcon("backgrounds/biomes/IceFieldTile.png"),
        BiomeRarity.RARE, ClimateZone.ARCTIC, false, HydrologyLevel.DRY, false, 0, 10);
    static { biomes.add(BIOME_ICE_FIELD); }
    public static final Biome BIOME_DEEP_OCEAN = new Biome(20, LanguageStrings.BIOME_DEEP_OCEAN, 10, 5, 0.05f, 0.1f, 0f, 0f, 0f, 3,
        "#1b2632", loadIcon("icons/biomes/DeepOcean.png"), loadIcon("backgrounds/biomes/DeepOceanTile.png"),
        BiomeRarity.UNCOMMON, ClimateZone.ANY, false, HydrologyLevel.AQUATIC, false, 0, 1);
    static { biomes.add(BIOME_DEEP_OCEAN); }
    public static final Biome BIOME_SHALLOW_OCEAN = new Biome(21, LanguageStrings.BIOME_SHALLOW_OCEAN, 22, 5, 0.4f, 0.6f, 0.1f, 0f, 0f, 1,
        "#31a2f2", loadIcon("icons/biomes/ShallowOcean.png"), loadIcon("backgrounds/biomes/ShallowOceanTile.png"),
        BiomeRarity.COMMON, ClimateZone.ANY, true, HydrologyLevel.AQUATIC, false, 2, 3);
    static { biomes.add(BIOME_SHALLOW_OCEAN); }
    public static final Biome BIOME_PEAK = new Biome(22, LanguageStrings.BIOME_PEAK, -5, 2, 0.02f, 0.05f, 3.5f, 0f, 0f, 5,
        "#e8ecf2", loadIcon("icons/biomes/Peak.png"), loadIcon("backgrounds/biomes/PeakTile.png"),
        BiomeRarity.RARE, ClimateZone.ANY, false, HydrologyLevel.DRY, false, 9, 10);
    static { biomes.add(BIOME_PEAK); }
    public static final Biome BIOME_ABYSS = new Biome(23, LanguageStrings.BIOME_ABYSS, 4, 5, 0f, 0.02f, 0.1f, 0f, 0f, 5,
        "#090f1a", loadIcon("icons/biomes/Abyss.png"), loadIcon("backgrounds/biomes/AbyssTile.png"),
        BiomeRarity.RARE, ClimateZone.ANY, false, HydrologyLevel.AQUATIC, false, 0, 0);
    static { biomes.add(BIOME_ABYSS); }
    public static final Biome BIOME_BARREN = new Biome(24, LanguageStrings.BIOME_BARREN, 32, 0, 0.02f, 0.02f, 0.25f, 0f, 0.04f, 4,
        "#736253", loadIcon("icons/biomes/Barren.png"), loadIcon("backgrounds/biomes/BarrenTile.png"),
        BiomeRarity.RARE, ClimateZone.ANY, false, HydrologyLevel.ARID, false, 2, 6);
    static { biomes.add(BIOME_BARREN); }
    public static final Biome BIOME_SAVANNA = new Biome(25, LanguageStrings.BIOME_SAVANNA, 34, 1, 0.85f, 1.6f, 0.2f, 0.15f, 0.05f, 2,
        "#C9A94B", loadIcon("icons/biomes/Savanna.png"), loadIcon("backgrounds/biomes/SavannaTile.png"),
        BiomeRarity.COMMON, ClimateZone.TROPICAL, false, HydrologyLevel.DRY, true, 4, 6);
    static { biomes.add(BIOME_SAVANNA); }

    // --- Resources ---
    public static final ResourceType RESOURCE_PLANT = new ResourceType(1, LanguageStrings.RESOURCE_PLANT, true, false,
        loadIcon("icons/resources/Plant.png"),
        loadIcon("sprites/sources/PlantSmall.png"),
        loadIcon("sprites/sources/PlantMedium.png"),
        loadIcon("sprites/sources/PlantBig.png"),
        loadIcon("sprites/sources/PlantHuge.png"));
    static { resources.add(RESOURCE_PLANT); }
    public static final ResourceType RESOURCE_FUNGI = new ResourceType(2, LanguageStrings.RESOURCE_FUNGI, true, false,
        loadIcon("icons/resources/Mushroom.png"),
        loadIcon("sprites/sources/MushroomSmall.png"),
        loadIcon("sprites/sources/MushroomMedium.png"),
        loadIcon("sprites/sources/MushroomBig.png"),
        loadIcon("sprites/sources/MushroomHuge.png"));
    static { resources.add(RESOURCE_FUNGI); }
    public static final ResourceType RESOURCE_MEAT = new ResourceType(3, LanguageStrings.RESOURCE_MEAT, true, false,
        loadIcon("icons/resources/Protein.png"),
        loadIcon("sprites/sources/ProteinSmall.png"),
        loadIcon("sprites/sources/ProteinMedium.png"),
        loadIcon("sprites/sources/ProteinBig.png"),
        loadIcon("sprites/sources/ProteinHuge.png"));
    static { resources.add(RESOURCE_MEAT); }
    public static final ResourceType RESOURCE_WATER = new ResourceType(4, LanguageStrings.RESOURCE_WATER, true, true,
        loadIcon("icons/resources/Water.png"),
        loadIcon("sprites/sources/WaterSmall.png"),
        loadIcon("sprites/sources/WaterMedium.png"),
        loadIcon("sprites/sources/WaterBig.png"),
        loadIcon("sprites/sources/WaterHuge.png"));
    static { resources.add(RESOURCE_WATER); }
    public static final ResourceType RESOURCE_SYRUP = new ResourceType(5, LanguageStrings.RESOURCE_SYRUP, true, true,
        loadIcon("icons/resources/Syrup.png"),
        loadIcon("sprites/sources/SyrupSmall.png"),
        loadIcon("sprites/sources/SyrupMedium.png"),
        loadIcon("sprites/sources/SyrupBig.png"),
        loadIcon("sprites/sources/SyrupHuge.png"));
    static { resources.add(RESOURCE_SYRUP); }
    public static final ResourceType RESOURCE_RESIN = new ResourceType(6, LanguageStrings.RESOURCE_RESIN, false, true,
        loadIcon("icons/resources/Resin.png"),
        loadIcon("sprites/sources/ResinSmall.png"),
        loadIcon("sprites/sources/ResinMedium.png"),
        loadIcon("sprites/sources/ResinBig.png"),
        loadIcon("sprites/sources/ResinHuge.png"));
    static { resources.add(RESOURCE_RESIN); }
    public static final ResourceType RESOURCE_ROCK = new ResourceType(7, LanguageStrings.RESOURCE_ROCK, false, false,
        loadIcon("icons/resources/Mineral.png"),
        loadIcon("sprites/sources/MineralSmall.png"),
        loadIcon("sprites/sources/MineralMedium.png"),
        loadIcon("sprites/sources/MineralBig.png"),
        loadIcon("sprites/sources/MineralHuge.png"));
    static { resources.add(RESOURCE_ROCK); }

    // --- Times of Day ---
    public static final TimeOfDay TIME_DAY = new TimeOfDay(1, LanguageStrings.TIME_DAY, 1.05f, AssetStyles.OVERLAY_DAY,
        loadIcon("icons/times/Day.png"));
    static { timesOfDay.add(TIME_DAY); }
    public static final TimeOfDay TIME_DUSK = new TimeOfDay(2, LanguageStrings.TIME_DUSK, 0.95f, AssetStyles.OVERLAY_DUSK,
        loadIcon("icons/times/Dusk.png"));
    static { timesOfDay.add(TIME_DUSK); }
    public static final TimeOfDay TIME_NIGHT = new TimeOfDay(3, LanguageStrings.TIME_NIGHT, 0.85f, AssetStyles.OVERLAY_NIGHT,
        loadIcon("icons/times/Night.png"));
    static { timesOfDay.add(TIME_NIGHT); }
    public static final TimeOfDay TIME_DAWN = new TimeOfDay(4, LanguageStrings.TIME_DAWN, 0.90f, AssetStyles.OVERLAY_DAWN,
        loadIcon("icons/times/Dawn.png"));
    static { timesOfDay.add(TIME_DAWN); }
    public static final TimeOfDay TIME_SOLAR_ECLIPSE = new TimeOfDay(5, LanguageStrings.TIME_SOLAR_ECLIPSE, 0.7f, AssetStyles.OVERLAY_SOLAR_ECLIPSE,
        loadIcon("icons/times/SolarEclipse.png"));
    static { timesOfDay.add(TIME_SOLAR_ECLIPSE); }
    public static final TimeOfDay TIME_LUNAR_ECLIPSE = new TimeOfDay(6, LanguageStrings.TIME_LUNAR_ECLIPSE, 0.85f, AssetStyles.OVERLAY_LUNAR_ECLIPSE,
        loadIcon("icons/times/LunarEclipse.png"));
    static { timesOfDay.add(TIME_LUNAR_ECLIPSE); }

    // --- Moon Phases ---
    public static final MoonPhase PHASE_NEW_MOON = new MoonPhase(1, LanguageStrings.MOON_NEW, 1f, 
        loadIcon("icons/moon/NewMoon.png"));
    static { moonPhases.add(PHASE_NEW_MOON); }
    public static final MoonPhase PHASE_WAXING_CRESCENT = new MoonPhase(2, LanguageStrings.MOON_WAXING_CRESCENT, 3/4f,
        loadIcon("icons/moon/WaxingCrescent.png"));
    static { moonPhases.add(PHASE_WAXING_CRESCENT); }
    public static final MoonPhase PHASE_FIRST_QUARTER = new MoonPhase(3, LanguageStrings.MOON_FIRST_QUARTER, 1/2f, 
        loadIcon("icons/moon/FirstQuarter.png"));
    static { moonPhases.add(PHASE_FIRST_QUARTER); }
    public static final MoonPhase PHASE_WAXING_GIBBOUS = new MoonPhase(4, LanguageStrings.MOON_WAXING_GIBBOUS, 1/4f, 
        loadIcon("icons/moon/WaxingGibbous.png"));
    static { moonPhases.add(PHASE_WAXING_GIBBOUS); }
    public static final MoonPhase PHASE_FULL_MOON = new MoonPhase(5, LanguageStrings.MOON_FULL, 0f, 
        loadIcon("icons/moon/FullMoon.png"));
    static { moonPhases.add(PHASE_FULL_MOON); }
    public static final MoonPhase PHASE_WANING_GIBBOUS = new MoonPhase(6, LanguageStrings.MOON_WANING_GIBBOUS, 1/4f, 
        loadIcon("icons/moon/WaningGibbous.png"));
    static { moonPhases.add(PHASE_WANING_GIBBOUS); }
    public static final MoonPhase PHASE_LAST_QUARTER = new MoonPhase(7, LanguageStrings.MOON_LAST_QUARTER, 1/2f, 
        loadIcon("icons/moon/ThirdQuarter.png"));
    static { moonPhases.add(PHASE_LAST_QUARTER); }
    public static final MoonPhase PHASE_WANING_CRESCENT = new MoonPhase(8, LanguageStrings.MOON_WANING_CRESCENT, 3/4f, 
        loadIcon("icons/moon/WaningCrescent.png"));
    static { moonPhases.add(PHASE_WANING_CRESCENT); }

    // --- Seasons ---
    public static final Season SEASON_SPRING = new Season(1, LanguageStrings.SEASON_SPRING, 1.0f, 1.0f, 
        loadIcon("icons/seasons/Spring.png"));
    static { seasons.add(SEASON_SPRING); }
    public static final Season SEASON_SUMMER = new Season(2, LanguageStrings.SEASON_SUMMER, 1.15f, 0.8f, 
        loadIcon("icons/seasons/Summer.png"));
    static { seasons.add(SEASON_SUMMER); }
    public static final Season SEASON_AUTUMN = new Season(3, LanguageStrings.SEASON_AUTUMN, 0.95f, 1.1f, 
        loadIcon("icons/seasons/Autumn.png"));
    static { seasons.add(SEASON_AUTUMN); }
    public static final Season SEASON_WINTER = new Season(4, LanguageStrings.SEASON_WINTER, 0.7f, 1.2f, 
        loadIcon("icons/seasons/Winter.png"));
    static { seasons.add(SEASON_WINTER); }

    // --- Weather ---
    public static final Weather WEATHER_CLEAR = new Weather(1, LanguageStrings.WEATHER_CLEAR, 0, 1.0f, AssetStyles.OVERLAY_CLEAR,
        loadIcon("icons/weather/Clear.png"));
    static { weathers.add(WEATHER_CLEAR); }
    public static final Weather WEATHER_RAIN = new Weather(2, LanguageStrings.WEATHER_RAIN, 1, 0.95f, AssetStyles.OVERLAY_RAIN,
        loadIcon("icons/weather/Rain.png"));
    static { weathers.add(WEATHER_RAIN); }
    public static final Weather WEATHER_SNOW = new Weather(3, LanguageStrings.WEATHER_SNOW, 1, 0.8f, AssetStyles.OVERLAY_SNOW,
        loadIcon("icons/weather/Snow.png"));
    static { weathers.add(WEATHER_SNOW); }
    public static final Weather WEATHER_HEAVY_RAIN = new Weather(4, LanguageStrings.WEATHER_HEAVY_RAIN, 2, 0.9f, AssetStyles.OVERLAY_HEAVY_RAIN,
        loadIcon("icons/weather/HeavyRain.png"));
    static { weathers.add(WEATHER_HEAVY_RAIN); }
    public static final Weather WEATHER_THUNDER = new Weather(5, LanguageStrings.WEATHER_THUNDER, 2, 0.9f, AssetStyles.OVERLAY_THUNDER,
        loadIcon("icons/weather/Thunder.png"));
    static { weathers.add(WEATHER_THUNDER); }
    public static final Weather WEATHER_HEAVY_SNOW = new Weather(6, LanguageStrings.WEATHER_HEAVY_SNOW, 2, 0.7f, AssetStyles.OVERLAY_HEAVY_SNOW,
        loadIcon("icons/weather/HeavySnow.png"));
    static { weathers.add(WEATHER_HEAVY_SNOW); }
    public static final Weather WEATHER_WIND = new Weather(7, LanguageStrings.WEATHER_WIND, -1, 0.95f, AssetStyles.OVERLAY_WIND,
        loadIcon("icons/weather/HeavyWind.png"));
        static { weathers.add(WEATHER_WIND); }
    public static final Weather WEATHER_HEAT = new Weather(8, LanguageStrings.WEATHER_HEAT, -2, 1.2f, AssetStyles.OVERLAY_HEAT,
        loadIcon("icons/weather/HeatWave.png"));
    static { weathers.add(WEATHER_HEAT); }
    public static final Weather WEATHER_FOG = new Weather(9, LanguageStrings.WEATHER_FOG, 0, 0.9f, AssetStyles.OVERLAY_FOG,
        loadIcon("icons/weather/Fog.png"));
    static { weathers.add(WEATHER_FOG); }
    public static final Weather WEATHER_FROG = new Weather(10, LanguageStrings.WEATHER_FROG, 3, 1.0f, AssetStyles.OVERLAY_FROG,
        loadIcon("icons/weather/FrogRain.png"));
    static { weathers.add(WEATHER_FROG); }
    public static final Weather WEATHER_BLOOD = new Weather(11, LanguageStrings.WEATHER_BLOOD, 2, 0.85f, AssetStyles.OVERLAY_BLOOD,
        loadIcon("icons/weather/BloodRain.png"));
    static { weathers.add(WEATHER_BLOOD); }
    public static final Weather WEATHER_SAND_STORM = new Weather(12, LanguageStrings.WEATHER_SAND_STORM, -1, 0.8f, AssetStyles.OVERLAY_SANDSTORM,
        loadIcon("icons/weather/SandStorm.png"));
    static { weathers.add(WEATHER_SAND_STORM); }
    public static final Weather WEATHER_PYROCLASTIC_FOG = new Weather(13, LanguageStrings.WEATHER_PYROCLASTIC_FOG, 0, 0.5f, AssetStyles.OVERLAY_PYROCLASTIC,
        loadIcon("icons/weather/PyroFog.png"));
    static { weathers.add(WEATHER_PYROCLASTIC_FOG); }
    public static final Weather WEATHER_ACID_RAIN = new Weather(14, LanguageStrings.WEATHER_ACID_RAIN, 1, 0.75f, AssetStyles.OVERLAY_ACID_RAIN,
        loadIcon("icons/weather/AcidRain.png"));
    static { weathers.add(WEATHER_ACID_RAIN); }

    // --- Disasters ---
    public static final DisasterType DISASTER_EARTHQUAKE = new DisasterType(1, LanguageStrings.DISASTER_EARTHQUAKE, LanguageStrings.DISASTER_EARTHQUAKE_DESC,
        loadIcon("icons/disasters/Earthquake.png"),
        "/sprites/environment/DisasterEarthquake.png",
        "/sprites/environment/DisasterEarthquake2.png");
    static { disasterTypes.add(DISASTER_EARTHQUAKE); }
    public static final DisasterType DISASTER_TSUNAMI = new DisasterType(2, LanguageStrings.DISASTER_TSUNAMI, LanguageStrings.DISASTER_TSUNAMI_DESC,
        loadIcon("icons/disasters/Tsunami.png"),
        "/sprites/environment/DisasterTsunami.png",
        "/sprites/environment/DisasterTsunami2.png");
    static { disasterTypes.add(DISASTER_TSUNAMI); }
    public static final DisasterType DISASTER_TORNADO = new DisasterType(3, LanguageStrings.DISASTER_TORNADO, LanguageStrings.DISASTER_TORNADO_DESC,
        loadIcon("icons/disasters/Tornado.png"),
        "/sprites/environment/DisasterTornado.png",
        "/sprites/environment/DisasterTornado2.png",
        "/sprites/environment/DisasterTornado3.png",
        "/sprites/environment/DisasterTornado4.png");
    static { disasterTypes.add(DISASTER_TORNADO); }
    public static final DisasterType DISASTER_METEOR = new DisasterType(4, LanguageStrings.DISASTER_METEOR, LanguageStrings.DISASTER_METEOR_DESC,
        loadIcon("icons/disasters/Meteor.png"),
        "/sprites/environment/DisasterMeteor.png",
        "/sprites/environment/DisasterMeteorSmoke1.png",
        "/sprites/environment/DisasterMeteorSmoke2.png");
    static { disasterTypes.add(DISASTER_METEOR); }
    public static final DisasterType DISASTER_VOLCANO = new DisasterType(5, LanguageStrings.DISASTER_VOLCANO, LanguageStrings.DISASTER_VOLCANO_DESC,
        loadIcon("icons/disasters/Volcano.png"),
        "/sprites/environment/DisasterVolcano.png",
        "/sprites/environment/DisasterVolcanoEruption1.png",
        "/sprites/environment/DisasterVolcanoEruption2.png");
    static { disasterTypes.add(DISASTER_VOLCANO); }
    public static final DisasterType DISASTER_WILDFIRE = new DisasterType(6, LanguageStrings.DISASTER_WILDFIRE, LanguageStrings.DISASTER_WILDFIRE_DESC,
        loadIcon("icons/disasters/Wildfire.png"),
        "/sprites/environment/DisasterWildfire.png",
        "/sprites/environment/DisasterWildfire2.png",
        "/sprites/environment/DisasterWildfire3.png",
        "/sprites/environment/DisasterWildfire4.png");
    static { disasterTypes.add(DISASTER_WILDFIRE); }
    public static final DisasterType DISASTER_ICE_COLLAPSE = new DisasterType(7, LanguageStrings.DISASTER_ICE_COLLAPSE, LanguageStrings.DISASTER_ICE_COLLAPSE_DESC,
        loadIcon("icons/disasters/IceCollapse.png"),
        "/sprites/environment/DisasterIceCollapse.png",
        "/sprites/environment/DisasterIceCollapse2.png");
    static { disasterTypes.add(DISASTER_ICE_COLLAPSE); }
    public static final DisasterType DISASTER_OCEAN_FREEZE = new DisasterType(8, LanguageStrings.DISASTER_OCEAN_FREEZE, LanguageStrings.DISASTER_OCEAN_FREEZE_DESC,
        loadIcon("icons/disasters/OceanFreeze.png"),
        "/sprites/environment/DisasterOceanFreeze.png",
        "/sprites/environment/DisasterOceanFreeze2.png");
    static { disasterTypes.add(DISASTER_OCEAN_FREEZE); }

    // --- Ant Status ---
    public static final AntStatus STATUS_ALIVE = new AntStatus(1, LanguageStrings.STATUS_ALIVE, 
        loadIcon("icons/status/Alive.png"));
    static { antStatuses.add(STATUS_ALIVE); }
    public static final AntStatus STATUS_DEAD = new AntStatus(2, LanguageStrings.STATUS_DEAD, 
        loadIcon("icons/status/Dead.png"));
    static { antStatuses.add(STATUS_DEAD); }
    public static final AntStatus STATUS_ZOMBIFIED = new AntStatus(3, LanguageStrings.STATUS_ZOMBIFIED, 
        loadIcon("icons/status/Zombified.png"));
    static { antStatuses.add(STATUS_ZOMBIFIED); }

    // --- Move Status ---
    public static final MoveStatus MOVE_STATIC = new MoveStatus(1, LanguageStrings.MOVE_STATIC, 0, loadIcon("icons/moves/Static.png"));
    static { moveStatuses.add(MOVE_STATIC); }
    public static final MoveStatus MOVE_WANDER = new MoveStatus(2, LanguageStrings.MOVE_WANDER, 1f, loadIcon("icons/moves/Wander.png"));
    static { moveStatuses.add(MOVE_WANDER); }
    public static final MoveStatus MOVE_MARCH = new MoveStatus(3, LanguageStrings.MOVE_MARCH, 2f, loadIcon("icons/moves/March.png"));
    static { moveStatuses.add(MOVE_MARCH); }
    public static final MoveStatus MOVE_SPEED = new MoveStatus(4, LanguageStrings.MOVE_SPEED, 3f, loadIcon("icons/moves/Speed.png"));
    static { moveStatuses.add(MOVE_SPEED); }
    public static final MoveStatus MOVE_FLY = new MoveStatus(5, LanguageStrings.MOVE_FLY, 6f, loadIcon("icons/moves/Fly.png"));
    static { moveStatuses.add(MOVE_FLY); }
    public static final MoveStatus MOVE_PATROL = new MoveStatus(6, LanguageStrings.MOVE_PATROL, 2f, loadIcon("icons/moves/Patrol.png"));
    static { moveStatuses.add(MOVE_PATROL); }

    // --- Critter Class ---
    public static final CritterClass CRITTER_CLASS_ANT = new CritterClass(1, LanguageStrings.CRITTER_CLASS_ANT,
        loadIcon("icons/critterclasses/Ant.png"));
    static { critterClasses.add(CRITTER_CLASS_ANT); }
    public static final CritterClass CRITTER_CLASS_INSECT = new CritterClass(2, LanguageStrings.CRITTER_CLASS_INSECT,
        loadIcon("icons/critterclasses/Insect.png"));
    static { critterClasses.add(CRITTER_CLASS_INSECT); }
    public static final CritterClass CRITTER_CLASS_ARACHNID = new CritterClass(3, LanguageStrings.CRITTER_CLASS_ARACHNID,
        loadIcon("icons/critterclasses/Arachnid.png"));
    static { critterClasses.add(CRITTER_CLASS_ARACHNID); }
    public static final CritterClass CRITTER_CLASS_REPTILE = new CritterClass(4, LanguageStrings.CRITTER_CLASS_REPTILE,
        loadIcon("icons/critterclasses/Reptile.png"));
    static { critterClasses.add(CRITTER_CLASS_REPTILE); }
    public static final CritterClass CRITTER_CLASS_AMPHIBIAN = new CritterClass(5, LanguageStrings.CRITTER_CLASS_AMPHIBIAN,
        loadIcon("icons/critterclasses/Amphibian.png"));
    static { critterClasses.add(CRITTER_CLASS_AMPHIBIAN); }
    public static final CritterClass CRITTER_CLASS_BIRD = new CritterClass(6, LanguageStrings.CRITTER_CLASS_BIRD,
        loadIcon("icons/critterclasses/Bird.png"));
    static { critterClasses.add(CRITTER_CLASS_BIRD); }
    public static final CritterClass CRITTER_CLASS_MAMMAL = new CritterClass(5, LanguageStrings.CRITTER_CLASS_MAMMAL,
        loadIcon("icons/critterclasses/Mammal.png"));
    static { critterClasses.add(CRITTER_CLASS_MAMMAL); }
    public static final CritterClass CRITTER_CLASS_FUNGI = new CritterClass(6, LanguageStrings.CRITTER_CLASS_FUNGI,
        loadIcon("icons/critterclasses/Fungi.png"));
    static { critterClasses.add(CRITTER_CLASS_FUNGI); }
    public static final CritterClass CRITTER_CLASS_PLANT = new CritterClass(7, LanguageStrings.CRITTER_CLASS_PLANT,
        loadIcon("icons/critterclasses/Plant.png"));
    static { critterClasses.add(CRITTER_CLASS_PLANT); }
    public static final CritterClass CRITTER_CLASS_XENO = new CritterClass(8, LanguageStrings.CRITTER_CLASS_XENO,
        loadIcon("icons/critterclasses/Xeno.png"));
    static { critterClasses.add(CRITTER_CLASS_XENO); }
    public static final CritterClass CRITTER_CLASS_MYRIAPOD = new CritterClass(9, LanguageStrings.CRITTER_CLASS_MYRIAPOD,
        loadIcon("icons/critterclasses/Myriapod.png"));
    static { critterClasses.add(CRITTER_CLASS_MYRIAPOD); }

    // --- Skills ---
    public static final Skill SKILL_BASIC_BITE = new Skill(1, LanguageStrings.SKILL_BASIC_BITE, 1f, 1f, 1, true,
            loadIcon("icons/skills/BasicBite.png"));
    static { skills.add(SKILL_BASIC_BITE); }
    public static final Skill SKILL_POWERFUL_BITE = new Skill(2, LanguageStrings.SKILL_POWERFUL_BITE, 1f, 2f, 1, true,
            loadIcon("icons/skills/PowerfulBite.png"));
    static { skills.add(SKILL_POWERFUL_BITE); }
    public static final Skill SKILL_SHEARING_BITE = new Skill(16, LanguageStrings.SKILL_SHEARING_BITE, 1f, 1.5f, 1, true,
            loadIcon("icons/skills/ShearingBite.png"));
    static { skills.add(SKILL_SHEARING_BITE); }
    public static final Skill SKILL_STINGING = new Skill(3, LanguageStrings.SKILL_STINGING, 0.8f, 2.5f, 1, true,
            loadIcon("icons/skills/Stinging.png"));
    static { skills.add(SKILL_STINGING); }
    public static final Skill SKILL_SHIELDING = new Skill(4, LanguageStrings.SKILL_SHIELDING, 1f, 0f, -1, false,
            loadIcon("icons/skills/Shielding.png"));
    static { skills.add(SKILL_SHIELDING); }
    public static final Skill SKILL_BOOST_REGEN = new Skill(5, LanguageStrings.SKILL_BOOST_REGEN, 1f, 0f, -1, false,
            loadIcon("icons/skills/BoostRegen.png"));
    static { skills.add(SKILL_BOOST_REGEN); }
    public static final Skill SKILL_ACID_SPITTING = new Skill(6, LanguageStrings.SKILL_ACID_SPITTING, 0.75f, 2f, 1, true,
            loadIcon("icons/skills/AcidSpitting.png"));
    static { skills.add(SKILL_ACID_SPITTING); }
    public static final Skill SKILL_ACID_ARTILLERY = new Skill(7, LanguageStrings.SKILL_ACID_ARTILLERY, 0.5f, 5f, 1, true,
            loadIcon("icons/skills/AcidArtillery.png"));
    static { skills.add(SKILL_ACID_ARTILLERY); }
    public static final Skill SKILL_SELFDESTRUCT = new Skill(8, LanguageStrings.SKILL_SELFDESTRUCT, 0.9f, 5f, 5, true, 
            loadIcon("icons/skills/Selfdestruct.png"));
    static { skills.add(SKILL_SELFDESTRUCT); }
    public static final Skill SKILL_ACIDIC_SELFDESTRUCT = new Skill(9, LanguageStrings.SKILL_ACIDIC_SELFDESTRUCT, 0.9f, 10f, 7, true,
            loadIcon("icons/skills/AcidicSelfdestruct.png"));
    static { skills.add(SKILL_ACIDIC_SELFDESTRUCT); }
    public static final Skill SKILL_ARTILLERY_LEADER = new Skill(10, LanguageStrings.SKILL_ARTILLERY_LEADER, 1f, 0f, -1, false,
            true, GameNumbers.COMMANDER_ARTILLERY_DAMAGE_BONUS, null,
            loadIcon("icons/skills/PreciseCommands.png"));
    static { skills.add(SKILL_ARTILLERY_LEADER); }
    public static final Skill SKILL_INFANTRY_LEADER = new Skill(11, LanguageStrings.SKILL_INFANTRY_LEADER, 1f, 0f, -1, false,
            true, GameNumbers.CAPTAIN_INFANTRY_DAMAGE_BONUS, null,
            loadIcon("icons/skills/InfantryCommand.png"));
    static { skills.add(SKILL_INFANTRY_LEADER); }
    public static final Skill SKILL_CLOSE_ANT_SUPPORT = new Skill(12, LanguageStrings.SKILL_CLOSE_ANT_SUPPORT, 0.9f, 10f, 1, true,
            loadIcon("icons/skills/CloseAntSupport.png"));
    static { skills.add(SKILL_CLOSE_ANT_SUPPORT); }
    public static final Skill SKILL_AIR_BOMBING = new Skill(13, LanguageStrings.SKILL_AIR_BOMBING, 0.9f, 20f, 7, true,
            loadIcon("icons/skills/AirBombing.png"));
    static { skills.add(SKILL_AIR_BOMBING); }
    public static final Skill SKILL_COCKROACH_BITE = new Skill(14, LanguageStrings.SKILL_COCKROACH_BITE, 0.85f, 1f, 10,
            true, loadIcon("icons/skills/CockroachBite.png"));
    static { skills.add(SKILL_COCKROACH_BITE); }
    public static final Skill SKILL_COCKROACH_SPIN = new Skill(15, LanguageStrings.SKILL_COCKROACH_SPIN, 0.75f, 1.75f,
            10, true, loadIcon("icons/skills/CockroachSpin.png"));
    static { skills.add(SKILL_COCKROACH_SPIN); }

    private static String critterClassSpriteFolder(CritterClass critterClass) {
        if (critterClass == CRITTER_CLASS_INSECT) {
            return "insect";
        }
        if (critterClass == CRITTER_CLASS_ARACHNID) {
            return "arachnid";
        }
        if (critterClass == CRITTER_CLASS_REPTILE) {
            return "reptile";
        }
        if (critterClass == CRITTER_CLASS_AMPHIBIAN) {
            return "amphibian";
        }
        if (critterClass == CRITTER_CLASS_BIRD) {
            return "bird";
        }
        if (critterClass == CRITTER_CLASS_MAMMAL) {
            return "mammal";
        }
        if (critterClass == CRITTER_CLASS_FUNGI) {
            return "fungi";
        }
        if (critterClass == CRITTER_CLASS_PLANT) {
            return "plant";
        }
        if (critterClass == CRITTER_CLASS_XENO) {
            return "xeno";
        }
        if (critterClass == CRITTER_CLASS_MYRIAPOD) {
            return "myriapod";
        }
        return "";
    }

    private static String critterSpriteFolder(CritterClass critterClass, String speciesFolder) {
        if (critterClass == CRITTER_CLASS_ANT) {
            return speciesFolder;
        }
        return critterClassSpriteFolder(critterClass) + "/" + speciesFolder;
    }

    private static ImageIcon loadCritterIcon(CritterClass critterClass, String speciesFolder, String iconFile) {
        return loadIcon("icons/critters/" + critterSpriteFolder(critterClass, speciesFolder) + "/" + iconFile);
    }

    // --- Species ---
    public static final Species TYPE_ANT = new Species(1, LanguageStrings.BUG_ANT, CRITTER_CLASS_ANT, LanguageStrings.BUG_ANT_SCIENTIFIC, 1, 1, 1, 1, 1, 1,
        loadIcon("icons/ants/omni/Worker.png"), loadIcon("icons/ants/omni/Worker.png"), null, List.of(SKILL_BASIC_BITE));
    static { critterSpecies.add(TYPE_ANT); }
    public static final Species TYPE_APHID = new Species(2, LanguageStrings.BUG_APHID, CRITTER_CLASS_INSECT, LanguageStrings.BUG_APHID_SCIENTIFIC, 1, 1, 0, 0, 0, 0.5f,
        loadCritterIcon(CRITTER_CLASS_INSECT, "hemiptera/aphid", "Aphid.png"),
        CritterSpriteCompositor.getSprite(critterSpriteFolder(CRITTER_CLASS_INSECT, "hemiptera/aphid"), "Aphid.png", true),
        critterSpriteFolder(CRITTER_CLASS_INSECT, "hemiptera/aphid"), "Aphid.png", true, BugRole.PET);
    static { critterSpecies.add(TYPE_APHID); }
    public static final Species TYPE_PARASITE_ANT = new Species(3, LanguageStrings.BUG_PARASITE_ANT, CRITTER_CLASS_ANT, LanguageStrings.BUG_PARASITE_ANT_SCIENTIFIC, 1, 1, 0, 0, 1, 1,
        loadCritterIcon(CRITTER_CLASS_ANT, "otherAnts", "ParasiticAnt.png"),
        CritterSpriteCompositor.getSprite(critterSpriteFolder(CRITTER_CLASS_ANT, "otherAnts"), "ParasiticAnt.png", true),
        critterSpriteFolder(CRITTER_CLASS_ANT, "otherAnts"), "ParasiticAnt.png", true, BugRole.PARASITE);
    static { critterSpecies.add(TYPE_PARASITE_ANT); }
    public static final Species TYPE_SYMBIOTIC_MITE = new Species(4, LanguageStrings.BUG_SYMBIOTIC_MITE, CRITTER_CLASS_ARACHNID, LanguageStrings.BUG_SYMBIOTIC_MITE_SCIENTIFIC, 1, 0, 0, 0, 0, 0.4f,
        loadCritterIcon(CRITTER_CLASS_ARACHNID, "soilMite", "SoilMite.png"),
        CritterSpriteCompositor.getSprite(critterSpriteFolder(CRITTER_CLASS_ARACHNID, "soilMite"), "SoilMite.png", true),
        critterSpriteFolder(CRITTER_CLASS_ARACHNID, "soilMite"), "SoilMite.png", true, BugRole.PET);
    static { critterSpecies.add(TYPE_SYMBIOTIC_MITE); }
    public static final Species TYPE_DERMESTID = new Species(5, LanguageStrings.BUG_DERMESTID, CRITTER_CLASS_INSECT, LanguageStrings.BUG_DERMESTID_SCIENTIFIC, 1, 0, 0, 0, 0, 0.35f,
        loadCritterIcon(CRITTER_CLASS_INSECT, "coleoptera/dermestid", "Dermestid.png"),
        CritterSpriteCompositor.getSprite(critterSpriteFolder(CRITTER_CLASS_INSECT, "coleoptera/dermestid"), "Dermestid.png", true),
        critterSpriteFolder(CRITTER_CLASS_INSECT, "coleoptera/dermestid"), "Dermestid.png", true, BugRole.PET);
    static { critterSpecies.add(TYPE_DERMESTID); }
    public static final Species TYPE_PARASITIC_MITE = new Species(6, LanguageStrings.BUG_PARASITIC_MITE, CRITTER_CLASS_ARACHNID, LanguageStrings.BUG_PARASITIC_MITE_SCIENTIFIC, 1, 0, 0, 0, 1, 0.25f,
        loadCritterIcon(CRITTER_CLASS_ARACHNID, "parasiticMite", "ParasiticMite.png"),
        CritterSpriteCompositor.getSprite(critterSpriteFolder(CRITTER_CLASS_ARACHNID, "parasiticMite"), "ParasiticMite.png", false),
        critterSpriteFolder(CRITTER_CLASS_ARACHNID, "parasiticMite"), "ParasiticMite.png", false, BugRole.PARASITE);
    static { critterSpecies.add(TYPE_PARASITIC_MITE); }
    public static final Species TYPE_COCKROACH = new Species(7, LanguageStrings.BUG_COCKROACH, CRITTER_CLASS_INSECT,
            LanguageStrings.BUG_COCKROACH_SCIENTIFIC, 1, 0, 1, 1, 0, 1f,
            loadCritterIcon(CRITTER_CLASS_INSECT, "blattodea/cockroach", "Cockroach.png"),
            CritterSpriteCompositor.getSprite(
                    critterSpriteFolder(CRITTER_CLASS_INSECT, "blattodea/cockroach"), "Cockroach.png", true,
                    1, GameNumbers.CRITTER_ENEMY_LEG_FRAME_COUNT, 1, 2),
            critterSpriteFolder(CRITTER_CLASS_INSECT, "blattodea/cockroach"), "Cockroach.png", true, BugRole.HUNT,
            List.of(SKILL_COCKROACH_BITE, SKILL_COCKROACH_SPIN),
            GameNumbers.CRITTER_ENEMY_LEG_FRAME_COUNT, 2);
    static { critterSpecies.add(TYPE_COCKROACH); }
    public static final Species TYPE_BOMBARDIER = new Species(8, LanguageStrings.BUG_BOMBARDIER,
            CRITTER_CLASS_INSECT, LanguageStrings.BUG_BOMBARDIER_SCIENTIFIC, 1, 0, 1, 1, 0, 0.8f,
            loadCritterIcon(CRITTER_CLASS_INSECT, "coleoptera/bombardier", "Bombardier.png"),
            loadCritterIcon(CRITTER_CLASS_INSECT, "coleoptera/bombardier", "Bombardier.png"),
            critterSpriteFolder(CRITTER_CLASS_INSECT, "coleoptera/bombardier"), "Bombardier.png", true, BugRole.HUNT, List.of(),
            GameNumbers.CRITTER_ENEMY_LEG_FRAME_COUNT, 0);
    static { critterSpecies.add(TYPE_BOMBARDIER); }
    public static final Species TYPE_ANT_LION = new Species(9, LanguageStrings.BUG_ANT_LION, CRITTER_CLASS_INSECT,
            LanguageStrings.BUG_ANT_LION_SCIENTIFIC, 1, 0, 1, 1, 0, 0.9f,
            loadCritterIcon(CRITTER_CLASS_INSECT, "neuroptera/antLion", "AntLion.png"),
            loadCritterIcon(CRITTER_CLASS_INSECT, "neuroptera/antLion", "AntLion.png"),
            critterSpriteFolder(CRITTER_CLASS_INSECT, "neuroptera/antLion"), "AntLion.png", true, BugRole.INVASION, List.of(),
            GameNumbers.CRITTER_ENEMY_LEG_FRAME_COUNT, 0);
    static { critterSpecies.add(TYPE_ANT_LION); }
    public static final Species TYPE_SPIDER = new Species(10, LanguageStrings.BUG_SPIDER, CRITTER_CLASS_ARACHNID,
            LanguageStrings.BUG_SPIDER_SCIENTIFIC, 1, 0, 1, 1, 0, 1f,
            loadCritterIcon(CRITTER_CLASS_ARACHNID, "spider", "Spider.png"),
            loadCritterIcon(CRITTER_CLASS_ARACHNID, "spider", "Spider.png"),
            critterSpriteFolder(CRITTER_CLASS_ARACHNID, "spider"), "Spider.png", true, BugRole.HUNT, List.of(),
            GameNumbers.CRITTER_ENEMY_LEG_FRAME_COUNT, 0);
    static { critterSpecies.add(TYPE_SPIDER); }
    public static final Species TYPE_TARANTULA = new Species(11, LanguageStrings.BUG_TARANTULA, CRITTER_CLASS_ARACHNID,
            LanguageStrings.BUG_TARANTULA_SCIENTIFIC, 1, 0, 1, 1, 0, 0.85f,
            loadCritterIcon(CRITTER_CLASS_ARACHNID, "tarantula", "Tarantula.png"),
            loadCritterIcon(CRITTER_CLASS_ARACHNID, "tarantula", "Tarantula.png"),
            critterSpriteFolder(CRITTER_CLASS_ARACHNID, "tarantula"), "Tarantula.png", true, BugRole.HUNT, List.of(),
            GameNumbers.CRITTER_ENEMY_LEG_FRAME_COUNT, 0);
    static { critterSpecies.add(TYPE_TARANTULA); }

    static {
        for (Biome biome : biomes) {
            biome.setNativeBugs(buildNativeBugsForBiome(biome));
            biome.setNativeParasites(buildNativeParasitesForBiome(biome));
        }
    }

    private static List<Species> buildNativeBugsForBiome(Biome biome) {
        List<Species> natives = new ArrayList<>();
        for (Species species : critterSpecies) {
            if (!species.hasBugRole(BugRole.PET)) {
                continue;
            }
            if (species == TYPE_APHID && biome.isDry()) {
                continue;
            }
            if (species == TYPE_DERMESTID && biome.isCold()) {
                continue;
            }
            natives.add(species);
        }
        return List.copyOf(natives);
    }

    private static List<Species> buildNativeParasitesForBiome(Biome biome) {
        List<Species> natives = new ArrayList<>();
        for (Species species : critterSpecies) {
            if (!species.hasBugRole(BugRole.PARASITE)) {
                continue;
            }
            if (species == TYPE_PARASITE_ANT && !biome.isHot()) {
                continue;
            }
            if (species == TYPE_PARASITIC_MITE && !biome.isCold()) {
                continue;
            }
            natives.add(species);
        }
        return List.copyOf(natives);
    }

    public static Season seasonForMonth(int month) {
        if (month >= 1 && month < 4) {
            return SEASON_SPRING;
        }
        if (month >= 4 && month < 7) {
            return SEASON_SUMMER;
        }
        if (month >= 7 && month < 10) {
            return SEASON_AUTUMN;
        }
        if (month >= 10 && month < 13) {
            return SEASON_WINTER;
        }
        return SEASON_SPRING;
    }

    public static boolean isParasiticAntSeason(Season season) {
        return season == SEASON_SPRING || season == SEASON_SUMMER;
    }

    public static boolean isParasiticMiteSeason(Season season) {
        return season == SEASON_AUTUMN || season == SEASON_WINTER;
    }

    // --- Ant Classes ---
    public static final AntClass CLASS_EGG = new AntClass(1, LanguageStrings.CLASS_EGG, 0.01f, 0f, 0f, 0f, 0f, 0f, 0f,
        loadIcon("icons/ants/Egg.png"), "Egg.png");
    static { antClasses.add(CLASS_EGG); }
    public static final AntClass CLASS_LARVA = new AntClass(2, LanguageStrings.CLASS_LARVA, 0.01f, 0f, 0f, 1f, 0f, 0f, 0.5f,
        loadIcon("icons/ants/Larva.png"), "Larva.png");
    static { antClasses.add(CLASS_LARVA); }
    public static final AntClass CLASS_PUPA = new AntClass(3, LanguageStrings.CLASS_PUPA, 0.01f, 0f, 0f, 0f, 0f, 0f, 0f,
        loadIcon("icons/ants/Pupa.png"), "Pupa.png");
    static { antClasses.add(CLASS_PUPA); }
    public static final AntClass CLASS_WORKER = new AntClass(4, LanguageStrings.CLASS_WORKER, 1f, 1f, 1f, 1f, 1f, 0f, 1f, 1,
        loadIcon("icons/ants/omni/Worker.png"), "Worker.png");
    static { antClasses.add(CLASS_WORKER); }
    public static final AntClass CLASS_SOLDIER = new AntClass(5, LanguageStrings.CLASS_SOLDIER, 3f, 3f, 1f, 2f, 2f, 0f, 3f, 5,
        loadIcon("icons/ants/omni/Soldier.png"), "Soldier.png");
    static { antClasses.add(CLASS_SOLDIER); }
    public static final AntClass CLASS_MAJOR = new AntClass(6, LanguageStrings.CLASS_MAJOR, 10f, 15f, 1f, 5f, 2f, 20f, 2f, 15,
        loadIcon("icons/ants/omni/Major.png"), "Major.png");
    static { antClasses.add(CLASS_MAJOR); }
    public static final AntClass CLASS_DRONE = new AntClass(7, LanguageStrings.CLASS_DRONE, 0.01f, 0f, 0f, 1f, 0f, 0f, 1f,
        loadIcon("icons/ants/omni/Drone.png"), "Drone.png");
    static { antClasses.add(CLASS_DRONE); }
    public static final AntClass CLASS_PRINCESS = new AntClass(8, LanguageStrings.CLASS_PRINCESS, 1f, 1f, 1f, 1f, 1f, 0f, 1f, 10,
        loadIcon("icons/ants/omni/Princess.png"), "Princess.png");
    static { antClasses.add(CLASS_PRINCESS); }
    public static final AntClass CLASS_QUEEN = new AntClass(9, LanguageStrings.CLASS_QUEEN, 50f, 2f, 1f, 10f, 1f, 20f, 1/4f, 50,
        loadIcon("icons/ants/omni/Queen.png"), "Queen.png");
    static { antClasses.add(CLASS_QUEEN); }
    public static final AntClass CLASS_DEAD = new AntClass(10, LanguageStrings.CLASS_DEAD, 0, 0, 0, 0, 0, 0, 0,
        loadIcon("icons/ants/Dead.png"), "Dead.png");
    static { antClasses.add(CLASS_DEAD); }
    public static final AntClass CLASS_ZOMBIE = new AntClass(11, LanguageStrings.CLASS_ZOMBIE,  1f, 1f, 1f, 1f, 1f, 0f, 1f,
        loadIcon("icons/ants/Zombie.png"), "Zombie.png");
    static { antClasses.add(CLASS_ZOMBIE); }

    // --- Ant Mods ---
    private static final ImageIcon SUBTYPE_ICON_NOTHING = loadIcon("icons/species/Omni.png");

    public static final AntMod MOD_HEAD_NONE = new AntMod(1, LanguageStrings.SUBTYPE_NOTHING, AntModSlot.HEAD,
            AntMod.DIGIT_NONE, null, null, null, 1f, false, 1f, 1f, 1f, LanguageStrings.SUBTYPE_NOTHING_DESC, SUBTYPE_ICON_NOTHING);
    static { antMods.add(MOD_HEAD_NONE); }
    public static final AntMod MOD_HEAD_TRAPJAW = new AntMod(2, LanguageStrings.SUBTYPE_HEAD_TRAPJAW, AntModSlot.HEAD,
            2, GameUnlocks.ASSIMILATED_TRAPJAW, "trapjaw/", "trapjaw",
            1.5f, true, 1f, 1f, 1f,
            SKILL_POWERFUL_BITE, SKILL_BASIC_BITE, loadIcon("icons/subtypes/trapjaw.png"));
    static { antMods.add(MOD_HEAD_TRAPJAW); }
    public static final AntMod MOD_HEAD_DOORHEAD = new AntMod(3, LanguageStrings.SUBTYPE_HEAD_DOORHEAD, AntModSlot.HEAD,
            3, GameUnlocks.ASSIMILATED_DOORHEAD, "turtle/", "doorhead",
            1f, false, 20f, 1f, 1f,
            SKILL_SHIELDING, null, loadIcon("icons/subtypes/doorhead.png"));
    static { antMods.add(MOD_HEAD_DOORHEAD); }
    public static final AntMod MOD_HEAD_FARSIGHT = new AntMod(9, LanguageStrings.SUBTYPE_HEAD_FARSIGHT, AntModSlot.HEAD,
            4, GameUnlocks.ASSIMILATED_FARSIGHT, "bulldog/", "farsight",
            1f, false, 1f, 1f, 1f,
            1f, 0.15f, LanguageStrings.SUBTYPE_HEAD_FARSIGHT_DESC, null, null, loadIcon("icons/subtypes/farsight.png"));
    static { antMods.add(MOD_HEAD_FARSIGHT); }
    public static final AntMod MOD_HEAD_LEAFCUTTER = new AntMod(10, LanguageStrings.SUBTYPE_HEAD_LEAFCUTTER, AntModSlot.HEAD,
            5, GameUnlocks.ASSIMILATED_FARMING, "leafcutter/", "leafcutter",
            1.25f, true, 1f, 1f, 2f,
            SKILL_SHEARING_BITE, SKILL_BASIC_BITE, loadIcon("icons/subtypes/leafcutter.png"));
    static { antMods.add(MOD_HEAD_LEAFCUTTER); }

    public static final AntMod MOD_TORSO_NONE = new AntMod(4, LanguageStrings.SUBTYPE_NOTHING, AntModSlot.TORSO,
            AntMod.DIGIT_NONE, null, null, null, 1f, false, 1f, 1f, 1f, LanguageStrings.SUBTYPE_NOTHING_DESC, SUBTYPE_ICON_NOTHING);
    static { antMods.add(MOD_TORSO_NONE); }

    public static final AntMod MOD_ABDOMEN_NONE = new AntMod(5, LanguageStrings.SUBTYPE_NOTHING, AntModSlot.ABDOMEN,
            AntMod.DIGIT_NONE, null, null, null, 1f, false, 1f, 1f, 1f, LanguageStrings.SUBTYPE_NOTHING_DESC, SUBTYPE_ICON_NOTHING);
    static { antMods.add(MOD_ABDOMEN_NONE); }
    public static final AntMod MOD_ABDOMEN_STINGER = new AntMod(6, LanguageStrings.SUBTYPE_ABDOMEN_STINGER, AntModSlot.ABDOMEN,
            2, GameUnlocks.ASSIMILATED_STINGING, "bullet/", "bullet",
            1.5f, false, 1f, 1f, 1f,
            SKILL_STINGING, null, loadIcon("icons/subtypes/bullet.png"));
    static { antMods.add(MOD_ABDOMEN_STINGER); }
    public static final AntMod MOD_ABDOMEN_HONEYPOT = new AntMod(7, LanguageStrings.SUBTYPE_ABDOMEN_HONEYPOT, AntModSlot.ABDOMEN,
            3, GameUnlocks.ASSIMILATED_HONEYPOT, "honeypot/", "honeypot",
            1f, false, 1f, 0.75f, 4f,
            1.15f, SKILL_BOOST_REGEN, null, loadIcon("icons/subtypes/honeypot.png"));
    static { antMods.add(MOD_ABDOMEN_HONEYPOT); }
    public static final AntMod MOD_OTHER_NONE = new AntMod(8, LanguageStrings.SUBTYPE_NOTHING, AntModSlot.OTHER,
            AntMod.DIGIT_NONE, null, null, null, 1f, false, 1f, 1f, 1f, LanguageStrings.SUBTYPE_NOTHING_DESC, SUBTYPE_ICON_NOTHING);
    static { antMods.add(MOD_OTHER_NONE); }

    static {
        SKILL_POWERFUL_BITE.setRequiredMod(MOD_HEAD_TRAPJAW);
        SKILL_SHEARING_BITE.setRequiredMod(MOD_HEAD_LEAFCUTTER);
        SKILL_STINGING.setRequiredMod(MOD_ABDOMEN_STINGER);
        SKILL_SHIELDING.setRequiredMod(MOD_HEAD_DOORHEAD);
        SKILL_BOOST_REGEN.setRequiredMod(MOD_ABDOMEN_HONEYPOT);
    }

    // --- Ant Roles ---
    public static final AntRole ROLE_FORAGER = new AntRole(1, CLASS_WORKER, LanguageStrings.ROLE_FORAGER, loadIcon("icons/roles/Forager.png"));
    static { antRoles.add(ROLE_FORAGER); }
    public static final AntRole ROLE_NURSE = new AntRole(2, CLASS_WORKER, LanguageStrings.ROLE_NURSE, loadIcon("icons/roles/Nurse.png"));
    static { antRoles.add(ROLE_NURSE); }
    public static final AntRole ROLE_BUILDER = new AntRole(3, CLASS_WORKER, LanguageStrings.ROLE_BUILDER, loadIcon("icons/roles/Builder.png"));
    static { antRoles.add(ROLE_BUILDER); }
    public static final AntRole ROLE_SCOUT = new AntRole(4, CLASS_WORKER, LanguageStrings.ROLE_SCOUT, loadIcon("icons/roles/Scout.png"));
    static { antRoles.add(ROLE_SCOUT); }
    public static final AntRole ROLE_FARMER = new AntRole(5, CLASS_WORKER, LanguageStrings.ROLE_FARMER, loadIcon("icons/roles/Farmer.png"));
    static { antRoles.add(ROLE_FARMER); }
    public static final AntRole ROLE_RANCHER = new AntRole(6, CLASS_WORKER, LanguageStrings.ROLE_RANCHER, loadIcon("icons/roles/Rancher.png"));
    static { antRoles.add(ROLE_RANCHER); }
    public static final AntRole ROLE_GRAVER = new AntRole(7, CLASS_WORKER, LanguageStrings.ROLE_GRAVER, loadIcon("icons/roles/Graver.png"));
    static { antRoles.add(ROLE_GRAVER); }
    public static final AntRole ROLE_MINER = new AntRole(8, CLASS_SOLDIER, LanguageStrings.ROLE_MINER, loadIcon("icons/roles/Miner.png"));
    static { antRoles.add(ROLE_MINER); }
    public static final AntRole ROLE_COURIER = new AntRole(9, CLASS_WORKER, LanguageStrings.ROLE_COURIER, loadIcon("icons/roles/Courier.png"));
    static { antRoles.add(ROLE_COURIER); }
    public static final AntRole ROLE_POTTER = new AntRole(10, CLASS_WORKER, LanguageStrings.ROLE_POTTER, loadIcon("icons/roles/Potter.png"), Set.of(MOD_ABDOMEN_HONEYPOT), Set.of(MOD_ABDOMEN_HONEYPOT), true);
    static { antRoles.add(ROLE_POTTER); }
    static { SKILL_BOOST_REGEN.setRequiredRole(ROLE_POTTER); }
    public static final AntRole ROLE_WARRIOR = new AntRole(12, CLASS_SOLDIER, LanguageStrings.ROLE_WARRIOR, loadIcon("icons/roles/Warrior.png"), true);
    static { antRoles.add(ROLE_WARRIOR); }
    public static final AntRole ROLE_DEFENDER = new AntRole(13, CLASS_SOLDIER, LanguageStrings.ROLE_DEFENDER, loadIcon("icons/roles/Defender.png"), Set.of(MOD_HEAD_DOORHEAD), Set.of(MOD_HEAD_DOORHEAD), true, true);
    static { antRoles.add(ROLE_DEFENDER); }
    static { SKILL_SHIELDING.setRequiredRole(ROLE_DEFENDER); }
    public static final AntRole ROLE_POLICE = new AntRole(14, CLASS_SOLDIER, LanguageStrings.ROLE_POLICE, loadIcon("icons/roles/Police.png"));
    static { antRoles.add(ROLE_POLICE); }
    public static final AntRole ROLE_BOMBER = new AntRole(15, CLASS_SOLDIER, LanguageStrings.ROLE_BOMBER, loadIcon("icons/roles/Bomber.png"), true);
    static { antRoles.add(ROLE_BOMBER); }
    static { SKILL_SELFDESTRUCT.setRequiredRole(ROLE_BOMBER); }
    static { SKILL_ACIDIC_SELFDESTRUCT.setRequiredRole(ROLE_BOMBER); }
    public static final AntRole ROLE_HUNTER = new AntRole(16, CLASS_SOLDIER, LanguageStrings.ROLE_HUNTER, loadIcon("icons/roles/Hunter.png"));
    static { antRoles.add(ROLE_HUNTER); }
    public static final AntRole ROLE_BRUTE = new AntRole(17, CLASS_MAJOR, LanguageStrings.ROLE_BRUTE,loadIcon("icons/roles/Brute.png"), true);
    static { antRoles.add(ROLE_BRUTE); }
    public static final AntRole ROLE_CARRIER = new AntRole(18, CLASS_MAJOR, LanguageStrings.ROLE_CARRIER, loadIcon("icons/roles/Carrier.png"), Set.of(), Set.of(), true, true);
    static { antRoles.add(ROLE_CARRIER); }
    public static final AntRole ROLE_ARTILLERY = new AntRole(19, CLASS_MAJOR, LanguageStrings.ROLE_ARTILLERY,loadIcon("icons/roles/Artillery.png"), Set.of(), Set.of(), true);
    static { antRoles.add(ROLE_ARTILLERY); }
    static { SKILL_ACID_ARTILLERY.setRequiredRole(ROLE_ARTILLERY); }
    public static final AntRole ROLE_SIEGE = new AntRole(20, CLASS_MAJOR, LanguageStrings.ROLE_SIEGE, loadIcon("icons/roles/Siege.png"), Set.of(), Set.of(), true, true);
    static { antRoles.add(ROLE_SIEGE); }
    public static final AntRole ROLE_BORER = new AntRole(21, CLASS_MAJOR, LanguageStrings.ROLE_BORER, loadIcon("icons/roles/Borer.png"));
    static { antRoles.add(ROLE_BORER); }
    public static final AntRole ROLE_DRONE = new AntRole(22, CLASS_DRONE, LanguageStrings.ROLE_DRONE, loadIcon("icons/roles/Drone.png"));
    static { antRoles.add(ROLE_DRONE); }
    public static final AntRole ROLE_BREEDER = new AntRole(23, CLASS_PRINCESS, LanguageStrings.ROLE_BREEDER, loadIcon("icons/roles/Breeder.png"));
    static { antRoles.add(ROLE_BREEDER); }
    public static final AntRole ROLE_DIPLOMAT = new AntRole(24, CLASS_PRINCESS, LanguageStrings.ROLE_DIPLOMAT, loadIcon("icons/roles/Diplomat.png"));
    static { antRoles.add(ROLE_DIPLOMAT); }
    public static final AntRole ROLE_SPY = new AntRole(39, CLASS_PRINCESS, LanguageStrings.ROLE_SPY, loadIcon("icons/roles/Spy.png"));
    static { antRoles.add(ROLE_SPY); }
    public static final AntRole ROLE_LAYER = new AntRole(25, CLASS_QUEEN, LanguageStrings.ROLE_LAYER, loadIcon("icons/roles/Layer.png"));
    static { antRoles.add(ROLE_LAYER); }
    public static final AntRole ROLE_RESEARCHER = new AntRole(26, CLASS_QUEEN, LanguageStrings.ROLE_RESEARCHER, loadIcon("icons/roles/Researcher.png"));
    static { antRoles.add(ROLE_RESEARCHER); }
    public static final AntRole ROLE_COMMANDER = new AntRole(35, CLASS_QUEEN, LanguageStrings.ROLE_COMMANDER, loadIcon("icons/roles/Commander.png"), true);
    static { antRoles.add(ROLE_COMMANDER); }
    static { SKILL_ARTILLERY_LEADER.setRequiredRole(ROLE_COMMANDER); }
    public static final AntRole ROLE_CAPTAIN = new AntRole(36, CLASS_PRINCESS, LanguageStrings.ROLE_CAPTAIN, loadIcon("icons/roles/Captain.png"), true);
    static { antRoles.add(ROLE_CAPTAIN); }
    static { SKILL_INFANTRY_LEADER.setRequiredRole(ROLE_CAPTAIN); }
    public static final AntRole ROLE_AIR_SUPPORT = new AntRole(37, CLASS_PRINCESS, LanguageStrings.ROLE_AIR_SUPPORT, loadIcon("icons/roles/AirSupport.png"), true);
    static { antRoles.add(ROLE_AIR_SUPPORT); }
    static { SKILL_CLOSE_ANT_SUPPORT.setRequiredRole(ROLE_AIR_SUPPORT); }
    public static final AntRole ROLE_AIR_BOMBER = new AntRole(38, CLASS_PRINCESS, LanguageStrings.ROLE_AIR_BOMBER, loadIcon("icons/roles/AirBomber.png"), true);
    static { antRoles.add(ROLE_AIR_BOMBER); }
    static { SKILL_AIR_BOMBING.setRequiredRole(ROLE_AIR_BOMBER); }
    public static final AntRole ROLE_MILITIA = new AntRole(27, CLASS_WORKER, LanguageStrings.ROLE_MILITIA, loadIcon("icons/roles/Militia.png"), true);
    static { antRoles.add(ROLE_MILITIA); }
    public static final AntRole ROLE_CATCHER = new AntRole(28, CLASS_SOLDIER, LanguageStrings.ROLE_CATCHER, loadIcon("icons/roles/Catcher.png"));
    static { antRoles.add(ROLE_CATCHER); }
    public static final AntRole ROLE_CRANE = new AntRole(29, CLASS_MAJOR, LanguageStrings.ROLE_CRANE, loadIcon("icons/roles/Crane.png"));
    static { antRoles.add(ROLE_CRANE); }
    public static final AntRole ROLE_TRANSPORT = new AntRole(30, CLASS_MAJOR, LanguageStrings.ROLE_TRANSPORT, loadIcon("icons/roles/Transport.png"));
    static { antRoles.add(ROLE_TRANSPORT); }
    public static final AntRole ROLE_ASSISTANT = new AntRole(31, CLASS_PRINCESS, LanguageStrings.ROLE_ASSISTANT, loadIcon("icons/roles/Assistant.png"));
    static { antRoles.add(ROLE_ASSISTANT); }
    public static final AntRole ROLE_ESCORT = new AntRole(32, CLASS_SOLDIER, LanguageStrings.ROLE_ESCORT, loadIcon("icons/roles/Escort.png"));
    static { antRoles.add(ROLE_ESCORT); }
    public static final AntRole ROLE_ENGINEER = new AntRole(33, CLASS_WORKER, LanguageStrings.ROLE_ENGINEER, loadIcon("icons/roles/Engineer.png"));
    static { antRoles.add(ROLE_ENGINEER); }
    public static final AntRole ROLE_SKYTRANS = new AntRole(34, CLASS_PRINCESS, LanguageStrings.ROLE_SKYTRANS, loadIcon("icons/roles/Skytrans.png"));
    static { antRoles.add(ROLE_SKYTRANS); }
    public static final AntRole ROLE_EXPLORER = new AntRole(40, CLASS_PRINCESS, LanguageStrings.ROLE_EXPLORER, loadIcon("icons/roles/Explorer.png"));
    static { antRoles.add(ROLE_EXPLORER); }

    // --- Colony Ranks ---
    public static final Rank RANK_ANT = new Rank(1, LanguageStrings.RANK_ANT, 1L,
        loadIcon("icons/ranks/Ant.png"));
    static { colonyRanks.add(RANK_ANT); }
    public static final Rank RANK_COLONY = new Rank(2, LanguageStrings.RANK_COLONY, 10L,
        loadIcon("icons/ranks/Colony.png"));
    static { colonyRanks.add(RANK_COLONY); }
    public static final Rank RANK_COUNTY = new Rank(3, LanguageStrings.RANK_COUNTY, 100L,
        LanguageStrings.TRIGGER_RANK_COUNTY_TITLE, LanguageStrings.TRIGGER_RANK_COUNTY_MSG,
        loadIcon("icons/ranks/County.png"));
    static { colonyRanks.add(RANK_COUNTY); }
    public static final Rank RANK_DUCHY = new Rank(4, LanguageStrings.RANK_DUCHY, 1000L,
        LanguageStrings.TRIGGER_RANK_DUCHY_TITLE, LanguageStrings.TRIGGER_RANK_DUCHY_MSG,
        loadIcon("icons/ranks/Duchy.png"));
    static { colonyRanks.add(RANK_DUCHY); }
    public static final Rank RANK_KINGDOM = new Rank(5, LanguageStrings.RANK_KINGDOM, 10000L,
        LanguageStrings.TRIGGER_RANK_KINGDOM_TITLE, LanguageStrings.TRIGGER_RANK_KINGDOM_MSG,
        loadIcon("icons/ranks/Kingdom.png"));
    static { colonyRanks.add(RANK_KINGDOM); }
    public static final Rank RANK_EMPIRE = new Rank(6, LanguageStrings.RANK_EMPIRE, 100000L,
        LanguageStrings.TRIGGER_CLONING_TITLE, LanguageStrings.TRIGGER_CLONING_MSG,
        loadIcon("icons/ranks/Empire.png"));
    static { colonyRanks.add(RANK_EMPIRE); }
    public static final Rank RANK_SUPER = new Rank(7, LanguageStrings.RANK_SUPER, 1000000L,
        LanguageStrings.TRIGGER_RANK_SUPER_TITLE, LanguageStrings.TRIGGER_RANK_SUPER_MSG,
        loadIcon("icons/ranks/Super.png"));
    static { colonyRanks.add(RANK_SUPER); }
    public static final Rank RANK_ULTRA = new Rank(8, LanguageStrings.RANK_ULTRA, 10000000L,
        LanguageStrings.TRIGGER_RANK_ULTRA_TITLE, LanguageStrings.TRIGGER_RANK_ULTRA_MSG,
        loadIcon("icons/ranks/Ultra.png"));
    static { colonyRanks.add(RANK_ULTRA); }
    public static final Rank RANK_HYPER = new Rank(9, LanguageStrings.RANK_HYPER, 100000000L,
        LanguageStrings.TRIGGER_RANK_HYPER_TITLE, LanguageStrings.TRIGGER_RANK_HYPER_MSG,
        loadIcon("icons/ranks/Hyper.png"));
    static { colonyRanks.add(RANK_HYPER); }
    public static final Rank RANK_MEGA = new Rank(10, LanguageStrings.RANK_MEGA, 1000000000L,
        LanguageStrings.TRIGGER_RANK_MEGA_TITLE, LanguageStrings.TRIGGER_RANK_MEGA_MSG,
        loadIcon("icons/ranks/Mega.png"));
    static { colonyRanks.add(RANK_MEGA); }
    public static final Rank RANK_ULTIMATE = new Rank(11, LanguageStrings.RANK_ULTIMATE, 10000000000L,
        LanguageStrings.TRIGGER_RANK_ULTIMATE_TITLE, LanguageStrings.TRIGGER_RANK_ULTIMATE_MSG,
        loadIcon("icons/ranks/Ultimate.png"));
    static { colonyRanks.add(RANK_ULTIMATE); }

    public static final Rank RANK_SUPREME = new Rank(12, LanguageStrings.RANK_SUPREME, 100000000000L,
        LanguageStrings.TRIGGER_RANK_SUPREME_TITLE, LanguageStrings.TRIGGER_RANK_SUPREME_MSG,
        loadIcon("icons/ranks/Supreme.png"));
    static { colonyRanks.add(RANK_SUPREME); }
    public static final Rank RANK_GIGA = new Rank(13, LanguageStrings.RANK_GIGA, 1000000000000L,
        LanguageStrings.TRIGGER_RANK_GIGA_TITLE, LanguageStrings.TRIGGER_RANK_GIGA_MSG,
        loadIcon("icons/ranks/Giga.png"));
    static { colonyRanks.add(RANK_GIGA); }

    static {
        RANK_DUCHY.setUnlockOnAnnounce(GameUnlocks.ROLE_POLICE);
        RANK_KINGDOM.setUnlockOnAnnounce(GameUnlocks.ROLE_AIR_SUPPORT);
        RANK_EMPIRE.setUnlockOnAnnounce(GameUnlocks.ABILITY_CLONING);
    }

    // --- Tiers ---
    public static final Tier TIER_0 = new Tier(1, LanguageStrings.TIER_0, RANK_COLONY, 10L, 0, loadIcon("icons/tiers/Tier0.png"));
    static { tiers.add(TIER_0); }
    public static final Tier TIER_1 = new Tier(2, LanguageStrings.TIER_1, RANK_COUNTY, 100L, 0, loadIcon("icons/tiers/Tier1.png"));
    static { tiers.add(TIER_1); }
    public static final Tier TIER_2 = new Tier(3, LanguageStrings.TIER_2, RANK_DUCHY, 1_000L, 200, loadIcon("icons/tiers/Tier2.png"));
    static { tiers.add(TIER_2); }
    public static final Tier TIER_3 = new Tier(4, LanguageStrings.TIER_3, RANK_KINGDOM, 10_000L, 500, loadIcon("icons/tiers/Tier3.png"));
    static { tiers.add(TIER_3); }
    public static final Tier TIER_4 = new Tier(5, LanguageStrings.TIER_4, RANK_EMPIRE, 100_000L, 1_000, loadIcon("icons/tiers/Tier4.png"));
    static { tiers.add(TIER_4); }
    public static final Tier TIER_5 = new Tier(6, LanguageStrings.TIER_5, RANK_SUPER, 1_000_000L, 2_500, loadIcon("icons/tiers/Tier5.png"));
    static { tiers.add(TIER_5); }
    public static final Tier TIER_6 = new Tier(7, LanguageStrings.TIER_6, RANK_ULTRA, 10_000_000L, 5_000, loadIcon("icons/tiers/Tier6.png"));
    static { tiers.add(TIER_6); }
    public static final Tier TIER_7 = new Tier(8, LanguageStrings.TIER_7, RANK_HYPER, 100_000_000L, 10_000, loadIcon("icons/tiers/Tier7.png"));
    static { tiers.add(TIER_7); }
    public static final Tier TIER_8 = new Tier(9, LanguageStrings.TIER_8, RANK_MEGA, 1_000_000_000L, 25_000, loadIcon("icons/tiers/Tier8.png"));
    static { tiers.add(TIER_8); }
    public static final Tier TIER_9 = new Tier(10, LanguageStrings.TIER_9, RANK_ULTIMATE, 10_000_000_000L, 50_000, loadIcon("icons/tiers/Tier9.png"));
    static { tiers.add(TIER_9); }
    public static final Tier TIER_10 = new Tier(11, LanguageStrings.TIER_10, RANK_SUPREME, 100_000_000_000L, 100_000, loadIcon("icons/tiers/Tier10.png"));
    static { tiers.add(TIER_10); }
    public static final Tier TIER_11 = new Tier(12, LanguageStrings.TIER_11, RANK_GIGA, 1_000_000_000_000L, 250_000, loadIcon("icons/tiers/Tier11.png"));
    static { tiers.add(TIER_11); }  

    // --- Game speeds ---
    public static final GameSpeed SPEED_VERY_SLOW = new GameSpeed(
            GameSpeed.ID_VERY_SLOW, LanguageStrings.UI_SPEED_VERY_SLOW, 50,
            loadIcon("icons/speed/VerySlow.png"));
    static { gameSpeeds.add(SPEED_VERY_SLOW); }
    public static final GameSpeed SPEED_SLOW = new GameSpeed(
            GameSpeed.ID_SLOW, LanguageStrings.UI_SPEED_SLOW, 25,
            loadIcon("icons/speed/Slow.png"));
    static { gameSpeeds.add(SPEED_SLOW); }
    public static final GameSpeed SPEED_NORMAL = new GameSpeed(
            GameSpeed.ID_NORMAL, LanguageStrings.UI_SPEED_NORMAL, 10,
            loadIcon("icons/speed/Normal.png"));
    static { gameSpeeds.add(SPEED_NORMAL); }
    public static final GameSpeed SPEED_FAST = new GameSpeed(
            GameSpeed.ID_FAST, LanguageStrings.UI_SPEED_FAST, 5,
            loadIcon("icons/speed/Fast.png"));
    static { gameSpeeds.add(SPEED_FAST); }
    public static final GameSpeed SPEED_VERY_FAST = new GameSpeed(
            GameSpeed.ID_VERY_FAST, LanguageStrings.UI_SPEED_VERY_FAST, 2,
            loadIcon("icons/speed/VeryFast.png"));
    static { gameSpeeds.add(SPEED_VERY_FAST); }
    public static final GameSpeed SPEED_TURBO = new GameSpeed(
            GameSpeed.ID_TURBO, LanguageStrings.UI_SPEED_TURBO, 1,
            loadIcon("icons/speed/Turbo.png"));
    static { gameSpeeds.add(SPEED_TURBO); }
    public static final GameSpeed SPEED_HYPER_TURBO = new GameSpeed(
            GameSpeed.ID_HYPER_TURBO, LanguageStrings.UI_SPEED_HYPER_TURBO, 1,
            loadIcon("icons/speed/HyperTurbo.png"));
    static { gameSpeeds.add(SPEED_HYPER_TURBO); }
    public static final ImageIcon ICON_SPEED_ZERO = loadIcon("icons/speed/Zero.png");
    public static final ImageIcon ICON_SPEED_UP = loadIcon("icons/speed/SpeedUp.png");
    public static final ImageIcon ICON_SPEED_DOWN = loadIcon("icons/speed/SpeedDown.png");
    public static final ImageIcon ICON_SPEED_PLAY = loadIcon("icons/speed/Play.png");
    public static final ImageIcon ICON_SPEED_PAUSE = loadIcon("icons/speed/Pause.png");
    public static final ImageIcon ICON_SOCIAL_DISCORD = loadIcon("icons/social/Discord.png");
    public static final ImageIcon ICON_SOCIAL_INSTAGRAM = loadIcon("icons/social/Instagram.png");
    public static final ImageIcon ICON_SOCIAL_HELP = loadIcon("icons/social/Help.png");
    public static final ImageIcon ICON_SOCIAL_FEEDBACK = loadIcon("icons/social/Feedback.png");
    public static final ImageIcon ICON_SOCIAL_SETTINGS = loadIcon("icons/social/Settings.png");
    public static final ImageIcon ICON_MUSIC_PREV = loadIcon("icons/music/Prev.png");
    public static final ImageIcon ICON_MUSIC_PLAY = loadIcon("icons/music/Play.png");
    public static final ImageIcon ICON_MUSIC_PAUSE = loadIcon("icons/music/Pause.png");
    public static final ImageIcon ICON_MUSIC_NEXT = loadIcon("icons/music/Next.png");
    public static final ImageIcon ICON_MUSIC_SHUFFLE = loadIcon("icons/music/Shuffle.png");
    public static final ImageIcon ICON_MUSIC_MUTE = loadIcon("icons/music/Mute.png");
    public static final ImageIcon ICON_MUSIC_UNMUTE = loadIcon("icons/music/Unmute.png");

    // --- Diplomatic Reputation ---
    public static final DiplomaticReputation REPUTATION_AGGRESSIVE = new DiplomaticReputation(
        1, LanguageStrings.REPUTATION_AGGRESSIVE, 0, loadIcon("icons/diplomacy/Aggressive.png"));
    static { diplomaticReputations.add(REPUTATION_AGGRESSIVE); }
    public static final DiplomaticReputation REPUTATION_WARY = new DiplomaticReputation(
        2, LanguageStrings.REPUTATION_WARY, 20, loadIcon("icons/diplomacy/Wary.png"));
    static { diplomaticReputations.add(REPUTATION_WARY); }
    public static final DiplomaticReputation REPUTATION_NEUTRAL = new DiplomaticReputation(
        3, LanguageStrings.REPUTATION_NEUTRAL, 40, loadIcon("icons/diplomacy/Neutral.png"));
    static { diplomaticReputations.add(REPUTATION_NEUTRAL); }
    public static final DiplomaticReputation REPUTATION_CORDIAL = new DiplomaticReputation(
        4, LanguageStrings.REPUTATION_CORDIAL, 60, loadIcon("icons/diplomacy/Cordial.png"));
    static { diplomaticReputations.add(REPUTATION_CORDIAL); }
    public static final DiplomaticReputation REPUTATION_FRIENDLY = new DiplomaticReputation(
        5, LanguageStrings.REPUTATION_FRIENDLY, 80, loadIcon("icons/diplomacy/Friendly.png"));
    static { diplomaticReputations.add(REPUTATION_FRIENDLY); }

    public static final String DIPLO_EXCLUSIVE_PACT = "pact";

    // --- Diplomatic reputation modifiers ---
    public static final DiplomaticReputationModifier DIPLO_MODIFIER_PACT = new DiplomaticReputationModifier(
        1, LanguageStrings.DIPLO_MODIFIER_PACT, 20, REPUTATION_CORDIAL.getMinScore(), DIPLO_EXCLUSIVE_PACT);
    static { diplomaticReputationModifiers.add(DIPLO_MODIFIER_PACT); }
    public static final DiplomaticReputationModifier DIPLO_MODIFIER_BROKEN_PACT = new DiplomaticReputationModifier(
        2, LanguageStrings.DIPLO_MODIFIER_BROKEN_PACT, -30, 0, DIPLO_EXCLUSIVE_PACT);
    static { diplomaticReputationModifiers.add(DIPLO_MODIFIER_BROKEN_PACT); }
    public static final DiplomaticReputationModifier DIPLO_MODIFIER_DECLINED_PACT = new DiplomaticReputationModifier(
        7, LanguageStrings.DIPLO_MODIFIER_DECLINED_PACT, -10, 0, DIPLO_EXCLUSIVE_PACT, 30);
    static { diplomaticReputationModifiers.add(DIPLO_MODIFIER_DECLINED_PACT); }
    public static final DiplomaticReputationModifier DIPLO_MODIFIER_WAR = new DiplomaticReputationModifier(
        3, LanguageStrings.DIPLO_MODIFIER_WAR, -200, 0, DIPLO_EXCLUSIVE_PACT);
    static { diplomaticReputationModifiers.add(DIPLO_MODIFIER_WAR); }
    public static final DiplomaticReputationModifier DIPLO_MODIFIER_TRADE = new DiplomaticReputationModifier(
        4, LanguageStrings.DIPLO_MODIFIER_TRADE, 20, REPUTATION_NEUTRAL.getMinScore(), null);
    static { diplomaticReputationModifiers.add(DIPLO_MODIFIER_TRADE); }
    public static final DiplomaticReputationModifier DIPLO_MODIFIER_TRADE_REQUEST = new DiplomaticReputationModifier(
        5, LanguageStrings.DIPLO_MODIFIER_TRADE_REQUEST, -5, REPUTATION_NEUTRAL.getMinScore(), null, 30);
    static { diplomaticReputationModifiers.add(DIPLO_MODIFIER_TRADE_REQUEST); }
    public static final DiplomaticReputationModifier DIPLO_MODIFIER_TRADE_OFFER = new DiplomaticReputationModifier(
        10, LanguageStrings.DIPLO_MODIFIER_TRADE_OFFER, 5, REPUTATION_NEUTRAL.getMinScore(), null);
    static { diplomaticReputationModifiers.add(DIPLO_MODIFIER_TRADE_OFFER); }
    public static final DiplomaticReputationModifier DIPLO_MODIFIER_BORDER_FRICTION = new DiplomaticReputationModifier(
        6, LanguageStrings.DIPLO_MODIFIER_BORDER_FRICTION, -10, 0, null);
    static { diplomaticReputationModifiers.add(DIPLO_MODIFIER_BORDER_FRICTION); }
    public static final DiplomaticReputationModifier DIPLO_MODIFIER_GRANTED_INDEPENDENCE = new DiplomaticReputationModifier(
        8, LanguageStrings.DIPLO_MODIFIER_GRANTED_INDEPENDENCE, 25, 0, null);
    static { diplomaticReputationModifiers.add(DIPLO_MODIFIER_GRANTED_INDEPENDENCE); }
    public static final DiplomaticReputationModifier DIPLO_MODIFIER_WAS_AT_WAR = new DiplomaticReputationModifier(
        9, LanguageStrings.DIPLO_MODIFIER_WAS_AT_WAR, -20, 0, null, 360);
    static { diplomaticReputationModifiers.add(DIPLO_MODIFIER_WAS_AT_WAR); }
    public static final DiplomaticReputationModifier DIPLO_MODIFIER_GENETIC_EXCHANGE = new DiplomaticReputationModifier(
        11, LanguageStrings.DIPLO_MODIFIER_GENETIC_EXCHANGE, 10, 0, null, 180);
    static { diplomaticReputationModifiers.add(DIPLO_MODIFIER_GENETIC_EXCHANGE); }
    public static final DiplomaticReputationModifier DIPLO_MODIFIER_WARMONGER = new DiplomaticReputationModifier(
        12, LanguageStrings.DIPLO_MODIFIER_WARMONGER, -20, 0, null);
    static { diplomaticReputationModifiers.add(DIPLO_MODIFIER_WARMONGER); }
    public static final DiplomaticReputationModifier DIPLO_MODIFIER_SAME_SPECIES = new DiplomaticReputationModifier(
        14, LanguageStrings.DIPLO_MODIFIER_SAME_SPECIES, 15, 0, null);
    static { diplomaticReputationModifiers.add(DIPLO_MODIFIER_SAME_SPECIES); }
    public static final DiplomaticReputationModifier DIPLO_MODIFIER_CAUGHT_SPYING = new DiplomaticReputationModifier(
        13, LanguageStrings.DIPLO_MODIFIER_CAUGHT_SPYING, -15, 0, null, GameNumbers.CAUGHT_SPYING_DURATION_DAYS);
    static { diplomaticReputationModifiers.add(DIPLO_MODIFIER_CAUGHT_SPYING); }

    public static final GeneticIntegrityModifier GI_MODIFIER_PACT = new GeneticIntegrityModifier(
        1, LanguageStrings.GI_MODIFIER_PACT, 10.0, DIPLO_MODIFIER_PACT.getNameKey());
    static { geneticIntegrityModifiers.add(GI_MODIFIER_PACT); }
    public static final GeneticIntegrityModifier GI_MODIFIER_GENETIC_EXCHANGE = new GeneticIntegrityModifier(
        2, LanguageStrings.GI_MODIFIER_GENETIC_EXCHANGE, 10.0, DIPLO_MODIFIER_GENETIC_EXCHANGE.getNameKey());
    static { geneticIntegrityModifiers.add(GI_MODIFIER_GENETIC_EXCHANGE); }

    private static final Set<AntRole> UNOBTAINABLE_ROLES = Set.of();

    private static final AntRole[] ACTIVE_MILITARY_ROLES = antRoles.stream()
            .filter(AntRole::isActiveMilitary)
            .toArray(AntRole[]::new);

    private static final AntRole[] BORDER_BATTLE_ROLES = antRoles.stream()
            .filter(AntRole::participatesInBorderBattle)
            .toArray(AntRole[]::new);

    private static final AntRole[] HEX_DEFENSE_ONLY_ROLES = antRoles.stream()
            .filter(AntRole::isHexDefenseOnly)
            .toArray(AntRole[]::new);

    public static boolean isWarEconomyExclusiveRole(AntRole role) {
        return role != null && role.isActiveMilitary();
    }

    public static boolean isObtainableRole(AntRole role) {
        return role != null && !UNOBTAINABLE_ROLES.contains(role);
    }

    public static boolean isEligibleDefaultHatchRole(AntRole role) {
        return isObtainableRole(role) && !isWarEconomyExclusiveRole(role);
    }

    public static List<AntRole> eligibleDefaultHatchRoles(AntClass type) {
        List<AntRole> out = new ArrayList<>();
        if (type == null) {
            return out;
        }
        for (AntRole role : antRoles) {
            if (role.getAntClass() == type && isEligibleDefaultHatchRole(role)) {
                out.add(role);
            }
        }
        return out;
    }

    public static boolean isActiveMilitaryRole(AntRole role) {
        return role != null && role.isActiveMilitary();
    }

    public static boolean isBorderBattleRole(AntRole role) {
        return role != null && role.participatesInBorderBattle();
    }

    public static boolean isHexDefenseOnlyRole(AntRole role) {
        return role != null && role.isHexDefenseOnly();
    }

    public static AntRole[] getActiveMilitaryRoles() {
        return ACTIVE_MILITARY_ROLES.clone();
    }

    public static AntRole[] getBorderBattleRoles() {
        return BORDER_BATTLE_ROLES.clone();
    }

    public static AntRole[] getHexDefenseOnlyRoles() {
        return HEX_DEFENSE_ONLY_ROLES.clone();
    }

    public static int getMilitaryWeightForAntClass(AntClass type) {
        return type != null ? type.getMilitaryWeight() : 0;
    }

    public static int getActiveMilitaryRoleWeight(AntRole role) {
        return role != null ? getMilitaryWeightForAntClass(role.getAntClass()) : 0;
    }

    // --- Colony Loyalty ---
    public static final ColonyLoyalty LOYALTY_REBELLIOUS = new ColonyLoyalty(
        1, LanguageStrings.LOYALTY_REBELLIOUS, 0, loadIcon("icons/loyalty/Rebellious.png"));
    static { colonyLoyalties.add(LOYALTY_REBELLIOUS); }
    public static final ColonyLoyalty LOYALTY_DISLOYAL = new ColonyLoyalty(
        2, LanguageStrings.LOYALTY_DISLOYAL, 20, loadIcon("icons/loyalty/Disloyal.png"));
    static { colonyLoyalties.add(LOYALTY_DISLOYAL); }
    public static final ColonyLoyalty LOYALTY_COMPLACENT = new ColonyLoyalty(
        3, LanguageStrings.LOYALTY_COMPLACENT, 40, loadIcon("icons/loyalty/Complacent.png"));
    static { colonyLoyalties.add(LOYALTY_COMPLACENT); }
    public static final ColonyLoyalty LOYALTY_LOYAL = new ColonyLoyalty(
        4, LanguageStrings.LOYALTY_LOYAL, 60, loadIcon("icons/loyalty/Loyal.png"));
    static { colonyLoyalties.add(LOYALTY_LOYAL); }
    public static final ColonyLoyalty LOYALTY_MILITANT = new ColonyLoyalty(
        5, LanguageStrings.LOYALTY_MILITANT, 80, loadIcon("icons/loyalty/Militant.png"));
    static { colonyLoyalties.add(LOYALTY_MILITANT); }

    // --- Colony loyalty modifiers ---
    public static final ColonyLoyaltyModifier LOYALTY_MODIFIER_TRADE = new ColonyLoyaltyModifier(
        1, LanguageStrings.LOYALTY_MODIFIER_TRADE, 10, 0, null);
    static { colonyLoyaltyModifiers.add(LOYALTY_MODIFIER_TRADE); }
    public static final ColonyLoyaltyModifier LOYALTY_MODIFIER_TUNNEL = new ColonyLoyaltyModifier(
        2, LanguageStrings.LOYALTY_MODIFIER_TUNNEL, 10, 0, null);
    static { colonyLoyaltyModifiers.add(LOYALTY_MODIFIER_TUNNEL); }
    public static final ColonyLoyaltyModifier LOYALTY_MODIFIER_CAPITAL = new ColonyLoyaltyModifier(
        3, LanguageStrings.LOYALTY_MODIFIER_CAPITAL, 200, 0, null);
    static { colonyLoyaltyModifiers.add(LOYALTY_MODIFIER_CAPITAL); }
    public static final ColonyLoyaltyModifier LOYALTY_MODIFIER_PHEROMONE_STORM = new ColonyLoyaltyModifier(
        4, LanguageStrings.LOYALTY_MODIFIER_PHEROMONE_STORM, 10, 0, null, 360);
    static { colonyLoyaltyModifiers.add(LOYALTY_MODIFIER_PHEROMONE_STORM); }
    public static final ColonyLoyaltyModifier LOYALTY_MODIFIER_RECENTLY_CONQUERED = new ColonyLoyaltyModifier(
        5, LanguageStrings.LOYALTY_MODIFIER_RECENTLY_CONQUERED, -5, 0, null, 180);
    static { colonyLoyaltyModifiers.add(LOYALTY_MODIFIER_RECENTLY_CONQUERED); }
    public static final ColonyLoyaltyModifier LOYALTY_MODIFIER_RECENTLY_INTEGRATED = new ColonyLoyaltyModifier(
        6, LanguageStrings.LOYALTY_MODIFIER_RECENTLY_INTEGRATED, 25, 0, null, 180);
    static { colonyLoyaltyModifiers.add(LOYALTY_MODIFIER_RECENTLY_INTEGRATED); }

    // --- Dynasty titles ---
    public static final DynastyTitle DYNASTY_TITLE_DYNASTY = new DynastyTitle(
            1, LanguageStrings.DYNASTY_TITLE_DYNASTY, LanguageStrings.DYNASTY_TITLE_FMT_DYNASTY);
    static { dynastyTitles.add(DYNASTY_TITLE_DYNASTY); }

    public static final DynastyTitle DYNASTY_TITLE_CONGLOMERATE = new DynastyTitle(
            2, LanguageStrings.DYNASTY_TITLE_CONGLOMERATE, LanguageStrings.DYNASTY_TITLE_FMT_CONGLOMERATE);
    static { dynastyTitles.add(DYNASTY_TITLE_CONGLOMERATE); }

    public static final DynastyTitle DYNASTY_TITLE_UNION = new DynastyTitle(
            3, LanguageStrings.DYNASTY_TITLE_UNION, LanguageStrings.DYNASTY_TITLE_FMT_UNION);
    static { dynastyTitles.add(DYNASTY_TITLE_UNION); }

    public static final DynastyTitle DYNASTY_TITLE_SYNDICATE = new DynastyTitle(
            4, LanguageStrings.DYNASTY_TITLE_SYNDICATE, LanguageStrings.DYNASTY_TITLE_FMT_SYNDICATE);
    static { dynastyTitles.add(DYNASTY_TITLE_SYNDICATE); }

    public static final DynastyTitle DYNASTY_TITLE_TECHNOCRACY = new DynastyTitle(
            5, LanguageStrings.DYNASTY_TITLE_TECHNOCRACY, LanguageStrings.DYNASTY_TITLE_FMT_TECHNOCRACY);
    static { dynastyTitles.add(DYNASTY_TITLE_TECHNOCRACY); }

    public static final DynastyTitle DYNASTY_TITLE_EMPIRE = new DynastyTitle(
            6, LanguageStrings.DYNASTY_TITLE_EMPIRE, LanguageStrings.DYNASTY_TITLE_FMT_EMPIRE);
    static { dynastyTitles.add(DYNASTY_TITLE_EMPIRE); }

    public static final DynastyTitle DYNASTY_TITLE_DOMINION = new DynastyTitle(
            7, LanguageStrings.DYNASTY_TITLE_DOMINION, LanguageStrings.DYNASTY_TITLE_FMT_DOMINION);
    static { dynastyTitles.add(DYNASTY_TITLE_DOMINION); }

    public static final DynastyTitle DYNASTY_TITLE_NATION = new DynastyTitle(
            11, LanguageStrings.DYNASTY_TITLE_NATION, LanguageStrings.DYNASTY_TITLE_FMT_NATION);
    static { dynastyTitles.add(DYNASTY_TITLE_NATION); }

    public static final DynastyTitle DYNASTY_TITLE_REPUBLIC = new DynastyTitle(
            12, LanguageStrings.DYNASTY_TITLE_REPUBLIC, LanguageStrings.DYNASTY_TITLE_FMT_REPUBLIC);
    static { dynastyTitles.add(DYNASTY_TITLE_REPUBLIC); }

    // --- City titles ---
    public static final CityTitle CITY_TITLE_PRIME = new CityTitle(
            1, LanguageStrings.CITY_TITLE_PRIME, CityTitle.Affix.SUFFIX, CityTitle.ColonyRole.CAPITAL);
    static { cityTitles.add(CITY_TITLE_PRIME); }

    public static final CityTitle CITY_TITLE_NEW = new CityTitle(
            2, LanguageStrings.CITY_TITLE_NEW, CityTitle.Affix.PREFIX, CityTitle.ColonyRole.SATELLITE);
    static { cityTitles.add(CITY_TITLE_NEW); }

    public static final CityTitle CITY_TITLE_CITY = new CityTitle(
            3, LanguageStrings.CITY_TITLE_CITY, CityTitle.Affix.SUFFIX, CityTitle.ColonyRole.SATELLITE);
    static { cityTitles.add(CITY_TITLE_CITY); }

    public static final CityTitle CITY_TITLE_BERG = new CityTitle(
            4, LanguageStrings.CITY_TITLE_BERG, CityTitle.Affix.SUFFIX, CityTitle.ColonyRole.SATELLITE);
    static { cityTitles.add(CITY_TITLE_BERG); }

    public static final CityTitle CITY_TITLE_GRAD = new CityTitle(
            5, LanguageStrings.CITY_TITLE_GRAD, CityTitle.Affix.SUFFIX, CityTitle.ColonyRole.SATELLITE);
    static { cityTitles.add(CITY_TITLE_GRAD); }

    public static final CityTitle CITY_TITLE_BURG = new CityTitle(
            6, LanguageStrings.CITY_TITLE_BURG, CityTitle.Affix.SUFFIX, CityTitle.ColonyRole.SATELLITE);
    static { cityTitles.add(CITY_TITLE_BURG); }

    public static final CityTitle CITY_TITLE_HAVEN = new CityTitle(
            7, LanguageStrings.CITY_TITLE_HAVEN, CityTitle.Affix.SUFFIX, CityTitle.ColonyRole.SATELLITE);
    static { cityTitles.add(CITY_TITLE_HAVEN); }

    public static final CityTitle CITY_TITLE_NEST = new CityTitle(
            8, LanguageStrings.CITY_TITLE_NEST, CityTitle.Affix.SUFFIX, CityTitle.ColonyRole.SATELLITE);
    static { cityTitles.add(CITY_TITLE_NEST); }

    public static final CityTitle CITY_TITLE_HOLD = new CityTitle(
            9, LanguageStrings.CITY_TITLE_HOLD, CityTitle.Affix.SUFFIX, CityTitle.ColonyRole.SATELLITE);
    static { cityTitles.add(CITY_TITLE_HOLD); }

    public static final CityTitle CITY_TITLE_FORD = new CityTitle(
            10, LanguageStrings.CITY_TITLE_FORD, CityTitle.Affix.SUFFIX, CityTitle.ColonyRole.SATELLITE);
    static { cityTitles.add(CITY_TITLE_FORD); }

    public static final CityTitle CITY_TITLE_FORT = new CityTitle(
            11, LanguageStrings.CITY_TITLE_FORT, CityTitle.Affix.PREFIX, CityTitle.ColonyRole.SATELLITE);
    static { cityTitles.add(CITY_TITLE_FORT); }

    public static final CityTitle CITY_TITLE_CASTLE = new CityTitle(
            12, LanguageStrings.CITY_TITLE_CASTLE, CityTitle.Affix.PREFIX, CityTitle.ColonyRole.SATELLITE);
    static { cityTitles.add(CITY_TITLE_CASTLE); }

    private static final List<String> genericDynastyThemeKeys = List.of(
            LanguageStrings.DYNASTY_THEME_LEAFCUTTER,
            LanguageStrings.DYNASTY_THEME_SAND,
            LanguageStrings.DYNASTY_THEME_ROCK,
            LanguageStrings.DYNASTY_THEME_IRON,
            LanguageStrings.DYNASTY_THEME_MUSHROOM,
            LanguageStrings.DYNASTY_THEME_MEAT,
            LanguageStrings.DYNASTY_THEME_WATER,
            LanguageStrings.DYNASTY_THEME_FIRE,
            LanguageStrings.DYNASTY_THEME_WIND,
            LanguageStrings.DYNASTY_THEME_DIRT,
            LanguageStrings.DYNASTY_THEME_WOOD,
            LanguageStrings.DYNASTY_THEME_GOLD,
            LanguageStrings.DYNASTY_THEME_BUG,
            LanguageStrings.DYNASTY_THEME_STONE,
            LanguageStrings.DYNASTY_THEME_CLAY,
            LanguageStrings.DYNASTY_THEME_STEEL,
            LanguageStrings.DYNASTY_THEME_ICE,
            LanguageStrings.DYNASTY_THEME_FLAME,
            LanguageStrings.DYNASTY_THEME_STORM,
            LanguageStrings.DYNASTY_THEME_DUST,
            LanguageStrings.DYNASTY_THEME_VINE,
            LanguageStrings.DYNASTY_THEME_ROOT,
            LanguageStrings.DYNASTY_THEME_SEED,
            LanguageStrings.DYNASTY_THEME_POLLEN,
            LanguageStrings.DYNASTY_THEME_HONEY,
            LanguageStrings.DYNASTY_THEME_SILK,
            LanguageStrings.DYNASTY_THEME_WEB,
            LanguageStrings.DYNASTY_THEME_SHADOW,
            LanguageStrings.DYNASTY_THEME_NIGHT,
            LanguageStrings.DYNASTY_THEME_DAY,
            LanguageStrings.DYNASTY_THEME_SILVER,
            LanguageStrings.DYNASTY_THEME_COPPER,
            LanguageStrings.DYNASTY_THEME_BRONZE,
            LanguageStrings.DYNASTY_THEME_EMERALD,
            LanguageStrings.DYNASTY_THEME_RUBY,
            LanguageStrings.DYNASTY_THEME_SAPPHIRE,
            LanguageStrings.DYNASTY_THEME_QUARTZ,
            LanguageStrings.DYNASTY_THEME_GRANITE,
            LanguageStrings.DYNASTY_THEME_SWAMP,
            LanguageStrings.DYNASTY_THEME_MARSH,
            LanguageStrings.DYNASTY_THEME_OCEAN,
            LanguageStrings.DYNASTY_THEME_RIVER,
            LanguageStrings.DYNASTY_THEME_PEAK,
            LanguageStrings.DYNASTY_THEME_VALLEY,
            LanguageStrings.DYNASTY_THEME_CAVE,
            LanguageStrings.DYNASTY_THEME_FOREST,
            LanguageStrings.DYNASTY_THEME_JUNGLE
    );

    public static final SpeciesDiet DIET_FUNGIVOROUS = new SpeciesDiet(1, LanguageStrings.DIET_FUNGIVOROUS,
        loadIcon("icons/diets/Fungivorous.png"));
    static { speciesDiets.add(DIET_FUNGIVOROUS); }
    public static final SpeciesDiet DIET_CARNIVOROUS = new SpeciesDiet(2, LanguageStrings.DIET_CARNIVOROUS,
        loadIcon("icons/diets/Carnivorous.png"));
    static { speciesDiets.add(DIET_CARNIVOROUS); }
    public static final SpeciesDiet DIET_OMNIVOROUS = new SpeciesDiet(3, LanguageStrings.DIET_OMNIVOROUS,
        loadIcon("icons/diets/Omnivorous.png"));
    static { speciesDiets.add(DIET_OMNIVOROUS); }

    // --- AntSpecies ---
    // palette(head, torso, abdomen, wingPrimary, wingSecondary, drone, droneWingPrimary, droneWingSecondary, honeypot)
    public static final AntSpecies SPECIES_OMNI = new AntSpecies(1, LanguageStrings.SPECIES_OMNI, LanguageStrings.SPECIES_OMNI_SCIENTIFIC,  "omni/", GameUnlocks.ASSIMILATION_OMNI, 
        Set.of(GameUnlocks.TYPE_EGG, GameUnlocks.TYPE_QUEEN, GameUnlocks.TYPE_WORKER, GameUnlocks.ROLE_FORAGER, 
            GameUnlocks.ROLE_FARMER, GameUnlocks.ROLE_NURSE, GameUnlocks.ROLE_LAYER, 
            GameUnlocks.STAT_SKELETON, GameUnlocks.STAT_ACID, GameUnlocks.STAT_LONGEVITY),
        Set.of(LanguageStrings.DYNASTY_THEME_PLAYER, LanguageStrings.DYNASTY_THEME_OMNI, LanguageStrings.DYNASTY_THEME_ANT,
                LanguageStrings.DYNASTY_THEME_IRON, LanguageStrings.DYNASTY_THEME_GOLD, LanguageStrings.DYNASTY_THEME_STONE,
                LanguageStrings.DYNASTY_THEME_BUG, LanguageStrings.DYNASTY_THEME_SILVER, LanguageStrings.DYNASTY_THEME_COPPER,
                LanguageStrings.DYNASTY_THEME_BRONZE, LanguageStrings.DYNASTY_THEME_STEEL),
        palette("751717", "751717", "751717", "eb8931", "a46422", "1b2632", "31a2f2", "005784", "eb8931"),
        BIOME_PLAINS,
        DIET_FUNGIVOROUS,
        loadIcon("icons/species/Omni.png"));
    static { species.add(SPECIES_OMNI); }
    
    public static final AntSpecies SPECIES_LEAFCUTTER = new AntSpecies(2, LanguageStrings.SPECIES_LEAFCUTTER, LanguageStrings.SPECIES_LEAFCUTTER_SCIENTIFIC, "leafcutter/", GameUnlocks.ASSIMILATION_LEAFCUTTER, 
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_FARMING, DIET_FUNGIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_LEAF, LanguageStrings.DYNASTY_THEME_PLANT, LanguageStrings.DYNASTY_THEME_SEED,
                LanguageStrings.DYNASTY_THEME_LEAFCUTTER, LanguageStrings.DYNASTY_THEME_WOOD, LanguageStrings.DYNASTY_THEME_VINE,
                LanguageStrings.DYNASTY_THEME_ROOT, LanguageStrings.DYNASTY_THEME_FOREST, LanguageStrings.DYNASTY_THEME_JUNGLE,
                LanguageStrings.DYNASTY_THEME_MUSHROOM),
        palette("be2633", "be2633", "be2633", "eb8931", "a46422", "676767", "31a2f2", "005784", "eb8931"),
        BIOME_JUNGLE,
        DIET_FUNGIVOROUS,
        loadIcon("icons/species/Leafcutter.png"));
    static { species.add(SPECIES_LEAFCUTTER); }
    
    public static final AntSpecies SPECIES_PHARAOH = new AntSpecies(3, LanguageStrings.SPECIES_PHARAOH, LanguageStrings.SPECIES_PHARAOH_SCIENTIFIC, "pharaoh/", GameUnlocks.ASSIMILATION_PHARAOH, 
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_MULTIQUEEN, DIET_FUNGIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_PHARAOH, LanguageStrings.DYNASTY_THEME_RUBY, LanguageStrings.DYNASTY_THEME_TOPAZ,
                LanguageStrings.DYNASTY_THEME_SAND, LanguageStrings.DYNASTY_THEME_DUST, LanguageStrings.DYNASTY_THEME_EMERALD,
                LanguageStrings.DYNASTY_THEME_SAPPHIRE, LanguageStrings.DYNASTY_THEME_GOLD, LanguageStrings.DYNASTY_THEME_SILVER,
                LanguageStrings.DYNASTY_THEME_SILK),
        palette("f7e26b", "f7e26b", "f7e26b", "a46422", "eb8931", "751717", "e06f8b", "be2633", "eb8931"),
        BIOME_URBAN,
        DIET_FUNGIVOROUS,
        loadIcon("icons/species/Pharaoh.png"));
    static { species.add(SPECIES_PHARAOH); }
    
    public static final AntSpecies SPECIES_MARAUDER = new AntSpecies(4, LanguageStrings.SPECIES_MARAUDER, LanguageStrings.SPECIES_MARAUDER_SCIENTIFIC, "marauder/", GameUnlocks.ASSIMILATION_MARAUDER, 
        defaultSpeciesUpgrades(GameUnlocks.TYPE_MAJOR, DIET_CARNIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_MARAUDER, LanguageStrings.DYNASTY_THEME_SCORPION, LanguageStrings.DYNASTY_THEME_COCKROACH,
                LanguageStrings.DYNASTY_THEME_MEAT, LanguageStrings.DYNASTY_THEME_FIRE, LanguageStrings.DYNASTY_THEME_FLAME,
                LanguageStrings.DYNASTY_THEME_STORM, LanguageStrings.DYNASTY_THEME_SHADOW, LanguageStrings.DYNASTY_THEME_NIGHT,
                LanguageStrings.DYNASTY_THEME_MARSH, LanguageStrings.DYNASTY_THEME_SWAMP),
        palette("eb8931", "eb8931", "eb8931", "f7e26b", "a46422", "676767", "9d9d9d", "434343", "f7e26b"),
        BIOME_PRAIRIE,
        DIET_CARNIVOROUS,
        loadIcon("icons/species/Marauder.png"));
    static { species.add(SPECIES_MARAUDER); }

    public static final AntSpecies SPECIES_TRAPJAW = new AntSpecies(5, LanguageStrings.SPECIES_TRAPJAW, LanguageStrings.SPECIES_TRAPJAW_SCIENTIFIC, "trapjaw/", GameUnlocks.ASSIMILATION_TRAPJAW,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_TRAPJAW, DIET_CARNIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_TRAPJAW, LanguageStrings.DYNASTY_THEME_TRAP, LanguageStrings.DYNASTY_THEME_JAW),
        palette("493c2b", "493c2b", "493c2b", "751717", "32100a", "a46422", "32100a", "751717", "eb8931"),
        BIOME_SWAMP,
        DIET_CARNIVOROUS,
        loadIcon("icons/species/Trapjaw.png"));
    static { species.add(SPECIES_TRAPJAW); }

    public static final AntSpecies SPECIES_HONEYPOT = new AntSpecies(6, LanguageStrings.SPECIES_HONEYPOT, LanguageStrings.SPECIES_HONEYPOT_SCIENTIFIC, "honeypot/", GameUnlocks.ASSIMILATION_HONEYPOT,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_HONEYPOT, DIET_FUNGIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_HONEYPOT, LanguageStrings.DYNASTY_THEME_HONEY, LanguageStrings.DYNASTY_THEME_BEE),
        palette("a46422", "a46422", "a46422", "32100a", "751717", "a46422", "f7e26b", "eb8931", "eb8931"),
        BIOME_SAVANNA,
        DIET_FUNGIVOROUS,
        loadIcon("icons/species/Honeypot.png"));
    static { species.add(SPECIES_HONEYPOT); }

    public static final AntSpecies SPECIES_TURTLE = new AntSpecies(7, LanguageStrings.SPECIES_TURTLE, LanguageStrings.SPECIES_TURTLE_SCIENTIFIC, "turtle/", GameUnlocks.ASSIMILATION_DOORHEAD,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_DOORHEAD, DIET_FUNGIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_TURTLE, LanguageStrings.DYNASTY_THEME_SHELL, LanguageStrings.DYNASTY_THEME_TORTOISE),
        palette("434343", "434343", "434343", "751717", "32100a", "32100a", "a3ce27", "676767", "eb8931"),
        BIOME_FOREST,
        DIET_FUNGIVOROUS,
        loadIcon("icons/species/Turtle.png"));
    static { species.add(SPECIES_TURTLE); }

    public static final AntSpecies SPECIES_CARPENTER = new AntSpecies(8, LanguageStrings.SPECIES_CARPENTER, LanguageStrings.SPECIES_CARPENTER_SCIENTIFIC, "carpenter/", GameUnlocks.ASSIMILATION_WOODBURROW,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_WOODBURROW, DIET_FUNGIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_CARPENTER, LanguageStrings.DYNASTY_THEME_WOOD, LanguageStrings.DYNASTY_THEME_TREE),
        palette("a3ce27", "a3ce27", "eb8931", "d24f14", "32100a", "32100a", "a46422", "d24f14", "eb8931"),
        BIOME_FOREST,
        DIET_FUNGIVOROUS,
        loadIcon("icons/species/Carpenter.png"));
    static { species.add(SPECIES_CARPENTER); }

    public static final AntSpecies SPECIES_WEAVER = new AntSpecies(9, LanguageStrings.SPECIES_WEAVER, LanguageStrings.SPECIES_WEAVER_SCIENTIFIC, "weaver/", GameUnlocks.ASSIMILATION_SILKWEAVE,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_SILKWEAVE, DIET_CARNIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_WEAVER, LanguageStrings.DYNASTY_THEME_SILK, LanguageStrings.DYNASTY_THEME_SPIDER),
        palette("493c2b", "493c2b", "be2633", "9427c4", "ae7ee5", "ae7ee5", "493c2b", "be2633", "be2633"),
        BIOME_MANGROVE,
        DIET_CARNIVOROUS,
        loadIcon("icons/species/Weaver.png"));
    static { species.add(SPECIES_WEAVER); }

    public static final AntSpecies SPECIES_FLOODPLAIN = new AntSpecies(10, LanguageStrings.SPECIES_FLOODPLAIN, LanguageStrings.SPECIES_FLOODPLAIN_SCIENTIFIC, "floodplain/", GameUnlocks.ASSIMILATION_RAFTING,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_RAFTING, DIET_FUNGIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_FLOODPLAIN, LanguageStrings.DYNASTY_THEME_RIVER, LanguageStrings.DYNASTY_THEME_WATER),
        palette("be2633", "d24f14", "be2633", "b2dcef", "005784", "005784", "32100a", "d24f14", "be2633"),
        BIOME_WETLANDS,
        DIET_FUNGIVOROUS,
        loadIcon("icons/species/Floodplain.png"));
    static { species.add(SPECIES_FLOODPLAIN); }

    public static final AntSpecies SPECIES_FIRE = new AntSpecies(11, LanguageStrings.SPECIES_FIRE, LanguageStrings.SPECIES_FIRE_SCIENTIFIC, "fire/", GameUnlocks.ASSIMILATION_FIREVENOM,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_FIREVENOM, DIET_CARNIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_FIRE, LanguageStrings.DYNASTY_THEME_FLAME, LanguageStrings.DYNASTY_THEME_BURN),
        palette("d24f14", "d24f14", "d24f14", "a3ce27", "eb8931", "f7e26b", "eb8931", "d24f14", "f7e26b"),
        BIOME_VOLCANIC,
        DIET_CARNIVOROUS,
        loadIcon("icons/species/Fire.png"));
    static { species.add(SPECIES_FIRE); }

    public static final AntSpecies SPECIES_JET = new AntSpecies(12, LanguageStrings.SPECIES_JET, LanguageStrings.SPECIES_JET_SCIENTIFIC, "jet/", GameUnlocks.ASSIMILATION_JUMPING,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_JUMPING, DIET_FUNGIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_JET, LanguageStrings.DYNASTY_THEME_TORNADO, LanguageStrings.DYNASTY_THEME_WIND),
        palette("0e141a", "0e141a", "0e141a", "32100a", "1b2632", "a46422", "0e141a", "44891a", "a46422"),
        BIOME_CLIFFS,
        DIET_FUNGIVOROUS,
        loadIcon("icons/species/Jet.png"));
    static { species.add(SPECIES_JET); }

    public static final AntSpecies SPECIES_BULLET = new AntSpecies(14, LanguageStrings.SPECIES_BULLET, LanguageStrings.SPECIES_BULLET_SCIENTIFIC, "bullet/", GameUnlocks.ASSIMILATION_STINGING,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_STINGING, DIET_CARNIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_BULLET, LanguageStrings.DYNASTY_THEME_STING, LanguageStrings.DYNASTY_THEME_PUNCH),
        palette("32100a", "32100a", "32100a", "be2633", "751717", "a3ce27", "9d9d9d", "676767", "eb8931"),
        BIOME_JUNGLE,
        DIET_CARNIVOROUS,
        loadIcon("icons/species/Bullet.png"));
    static { species.add(SPECIES_BULLET); }

    public static final AntSpecies SPECIES_ARMY = new AntSpecies(15, LanguageStrings.SPECIES_ARMY, LanguageStrings.SPECIES_ARMY_SCIENTIFIC, "army/", GameUnlocks.ASSIMILATION_SWARMING,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_SWARMING, DIET_CARNIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_ARMY, LanguageStrings.DYNASTY_THEME_SOLDIER, LanguageStrings.DYNASTY_THEME_WARRIOR),
        palette("d24f14", "eb8931", "eb8931", "eb8931", "31a2f2", "31a2f2", "d24f14", "f7e26b", "f7e26b"),
        BIOME_JUNGLE,
        DIET_CARNIVOROUS,
        loadIcon("icons/species/Army.png"));
    static { species.add(SPECIES_ARMY); }

    // Ghost palette: white body, grey wings; dark brown drone with white/dark wings
    public static final AntSpecies SPECIES_GHOST = new AntSpecies(16, LanguageStrings.SPECIES_GHOST, LanguageStrings.SPECIES_GHOST_SCIENTIFIC, "ghost/", GameUnlocks.ASSIMILATION_STEALTH,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_STEALTH, DIET_FUNGIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_GHOST, LanguageStrings.DYNASTY_THEME_SHADOW, LanguageStrings.DYNASTY_THEME_PHANTOM),
        palette("ffffff", "ffffff", "ffffff", "676767", "434343", "32100a", "ffffff", "0e141a", "ffffff"),
        BIOME_URBAN,
        DIET_FUNGIVOROUS,
        loadIcon("icons/species/Ghost.png"));
    static { species.add(SPECIES_GHOST); }

    public static final AntSpecies SPECIES_DRACULA = new AntSpecies(17, LanguageStrings.SPECIES_DRACULA, LanguageStrings.SPECIES_DRACULA_SCIENTIFIC, "dracula/", GameUnlocks.ASSIMILATION_FASTBITE,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_FASTBITE, DIET_CARNIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_DRACULA, LanguageStrings.DYNASTY_THEME_VAMPIRE, LanguageStrings.DYNASTY_THEME_BLOOD),
        palette("751717", "a46422", "a46422", "b2dcef", "31a2f2", "d24f14", "b2dcef", "31a2f2", "eb8931"),
        BIOME_JUNGLE,
        DIET_CARNIVOROUS,
        loadIcon("icons/species/Dracula.png"));
    static { species.add(SPECIES_DRACULA); }

    public static final AntSpecies SPECIES_SILVER = new AntSpecies(18, LanguageStrings.SPECIES_SILVER, LanguageStrings.SPECIES_SILVER_SCIENTIFIC, "silver/", GameUnlocks.ASSIMILATION_HEATRESIST,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_HEATRESIST, DIET_FUNGIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_SILVER, LanguageStrings.DYNASTY_THEME_METAL, LanguageStrings.DYNASTY_THEME_GOLD),
        palette("9d9d9d", "9d9d9d", "9d9d9d", "b2dcef", "ae7ee5", "44891a", "751717", "ae7ee5", "44891a"),
        BIOME_DESERT,
        DIET_FUNGIVOROUS,
        loadIcon("icons/species/Silver.png"));
    static { species.add(SPECIES_SILVER); }

    public static final AntSpecies SPECIES_MARICOPA = new AntSpecies(19, LanguageStrings.SPECIES_MARICOPA, LanguageStrings.SPECIES_MARICOPA_SCIENTIFIC, "maricopa/", GameUnlocks.ASSIMILATION_DEADLYVENOM,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_DEADLYVENOM, DIET_CARNIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_MARICOPA, LanguageStrings.DYNASTY_THEME_VENOM, LanguageStrings.DYNASTY_THEME_POISON),
        palette("e06f8b", "e06f8b", "e06f8b", "d24f14", "be2633", "9427c4", "be2633", "751717", "f7e26b"),
        BIOME_DESERT,
        DIET_CARNIVOROUS,
        loadIcon("icons/species/Maricopa.png"));
    static { species.add(SPECIES_MARICOPA); }

    public static final AntSpecies SPECIES_EXPLODING = new AntSpecies(20, LanguageStrings.SPECIES_EXPLODING, LanguageStrings.SPECIES_EXPLODING_SCIENTIFIC, "exploding/", GameUnlocks.ASSIMILATION_SELFDESTRUCT,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_SELFDESTRUCT, DIET_FUNGIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_EXPLODING, LanguageStrings.DYNASTY_THEME_BOMB, LanguageStrings.DYNASTY_THEME_EXPLOSION),
        palette("be2633", "be2633", "434343", "d24f14", "eb8931", "be2633", "005784", "31a2f2", "eb8931"),
        BIOME_MANGROVE,
        DIET_FUNGIVOROUS,
        loadIcon("icons/species/Exploding.png"));
    static { species.add(SPECIES_EXPLODING); }

    public static final AntSpecies SPECIES_BULLDOG = new AntSpecies(21, LanguageStrings.SPECIES_BULLDOG, LanguageStrings.SPECIES_BULLDOG_SCIENTIFIC, "bulldog/", GameUnlocks.ASSIMILATION_FARSIGHT,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_FARSIGHT, DIET_CARNIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_BULLDOG, LanguageStrings.DYNASTY_THEME_DOG, LanguageStrings.DYNASTY_THEME_HOUND),
        palette("d24f14", "d24f14", "32100a", "be2633", "751717", "1b2632", "9427c4", "be2633", "eb8931"),
        BIOME_BEACH,
        DIET_CARNIVOROUS,
        loadIcon("icons/species/Bulldog.png"));
    static { species.add(SPECIES_BULLDOG); }

    public static final AntSpecies SPECIES_SHININGBLACK = new AntSpecies(22, LanguageStrings.SPECIES_SHININGBLACK, LanguageStrings.SPECIES_SHININGBLACK_SCIENTIFIC, "shiningblack/", GameUnlocks.ASSIMILATION_HIVEBUILD,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_HIVEBUILD, DIET_FUNGIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_SHINING, LanguageStrings.DYNASTY_THEME_BLACK, LanguageStrings.DYNASTY_THEME_DARK),
        palette("0e141a", "0e141a", "434343", "0e141a", "434343", "ffffff", "0e141a", "676767", "434343"),
        BIOME_TAIGA,
        DIET_FUNGIVOROUS,
        loadIcon("icons/species/ShiningBlack.png"));
    static { species.add(SPECIES_SHININGBLACK); }

    public static final AntSpecies SPECIES_DESERT = new AntSpecies(23, LanguageStrings.SPECIES_DESERT, LanguageStrings.SPECIES_DESERT_SCIENTIFIC, "desert/", GameUnlocks.ASSIMILATION_LOCSENSE,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_LOCSENSE, DIET_FUNGIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_DESERT, LanguageStrings.DYNASTY_THEME_SAND, LanguageStrings.DYNASTY_THEME_DIRT),
        palette("be2633", "751717", "751717", "f7e26b", "eb8931", "f7e26b", "a46422", "493c2b", "a46422"),
        BIOME_DESERT,
        DIET_FUNGIVOROUS,
        loadIcon("icons/species/Desert.png"));
    static { species.add(SPECIES_DESERT); }

    public static final AntSpecies SPECIES_GREEN = new AntSpecies(24, LanguageStrings.SPECIES_GREEN, LanguageStrings.SPECIES_GREEN_SCIENTIFIC, "green/", GameUnlocks.ASSIMILATION_ACIDSPIT,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_ACIDSPIT, DIET_CARNIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_GREEN, LanguageStrings.DYNASTY_THEME_ACID, LanguageStrings.DYNASTY_THEME_EMERALD),
        palette("a3ce27", "a3ce27", "a3ce27", "31a2f2", "005784", "d24f14", "751717", "32100a", "eb8931"),
        BIOME_FOREST,
        DIET_CARNIVOROUS,
        loadIcon("icons/species/Green.png"));
    static { species.add(SPECIES_GREEN); }

    public static final AntSpecies SPECIES_MATABELE = new AntSpecies(25, LanguageStrings.SPECIES_MATABELE, LanguageStrings.SPECIES_MATABELE_SCIENTIFIC, "matabele/", GameUnlocks.ASSIMILATION_MEDIC,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_MEDIC, DIET_CARNIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_MATABELE, LanguageStrings.DYNASTY_THEME_MEDIC, LanguageStrings.DYNASTY_THEME_SAVANNA),
        palette("1b2632", "1b2632", "1b2632", "ffffff", "be2633", "be2633", "ffffff", "1b2632", "eb8931"),
        BIOME_SAVANNA,
        DIET_CARNIVOROUS,
        loadIcon("icons/species/Matabele.png"));
    static { species.add(SPECIES_MATABELE); }

    public static final AntSpecies SPECIES_ACACIA = new AntSpecies(26, LanguageStrings.SPECIES_ACACIA, LanguageStrings.SPECIES_ACACIA_SCIENTIFIC, "acacia/", GameUnlocks.ASSIMILATION_SYMBIOSIS,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_SYMBIOSIS, DIET_FUNGIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_ACACIA, LanguageStrings.DYNASTY_THEME_THORN, LanguageStrings.DYNASTY_THEME_NECTAR),
        palette("44891a", "44891a", "44891a", "f7e26b", "eb8931", "a46422", "f7e26b", "44891a", "eb8931"),
        BIOME_SAVANNA,
        DIET_FUNGIVOROUS,
        loadIcon("icons/species/Acacia.png"));
    static { species.add(SPECIES_ACACIA); }

    public static final AntSpecies SPECIES_SIBERIAN = new AntSpecies(27, LanguageStrings.SPECIES_SIBERIAN, LanguageStrings.SPECIES_SIBERIAN_SCIENTIFIC, "siberian/", GameUnlocks.ASSIMILATION_COLDRESIST,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_COLDRESIST, DIET_FUNGIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_SIBERIAN, LanguageStrings.DYNASTY_THEME_FROST, LanguageStrings.DYNASTY_THEME_TUNDRA),
        palette("b2dcef", "b2dcef", "b2dcef", "005784", "1b2632", "1b2632", "b2dcef", "005784", "eb8931"),
        BIOME_TUNDRA,
        DIET_FUNGIVOROUS,
        loadIcon("icons/species/Siberian.png"));
    static { species.add(SPECIES_SIBERIAN); }

    public static final AntSpecies SPECIES_HARVESTER = new AntSpecies(28, LanguageStrings.SPECIES_HARVESTER, LanguageStrings.SPECIES_HARVESTER_SCIENTIFIC, "harvester/", GameUnlocks.ASSIMILATION_GRANARY,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_GRANARY, DIET_FUNGIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_HARVESTER, LanguageStrings.DYNASTY_THEME_GRAIN, LanguageStrings.DYNASTY_THEME_GRANARY),
        palette("be2633", "0e141a", "0e141a", "f7e26b", "eb8931", "a46422", "f7e26b", "be2633", "eb8931"),
        BIOME_MOUNTAIN,
        DIET_FUNGIVOROUS,
        loadIcon("icons/species/Harvester.png"));
    static { species.add(SPECIES_HARVESTER); }

    public static final AntSpecies SPECIES_ARGENTINE = new AntSpecies(29, LanguageStrings.SPECIES_ARGENTINE, LanguageStrings.SPECIES_ARGENTINE_SCIENTIFIC, "argentine/", GameUnlocks.ASSIMILATION_SUPERCOLONY,
        defaultSpeciesUpgrades(GameUnlocks.ASSIMILATED_SUPERCOLONY, DIET_FUNGIVOROUS),
        Set.of(LanguageStrings.DYNASTY_THEME_ARGENTINE, LanguageStrings.DYNASTY_THEME_SUPERCOLONY, LanguageStrings.DYNASTY_THEME_PAMPA),
        palette("31a2f2", "31a2f2", "31a2f2", "ffffff", "f7e26b", "005784", "ffffff", "f7e26b", "eb8931"),
        BIOME_PLAINS,
        DIET_FUNGIVOROUS,
        loadIcon("icons/species/Argentine.png"));
    static { species.add(SPECIES_ARGENTINE); }

    // --- Trade Methods ---
    public static final TradeMethod METHOD_LAND = new TradeMethod(1, LanguageStrings.METHOD_LAND, 1.0f, 1.0f, 0.35f,
        loadIcon("icons/convoy/LandConvoy.png"));
    static { tradeMethods.add(METHOD_LAND); }
    public static final TradeMethod METHOD_AIR = new TradeMethod(2, LanguageStrings.METHOD_AIR, 5.0f, 0.5f, 0.25f,
        loadIcon("icons/convoy/SkyConvoy.png"));
    static { tradeMethods.add(METHOD_AIR); }
    public static final TradeMethod METHOD_SEA = new TradeMethod(3, LanguageStrings.METHOD_SEA, 3.0f, 5.0f, 0.15f,
        loadIcon("icons/convoy/SeaConvoy.png"));
    static { tradeMethods.add(METHOD_SEA); }
    public static final TradeMethod METHOD_TUNNEL = new TradeMethod(4, LanguageStrings.METHOD_TUNNEL, 2.0f, 2.0f, 0.05f,
        loadIcon("icons/convoy/TunnelConvoy.png"));
    static { tradeMethods.add(METHOD_TUNNEL); }

    // --- War stage phases / standing ---
    public static final WarStagePhase WAR_STAGE_ACTIVE_CLASH = new WarStagePhase(
            1, LanguageStrings.BATTLE_PHASE_CLASH, "ACTIVE_CLASH", loadIcon("icons/war/BorderClash.png"));
    static { warStagePhases.add(WAR_STAGE_ACTIVE_CLASH); }
    public static final WarStagePhase WAR_STAGE_RESERVE_ASSAULT = new WarStagePhase(
            2, LanguageStrings.BATTLE_PHASE_RESERVE, "RESERVE_ASSAULT", loadIcon("icons/war/ColonySiege.png"));
    static { warStagePhases.add(WAR_STAGE_RESERVE_ASSAULT); }
    public static final WarStagePhase WAR_STAGE_REDEPLOYING = new WarStagePhase(
            3, LanguageStrings.BATTLE_PHASE_REDEPLOY, "REDEPLOYING", loadIcon("icons/war/Redeployment.png"));
    static { warStagePhases.add(WAR_STAGE_REDEPLOYING); }

    public static final WarStanding WAR_STANDING_WINNING = new WarStanding(
            1, LanguageStrings.WAR_STANDING_WINNING, loadIcon("icons/war/Winning.png"));
    static { warStandings.add(WAR_STANDING_WINNING); }
    public static final WarStanding WAR_STANDING_LOSING = new WarStanding(
            2, LanguageStrings.WAR_STANDING_LOSING, loadIcon("icons/war/Losing.png"));
    static { warStandings.add(WAR_STANDING_LOSING); }
    public static final WarStanding WAR_STANDING_EVEN = new WarStanding(
            3, LanguageStrings.WAR_STANDING_EVEN, loadIcon("icons/war/Even.png"));
    static { warStandings.add(WAR_STANDING_EVEN); }

    // --- Battle lines ---
    public static final BattleLine BATTLE_LINE_INFANTRY = new BattleLine(
            1, LanguageStrings.BATTLE_LINE_INFANTRY, 100f,
            Set.of(ROLE_MILITIA, ROLE_WARRIOR, ROLE_DEFENDER, ROLE_BRUTE, ROLE_SIEGE, ROLE_BOMBER, ROLE_CAPTAIN),
            loadIcon("icons/battleLines/Infantry.png"));
    static { battleLines.add(BATTLE_LINE_INFANTRY); }
    public static final BattleLine BATTLE_LINE_ARTILLERY = new BattleLine(
            2, LanguageStrings.BATTLE_LINE_ARTILLERY, 50f,
            Set.of(ROLE_ARTILLERY, ROLE_POTTER, ROLE_COMMANDER),
            loadIcon("icons/battleLines/Artillery.png"));
    static { battleLines.add(BATTLE_LINE_ARTILLERY); }
    public static final BattleLine BATTLE_LINE_AIR_SUPPORT = new BattleLine(
            3, LanguageStrings.BATTLE_LINE_AIR_SUPPORT, 100f,
            Set.of(ROLE_AIR_SUPPORT, ROLE_AIR_BOMBER), loadIcon("icons/battleLines/AirSupport.png"));
    static { battleLines.add(BATTLE_LINE_AIR_SUPPORT); }

    static {
        SKILL_BASIC_BITE.setBattleLine(BATTLE_LINE_INFANTRY);
        SKILL_POWERFUL_BITE.setBattleLine(BATTLE_LINE_INFANTRY);
        SKILL_SHEARING_BITE.setBattleLine(BATTLE_LINE_INFANTRY);
        SKILL_STINGING.setBattleLine(BATTLE_LINE_INFANTRY);
        SKILL_SHIELDING.setBattleLine(BATTLE_LINE_INFANTRY);
        SKILL_BOOST_REGEN.setBattleLine(BATTLE_LINE_ARTILLERY);
        SKILL_ACID_SPITTING.setBattleLine(BATTLE_LINE_INFANTRY);
        SKILL_ACID_ARTILLERY.setBattleLine(BATTLE_LINE_ARTILLERY);
        SKILL_SELFDESTRUCT.setBattleLine(BATTLE_LINE_INFANTRY);
        SKILL_ACIDIC_SELFDESTRUCT.setBattleLine(BATTLE_LINE_INFANTRY);
        SKILL_ARTILLERY_LEADER.setBattleLine(BATTLE_LINE_ARTILLERY);
        SKILL_INFANTRY_LEADER.setBattleLine(BATTLE_LINE_INFANTRY);
        SKILL_CLOSE_ANT_SUPPORT.setBattleLine(BATTLE_LINE_AIR_SUPPORT);
        SKILL_AIR_BOMBING.setBattleLine(BATTLE_LINE_AIR_SUPPORT);
        SKILL_COCKROACH_BITE.setBattleLine(BATTLE_LINE_INFANTRY);
        SKILL_COCKROACH_SPIN.setBattleLine(BATTLE_LINE_INFANTRY);
        SKILL_SELFDESTRUCT.setSacrificesSelf(true);
        SKILL_ACIDIC_SELFDESTRUCT.setSacrificesSelf(true);
        SKILL_AIR_BOMBING.setSacrificesSelf(true);
        SKILL_ACIDIC_SELFDESTRUCT.setReplacesSkill(SKILL_SELFDESTRUCT);
    }

    // --- Getters ---
    public static List<Biome> getBiomes() { return Collections.unmodifiableList(biomes); }
    public static ImageIcon getBiomeTile(Biome biome) {
        if (biome == null) return BIOME_PLAINS.getTile();
        ImageIcon tile = biome.getTile();
        return tile != null ? tile : BIOME_PLAINS.getTile();
    }

    public static List<Biome> getStartingBiomes() {
        List<Biome> list = new ArrayList<>();
        for (Biome b : biomes) {
            if (b.canStart()) {
                list.add(b);
            }
        }
        return Collections.unmodifiableList(list);
    }

    public static Biome getBiomeById(int id) {
        for (Biome b : biomes) {
            if (b.getId() == id) {
                return b;
            }
        }
        return null;
    }

    public static List<ResourceType> getResources() { return Collections.unmodifiableList(resources); }

    public static ResourceType getResourceById(int id) {
        for (ResourceType r : resources) {
            if (r.getId() == id) {
                return r;
            }
        }
        return null;
    }

    public static List<TimeOfDay> getTimesOfDay() { return Collections.unmodifiableList(timesOfDay); }  

    public static TimeOfDay getTimeOfDayForHour(int hour) {
        int h = ((hour % 24) + 24) % 24;
        if (h >= 5 && h < 7) {
            return TIME_DAWN;
        } else if (h >= 7 && h < 18) {
            return TIME_DAY;
        } else if (h >= 18 && h < 20) {
            return TIME_DUSK;
        } else {
            return TIME_NIGHT;
        }
    }

    public static List<MoonPhase> getMoonPhases() { return Collections.unmodifiableList(moonPhases); }

    public static List<Season> getSeasons() { return Collections.unmodifiableList(seasons); }

    public static List<Weather> getWeathers() { return Collections.unmodifiableList(weathers); }

    public static List<AntStatus> getAntStatuses() { return Collections.unmodifiableList(antStatuses); }

    public static List<MoveStatus> getMoveStatuses() { return Collections.unmodifiableList(moveStatuses); }

    public static List<Skill> getSkills() { return Collections.unmodifiableList(skills); }

    public static Skill getSkillById(int id) {
        for (Skill skill : skills) {
            if (skill.getId() == id) {
                return skill;
            }
        }
        return null;
    }

    public static List<WarStagePhase> getWarStagePhases() { return Collections.unmodifiableList(warStagePhases); }

    public static WarStagePhase getWarStagePhaseByPersistenceKey(String key) {
        if (key == null || key.isEmpty()) {
            return WAR_STAGE_ACTIVE_CLASH;
        }
        for (WarStagePhase phase : warStagePhases) {
            if (phase.getPersistenceKey().equals(key) || phase.getNameKey().equals(key)) {
                return phase;
            }
        }
        return WAR_STAGE_ACTIVE_CLASH;
    }

    public static List<WarStanding> getWarStandings() { return Collections.unmodifiableList(warStandings); }

    public static List<BattleLine> getBattleLines() { return Collections.unmodifiableList(battleLines); }

    public static BattleLine getBattleLineById(int id) {
        for (BattleLine line : battleLines) {
            if (line.getId() == id) {
                return line;
            }
        }
        return null;
    }

    public static BattleLine getBattleLineForRole(AntRole role) {
        if (role == null) {
            return null;
        }
        for (BattleLine line : battleLines) {
            if (line.allowsRole(role)) {
                return line;
            }
        }
        return null;
    }

    public static boolean isAdultClass(AntClass type) {
        return type == CLASS_WORKER
                || type == CLASS_SOLDIER
                || type == CLASS_MAJOR
                || type == CLASS_DRONE
                || type == CLASS_PRINCESS
                || type == CLASS_QUEEN;
    }

    public static List<AntClass> getAntClasses() { return Collections.unmodifiableList(antClasses); }

    public static AntClass getAntClassById(int id) {
        for (AntClass c : antClasses) {
            if (c.getId() == id) {
                return c;
            }
        }
        return null;
    }

    public static List<AntMod> getAntMods() { return Collections.unmodifiableList(antMods); }

    public static AntMod getAntModById(int id) {
        for (AntMod mod : antMods) {
            if (mod.getId() == id) {
                return mod;
            }
        }
        return null;
    }

    public static List<AntModSlot> getConfigurableModSlots() {
        return List.of(AntModSlot.HEAD, AntModSlot.TORSO, AntModSlot.ABDOMEN);
    }

    public static AntMod getAntModBySlotAndDigit(AntModSlot slot, int digit) {
        for (AntMod mod : antMods) {
            if (mod.getSlot() == slot && mod.getDigit() == digit) {
                return mod;
            }
        }
        return getDefaultModForSlot(slot);
    }

    public static AntMod getDefaultModForSlot(AntModSlot slot) {
        return switch (slot) {
            case HEAD -> MOD_HEAD_NONE;
            case TORSO -> MOD_TORSO_NONE;
            case ABDOMEN -> MOD_ABDOMEN_NONE;
            case OTHER -> MOD_OTHER_NONE;
        };
    }

    public static List<AntMod> getModsForSlot(AntModSlot slot) {
        List<AntMod> result = new ArrayList<>();
        for (AntMod mod : antMods) {
            if (mod.getSlot() == slot) {
                result.add(mod);
            }
        }
        return Collections.unmodifiableList(result);
    }

    public static List<AntRole> getAntRoles() { return Collections.unmodifiableList(antRoles); }

    public static AntRole getAntRoleById(int id) {
        for (AntRole r : antRoles) {
            if (r.getId() == id) {
                return r;
            }
        }
        return null;
    }

    public static AntRole getAntRoleByPersistenceKey(String key) {
        if (key == null) {
            return null;
        }
        for (AntRole role : antRoles) {
            if (String.valueOf(role.getId()).equals(key) || role.getNameKey().equals(key)) {
                return role;
            }
        }
        return null;
    }

    public static List<Rank> getColonyRanks() { return Collections.unmodifiableList(colonyRanks); }
    public static List<Tier> getTiers() { return Collections.unmodifiableList(tiers); }

    public static Tier getTierForRank(Rank rank) {
        if (rank == null) {
            return null;
        }
        for (Tier tier : tiers) {
            if (tier.getRankRequirement() == rank) {
                return tier;
            }
        }
        return null;
    }

    public static Tier getHighestUnlockedTier(Rank rank) {
        if (rank == null) {
            return null;
        }
        Tier highest = null;
        for (Tier tier : tiers) {
            Rank requirement = tier.getRankRequirement();
            if (requirement != null && rank.getId() >= requirement.getId()) {
                highest = tier;
            }
        }
        return highest;
    }

    public static long getTierMaximumRpExclusive(Tier tier) {
        if (tier == null) {
            return Long.MAX_VALUE;
        }
        int index = tiers.indexOf(tier);
        if (index < 0 || index >= tiers.size() - 1) {
            return Long.MAX_VALUE;
        }
        return tiers.get(index + 1).getMinimumRp();
    }

    public static Rank getColonyRankByKey(String key) {
        if (key == null || key.isEmpty()) {
            return RANK_ANT;
        }
        for (Rank rank : colonyRanks) {
            if (rank.getNameKey().equals(key)) {
                return rank;
            }
        }
        return RANK_ANT;
    }

    public static List<DynastyTitle> getDynastyTitles() { return Collections.unmodifiableList(dynastyTitles); }
    public static List<CityTitle> getCityTitles() { return Collections.unmodifiableList(cityTitles); }

    public static List<CityTitle> getCapitalCityTitles() {
        List<CityTitle> capitals = new ArrayList<>();
        for (CityTitle title : cityTitles) {
            if (title.isCapital()) {
                capitals.add(title);
            }
        }
        return Collections.unmodifiableList(capitals);
    }

    public static List<CityTitle> getSatelliteCityTitles() {
        List<CityTitle> satellites = new ArrayList<>();
        for (CityTitle title : cityTitles) {
            if (title.isSatellite()) {
                satellites.add(title);
            }
        }
        return Collections.unmodifiableList(satellites);
    }

    public static List<String> getGenericDynastyThemeKeys() {
        return genericDynastyThemeKeys;
    }

    public static List<String> getAllDynastyThemeKeys() {
        LinkedHashSet<String> keys = new LinkedHashSet<>(genericDynastyThemeKeys);
        for (AntSpecies s : species) {
            keys.addAll(s.getPreferredNameKeys());
        }
        return List.copyOf(keys);
    }

    public static DynastyTitle getDynastyTitleByKey(String key) {
        DynastyTitle title = findDynastyTitleByKey(dynastyTitles, key);
        return title != null ? title : DYNASTY_TITLE_DYNASTY;
    }

    public static DynastyTitle getDynastyTitleById(int id) {
        for (DynastyTitle title : dynastyTitles) {
            if (title.getId() == id) {
                return title;
            }
        }
        return DYNASTY_TITLE_DYNASTY;
    }

    public static CityTitle getCityTitleByKey(String key) {
        CityTitle title = findCityTitleByKey(key);
        return title != null ? title : CITY_TITLE_CITY;
    }

    public static CityTitle getCityTitleById(int id) {
        for (CityTitle title : cityTitles) {
            if (title.getId() == id) {
                return title;
            }
        }
        return CITY_TITLE_PRIME;
    }

    private static DynastyTitle findDynastyTitleByKey(List<DynastyTitle> titles, String key) {
        if (key == null) {
            return null;
        }
        for (DynastyTitle title : titles) {
            if (title.getNameKey().equals(key)) {
                return title;
            }
        }
        return null;
    }

    private static CityTitle findCityTitleByKey(String key) {
        if (key == null) {
            return null;
        }
        for (CityTitle title : cityTitles) {
            if (title.getNameKey().equals(key)) {
                return title;
            }
        }
        return null;
    }

    public static List<GameSpeed> getGameSpeeds() { return Collections.unmodifiableList(gameSpeeds); }

    public static GameSpeed getGameSpeedById(int id) {
        for (GameSpeed speed : gameSpeeds) {
            if (speed.getId() == id) {
                return speed;
            }
        }
        return null;
    }

    public static DiplomaticReputation getDiplomaticReputationLevel(int score) {
        score = GameNumbers.clampDiplomaticReputation(score);
        DiplomaticReputation level = REPUTATION_AGGRESSIVE;
        for (DiplomaticReputation candidate : diplomaticReputations) {
            if (score >= candidate.getMinScore()) {
                level = candidate;
            }
        }
        return level;
    }

    public static boolean allowsDiplomatMissionToDynasty(int effectiveReputation) {
        return getDiplomaticReputationLevel(effectiveReputation) != REPUTATION_AGGRESSIVE;
    }

    public static DiplomaticReputation getDiplomaticReputationById(int id) {
        for (DiplomaticReputation level : diplomaticReputations) {
            if (level.getId() == id) {
                return level;
            }
        }
        return null;
    }

    public static List<DiplomaticReputation> getDiplomaticReputations() {
        return Collections.unmodifiableList(diplomaticReputations);
    }

    public static DiplomaticReputationModifier getDiplomaticReputationModifierById(int id) {
        for (DiplomaticReputationModifier modifier : diplomaticReputationModifiers) {
            if (modifier.getId() == id) {
                return modifier;
            }
        }
        return null;
    }

    public static DiplomaticReputationModifier getDiplomaticReputationModifierByKey(String key) {
        if (key == null) {
            return null;
        }
        for (DiplomaticReputationModifier modifier : diplomaticReputationModifiers) {
            if (modifier.getNameKey().equals(key)) {
                return modifier;
            }
        }
        return null;
    }

    public static List<DiplomaticReputationModifier> getDiplomaticReputationModifiers() {
        return Collections.unmodifiableList(diplomaticReputationModifiers);
    }

    public static GeneticIntegrityModifier getGeneticIntegrityModifierForDiplomaticKey(String diplomaticModifierKey) {
        if (diplomaticModifierKey == null) {
            return null;
        }
        for (GeneticIntegrityModifier modifier : geneticIntegrityModifiers) {
            if (diplomaticModifierKey.equals(modifier.getLinkedDiplomaticModifierKey())) {
                return modifier;
            }
        }
        return null;
    }

    public static List<GeneticIntegrityModifier> getGeneticIntegrityModifiers() {
        return Collections.unmodifiableList(geneticIntegrityModifiers);
    }

    public static ColonyLoyaltyModifier getColonyLoyaltyModifierById(int id) {
        for (ColonyLoyaltyModifier modifier : colonyLoyaltyModifiers) {
            if (modifier.getId() == id) {
                return modifier;
            }
        }
        return null;
    }

    public static ColonyLoyaltyModifier getColonyLoyaltyModifierByKey(String key) {
        if (key == null) {
            return null;
        }
        for (ColonyLoyaltyModifier modifier : colonyLoyaltyModifiers) {
            if (modifier.getNameKey().equals(key)) {
                return modifier;
            }
        }
        return null;
    }

    public static List<ColonyLoyaltyModifier> getColonyLoyaltyModifiers() {
        return Collections.unmodifiableList(colonyLoyaltyModifiers);
    }

    public static ColonyLoyalty getColonyLoyaltyLevel(int score) {
        score = GameNumbers.clampColonyLoyalty(score);
        ColonyLoyalty level = LOYALTY_REBELLIOUS;
        for (ColonyLoyalty candidate : colonyLoyalties) {
            if (score >= candidate.getMinScore()) {
                level = candidate;
            }
        }
        return level;
    }

    public static boolean allowsDiplomatMissionToColony(int effectiveLoyalty) {
        return getColonyLoyaltyLevel(effectiveLoyalty) != LOYALTY_REBELLIOUS;
    }

    public static ColonyLoyalty getColonyLoyaltyById(int id) {
        for (ColonyLoyalty level : colonyLoyalties) {
            if (level.getId() == id) {
                return level;
            }
        }
        return null;
    }

    public static List<ColonyLoyalty> getColonyLoyalties() {
        return Collections.unmodifiableList(colonyLoyalties);
    }

    public static List<AntSpecies> getSpecies() { return Collections.unmodifiableList(species); }

    public static List<SpeciesDiet> getSpeciesDiets() { return Collections.unmodifiableList(speciesDiets); }

    public static List<SpeciesDiet> getStartingSpeciesDiets() {
        return List.of(DIET_FUNGIVOROUS, DIET_CARNIVOROUS);
    }

    public static SpeciesDiet getSpeciesDietById(int id) {
        for (SpeciesDiet diet : speciesDiets) {
            if (diet.getId() == id) {
                return diet;
            }
        }
        return null;
    }

    public static AntSpecies getSpeciesById(int id) {
        for (AntSpecies s : species) {
            if (s.getId() == id) {
                return s;
            }
        }
        return null;
    }

    public static List<AntSpecies> getNonOmniSpecies() {
        List<AntSpecies> result = new ArrayList<>();
        for (AntSpecies s : species) {
            if (s.getId() != SPECIES_OMNI.getId()) {
                result.add(s);
            }
        }
        return Collections.unmodifiableList(result);
    }

    public static List<AntSpecies> getWorldSpawnableNpcSpecies() {
        return getNonOmniSpecies();
    }

    public static List<TradeMethod> getTradeMethods() { return Collections.unmodifiableList(tradeMethods); }

    public static TradeMethod getTradeMethodById(int id) {
        for (TradeMethod m : tradeMethods) {
            if (m.getId() == id) {
                return m;
            }
        }
        return null;
    }

    public static List<Humidity> getHumidity() { return Collections.unmodifiableList(humidity); }

    public static List<Temperature> getTemperature() { return Collections.unmodifiableList(temperature); }

    public static List<Species> getCritterSpecies() { return Collections.unmodifiableList(critterSpecies); }

    public static Species getCritterSpeciesById(int id) {
        for (Species species : critterSpecies) {
            if (species.getId() == id) {
                return species;
            }
        }
        return null;
    }

    public static List<Species> getCritterSpeciesByBugRole(BugRole role) {
        if (role == null) {
            return List.of();
        }
        List<Species> matched = new ArrayList<>();
        for (Species species : critterSpecies) {
            if (species.hasBugRole(role)) {
                matched.add(species);
            }
        }
        return Collections.unmodifiableList(matched);
    }

    public static List<Species> getCombatCritterSpecies() {
        List<Species> matched = new ArrayList<>();
        for (Species species : critterSpecies) {
            if (species.hasBugRole(BugRole.HUNT) || species.hasBugRole(BugRole.INVASION)) {
                matched.add(species);
            }
        }
        return Collections.unmodifiableList(matched);
    }

    public static boolean isHuntBiome(Biome biome) {
        if (biome == null) {
            return false;
        }
        return biome == BIOME_PLAINS
                || biome == BIOME_FOREST
                || biome == BIOME_JUNGLE
                || biome == BIOME_SWAMP
                || biome == BIOME_URBAN
                || biome == BIOME_TAIGA
                || biome == BIOME_BEACH
                || biome == BIOME_CLIFFS
                || biome == BIOME_WETLANDS
                || biome == BIOME_MANGROVE
                || biome == BIOME_PRAIRIE
                || biome == BIOME_SAVANNA;
    }

    public static List<Species> getHuntSpeciesForBiome(Biome biome) {
        if (!isHuntBiome(biome)) {
            return List.of();
        }
        return getCritterSpeciesByBugRole(BugRole.HUNT);
    }

    public static List<Species> getActiveHuntSpeciesForBiome(Biome biome) {
        return getHuntSpeciesForBiome(biome);
    }

    public static List<CritterClass> getCritterClasses() { return Collections.unmodifiableList(critterClasses); }

    public static List<DisasterType> getDisasterTypes() { return Collections.unmodifiableList(disasterTypes); }

    public static DisasterType getDisasterTypeById(int id) {
        if (id <= 0) {
            return null;
        }
        for (DisasterType d : disasterTypes) {
            if (d.getId() == id) {
                return d;
            }
        }
        return null;
    }

    public static List<ImageIcon> getMisc() { return Collections.unmodifiableList(misc); }

    public record WorldSizePreset(int height, String labelKey) {
        public int width() {
            return GameNumbers.worldWidthForHeight(height);
        }

        public String getLabel() {
            return LanguageStrings.get(labelKey);
        }
    }

    private static final List<WorldSizePreset> WORLD_SIZE_PRESETS = List.of(
            new WorldSizePreset(GameNumbers.WORLD_HEIGHT_TINY, LanguageStrings.WORLD_BUILDER_PRESET_TINY),
            new WorldSizePreset(GameNumbers.WORLD_HEIGHT_SMALL, LanguageStrings.WORLD_BUILDER_PRESET_SMALL),
            new WorldSizePreset(GameNumbers.WORLD_HEIGHT_MEDIUM, LanguageStrings.WORLD_BUILDER_PRESET_MEDIUM),
            new WorldSizePreset(GameNumbers.WORLD_HEIGHT_LARGE, LanguageStrings.WORLD_BUILDER_PRESET_LARGE),
            new WorldSizePreset(GameNumbers.WORLD_HEIGHT_HUGE, LanguageStrings.WORLD_BUILDER_PRESET_HUGE));

    public static List<WorldSizePreset> getWorldSizePresets() {
        return WORLD_SIZE_PRESETS;
    }

    public static WorldSizePreset getDefaultWorldSizePreset() {
        return WORLD_SIZE_PRESETS.get(3);
    }
}
