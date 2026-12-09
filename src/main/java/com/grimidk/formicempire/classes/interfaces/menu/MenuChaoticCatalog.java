package com.grimidk.formicempire.classes.interfaces.menu;

import com.grimidk.formicempire.classes.constants.critter.BugRole;
import com.grimidk.formicempire.classes.constants.critter.Species;
import com.grimidk.formicempire.classes.constants.critter.ant.AntClass;
import com.grimidk.formicempire.classes.constants.critter.ant.AntMod;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModProfile;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModSlot;
import com.grimidk.formicempire.classes.constants.critter.ant.AntSpecies;
import com.grimidk.formicempire.classes.constants.world.Biome;
import com.grimidk.formicempire.classes.constants.world.DisasterType;
import com.grimidk.formicempire.classes.constants.world.TimeOfDay;
import com.grimidk.formicempire.classes.constants.world.Weather;
import com.grimidk.formicempire.classes.entities.services.colony.ConvoyScene;
import com.grimidk.formicempire.classes.entities.services.shared.HexWaterCrossing;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

public final class MenuChaoticCatalog {

    public static final int MAX_ANTS = 500;
    public static final int SCENARIO_DURATION_MS = 20_000;
    public static final int ANIMATION_FRAME_MS = 16;
    public static final float OVERWORLD_SPEED_SCALE = 1.4f;
    public static final float COLONY_SPEED_SCALE = 1.4f;
    public static final float BATTLE_LINE_DRIFT_PER_SEC = 0.01f;
    public static final int BATTLE_RESERVE_WALK_PX_PER_SEC = 40;

    private static final AtomicInteger NEXT_DYNAMIC_ID = new AtomicInteger(100);
    private static final List<MenuChaoticDefinition> SCENARIOS = buildScenarios();

    private MenuChaoticCatalog() {
    }

    public static List<MenuChaoticDefinition> getScenarios() {
        return SCENARIOS;
    }

    public static MenuChaoticDefinition generateRandomScenario(Random random) {
        Random rng = random != null ? random : new Random();
        MenuChaoticKind[] kinds = MenuChaoticKind.values();
        return generateRandomScenario(rng, kinds[rng.nextInt(kinds.length)]);
    }

    public static MenuChaoticDefinition generateRandomScenario(Random random, MenuChaoticKind kind) {
        Random rng = random != null ? random : new Random();
        MenuChaoticKind chosenKind = kind != null ? kind : MenuChaoticKind.OVERWORLD;
        int id = NEXT_DYNAMIC_ID.getAndIncrement();
        long seed = rng.nextLong();

        return switch (chosenKind) {
            case OVERWORLD -> generateRandomOverworld(id, rng, seed);
            case COLONY -> generateRandomColony(id, rng, seed);
            case BATTLE -> generateRandomBattle(id, rng, seed);
            case HUNT -> generateRandomHunt(id, rng, seed);
            case INVASION -> generateRandomInvasion(id, rng, seed);
            case CONVOY -> generateRandomConvoy(id, rng, seed);
            case NUPTIAL_FLIGHT -> generateRandomNuptialFlight(id, rng, seed);
        };
    }

    private static MenuChaoticDefinition generateRandomOverworld(int id, Random rng, long seed) {
        Biome biome = pickRandomLandBiome(rng);
        int speciesCount = 3 + rng.nextInt(4);
        List<AntSpecies> pool = pickDistinctSpecies(speciesCount, rng);
        List<MenuChaoticAntEntry> template = new ArrayList<>();
        AntClass[] classes = {
            GameConstants.CLASS_WORKER,
            GameConstants.CLASS_SOLDIER,
            GameConstants.CLASS_MAJOR,
            GameConstants.CLASS_PRINCESS,
            GameConstants.CLASS_DRONE
        };
        for (int i = 0; i < 8; i++) {
            AntClass cls = classes[i < 4 ? 0 : rng.nextInt(classes.length)];
            AntSpecies sp = pool.get(i % pool.size());
            template.add(MenuChaoticAntEntry.overworld(cls, sp, pickRandomProfileCode(rng)));
        }
        int antCount = 340 + rng.nextInt(MAX_ANTS - 340 + 1);
        List<MenuChaoticCritterEntry> critters = pickAmbientCritters(2 + rng.nextInt(3), rng);
        int critterCount = 24 + rng.nextInt(26);
        TimeOfDay tod = pickRandomTimeOfDay(rng);
        Weather weather = pickAtmosphereWeather(MenuChaoticKind.OVERWORLD, null, biome, null, rng);
        DisasterType disaster = pickAtmosphereDisaster(MenuChaoticKind.OVERWORLD, null, biome, null, rng);
        return new MenuChaoticDefinition(
                id, MenuChaoticKind.OVERWORLD, null, biome, null, null, true,
                Collections.unmodifiableList(template), antCount,
                critters, critterCount, null, weather, disaster, tod, false, seed);
    }

    private static MenuChaoticDefinition generateRandomColony(int id, Random rng, long seed) {
        Biome biome = pickRandomLandBiome(rng);
        List<AntSpecies> pool = pickDistinctSpecies(2 + rng.nextInt(3), rng);
        List<MenuChaoticAntEntry> template = new ArrayList<>();
        AntSpecies primary = pool.get(0);
        template.add(MenuChaoticAntEntry.colony(GameConstants.CLASS_WORKER, primary, pickRandomProfileCode(rng)));
        template.add(MenuChaoticAntEntry.colony(GameConstants.CLASS_WORKER, pool.get(rng.nextInt(pool.size())), pickRandomProfileCode(rng)));
        template.add(MenuChaoticAntEntry.colony(GameConstants.CLASS_SOLDIER, primary, pickRandomProfileCode(rng)));
        template.add(MenuChaoticAntEntry.colony(GameConstants.CLASS_MAJOR, pool.get(rng.nextInt(pool.size())), pickRandomProfileCode(rng)));
        if (rng.nextBoolean()) {
            template.add(MenuChaoticAntEntry.colony(GameConstants.CLASS_PRINCESS, primary, pickRandomProfileCode(rng)));
        }
        if (rng.nextBoolean()) {
            template.add(MenuChaoticAntEntry.colony(GameConstants.CLASS_DRONE, primary, pickRandomProfileCode(rng)));
        }
        int antCount = 360 + rng.nextInt(MAX_ANTS - 360 + 1);
        List<MenuChaoticCritterEntry> critters = pickAmbientCritters(1 + rng.nextInt(3), rng);
        int critterCount = 12 + rng.nextInt(24);
        TimeOfDay tod = pickRandomTimeOfDay(rng);
        Weather weather = pickAtmosphereWeather(MenuChaoticKind.COLONY, null, biome, null, rng);
        DisasterType disaster = pickAtmosphereDisaster(MenuChaoticKind.COLONY, null, biome, null, rng);
        boolean showYard = rng.nextBoolean();
        return new MenuChaoticDefinition(
                id, MenuChaoticKind.COLONY, null, biome, null, null, true,
                Collections.unmodifiableList(template), antCount,
                critters, critterCount, null, weather, disaster, tod, showYard, seed);
    }

