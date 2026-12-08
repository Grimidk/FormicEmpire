package com.grimidk.formicempire.classes.interfaces.menu;

import com.grimidk.formicempire.classes.constants.critter.Species;
import com.grimidk.formicempire.classes.constants.critter.ant.AntClass;
import com.grimidk.formicempire.classes.constants.critter.ant.AntModProfile;
import com.grimidk.formicempire.classes.constants.critter.ant.AntSpecies;
import com.grimidk.formicempire.classes.constants.dynasty.BattleLine;
import com.grimidk.formicempire.classes.constants.misc.ResourceType;
import com.grimidk.formicempire.classes.constants.world.Biome;
import com.grimidk.formicempire.classes.constants.world.DisasterType;
import com.grimidk.formicempire.classes.constants.world.TimeOfDay;
import com.grimidk.formicempire.classes.constants.world.Weather;
import com.grimidk.formicempire.classes.entities.services.colony.ConvoyScene;
import com.grimidk.formicempire.classes.entities.services.world.WarBattleScene;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.interfaces.game.rendering.RouteViewVisuals;
import com.grimidk.formicempire.classes.interfaces.game.rendering.RouteViewVisuals.ConvoyResourceProp;

import java.awt.Image;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class MenuChaoticWorld {

    private static final float COLONY_ENTRANCE_X = 0.5f;
    private static final float COLONY_ENTRANCE_Y = 0.5f;
    private static final float INVASION_ENTRANCE_X = 0.24f;
    private static final float INVASION_ENTRANCE_Y = 0.50f;
    private static final float BOSS_HOLD_MIN_SEC = 0.30f;
    private static final float BOSS_HOLD_RANGE_SEC = 0.45f;
    private static final float BOSS_TURN_DEG_PER_SEC = 680f;

    public record ShowcaseResource(
            ResourceType type,
            int quantity,
            float xNorm,
            float yNorm,
            int sizePx,
            float rotationDeg) {
    }

    public static final class ShowcaseAnt {
        public final AntClass type;
        public final AntSpecies species;
        public final AntModProfile profile;
        public final boolean attackerSide;
        public final BattleLine battleLine;
        public final boolean reserve;
        public int lineSlot;
        public int lineTotal = 1;
        public float xNorm;
        public float yNorm;
        public float vx;
        public float vy;
        public float laneY;
        public float laneJitter;
        public float wobblePhase;
        public float motionRate;
        public float flyPhase;
        public float offsetX;
        public float offsetY;
        public float wanderTimer;
        public ResourceType carrying;
        public ResourceType carryingSec;
        public Image cachedSprite;
        public int cachedLegFrame = -1;
        public int cachedJawFrame = -1;
        public int cachedWingFrame = -1;
        public int cachedAntennaFrame = -1;
        public int cachedDrawW;
        public int cachedDrawH;

        private ShowcaseAnt(MenuChaoticAntEntry entry, Random random) {
            type = entry.type();
            species = entry.species();
            profile = AntModProfile.fromCode(entry.profileCode());
            attackerSide = entry.attackerSide();
            battleLine = entry.battleLine();
            reserve = entry.reserve();
            wobblePhase = random.nextFloat() * (float) (Math.PI * 2);
            motionRate = 0.85f + random.nextFloat() * 0.3f;
            flyPhase = random.nextFloat();
            laneJitter = random.nextFloat();
            wanderTimer = random.nextFloat() * 2f;
        }
    }

    public static final class ShowcaseCritter {
        public final Species species;
        public float xNorm;
        public float yNorm;
        public float vx;
        public float vy;
        public float wobblePhase;
        public float motionRate;

        private ShowcaseCritter(MenuChaoticCritterEntry entry, Random random) {
            species = entry.species();
            wobblePhase = random.nextFloat() * (float) (Math.PI * 2);
            motionRate = 0.8f + random.nextFloat() * 0.35f;
        }
    }

    private final MenuChaoticDefinition definition;
    private final List<ShowcaseAnt> ants;
    private final List<ShowcaseCritter> critters;
    private final List<ShowcaseResource> colonyResources;
    private final List<ConvoyResourceProp> convoyResources;
    private final Random simRandom;
    private boolean convoyTravelingRight;
    private float contactLineRatio = 0.5f;
    private float targetContactLineRatio = 0.52f;
    private float contactLineDirection = 1f;
    private float bossFacingDegrees;
    private float bossTargetDegrees;
    private float bossHoldSec;
    private boolean bossInitialized;
    private int infantryRingCount;
    private int artilleryRingCount;
    private int airOrbitCount;

    private MenuChaoticWorld(
            MenuChaoticDefinition definition,
            List<ShowcaseAnt> ants,
            List<ShowcaseCritter> critters,
            List<ShowcaseResource> colonyResources,
            boolean convoyTravelingRight,
            List<ConvoyResourceProp> convoyResources) {
        this.definition = definition;
        this.ants = ants;
        this.critters = critters;
        this.colonyResources = colonyResources;
        this.convoyTravelingRight = convoyTravelingRight;
        this.convoyResources = convoyResources;
        this.simRandom = new Random(definition.layoutSeed() ^ 0x517C_A31DL);
        layoutInitialPositions();
    }

    public static MenuChaoticWorld fromDefinition(MenuChaoticDefinition definition) {
        Random random = new Random(definition.layoutSeed());
        List<ShowcaseAnt> ants = new ArrayList<>(definition.antCount());
        List<MenuChaoticAntEntry> template = definition.antTemplate();
        if (!template.isEmpty()) {
            int antCount = Math.min(definition.antCount(), MenuChaoticCatalog.MAX_ANTS);
            for (int i = 0; i < antCount; i++) {
                MenuChaoticAntEntry entry = template.get(i % template.size());
                ants.add(new ShowcaseAnt(entry, random));
            }
        }
        List<ShowcaseCritter> critters = new ArrayList<>(definition.critterCount());
        List<MenuChaoticCritterEntry> critterTemplate = definition.critterTemplate();
        if (!critterTemplate.isEmpty()) {
            for (int i = 0; i < definition.critterCount(); i++) {
                critters.add(new ShowcaseCritter(critterTemplate.get(i % critterTemplate.size()), random));
            }
        }
        boolean convoyTravelingRight = definition.kind() != MenuChaoticKind.CONVOY
                || definition.convoyTravelingRight();
        List<ConvoyResourceProp> convoyResources = definition.kind() == MenuChaoticKind.CONVOY
                ? RouteViewVisuals.buildConvoyResourceProps(definition.layoutSeed(), definition.convoyBackground())
                : List.of();
        List<ShowcaseResource> colonyResources = (definition.kind() == MenuChaoticKind.COLONY
                || definition.kind() == MenuChaoticKind.INVASION)
                ? buildColonyResources(definition.kind(), random)
                : List.of();
        return new MenuChaoticWorld(
                definition,
                List.copyOf(ants),
                List.copyOf(critters),
                colonyResources,
                convoyTravelingRight,
                convoyResources);
    }

    private static List<ShowcaseResource> buildColonyResources(MenuChaoticKind kind, Random random) {
        ResourceType[] pool = {
            GameConstants.RESOURCE_PLANT,
            GameConstants.RESOURCE_WATER,
            GameConstants.RESOURCE_FUNGI,
            GameConstants.RESOURCE_ROCK,
            GameConstants.RESOURCE_RESIN,
            GameConstants.RESOURCE_MEAT
        };
        int[] quantities = {
            ResourceType.SOURCE_QTY_SMALL,
            ResourceType.SOURCE_QTY_MEDIUM,
            ResourceType.SOURCE_QTY_BIG,
            ResourceType.SOURCE_QTY_HUGE
        };
        float hillX = kind == MenuChaoticKind.INVASION ? INVASION_ENTRANCE_X : COLONY_ENTRANCE_X;
        float hillY = kind == MenuChaoticKind.INVASION ? INVASION_ENTRANCE_Y : COLONY_ENTRANCE_Y;
        int count = 5 + random.nextInt(5);
        List<ShowcaseResource> result = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            float x = 0.08f + random.nextFloat() * 0.84f;
            float y = 0.08f + random.nextFloat() * 0.84f;
            if (Math.hypot(x - hillX, y - hillY) < 0.16) {
                x = x < hillX ? Math.max(0.06f, x - 0.18f) : Math.min(0.94f, x + 0.18f);
            }
            ResourceType rt = pool[random.nextInt(pool.length)];
            int qty = quantities[random.nextInt(quantities.length)];
            int sizePx = Math.max(18, Math.min(48, rt.getDisplaySizeForSourceQuantity(qty)));
            result.add(new ShowcaseResource(rt, qty, x, y, sizePx, random.nextInt(360)));
        }
        return List.copyOf(result);
    }

    public MenuChaoticDefinition getDefinition() {
        return definition;
    }

    public List<ShowcaseAnt> getAnts() {
        return ants;
    }

    public List<ShowcaseCritter> getCritters() {
        return critters;
    }

    public List<ShowcaseResource> getColonyResources() {
        return colonyResources;
    }

    public float getContactLineRatio() {
        return contactLineRatio;
    }

    public boolean isConvoyTravelingRight() {
        return convoyTravelingRight;
    }

    public void setConvoyTravelingRight(boolean travelingRight) {
        this.convoyTravelingRight = travelingRight;
    }

    public void randomizeConvoyTravelDirection(Random random) {
        if (definition.kind() != MenuChaoticKind.CONVOY || random == null) {
            return;
        }
        convoyTravelingRight = random.nextBoolean();
        assignConvoyCargo(random);
    }

    public List<ConvoyResourceProp> getConvoyResources() {
        return convoyResources;
    }

    public MenuChaoticBattleVariant getBattleVariant() {
        return definition.battleVariant();
    }

    public Species getBossCritter() {
        return definition.bossCritter();
    }

    public float getBossFacingDegrees() {
        return bossFacingDegrees;
    }

    public int getInfantryRingCount() {
        return infantryRingCount;
    }

    public int getArtilleryRingCount() {
        return artilleryRingCount;
    }

    public int getAirOrbitCount() {
        return airOrbitCount;
    }

    public Weather getWeather() {
        return definition.weather();
    }

    public DisasterType getDisaster() {
        return definition.disaster();
    }

    public TimeOfDay getTimeOfDay() {
        return definition.timeOfDay() != null ? definition.timeOfDay() : GameConstants.TIME_DAY;
    }

    public boolean isShowYard() {
        return definition.showYard();
    }

    public void update(float deltaSeconds, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        switch (definition.kind()) {
            case OVERWORLD -> updateOverworld(deltaSeconds);
            case COLONY -> updateColony(deltaSeconds);
            case BATTLE -> updateBattle(deltaSeconds);
            case HUNT, INVASION -> updateHuntOrInvasion(deltaSeconds);
            case CONVOY -> updateConvoy(deltaSeconds);
            case NUPTIAL_FLIGHT -> updateNuptialFlight(deltaSeconds);
        }
    }

    private void layoutInitialPositions() {
        Random random = new Random(definition.layoutSeed() ^ 0x9E37_79B9L);
        switch (definition.kind()) {
            case OVERWORLD -> layoutOverworld(random);
            case COLONY -> layoutColony(random);
            case BATTLE -> layoutBattle(random);
            case HUNT, INVASION -> layoutHuntOrInvasion(random);
            case CONVOY -> layoutConvoy(random);
            case NUPTIAL_FLIGHT -> layoutNuptialFlight(random);
        }
    }

    private void layoutOverworld(Random random) {
        for (ShowcaseAnt ant : ants) {
            ant.xNorm = random.nextFloat();
            ant.yNorm = random.nextFloat();
            assignWanderVelocity(ant, random);
            if (random.nextFloat() < 0.45f) {
                assignShowcaseCargo(ant, random);
            }
        }
        layoutWanderingCritters(random);
    }

    private void layoutWanderingCritters(Random random) {
        for (ShowcaseCritter critter : critters) {
            critter.xNorm = 0.1f + random.nextFloat() * 0.8f;
            critter.yNorm = 0.1f + random.nextFloat() * 0.8f;
            float angle = random.nextFloat() * (float) (Math.PI * 2);
            float speed = 0.05f + random.nextFloat() * 0.08f;
            critter.vx = (float) Math.cos(angle) * speed;
            critter.vy = (float) Math.sin(angle) * speed;
        }
    }

    private void layoutColony(Random random) {
        for (ShowcaseAnt ant : ants) {
            ant.xNorm = COLONY_ENTRANCE_X;
            ant.yNorm = COLONY_ENTRANCE_Y;
            assignWanderVelocity(ant, random);
            ant.wanderTimer = random.nextFloat() * 0.4f;
        }
        layoutWanderingCritters(random);
    }

    private void layoutBattle(Random random) {
        if (definition.battleVariant() == MenuChaoticBattleVariant.HEX_SIEGE) {
            contactLineRatio = 0.44f;
            targetContactLineRatio = 0.46f;
        }
        int attackerCount = 0;
        int defenderCount = 0;
        for (ShowcaseAnt ant : ants) {
            if (ant.attackerSide) {
                attackerCount++;
            } else {
                defenderCount++;
            }
        }
        int attackerIndex = 0;
        int defenderIndex = 0;
        for (ShowcaseAnt ant : ants) {
            int lineTotal;
            int indexInLine;
            if (ant.attackerSide) {
                lineTotal = Math.max(1, attackerCount);
                indexInLine = attackerIndex++;
            } else {
                lineTotal = Math.max(1, defenderCount);
                indexInLine = defenderIndex++;
            }
            ant.laneY = lineTotal <= 1 ? 0.5f : indexInLine / (float) (lineTotal - 1);
            ant.laneY = Math.max(0.02f, Math.min(0.98f, ant.laneY + (random.nextFloat() - 0.5f) * 0.04f));
        }
    }

    private void layoutHuntOrInvasion(Random random) {
        int infCount = 0;
        int artCount = 0;
        int airCount = 0;
        for (ShowcaseAnt ant : ants) {
            if (ant.battleLine == GameConstants.BATTLE_LINE_AIR_SUPPORT) {
                airCount++;
            } else if (ant.battleLine == GameConstants.BATTLE_LINE_ARTILLERY) {
                artCount++;
            } else {
                infCount++;
            }
        }
        infantryRingCount = Math.max(1, infCount);
        artilleryRingCount = Math.max(1, artCount);
        airOrbitCount = Math.max(1, airCount);

        int infIdx = 0;
        int artIdx = 0;
        int airIdx = 0;
        for (ShowcaseAnt ant : ants) {
            if (ant.battleLine == GameConstants.BATTLE_LINE_AIR_SUPPORT) {
                ant.lineSlot = airIdx++;
                ant.lineTotal = airOrbitCount;
            } else if (ant.battleLine == GameConstants.BATTLE_LINE_ARTILLERY) {
                ant.lineSlot = artIdx++;
                ant.lineTotal = artilleryRingCount;
            } else {
                ant.lineSlot = infIdx++;
                ant.lineTotal = infantryRingCount;
            }
        }
        bossFacingDegrees = random.nextFloat() * 360f;
        bossTargetDegrees = bossFacingDegrees;
        bossHoldSec = BOSS_HOLD_MIN_SEC;
        bossInitialized = true;
        layoutWanderingCritters(random);
    }

    private void layoutConvoy(Random random) {
        for (ShowcaseAnt ant : ants) {
            float angle = random.nextFloat() * (float) (Math.PI * 2);
            float dist = (float) Math.sqrt(random.nextFloat());
            ant.offsetX = (float) Math.cos(angle) * dist;
            ant.offsetY = (float) Math.sin(angle) * dist;
        }
        assignConvoyCargo(random);
    }

    private void layoutNuptialFlight(Random random) {
        for (ShowcaseAnt ant : ants) {
            boolean flyer = RouteViewVisuals.isWinged(ant.type);
            if (flyer) {
                double angle = random.nextDouble() * Math.PI * 2.0;
                double radius = random.nextDouble() * 0.45;
                ant.xNorm = Math.max(0.02f, Math.min(0.98f, COLONY_ENTRANCE_X + (float) (Math.cos(angle) * radius)));
                ant.yNorm = Math.max(0.02f, Math.min(0.98f, COLONY_ENTRANCE_Y + (float) (Math.sin(angle) * radius)));
                float speed = 0.14f + random.nextFloat() * 0.14f;
                ant.vx = (float) Math.cos(angle) * speed;
                ant.vy = (float) Math.sin(angle) * speed;
            } else {
                ant.xNorm = COLONY_ENTRANCE_X + (random.nextFloat() - 0.5f) * 0.18f;
                ant.yNorm = COLONY_ENTRANCE_Y + (random.nextFloat() - 0.5f) * 0.18f;
                assignWanderVelocity(ant, random);
            }
        }
        layoutWanderingCritters(random);
    }

    private void updateOverworld(float deltaSeconds) {
        float speedScale = MenuChaoticCatalog.OVERWORLD_SPEED_SCALE;
        for (ShowcaseAnt ant : ants) {
            tickWander(ant, deltaSeconds);
            moveAntWrapped(ant, deltaSeconds, speedScale);
        }
        tickWanderingCritters(deltaSeconds, speedScale);
    }

    private void updateColony(float deltaSeconds) {
        float speedScale = MenuChaoticCatalog.COLONY_SPEED_SCALE;
        for (int i = 0; i < ants.size(); i++) {
            ShowcaseAnt ant = ants.get(i);
            if (!RouteViewVisuals.canHoldJawCargo(ant.type)) {
                tickWander(ant, deltaSeconds);
                ant.xNorm += ant.vx * deltaSeconds * speedScale;
                ant.yNorm += ant.vy * deltaSeconds * speedScale;
                if (ant.xNorm < 0f || ant.xNorm > 1f || ant.yNorm < 0f || ant.yNorm > 1f) {
                    ant.xNorm = COLONY_ENTRANCE_X;
                    ant.yNorm = COLONY_ENTRANCE_Y;
                    assignWanderVelocity(ant, simRandom);
                    ant.wanderTimer = 0.2f + ant.laneJitter * 0.6f;
                }
                continue;
            }
            ant.xNorm += ant.vx * deltaSeconds * speedScale;
            ant.yNorm += ant.vy * deltaSeconds * speedScale;
            if (ant.carrying == null) {
                if (outsideColonyField(ant)) {
                    pointToward(ant, COLONY_ENTRANCE_X, COLONY_ENTRANCE_Y);
                    assignShowcaseCargo(ant, simRandom);
                }
            } else {
                float dx = ant.xNorm - COLONY_ENTRANCE_X;
                float dy = ant.yNorm - COLONY_ENTRANCE_Y;
                if (dx * dx + dy * dy < 0.012f || outsideColonyField(ant)) {
                    if (outsideColonyField(ant)) {
                        pointToward(ant, COLONY_ENTRANCE_X, COLONY_ENTRANCE_Y);
                    } else {
                        ant.carrying = null;
                        ant.carryingSec = null;
                        assignWanderVelocity(ant, simRandom);
                    }
                }
            }
        }
        tickWanderingCritters(deltaSeconds, speedScale);
    }

    private void tickWanderingCritters(float deltaSeconds, float speedScale) {
        for (ShowcaseCritter critter : critters) {
            critter.xNorm += critter.vx * deltaSeconds * speedScale;
            critter.yNorm += critter.vy * deltaSeconds * speedScale;
            if (critter.xNorm < 0f || critter.xNorm > 1f) {
                critter.vx *= -1f;
                critter.xNorm = Math.max(0.02f, Math.min(0.98f, critter.xNorm));
            }
            if (critter.yNorm < 0f || critter.yNorm > 1f) {
                critter.vy *= -1f;
                critter.yNorm = Math.max(0.02f, Math.min(0.98f, critter.yNorm));
            }
        }
    }

    private void updateBattle(float deltaSeconds) {
        if (definition.battleVariant() == MenuChaoticBattleVariant.RIVER_CROSSING) {
            contactLineRatio = 0.5f;
            targetContactLineRatio = 0.5f;
            return;
        }
        float minRatio = definition.battleVariant() == MenuChaoticBattleVariant.HEX_SIEGE ? 0.34f : 0.42f;
        float maxRatio = definition.battleVariant() == MenuChaoticBattleVariant.HEX_SIEGE ? 0.54f : 0.58f;
        float delta = targetContactLineRatio - contactLineRatio;
        if (Math.abs(delta) > 0.0005f) {
            contactLineRatio += delta * 0.06f;
        } else {
            contactLineRatio = targetContactLineRatio;
        }
        targetContactLineRatio += contactLineDirection * deltaSeconds * MenuChaoticCatalog.BATTLE_LINE_DRIFT_PER_SEC;
        if (targetContactLineRatio > maxRatio) {
            targetContactLineRatio = maxRatio;
            contactLineDirection = -1f;
        } else if (targetContactLineRatio < minRatio) {
            targetContactLineRatio = minRatio;
            contactLineDirection = 1f;
        }
    }

    private void updateHuntOrInvasion(float deltaSeconds) {
        if (!bossInitialized) {
            bossFacingDegrees = simRandom.nextFloat() * 360f;
            bossTargetDegrees = bossFacingDegrees;
            bossInitialized = true;
        }
        bossHoldSec -= deltaSeconds;
        if (bossHoldSec <= 0f) {
            float shift = 45f + simRandom.nextFloat() * 270f;
            bossTargetDegrees = ((bossFacingDegrees + shift) % 360f + 360f) % 360f;
            bossHoldSec = BOSS_HOLD_MIN_SEC + simRandom.nextFloat() * BOSS_HOLD_RANGE_SEC;
        }
        float diff = ((bossTargetDegrees - bossFacingDegrees + 540f) % 360f) - 180f;
        float maxStep = BOSS_TURN_DEG_PER_SEC * Math.max(0f, deltaSeconds);
        if (Math.abs(diff) <= maxStep) {
            bossFacingDegrees = bossTargetDegrees;
        } else {
            bossFacingDegrees = ((bossFacingDegrees + Math.signum(diff) * maxStep) % 360f + 360f) % 360f;
        }
        tickWanderingCritters(deltaSeconds, MenuChaoticCatalog.COLONY_SPEED_SCALE);
    }

    private void updateConvoy(float deltaSeconds) {
        for (ShowcaseAnt ant : ants) {
            ant.wobblePhase += deltaSeconds * 2.5f * ant.motionRate;
        }
    }

    private void updateNuptialFlight(float deltaSeconds) {
        for (ShowcaseAnt ant : ants) {
            if (RouteViewVisuals.isWinged(ant.type)) {
                ant.xNorm += ant.vx * deltaSeconds * MenuChaoticCatalog.OVERWORLD_SPEED_SCALE;
                ant.yNorm += ant.vy * deltaSeconds * MenuChaoticCatalog.OVERWORLD_SPEED_SCALE;
                double turn = 0.75 * deltaSeconds * ant.motionRate;
                double cos = Math.cos(turn);
                double sin = Math.sin(turn);
                float nvx = (float) (ant.vx * cos - ant.vy * sin);
                float nvy = (float) (ant.vx * sin + ant.vy * cos);
                ant.vx = nvx;
                ant.vy = nvy;
                if (ant.xNorm < -0.04f || ant.xNorm > 1.04f || ant.yNorm < -0.04f || ant.yNorm > 1.04f) {
                    ant.xNorm = COLONY_ENTRANCE_X;
                    ant.yNorm = COLONY_ENTRANCE_Y;
                    float angle = simRandom.nextFloat() * (float) (Math.PI * 2.0);
                    float speed = 0.14f + simRandom.nextFloat() * 0.14f;
                    ant.vx = (float) Math.cos(angle) * speed;
                    ant.vy = (float) Math.sin(angle) * speed;
                }
            } else {
                tickWander(ant, deltaSeconds);
                moveAntWrapped(ant, deltaSeconds, 1.0f);
            }
        }
        tickWanderingCritters(deltaSeconds, 1.0f);
    }

    private void tickWander(ShowcaseAnt ant, float deltaSeconds) {
        ant.wanderTimer -= deltaSeconds;
        if (ant.wanderTimer <= 0f) {
            float angle = ant.wobblePhase * 2.37f + ant.motionRate * 5.1f;
            float speed = 0.08f + (ant.motionRate - 0.85f) * 0.4f;
            ant.vx = (float) Math.cos(angle) * speed;
            ant.vy = (float) Math.sin(angle) * speed;
            ant.wanderTimer = 0.6f + ant.laneJitter * 1.8f;
            ant.wobblePhase += 1.37f;
            if (simRandom.nextFloat() < 0.4f) {
                assignShowcaseCargo(ant, simRandom);
            } else {
                ant.carrying = null;
                ant.carryingSec = null;
            }
        }
    }

    private void assignConvoyCargo(Random random) {
        boolean loaded = convoyTravelingRight || random.nextFloat() < 0.55f;
        for (ShowcaseAnt ant : ants) {
            if (loaded) {
                assignShowcaseCargo(ant, random);
            } else {
                ant.carrying = null;
                ant.carryingSec = null;
            }
        }
    }

    private static void assignShowcaseCargo(ShowcaseAnt ant, Random random) {
        if (ant == null || random == null || !RouteViewVisuals.canHoldJawCargo(ant.type)) {
            if (ant != null) {
                ant.carrying = null;
                ant.carryingSec = null;
            }
            return;
        }
        if (ant.type == GameConstants.CLASS_WORKER) {
            ResourceType[] pool = {
                GameConstants.RESOURCE_PLANT,
                GameConstants.RESOURCE_WATER,
                GameConstants.RESOURCE_FUNGI,
                GameConstants.RESOURCE_RESIN
            };
            ant.carrying = pool[random.nextInt(pool.length)];
            ant.carryingSec = ant.carrying == GameConstants.RESOURCE_PLANT && random.nextFloat() < 0.25f
                    ? GameConstants.RESOURCE_RESIN
                    : null;
            return;
        }
        if (ant.type == GameConstants.CLASS_SOLDIER) {
            ant.carrying = random.nextBoolean() ? GameConstants.RESOURCE_MEAT : GameConstants.RESOURCE_ROCK;
            ant.carryingSec = null;
            return;
        }
        ant.carrying = random.nextBoolean() ? GameConstants.RESOURCE_ROCK : GameConstants.RESOURCE_MEAT;
        ant.carryingSec = null;
    }

    private static boolean outsideColonyField(ShowcaseAnt ant) {
        return ant.xNorm < 0.04f || ant.xNorm > 0.96f || ant.yNorm < 0.04f || ant.yNorm > 0.96f;
    }

    private static void pointToward(ShowcaseAnt ant, float xNorm, float yNorm) {
        float dx = xNorm - ant.xNorm;
        float dy = yNorm - ant.yNorm;
        float length = (float) Math.hypot(dx, dy);
        if (length < 0.001f) {
            return;
        }
        float speed = (float) Math.hypot(ant.vx, ant.vy);
        if (speed < 0.06f) {
            speed = 0.1f;
        }
        ant.vx = dx / length * speed;
        ant.vy = dy / length * speed;
    }

    private static void assignWanderVelocity(ShowcaseAnt ant, Random random) {
        float angle = random.nextFloat() * (float) (Math.PI * 2);
        float speed = 0.08f + random.nextFloat() * 0.12f;
        ant.vx = (float) Math.cos(angle) * speed;
        ant.vy = (float) Math.sin(angle) * speed;
    }

    private static void moveAntWrapped(ShowcaseAnt ant, float deltaSeconds, float speedScale) {
        ant.xNorm += ant.vx * deltaSeconds * speedScale;
        ant.yNorm += ant.vy * deltaSeconds * speedScale;
        if (ant.xNorm < 0f) {
            ant.xNorm += 1f;
        } else if (ant.xNorm > 1f) {
            ant.xNorm -= 1f;
        }
        if (ant.yNorm < 0f) {
            ant.yNorm += 1f;
        } else if (ant.yNorm > 1f) {
            ant.yNorm -= 1f;
        }
    }

    public Biome getPrimaryBiome() {
        return definition.primaryBiome();
    }

    public Biome getSecondaryBiome() {
        return definition.secondaryBiome();
    }

    public ConvoyScene.BackgroundKind getConvoyBackground() {
        return definition.convoyBackground();
    }

    public MenuChaoticKind getKind() {
        return definition.kind();
    }

    public static float colonyEntranceXNorm() {
        return COLONY_ENTRANCE_X;
    }

    public static float colonyEntranceYNorm() {
        return COLONY_ENTRANCE_Y;
    }

    public static float invasionEntranceXNorm() {
        return INVASION_ENTRANCE_X;
    }

    public static float invasionEntranceYNorm() {
        return INVASION_ENTRANCE_Y;
    }

    public static int battleLineOffsetPx(BattleLine line, boolean reserve) {
        if (reserve) {
            return WarBattleScene.RESERVE_LINE_OFFSET_PX;
        }
        if (line == GameConstants.BATTLE_LINE_ARTILLERY) {
            return WarBattleScene.ARTILLERY_LINE_OFFSET_PX;
        }
        if (line == GameConstants.BATTLE_LINE_AIR_SUPPORT) {
            return WarBattleScene.AIR_SUPPORT_LINE_OFFSET_PX;
        }
        return 0;
    }
}
