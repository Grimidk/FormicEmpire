package com.grimidk.formicempire.classes.interfaces.game;

import com.grimidk.formicempire.classes.constants.unlocks.Synergy;
import com.grimidk.formicempire.classes.constants.unlocks.Upgrade;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameUnlocks;
import com.grimidk.formicempire.classes.interfaces.game.TriggerTutorialCatalog.ActionTarget;
import com.grimidk.formicempire.classes.interfaces.game.TriggerTutorialCatalog.GuideSpec;
import com.grimidk.formicempire.classes.interfaces.game.TriggerTutorialCatalog.HudTarget;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TriggerTutorialCatalogTest {

    @Test
    void majorTriggeredUpgradesResolveToExpectedTargetsAndTabs() {
        Upgrade[] keyUpgrades = {
                GameUnlocks.ROLE_RESEARCHER,
                GameUnlocks.ROLE_GRAVER,
                GameUnlocks.ROLE_SCOUT,
                GameUnlocks.ROLE_HUNTER,
                GameUnlocks.ROLE_WARRIOR,
                GameUnlocks.ROLE_MILITIA,
                GameUnlocks.ROLE_MINER,
                GameUnlocks.ROLE_POLICE,
                GameUnlocks.ROLE_BRUTE,
                GameUnlocks.ROLE_CRANE,
                GameUnlocks.ROLE_CARRIER,
                GameUnlocks.ROLE_BREEDER,
                GameUnlocks.ROLE_EXPLORER,
                GameUnlocks.ROLE_AIR_SUPPORT,
                GameUnlocks.ROLE_COMMANDER,
                GameUnlocks.ROLE_COURIER,
                GameUnlocks.ROLE_BORER,
                GameUnlocks.ABILITY_RESEARCH,
                GameUnlocks.ABILITY_BUILD,
                GameUnlocks.ABILITY_ASSIMILATION,
                GameUnlocks.ABILITY_SYNERGY,
                GameUnlocks.ABILITY_ABILITY,
                GameUnlocks.ABILITY_MASS_FLIGHT,
                GameUnlocks.ABILITY_PARASITIC_MITE_ALERT,
                GameUnlocks.ABILITY_CATCH_SYMBIOTIC_MITE,
                GameUnlocks.ABILITY_HUNTS,
                GameUnlocks.ABILITY_SPREAD,
                GameUnlocks.ABILITY_SPREAD_2,
                GameUnlocks.ABILITY_DYNASTY,
                GameUnlocks.ABILITY_MANAGEMENT,
                GameUnlocks.ABILITY_AUTOMATION,
                GameUnlocks.ABILITY_AUTO_TUNNELS,
                GameUnlocks.ABILITY_AUTO_DIPLOMACY,
                GameUnlocks.ABILITY_AUTO_LOGISTICS,
                GameUnlocks.ABILITY_TRADE,
                GameUnlocks.ABILITY_BILATERAL_TRADE,
                GameUnlocks.ABILITY_OMNIVORE,
                GameUnlocks.ABILITY_CLONING,
                GameUnlocks.ABILITY_SUBTYPE_HATCH
        };

        for (Upgrade upgrade : keyUpgrades) {
            GuideSpec spec = TriggerTutorialCatalog.resolve(upgrade);
            assertNotNull(spec);
            assertNotNull(spec.hudTarget());
            assertTrue(spec.actionTarget() != ActionTarget.NONE, "Expected action target for " + upgrade.getName());
            assertTrue(spec.helpTabIndex() >= 0 && spec.helpTabIndex() <= 11);
            String label = TriggerTutorialCatalog.formatActionLabel(spec);
            assertNotNull(label);
            assertFalse(label.isBlank());
            assertFalse(label.contains(") ("), "Duplicate hotkey parenthesization in: " + label);
        }

        GuideSpec research = TriggerTutorialCatalog.resolve(GameUnlocks.ABILITY_RESEARCH);
        assertEquals(HudTarget.MENU_BUTTON, research.hudTarget());
        assertEquals(ActionTarget.RESEARCH, research.actionTarget());
        assertTrue(research.majorPillar());
        assertEquals("UNLOCK:RESEARCH", TriggerTutorialCatalog.unlockAlertKey(ActionTarget.RESEARCH));
    }

    @Test
    void synergyAndNullFallbacksResolveSafely() {
        Synergy sample = GameUnlocks.getSynergies().get(0);
        GuideSpec synSpec = TriggerTutorialCatalog.resolveSynergy(sample);
        assertEquals(ActionTarget.SYNERGY, synSpec.actionTarget());
        assertFalse(synSpec.majorPillar());

        GuideSpec fallback = TriggerTutorialCatalog.resolve(null);
        assertEquals(ActionTarget.NONE, fallback.actionTarget());
        assertNull(TriggerTutorialCatalog.formatActionLabel(fallback));
        assertNull(TriggerTutorialCatalog.unlockAlertKey(ActionTarget.NONE));
    }
}