    private static MenuChaoticDefinition generateRandomBattle(int id, Random rng, long seed) {
        MenuChaoticBattleVariant[] variants = MenuChaoticBattleVariant.values();
        MenuChaoticBattleVariant variant = variants[rng.nextInt(variants.length)];
        Biome primaryBiome = pickRandomLandBiome(rng);
        Biome secondaryBiome = variant == MenuChaoticBattleVariant.HEX_SIEGE
                ? primaryBiome
                : pickDistinctLandBiome(primaryBiome, rng);
        List<AntSpecies> combatants = pickDistinctSpecies(2, rng);
        AntSpecies attacker = combatants.get(0);
        AntSpecies defender = combatants.size() > 1 ? combatants.get(1) : GameConstants.SPECIES_FIRE;
        List<MenuChaoticAntEntry> template = buildBattleTemplate(attacker, defender, variant, rng);
        int antCount = 420 + rng.nextInt(MAX_ANTS - 420 + 1);
        TimeOfDay tod = pickRandomTimeOfDay(rng);
        Weather weather = pickAtmosphereWeather(MenuChaoticKind.BATTLE, null, primaryBiome, secondaryBiome, rng);
        DisasterType disaster = pickAtmosphereDisaster(MenuChaoticKind.BATTLE, null, primaryBiome, secondaryBiome, rng);
        return new MenuChaoticDefinition(
                id, MenuChaoticKind.BATTLE, variant, primaryBiome, secondaryBiome, null, true,
                template, antCount, List.of(), 0, null, weather, disaster, tod, false, seed);
    }

    private static MenuChaoticDefinition generateRandomHunt(int id, Random rng, long seed) {
        Biome biome = pickRandomLandBiome(rng);
        Species boss = pickRandomBossCritter(rng);
        List<AntSpecies> hunters = pickDistinctSpecies(1 + rng.nextInt(2), rng);
        AntSpecies main = hunters.get(0);
        AntSpecies aux = hunters.get(hunters.size() - 1);
        List<MenuChaoticAntEntry> template = List.of(
                MenuChaoticAntEntry.battle(GameConstants.CLASS_SOLDIER, main, pickRandomProfileCode(rng), true,
                        GameConstants.BATTLE_LINE_INFANTRY, false),
                MenuChaoticAntEntry.battle(GameConstants.CLASS_WORKER, main, pickRandomProfileCode(rng), true,
                        GameConstants.BATTLE_LINE_INFANTRY, false),
                MenuChaoticAntEntry.battle(GameConstants.CLASS_SOLDIER, aux, pickRandomProfileCode(rng), true,
                        GameConstants.BATTLE_LINE_INFANTRY, false),
                MenuChaoticAntEntry.battle(GameConstants.CLASS_MAJOR, main, pickRandomProfileCode(rng), true,
                        GameConstants.BATTLE_LINE_ARTILLERY, false),
                MenuChaoticAntEntry.battle(GameConstants.CLASS_PRINCESS, aux, AntModProfile.STANDARD_CODE, true,
                        GameConstants.BATTLE_LINE_AIR_SUPPORT, false),
                MenuChaoticAntEntry.battle(GameConstants.CLASS_DRONE, main, AntModProfile.STANDARD_CODE, true,
                        GameConstants.BATTLE_LINE_AIR_SUPPORT, false));
        int antCount = 260 + rng.nextInt(180);
        TimeOfDay tod = pickRandomTimeOfDay(rng);
        Weather weather = pickAtmosphereWeather(MenuChaoticKind.HUNT, null, biome, null, rng);
        DisasterType disaster = pickAtmosphereDisaster(MenuChaoticKind.HUNT, null, biome, null, rng);
        return new MenuChaoticDefinition(
                id, MenuChaoticKind.HUNT, null, biome, null, null, true,
                template, antCount, List.of(), 0, boss, weather, disaster, tod, false, seed);
    }

    private static MenuChaoticDefinition generateRandomInvasion(int id, Random rng, long seed) {
        Biome biome = pickRandomLandBiome(rng);
        List<Species> invasionPool = GameConstants.getCritterSpeciesByBugRole(BugRole.INVASION);
        Species boss = !invasionPool.isEmpty() && rng.nextBoolean()
                ? invasionPool.get(rng.nextInt(invasionPool.size()))
                : pickRandomBossCritter(rng);
        List<AntSpecies> defenders = pickDistinctSpecies(1 + rng.nextInt(2), rng);
        AntSpecies primary = defenders.get(0);
        AntSpecies ally = defenders.get(defenders.size() - 1);
        List<MenuChaoticAntEntry> template = List.of(
                MenuChaoticAntEntry.battle(GameConstants.CLASS_SOLDIER, primary, pickRandomProfileCode(rng), false,
                        GameConstants.BATTLE_LINE_INFANTRY, false),
                MenuChaoticAntEntry.battle(GameConstants.CLASS_WORKER, primary, pickRandomProfileCode(rng), false,
                        GameConstants.BATTLE_LINE_INFANTRY, false),
                MenuChaoticAntEntry.battle(GameConstants.CLASS_MAJOR, ally, pickRandomProfileCode(rng), false,
                        GameConstants.BATTLE_LINE_ARTILLERY, false),
                MenuChaoticAntEntry.battle(GameConstants.CLASS_PRINCESS, primary, AntModProfile.STANDARD_CODE, false,
                        GameConstants.BATTLE_LINE_AIR_SUPPORT, false),
                MenuChaoticAntEntry.battle(GameConstants.CLASS_DRONE, ally, AntModProfile.STANDARD_CODE, false,
                        GameConstants.BATTLE_LINE_AIR_SUPPORT, false));
        int antCount = 280 + rng.nextInt(180);
        List<MenuChaoticCritterEntry> ambient = pickAmbientCritters(2, rng);
        int critterCount = 12 + rng.nextInt(18);
        TimeOfDay tod = pickRandomTimeOfDay(rng);
        Weather weather = pickAtmosphereWeather(MenuChaoticKind.INVASION, null, biome, null, rng);
        DisasterType disaster = pickAtmosphereDisaster(MenuChaoticKind.INVASION, null, biome, null, rng);
        return new MenuChaoticDefinition(
                id, MenuChaoticKind.INVASION, null, biome, null, null, true,
                template, antCount, ambient, critterCount, boss, weather, disaster, tod, true, seed);
    }

