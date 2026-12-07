package com.grimidk.formicempire.classes.entities.services.dynasty;

import com.grimidk.formicempire.classes.constants.unlocks.Upgrade;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.infrasctructure.i18n.ColonyLogPrefixes;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.managers.TriggerManager;

public class DynastyAutomationService {

    public void runDailyAutomation(Dynasty dynasty) {
        if (dynasty.isPlayer()) return;

        for (Colony colony : dynasty.getColonies()) {
            TriggerManager.evaluateNpcColonyTriggers(colony);
        }
        if (checkAndBuyUpgrades(dynasty)) {
            for (Colony colony : dynasty.getColonies()) {
                TriggerManager.evaluateNpcColonyTriggers(colony);
            }
        }
    }

    private boolean checkAndBuyUpgrades(Dynasty dynasty) {
        boolean anyPurchased = false;
        Colony logColony = !dynasty.getColonies().isEmpty() ? dynasty.getColonies().get(0) : null;
        for (int i = 0; i < 3; i++) {
            Upgrade purchased = DynastyAiPriorities.tryPurchaseNextUpgrade(dynasty);
            if (purchased == null) {
                break;
            }
            anyPurchased = true;
            if (logColony != null) {
                logColony.logEvent(ColonyLogPrefixes.DYNASTY + " "
                        + LanguageStrings.format(LanguageStrings.LOG_DYNASTY_RESEARCHED_FMT, purchased.getName()));
            }
        }
        return anyPurchased;
    }
}
