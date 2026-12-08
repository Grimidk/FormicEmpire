package com.grimidk.formicempire.classes.interfaces.menu;

import com.grimidk.formicempire.classes.constants.critter.Species;
import com.grimidk.formicempire.classes.constants.world.Biome;
import com.grimidk.formicempire.classes.constants.world.DisasterType;
import com.grimidk.formicempire.classes.constants.world.TimeOfDay;
import com.grimidk.formicempire.classes.constants.world.Weather;
import com.grimidk.formicempire.classes.entities.services.colony.ConvoyScene;

import java.util.List;

public record MenuChaoticDefinition(
        int id,
        MenuChaoticKind kind,
        MenuChaoticBattleVariant battleVariant,
        Biome primaryBiome,
        Biome secondaryBiome,
        ConvoyScene.BackgroundKind convoyBackground,
        boolean convoyTravelingRight,
        List<MenuChaoticAntEntry> antTemplate,
        int antCount,
        List<MenuChaoticCritterEntry> critterTemplate,
        int critterCount,
        Species bossCritter,
        Weather weather,
        DisasterType disaster,
        TimeOfDay timeOfDay,
        boolean showYard,
        long layoutSeed) {
}