    private static MenuChaoticDefinition generateRandomConvoy(int id, Random rng, long seed) {
        ConvoyScene.BackgroundKind[] backgrounds = ConvoyScene.BackgroundKind.values();
        ConvoyScene.BackgroundKind bg = backgrounds[rng.nextInt(backgrounds.length)];
        boolean travelingRight = rng.nextBoolean();
        Biome biome = bg == ConvoyScene.BackgroundKind.SEA
                ? pickRandomWaterBiome(rng)
                : pickRandomLandBiome(rng);
        List<AntSpecies> pool = pickDistinctSpecies(2 + rng.nextInt(3), rng);
        List<MenuChaoticAntEntry> template = new ArrayList<>();
        if (bg == ConvoyScene.BackgroundKind.SKY) {
            for (AntSpecies sp : pool) {
                template.add(MenuChaoticAntEntry.convoy(GameConstants.CLASS_PRINCESS, sp, AntModProfile.STANDARD_CODE));
                template.add(MenuChaoticAntEntry.convoy(GameConstants.CLASS_DRONE, sp, AntModProfile.STANDARD_CODE));
            }
        } else {
            for (AntSpecies sp : pool) {
                template.add(MenuChaoticAntEntry.convoy(GameConstants.CLASS_WORKER, sp, pickRandomProfileCode(rng)));
                template.add(MenuChaoticAntEntry.convoy(GameConstants.CLASS_SOLDIER, sp, pickRandomProfileCode(rng)));
                template.add(MenuChaoticAntEntry.convoy(GameConstants.CLASS_MAJOR, sp, pickRandomProfileCode(rng)));
            }
        }
        int antCount = 260 + rng.nextInt(140);
        boolean underground = isUndergroundScene(MenuChaoticKind.CONVOY, bg);
        TimeOfDay tod = underground ? GameConstants.TIME_DAY : pickRandomTimeOfDay(rng);
        Weather weather = pickAtmosphereWeather(MenuChaoticKind.CONVOY, bg, biome, null, rng);
        DisasterType disaster = pickAtmosphereDisaster(MenuChaoticKind.CONVOY, bg, biome, null, rng);
        return new MenuChaoticDefinition(
                id, MenuChaoticKind.CONVOY, null, biome, null, bg, travelingRight,
                Collections.unmodifiableList(template), antCount,
                List.of(), 0, null, weather, disaster, tod, false, seed);
    }

    private static MenuChaoticDefinition generateRandomNuptialFlight(int id, Random rng, long seed) {
        Biome biome = pickRandomLandBiome(rng);
        List<AntSpecies> pool = pickDistinctSpecies(2 + rng.nextInt(3), rng);
        List<MenuChaoticAntEntry> template = new ArrayList<>();
        for (AntSpecies sp : pool) {
            template.add(MenuChaoticAntEntry.overworld(GameConstants.CLASS_PRINCESS, sp, AntModProfile.STANDARD_CODE));
            template.add(MenuChaoticAntEntry.overworld(GameConstants.CLASS_PRINCESS, sp, AntModProfile.STANDARD_CODE));
            template.add(MenuChaoticAntEntry.overworld(GameConstants.CLASS_DRONE, sp, AntModProfile.STANDARD_CODE));
            template.add(MenuChaoticAntEntry.overworld(GameConstants.CLASS_DRONE, sp, AntModProfile.STANDARD_CODE));
        }
        template.add(MenuChaoticAntEntry.colony(GameConstants.CLASS_WORKER, pool.get(0), pickRandomProfileCode(rng)));
        template.add(MenuChaoticAntEntry.colony(GameConstants.CLASS_SOLDIER, pool.get(0), pickRandomProfileCode(rng)));
        int antCount = 300 + rng.nextInt(160);
        TimeOfDay[] nuptialTimes = {
            GameConstants.TIME_DAWN,
            GameConstants.TIME_DUSK,
            GameConstants.TIME_DAY,
            GameConstants.TIME_SOLAR_ECLIPSE,
            GameConstants.TIME_LUNAR_ECLIPSE
        };
        TimeOfDay tod = nuptialTimes[rng.nextInt(nuptialTimes.length)];
        Weather weather = rng.nextInt(4) == 0
                ? pickAtmosphereWeather(MenuChaoticKind.NUPTIAL_FLIGHT, null, biome, null, rng)
                : GameConstants.WEATHER_WIND;
        return new MenuChaoticDefinition(
                id, MenuChaoticKind.NUPTIAL_FLIGHT, null, biome, null, null, true,
                Collections.unmodifiableList(template), antCount,
                pickAmbientCritters(2, rng), 14, null, weather, null, tod, false, seed);
    }

    private static List<MenuChaoticDefinition> buildScenarios() {
        Random rng = new Random(0x5EED_C4A0L);
        List<MenuChaoticDefinition> scenarios = new ArrayList<>(16);

        scenarios.add(new MenuChaoticDefinition(
                0,
                MenuChaoticKind.OVERWORLD,
                null,
                GameConstants.BIOME_PLAINS,
                null,
                null,
                true,
                List.of(
                        MenuChaoticAntEntry.overworld(GameConstants.CLASS_WORKER, GameConstants.SPECIES_OMNI, AntModProfile.STANDARD_CODE),
                        MenuChaoticAntEntry.overworld(GameConstants.CLASS_WORKER, GameConstants.SPECIES_LEAFCUTTER, 5111),
                        MenuChaoticAntEntry.overworld(GameConstants.CLASS_SOLDIER, GameConstants.SPECIES_TRAPJAW, 2111),
                        MenuChaoticAntEntry.overworld(GameConstants.CLASS_WORKER, GameConstants.SPECIES_HONEYPOT, 1131),
                        MenuChaoticAntEntry.overworld(GameConstants.CLASS_DRONE, GameConstants.SPECIES_GHOST, AntModProfile.STANDARD_CODE),
                        MenuChaoticAntEntry.overworld(GameConstants.CLASS_MAJOR, GameConstants.SPECIES_ARMY, 1121)),
                500,
                List.of(
                        new MenuChaoticCritterEntry(GameConstants.TYPE_APHID),
                        new MenuChaoticCritterEntry(GameConstants.TYPE_SYMBIOTIC_MITE)),
                36,
                null,
                GameConstants.WEATHER_RAIN,
                null,
                GameConstants.TIME_DAY,
                false,
                0x4A11_0001L));

        scenarios.add(new MenuChaoticDefinition(
                1,
                MenuChaoticKind.OVERWORLD,
                null,
                GameConstants.BIOME_JUNGLE,
                null,
                null,
                true,
                List.of(
                        MenuChaoticAntEntry.overworld(GameConstants.CLASS_WORKER, GameConstants.SPECIES_JET, AntModProfile.STANDARD_CODE),
                        MenuChaoticAntEntry.overworld(GameConstants.CLASS_WORKER, GameConstants.SPECIES_WEAVER, 4111),
                        MenuChaoticAntEntry.overworld(GameConstants.CLASS_SOLDIER, GameConstants.SPECIES_FIRE, 1121),
                        MenuChaoticAntEntry.overworld(GameConstants.CLASS_WORKER, GameConstants.SPECIES_BULLDOG, 4111),
                        MenuChaoticAntEntry.overworld(GameConstants.CLASS_PRINCESS, GameConstants.SPECIES_JET, AntModProfile.STANDARD_CODE),
                        MenuChaoticAntEntry.overworld(GameConstants.CLASS_MAJOR, GameConstants.SPECIES_MATABELE, 2121)),
                460,
                List.of(
                        new MenuChaoticCritterEntry(GameConstants.TYPE_DERMESTID),
                        new MenuChaoticCritterEntry(GameConstants.TYPE_PARASITIC_MITE)),
                32,
                null,
                GameConstants.WEATHER_THUNDER,
                null,
                GameConstants.TIME_NIGHT,
                false,
                0x4A11_0002L));

        scenarios.add(new MenuChaoticDefinition(
                2,
                MenuChaoticKind.COLONY,
                null,
                GameConstants.BIOME_FOREST,
                null,
                null,
                true,
                List.of(
                        MenuChaoticAntEntry.colony(GameConstants.CLASS_WORKER, GameConstants.SPECIES_CARPENTER, 5111),
                        MenuChaoticAntEntry.colony(GameConstants.CLASS_WORKER, GameConstants.SPECIES_TURTLE, 3111),
                        MenuChaoticAntEntry.colony(GameConstants.CLASS_SOLDIER, GameConstants.SPECIES_DRACULA, 2111),
                        MenuChaoticAntEntry.colony(GameConstants.CLASS_WORKER, GameConstants.SPECIES_ACACIA, 1131),
                        MenuChaoticAntEntry.colony(GameConstants.CLASS_MAJOR, GameConstants.SPECIES_MARICOPA, 1121)),
                480,
                List.of(
                        new MenuChaoticCritterEntry(GameConstants.TYPE_APHID),
                        new MenuChaoticCritterEntry(GameConstants.TYPE_PARASITE_ANT)),
                24,
                null,
                GameConstants.WEATHER_FOG,
                GameConstants.DISASTER_WILDFIRE,
                GameConstants.TIME_DUSK,
                true,
                0x4A11_0003L));

        scenarios.add(new MenuChaoticDefinition(
                3,
                MenuChaoticKind.COLONY,
                null,
                GameConstants.BIOME_TAIGA,
                null,
                null,
                true,
                List.of(
                        MenuChaoticAntEntry.colony(GameConstants.CLASS_WORKER, GameConstants.SPECIES_SIBERIAN, AntModProfile.STANDARD_CODE),
                        MenuChaoticAntEntry.colony(GameConstants.CLASS_WORKER, GameConstants.SPECIES_HARVESTER, 5131),
                        MenuChaoticAntEntry.colony(GameConstants.CLASS_SOLDIER, GameConstants.SPECIES_ARGENTINE, 2121),
                        MenuChaoticAntEntry.colony(GameConstants.CLASS_MAJOR, GameConstants.SPECIES_TURTLE, 3111)),
                460,
                List.of(),
                0,
                null,
                GameConstants.WEATHER_HEAVY_SNOW,
                null,
                GameConstants.TIME_DAWN,
                false,
                0x4A11_0004L));

        scenarios.add(new MenuChaoticDefinition(
                4,
                MenuChaoticKind.BATTLE,
                MenuChaoticBattleVariant.BORDER_CLASH,
                GameConstants.BIOME_DESERT,
                GameConstants.BIOME_BARREN,
                null,
                true,
                buildBattleTemplate(GameConstants.SPECIES_FIRE, GameConstants.SPECIES_SIBERIAN,
                        MenuChaoticBattleVariant.BORDER_CLASH, rng),
                500,
                List.of(),
                0,
                null,
                GameConstants.WEATHER_SAND_STORM,
                null,
                GameConstants.TIME_DAY,
                false,
                0x4A11_0005L));

        scenarios.add(new MenuChaoticDefinition(
                5,
                MenuChaoticKind.BATTLE,
                MenuChaoticBattleVariant.RIVER_CROSSING,
                GameConstants.BIOME_MOUNTAIN,
                GameConstants.BIOME_SWAMP,
                null,
                true,
                buildBattleTemplate(GameConstants.SPECIES_MARAUDER, GameConstants.SPECIES_FLOODPLAIN,
                        MenuChaoticBattleVariant.RIVER_CROSSING, rng),
                480,
                List.of(),
                0,
                null,
                GameConstants.WEATHER_HEAVY_RAIN,
                null,
                GameConstants.TIME_DUSK,
                false,
                0x4A11_0006L));

        scenarios.add(new MenuChaoticDefinition(
                6,
                MenuChaoticKind.BATTLE,
                MenuChaoticBattleVariant.HEX_SIEGE,
                GameConstants.BIOME_VOLCANIC,
                GameConstants.BIOME_VOLCANIC,
                null,
                true,
                buildBattleTemplate(GameConstants.SPECIES_EXPLODING, GameConstants.SPECIES_SHININGBLACK,
                        MenuChaoticBattleVariant.HEX_SIEGE, rng),
                480,
                List.of(),
                0,
                null,
                GameConstants.WEATHER_PYROCLASTIC_FOG,
                GameConstants.DISASTER_VOLCANO,
                GameConstants.TIME_DAY,
                false,
                0x4A11_0007L));

        scenarios.add(new MenuChaoticDefinition(
                7,
                MenuChaoticKind.BATTLE,
                MenuChaoticBattleVariant.AIR_SWARM_CLASH,
                GameConstants.BIOME_SAVANNA,
                GameConstants.BIOME_PRAIRIE,
                null,
                true,
                buildBattleTemplate(GameConstants.SPECIES_GREEN, GameConstants.SPECIES_DESERT,
                        MenuChaoticBattleVariant.AIR_SWARM_CLASH, rng),
                460,
                List.of(),
                0,
                null,
                GameConstants.WEATHER_WIND,
                GameConstants.DISASTER_TORNADO,
                GameConstants.TIME_DAWN,
                false,
                0x4A11_0008L));

        scenarios.add(new MenuChaoticDefinition(
                8,
                MenuChaoticKind.HUNT,
                null,
                GameConstants.BIOME_URBAN,
                null,
                null,
                true,
                List.of(
                        MenuChaoticAntEntry.battle(GameConstants.CLASS_SOLDIER, GameConstants.SPECIES_PHARAOH, 2111, true,
                                GameConstants.BATTLE_LINE_INFANTRY, false),
                        MenuChaoticAntEntry.battle(GameConstants.CLASS_WORKER, GameConstants.SPECIES_PHARAOH, 5111, true,
                                GameConstants.BATTLE_LINE_INFANTRY, false),
                        MenuChaoticAntEntry.battle(GameConstants.CLASS_MAJOR, GameConstants.SPECIES_PHARAOH, 1121, true,
                                GameConstants.BATTLE_LINE_ARTILLERY, false),
                        MenuChaoticAntEntry.battle(GameConstants.CLASS_PRINCESS, GameConstants.SPECIES_PHARAOH, AntModProfile.STANDARD_CODE, true,
                                GameConstants.BATTLE_LINE_AIR_SUPPORT, false)),
                320,
                List.of(),
                0,
                GameConstants.TYPE_COCKROACH,
                GameConstants.WEATHER_ACID_RAIN,
                GameConstants.DISASTER_EARTHQUAKE,
                GameConstants.TIME_DAY,
                false,
                0x4A11_0009L));

        scenarios.add(new MenuChaoticDefinition(
                9,
                MenuChaoticKind.HUNT,
                null,
                GameConstants.BIOME_WETLANDS,
                null,
                null,
                true,
                List.of(
                        MenuChaoticAntEntry.battle(GameConstants.CLASS_SOLDIER, GameConstants.SPECIES_BULLET, 1121, true,
                                GameConstants.BATTLE_LINE_INFANTRY, false),
                        MenuChaoticAntEntry.battle(GameConstants.CLASS_MAJOR, GameConstants.SPECIES_SILVER, 4111, true,
                                GameConstants.BATTLE_LINE_ARTILLERY, false),
                        MenuChaoticAntEntry.battle(GameConstants.CLASS_DRONE, GameConstants.SPECIES_BULLET, AntModProfile.STANDARD_CODE, true,
                                GameConstants.BATTLE_LINE_AIR_SUPPORT, false)),
                300,
                List.of(),
                0,
                GameConstants.TYPE_BOMBARDIER,
                GameConstants.WEATHER_CLEAR,
                null,
                GameConstants.TIME_NIGHT,
                false,
                0x4A11_000AL));

        scenarios.add(new MenuChaoticDefinition(
                10,
                MenuChaoticKind.INVASION,
                null,
                GameConstants.BIOME_BEACH,
                null,
                null,
                true,
                List.of(
                        MenuChaoticAntEntry.battle(GameConstants.CLASS_SOLDIER, GameConstants.SPECIES_TRAPJAW, 2111, false,
                                GameConstants.BATTLE_LINE_INFANTRY, false),
                        MenuChaoticAntEntry.battle(GameConstants.CLASS_WORKER, GameConstants.SPECIES_TRAPJAW, 3111, false,
                                GameConstants.BATTLE_LINE_INFANTRY, false),
                        MenuChaoticAntEntry.battle(GameConstants.CLASS_MAJOR, GameConstants.SPECIES_TRAPJAW, 1121, false,
                                GameConstants.BATTLE_LINE_ARTILLERY, false),
                        MenuChaoticAntEntry.battle(GameConstants.CLASS_PRINCESS, GameConstants.SPECIES_TRAPJAW, AntModProfile.STANDARD_CODE, false,
                                GameConstants.BATTLE_LINE_AIR_SUPPORT, false)),
                340,
                List.of(new MenuChaoticCritterEntry(GameConstants.TYPE_SYMBIOTIC_MITE)),
                16,
                GameConstants.TYPE_ANT_LION,
                GameConstants.WEATHER_FROG,
                GameConstants.DISASTER_TSUNAMI,
                GameConstants.TIME_DAY,
                true,
                0x4A11_000BL));

        scenarios.add(new MenuChaoticDefinition(
                11,
                MenuChaoticKind.CONVOY,
                null,
                GameConstants.BIOME_CLIFFS,
                null,
                ConvoyScene.BackgroundKind.LAND_BIOME,
                true,
                List.of(
                        MenuChaoticAntEntry.convoy(GameConstants.CLASS_WORKER, GameConstants.SPECIES_LEAFCUTTER, 5111),
                        MenuChaoticAntEntry.convoy(GameConstants.CLASS_SOLDIER, GameConstants.SPECIES_LEAFCUTTER, 2111),
                        MenuChaoticAntEntry.convoy(GameConstants.CLASS_MAJOR, GameConstants.SPECIES_LEAFCUTTER, 1121),
                        MenuChaoticAntEntry.convoy(GameConstants.CLASS_WORKER, GameConstants.SPECIES_TURTLE, 3111)),
                320,
                List.of(),
                0,
                null,
                GameConstants.WEATHER_BLOOD,
                GameConstants.DISASTER_METEOR,
                GameConstants.TIME_SOLAR_ECLIPSE,
                false,
                0x4A11_000CL));

        scenarios.add(new MenuChaoticDefinition(
                12,
                MenuChaoticKind.CONVOY,
                null,
                GameConstants.BIOME_OCEAN,
                null,
                ConvoyScene.BackgroundKind.SEA,
                false,
                List.of(
                        MenuChaoticAntEntry.convoy(GameConstants.CLASS_WORKER, GameConstants.SPECIES_FLOODPLAIN, 1131),
                        MenuChaoticAntEntry.convoy(GameConstants.CLASS_SOLDIER, GameConstants.SPECIES_OMNI, 2111),
                        MenuChaoticAntEntry.convoy(GameConstants.CLASS_MAJOR, GameConstants.SPECIES_FLOODPLAIN, 1121)),
                280,
                List.of(),
                0,
                null,
                GameConstants.WEATHER_SNOW,
                GameConstants.DISASTER_OCEAN_FREEZE,
                GameConstants.TIME_DAY,
                false,
                0x4A11_000DL));

        scenarios.add(new MenuChaoticDefinition(
                13,
                MenuChaoticKind.CONVOY,
                null,
                GameConstants.BIOME_LAKE,
                null,
                ConvoyScene.BackgroundKind.SKY,
                false,
                List.of(
                        MenuChaoticAntEntry.convoy(GameConstants.CLASS_PRINCESS, GameConstants.SPECIES_JET, AntModProfile.STANDARD_CODE),
                        MenuChaoticAntEntry.convoy(GameConstants.CLASS_DRONE, GameConstants.SPECIES_JET, AntModProfile.STANDARD_CODE),
                        MenuChaoticAntEntry.convoy(GameConstants.CLASS_PRINCESS, GameConstants.SPECIES_OMNI, AntModProfile.STANDARD_CODE),
                        MenuChaoticAntEntry.convoy(GameConstants.CLASS_DRONE, GameConstants.SPECIES_OMNI, AntModProfile.STANDARD_CODE)),
                260,
                List.of(),
                0,
                null,
                GameConstants.WEATHER_WIND,
                null,
                GameConstants.TIME_DAWN,
                false,
                0x4A11_000EL));

        scenarios.add(new MenuChaoticDefinition(
                14,
                MenuChaoticKind.CONVOY,
                null,
                GameConstants.BIOME_MANGROVE,
                null,
                ConvoyScene.BackgroundKind.TUNNEL,
                true,
                List.of(
                        MenuChaoticAntEntry.convoy(GameConstants.CLASS_WORKER, GameConstants.SPECIES_CARPENTER, 4111),
                        MenuChaoticAntEntry.convoy(GameConstants.CLASS_SOLDIER, GameConstants.SPECIES_CARPENTER, 2111),
                        MenuChaoticAntEntry.convoy(GameConstants.CLASS_MAJOR, GameConstants.SPECIES_CARPENTER, 1131)),
                280,
                List.of(),
                0,
                null,
                GameConstants.WEATHER_CLEAR,
                GameConstants.DISASTER_EARTHQUAKE,
                GameConstants.TIME_DAY,
                false,
                0x4A11_000FL));

        scenarios.add(new MenuChaoticDefinition(
                15,
                MenuChaoticKind.NUPTIAL_FLIGHT,
                null,
                GameConstants.BIOME_ICE_FIELD,
                null,
                null,
                true,
                List.of(
                        MenuChaoticAntEntry.overworld(GameConstants.CLASS_PRINCESS, GameConstants.SPECIES_WEAVER, AntModProfile.STANDARD_CODE),
                        MenuChaoticAntEntry.overworld(GameConstants.CLASS_DRONE, GameConstants.SPECIES_WEAVER, AntModProfile.STANDARD_CODE),
                        MenuChaoticAntEntry.overworld(GameConstants.CLASS_PRINCESS, GameConstants.SPECIES_SIBERIAN, AntModProfile.STANDARD_CODE),
                        MenuChaoticAntEntry.overworld(GameConstants.CLASS_DRONE, GameConstants.SPECIES_ARGENTINE, AntModProfile.STANDARD_CODE),
                        MenuChaoticAntEntry.colony(GameConstants.CLASS_WORKER, GameConstants.SPECIES_SIBERIAN, AntModProfile.STANDARD_CODE)),
                340,
                List.of(),
                0,
                null,
                GameConstants.WEATHER_SNOW,
                GameConstants.DISASTER_ICE_COLLAPSE,
                GameConstants.TIME_LUNAR_ECLIPSE,
                false,
                0x4A11_0010L));

        return Collections.unmodifiableList(scenarios);
    }

    private static List<MenuChaoticAntEntry> buildBattleTemplate(
            AntSpecies attackerSpecies,
            AntSpecies defenderSpecies,
            MenuChaoticBattleVariant variant,
            Random rng) {
        List<MenuChaoticAntEntry> entries = new ArrayList<>();
        if (variant == MenuChaoticBattleVariant.AIR_SWARM_CLASH) {
            for (int i = 0; i < 2; i++) {
                entries.add(MenuChaoticAntEntry.battle(GameConstants.CLASS_PRINCESS, attackerSpecies, AntModProfile.STANDARD_CODE,
                        true, GameConstants.BATTLE_LINE_AIR_SUPPORT, false));
                entries.add(MenuChaoticAntEntry.battle(GameConstants.CLASS_DRONE, attackerSpecies, AntModProfile.STANDARD_CODE,
                        true, GameConstants.BATTLE_LINE_AIR_SUPPORT, false));
                entries.add(MenuChaoticAntEntry.battle(GameConstants.CLASS_PRINCESS, defenderSpecies, AntModProfile.STANDARD_CODE,
                        false, GameConstants.BATTLE_LINE_AIR_SUPPORT, false));
                entries.add(MenuChaoticAntEntry.battle(GameConstants.CLASS_DRONE, defenderSpecies, AntModProfile.STANDARD_CODE,
                        false, GameConstants.BATTLE_LINE_AIR_SUPPORT, false));
            }
        }
        entries.add(MenuChaoticAntEntry.battle(GameConstants.CLASS_SOLDIER, attackerSpecies, pickRandomProfileCode(rng),
                true, GameConstants.BATTLE_LINE_INFANTRY, false));
        entries.add(MenuChaoticAntEntry.battle(GameConstants.CLASS_WORKER, attackerSpecies, pickRandomProfileCode(rng),
                true, GameConstants.BATTLE_LINE_INFANTRY, false));
        entries.add(MenuChaoticAntEntry.battle(GameConstants.CLASS_MAJOR, attackerSpecies, pickRandomProfileCode(rng),
                true, GameConstants.BATTLE_LINE_ARTILLERY, false));
        entries.add(MenuChaoticAntEntry.battle(GameConstants.CLASS_PRINCESS, attackerSpecies, AntModProfile.STANDARD_CODE,
                true, GameConstants.BATTLE_LINE_AIR_SUPPORT, false));
        entries.add(MenuChaoticAntEntry.battle(GameConstants.CLASS_DRONE, attackerSpecies, AntModProfile.STANDARD_CODE,
                true, GameConstants.BATTLE_LINE_AIR_SUPPORT, false));
        entries.add(MenuChaoticAntEntry.battle(GameConstants.CLASS_WORKER, attackerSpecies, pickRandomProfileCode(rng),
                true, GameConstants.BATTLE_LINE_INFANTRY, true));

        entries.add(MenuChaoticAntEntry.battle(GameConstants.CLASS_SOLDIER, defenderSpecies, pickRandomProfileCode(rng),
                false, GameConstants.BATTLE_LINE_INFANTRY, false));
        entries.add(MenuChaoticAntEntry.battle(GameConstants.CLASS_WORKER, defenderSpecies, pickRandomProfileCode(rng),
                false, GameConstants.BATTLE_LINE_INFANTRY, false));
        entries.add(MenuChaoticAntEntry.battle(GameConstants.CLASS_MAJOR, defenderSpecies, pickRandomProfileCode(rng),
                false, GameConstants.BATTLE_LINE_ARTILLERY, false));
        entries.add(MenuChaoticAntEntry.battle(GameConstants.CLASS_PRINCESS, defenderSpecies, AntModProfile.STANDARD_CODE,
                false, GameConstants.BATTLE_LINE_AIR_SUPPORT, false));
        entries.add(MenuChaoticAntEntry.battle(GameConstants.CLASS_DRONE, defenderSpecies, AntModProfile.STANDARD_CODE,
                false, GameConstants.BATTLE_LINE_AIR_SUPPORT, false));
        entries.add(MenuChaoticAntEntry.battle(GameConstants.CLASS_SOLDIER, defenderSpecies, pickRandomProfileCode(rng),
                false, GameConstants.BATTLE_LINE_INFANTRY, true));
        return Collections.unmodifiableList(entries);
    }

    private static List<AntSpecies> pickDistinctSpecies(int count, Random rng) {
        List<AntSpecies> all = new ArrayList<>(GameConstants.getSpecies());
        if (all.isEmpty()) {
            return List.of(GameConstants.SPECIES_OMNI);
        }
        Collections.shuffle(all, rng);
        int limit = Math.max(1, Math.min(count, all.size()));
        return List.copyOf(all.subList(0, limit));
    }

    private static Biome pickRandomLandBiome(Random rng) {
        List<Biome> land = new ArrayList<>();
        for (Biome biome : GameConstants.getBiomes()) {
            if (biome != null && biome.getTile() != null && !HexWaterCrossing.isWaterBiome(biome)) {
                land.add(biome);
            }
        }
        if (land.isEmpty()) {
            return GameConstants.BIOME_PLAINS;
        }
        return land.get(rng.nextInt(land.size()));
    }

    private static Biome pickDistinctLandBiome(Biome exclude, Random rng) {
        List<Biome> candidates = new ArrayList<>();
        for (Biome biome : GameConstants.getBiomes()) {
            if (biome != null && biome.getTile() != null && !HexWaterCrossing.isWaterBiome(biome)
                    && (exclude == null || biome.getId() != exclude.getId())) {
                candidates.add(biome);
            }
        }
        if (candidates.isEmpty()) {
            return pickRandomLandBiome(rng);
        }
        return candidates.get(rng.nextInt(candidates.size()));
    }

    private static Biome pickRandomWaterBiome(Random rng) {
        List<Biome> oceans = new ArrayList<>();
        List<Biome> water = new ArrayList<>();
        for (Biome biome : GameConstants.getBiomes()) {
            if (biome != null && biome.getTile() != null && HexWaterCrossing.isWaterBiome(biome)) {
                water.add(biome);
                if (HexWaterCrossing.isOceanBiome(biome)) {
                    oceans.add(biome);
                }
            }
        }
        List<Biome> pool = !oceans.isEmpty() ? oceans : water;
        if (pool.isEmpty()) {
            return GameConstants.BIOME_OCEAN;
        }
        return pool.get(rng.nextInt(pool.size()));
    }

    private static int pickRandomProfileCode(Random rng) {
        if (rng.nextInt(4) == 0) {
            return AntModProfile.STANDARD_CODE;
        }
        List<AntMod> heads = GameConstants.getModsForSlot(AntModSlot.HEAD);
        List<AntMod> abdomens = GameConstants.getModsForSlot(AntModSlot.ABDOMEN);
        int headDigit = !heads.isEmpty() ? heads.get(rng.nextInt(heads.size())).getDigit() : AntMod.DIGIT_NONE;
        int abdomenDigit = !abdomens.isEmpty() ? abdomens.get(rng.nextInt(abdomens.size())).getDigit() : AntMod.DIGIT_NONE;
        return AntModProfile.of(headDigit, AntMod.DIGIT_NONE, abdomenDigit, AntMod.DIGIT_NONE).getCode();
    }

    private static List<MenuChaoticCritterEntry> pickAmbientCritters(int maxTypes, Random rng) {
        List<Species> pool = new ArrayList<>();
        pool.addAll(GameConstants.getCritterSpeciesByBugRole(BugRole.PET));
        pool.addAll(GameConstants.getCritterSpeciesByBugRole(BugRole.PARASITE));
        if (pool.isEmpty()) {
            return List.of();
        }
        Collections.shuffle(pool, rng);
        int count = Math.max(1, Math.min(maxTypes, pool.size()));
        List<MenuChaoticCritterEntry> entries = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            entries.add(new MenuChaoticCritterEntry(pool.get(i)));
        }
        return Collections.unmodifiableList(entries);
    }

    private static Species pickRandomBossCritter(Random rng) {
        List<Species> bosses = GameConstants.getCombatCritterSpecies();
        if (bosses.isEmpty()) {
            return GameConstants.TYPE_COCKROACH;
        }
        return bosses.get(rng.nextInt(bosses.size()));
    }

    private static TimeOfDay pickRandomTimeOfDay(Random rng) {
        int roll = rng.nextInt(100);
        if (roll < 42) {
            return GameConstants.TIME_DAY;
        }
        if (roll < 58) {
            return GameConstants.TIME_DAWN;
        }
        if (roll < 74) {
            return GameConstants.TIME_DUSK;
        }
        if (roll < 88) {
            return GameConstants.TIME_NIGHT;
        }
        if (roll < 94) {
            return GameConstants.TIME_SOLAR_ECLIPSE;
        }
        return GameConstants.TIME_LUNAR_ECLIPSE;
    }

    public static boolean isUndergroundScene(MenuChaoticKind kind, ConvoyScene.BackgroundKind convoyBackground) {
        return kind == MenuChaoticKind.CONVOY && convoyBackground == ConvoyScene.BackgroundKind.TUNNEL;
    }

    public static boolean isBiomeValidForScene(
            MenuChaoticKind kind,
            ConvoyScene.BackgroundKind convoyBackground,
            Biome primaryBiome,
            Biome secondaryBiome) {
        if (kind == null || primaryBiome == null || primaryBiome.getTile() == null) {
            return false;
        }
        if (kind == MenuChaoticKind.CONVOY && convoyBackground == ConvoyScene.BackgroundKind.SEA) {
            return HexWaterCrossing.isWaterBiome(primaryBiome);
        }
        if (kind == MenuChaoticKind.CONVOY && convoyBackground == ConvoyScene.BackgroundKind.SKY) {
            return true;
        }
        if (HexWaterCrossing.isWaterBiome(primaryBiome)) {
            return false;
        }
        if (kind == MenuChaoticKind.BATTLE && secondaryBiome != null) {
            return secondaryBiome.getTile() != null && !HexWaterCrossing.isWaterBiome(secondaryBiome);
        }
        return true;
    }

    public static boolean isDisasterValidForBiome(Biome biome, DisasterType disaster) {
        if (disaster == null) {
            return true;
        }
        if (biome == null) {
            return false;
        }
        if (disaster == GameConstants.DISASTER_VOLCANO) {
            return biome == GameConstants.BIOME_VOLCANIC;
        }
        if (disaster == GameConstants.DISASTER_WILDFIRE) {
            return biome == GameConstants.BIOME_FOREST
                    || biome == GameConstants.BIOME_JUNGLE
                    || biome == GameConstants.BIOME_TAIGA;
        }
        if (disaster == GameConstants.DISASTER_ICE_COLLAPSE) {
            return biome == GameConstants.BIOME_ICE_FIELD;
        }
        if (disaster == GameConstants.DISASTER_OCEAN_FREEZE) {
            return HexWaterCrossing.isOceanBiome(biome);
        }
        if (disaster == GameConstants.DISASTER_TORNADO) {
            return biome == GameConstants.BIOME_PLAINS
                    || biome == GameConstants.BIOME_PRAIRIE
                    || biome == GameConstants.BIOME_SAVANNA;
        }
        if (disaster == GameConstants.DISASTER_TSUNAMI) {
            return biome == GameConstants.BIOME_BEACH
                    || biome == GameConstants.BIOME_CLIFFS
                    || biome == GameConstants.BIOME_MANGROVE
                    || biome == GameConstants.BIOME_WETLANDS
                    || biome == GameConstants.BIOME_SWAMP;
        }
        if (disaster == GameConstants.DISASTER_METEOR) {
            return !HexWaterCrossing.isWaterBiome(biome);
        }
        return disaster == GameConstants.DISASTER_EARTHQUAKE;
    }

    public static boolean isDisasterValidForScene(
            MenuChaoticKind kind,
            ConvoyScene.BackgroundKind convoyBackground,
            Biome primaryBiome,
            Biome secondaryBiome,
            DisasterType disaster) {
        if (disaster == null) {
            return true;
        }
        if (isUndergroundScene(kind, convoyBackground)) {
            return disaster == GameConstants.DISASTER_EARTHQUAKE;
        }
        if (kind == MenuChaoticKind.CONVOY && convoyBackground == ConvoyScene.BackgroundKind.SKY) {
            return disaster == GameConstants.DISASTER_TORNADO || disaster == GameConstants.DISASTER_METEOR;
        }
        if (kind == MenuChaoticKind.BATTLE) {
            return isDisasterValidForBiome(primaryBiome, disaster)
                    && (secondaryBiome == null || isDisasterValidForBiome(secondaryBiome, disaster));
        }
        return isDisasterValidForBiome(primaryBiome, disaster);
    }

    public static boolean isWeatherValidForBiome(Biome biome, Weather weather) {
        if (weather == null || weather == GameConstants.WEATHER_CLEAR) {
            return true;
        }
        if (biome == null) {
            return false;
        }
        if (weather == GameConstants.WEATHER_SNOW || weather == GameConstants.WEATHER_HEAVY_SNOW) {
            return biome == GameConstants.BIOME_ICE_FIELD
                    || biome == GameConstants.BIOME_TUNDRA
                    || biome == GameConstants.BIOME_TAIGA
                    || biome == GameConstants.BIOME_PEAK
                    || biome == GameConstants.BIOME_MOUNTAIN
                    || HexWaterCrossing.isOceanBiome(biome);
        }
        if (weather == GameConstants.WEATHER_SAND_STORM) {
            return biome == GameConstants.BIOME_DESERT || biome == GameConstants.BIOME_BARREN;
        }
        if (weather == GameConstants.WEATHER_HEAT) {
            return biome == GameConstants.BIOME_DESERT
                    || biome == GameConstants.BIOME_BARREN
                    || biome == GameConstants.BIOME_SAVANNA
                    || biome == GameConstants.BIOME_VOLCANIC
                    || biome == GameConstants.BIOME_BURNT_FOREST
                    || biome == GameConstants.BIOME_PLAINS
                    || biome == GameConstants.BIOME_PRAIRIE
                    || biome == GameConstants.BIOME_BEACH
                    || biome == GameConstants.BIOME_JUNGLE;
        }
        if (weather == GameConstants.WEATHER_PYROCLASTIC_FOG) {
            return biome == GameConstants.BIOME_VOLCANIC || biome == GameConstants.BIOME_BURNT_FOREST;
        }
        if (weather == GameConstants.WEATHER_ACID_RAIN) {
            return biome == GameConstants.BIOME_URBAN;
        }
        if (weather == GameConstants.WEATHER_RAIN
                || weather == GameConstants.WEATHER_HEAVY_RAIN
                || weather == GameConstants.WEATHER_THUNDER) {
            return biome != GameConstants.BIOME_DESERT
                    && biome != GameConstants.BIOME_ICE_FIELD
                    && biome != GameConstants.BIOME_TUNDRA
                    && biome != GameConstants.BIOME_PEAK;
        }
        if (weather == GameConstants.WEATHER_FOG) {
            return biome != GameConstants.BIOME_DESERT
                    && biome != GameConstants.BIOME_VOLCANIC
                    && biome != GameConstants.BIOME_BURNT_FOREST;
        }
        return weather == GameConstants.WEATHER_WIND
                || weather == GameConstants.WEATHER_FROG
                || weather == GameConstants.WEATHER_BLOOD;
    }

    public static boolean isWeatherValidForScene(
            MenuChaoticKind kind,
            ConvoyScene.BackgroundKind convoyBackground,
            Biome primaryBiome,
            Biome secondaryBiome,
            Weather weather) {
        if (weather == null || weather == GameConstants.WEATHER_CLEAR) {
            return true;
        }
        if (isUndergroundScene(kind, convoyBackground)) {
            return false;
        }
        if (kind == MenuChaoticKind.CONVOY && convoyBackground == ConvoyScene.BackgroundKind.SKY) {
            return weather != GameConstants.WEATHER_SAND_STORM
                    && weather != GameConstants.WEATHER_PYROCLASTIC_FOG
                    && weather != GameConstants.WEATHER_ACID_RAIN
                    && weather != GameConstants.WEATHER_HEAT;
        }
        if (kind == MenuChaoticKind.BATTLE) {
            return isWeatherValidForBiome(primaryBiome, weather)
                    && (secondaryBiome == null || isWeatherValidForBiome(secondaryBiome, weather));
        }
        return isWeatherValidForBiome(primaryBiome, weather);
    }

    public static boolean isValidDefinition(MenuChaoticDefinition def) {
        if (def == null || def.kind() == null) {
            return false;
        }
        if (!isBiomeValidForScene(def.kind(), def.convoyBackground(), def.primaryBiome(), def.secondaryBiome())) {
            return false;
        }
        if (!isWeatherValidForScene(def.kind(), def.convoyBackground(), def.primaryBiome(), def.secondaryBiome(), def.weather())) {
            return false;
        }
        if (!isDisasterValidForScene(def.kind(), def.convoyBackground(), def.primaryBiome(), def.secondaryBiome(), def.disaster())) {
            return false;
        }
        if (isUndergroundScene(def.kind(), def.convoyBackground()) && def.timeOfDay() != GameConstants.TIME_DAY) {
            return false;
        }
        return true;
    }

    private static Weather pickAtmosphereWeather(
            MenuChaoticKind kind,
            ConvoyScene.BackgroundKind convoyBackground,
            Biome primaryBiome,
            Biome secondaryBiome,
            Random rng) {
        if (isUndergroundScene(kind, convoyBackground)) {
            return GameConstants.WEATHER_CLEAR;
        }
        if (rng.nextInt(100) < 22) {
            return GameConstants.WEATHER_CLEAR;
        }
        List<Weather> candidates = new ArrayList<>();
        for (Weather weather : GameConstants.getWeathers()) {
            if (weather != null && weather != GameConstants.WEATHER_CLEAR
                    && isWeatherValidForScene(kind, convoyBackground, primaryBiome, secondaryBiome, weather)) {
                candidates.add(weather);
            }
        }
        if (candidates.isEmpty()) {
            return GameConstants.WEATHER_CLEAR;
        }
        return candidates.get(rng.nextInt(candidates.size()));
    }

    private static DisasterType pickAtmosphereDisaster(
            MenuChaoticKind kind,
            ConvoyScene.BackgroundKind convoyBackground,
            Biome primaryBiome,
            Biome secondaryBiome,
            Random rng) {
        if (isUndergroundScene(kind, convoyBackground)) {
            return rng.nextInt(100) < 25 ? GameConstants.DISASTER_EARTHQUAKE : null;
        }
        if (rng.nextInt(100) >= 42) {
            return null;
        }
        List<DisasterType> candidates = new ArrayList<>();
        for (DisasterType disaster : GameConstants.getDisasterTypes()) {
            if (disaster == null || !isDisasterValidForScene(kind, convoyBackground, primaryBiome, secondaryBiome, disaster)) {
                continue;
            }
            boolean generic = disaster == GameConstants.DISASTER_EARTHQUAKE || disaster == GameConstants.DISASTER_METEOR;
            candidates.add(disaster);
            if (!generic) {
                candidates.add(disaster);
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        return candidates.get(rng.nextInt(candidates.size()));
    }
}
