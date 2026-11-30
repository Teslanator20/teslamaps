package com.teslamaps.screen.config;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.render.gui.GuiStyle;
import com.teslamaps.screen.*;
import net.minecraft.client.Minecraft;

public final class CroesusCategory {

    private CroesusCategory() {}

    public static void build(ConfigBuilder b, TeslaMapsConfig config) {
        b.toggle("Croesus Profit Overlay", () -> config.croesusProfitOverlay, v -> config.croesusProfitOverlay = v).desc("Shows each chest's profit in the Croesus menu");
        b.toggle("  Highlight Most Profitable", () -> config.croesusHighlightBest, v -> config.croesusHighlightBest = v);
        b.toggle("  Gray Out Other Chests", () -> config.croesusDimOthers, v -> config.croesusDimOthers = v);
        b.toggle("  Hide Opened Chests", () -> config.croesusHideOpened, v -> config.croesusHideOpened = v);
        b.toggle("  Compact Mode (profit only)", () -> config.croesusCompact, v -> config.croesusCompact = v);
        b.priceSource("  Price Source", () -> config.croesusPriceSource, v -> config.croesusPriceSource = v);
        b.toggle("  Subtract Kismet Feather", () -> config.croesusKismetCost, v -> config.croesusKismetCost = v);
        b.toggle("  Subtract Dungeon Chest Key", () -> config.croesusKeyCost, v -> config.croesusKeyCost = v).fresh()
                .desc("Adds the Dungeon Chest Key price to the cost");
        b.toggle("  Exclude Essence", () -> config.croesusNoEssence, v -> config.croesusNoEssence = v).fresh()
                .desc("Essence is listed but not counted in profit");
        b.toggle("  Highlight 2nd Best (yellow)", () -> config.croesusHighlightSecond, v -> config.croesusHighlightSecond = v).fresh();
        b.toggle("  Derpy Warning", () -> config.croesusDerpyWarn, v -> config.croesusDerpyWarn = v).fresh()
                .desc("Panel note while Derpy is mayor, essence is off");
        b.toggle("Reroll Protection", () -> config.croesusRerollProtect, v -> config.croesusRerollProtect = v).fresh()
                .desc("Blocks Reroll on chests worth the amount below");
        b.slider("  Block From Profit (M)", 0.5f, 50f, () -> config.croesusRerollProtectMin,
                v -> config.croesusRerollProtectMin = v, 1).fresh();
        b.info("  Hold CTRL to bypass the reroll block").fresh();
        b.toggle("Highlight Unopened (green)", () -> config.croesusHighlightUnopened, v -> config.croesusHighlightUnopened = v).desc("Green on chests you have not opened yet");
        b.toggle("  Also in Vesuvius (Kuudra)", () -> config.croesusVesuvius, v -> config.croesusVesuvius = v).fresh()
                .desc("Run highlights also work in Vesuvius' Kuudra menu");
        b.toggle("Loot Logger", () -> config.lootLogger, v -> config.lootLogger = v).fresh()
                .desc("Logs every bought chest, /tmap loot shows the profit");
        b.label("Kuudra Chests");
        b.info("Paid chests subtract the key: coins + Mycelium/Red Sand + 2 Nether Stars");
        b.info("Open your faction's shop once to read your key prices and faction");
        b.slider("Kuudra Pet Essence Bonus %", 0, 20, () -> config.croesusKuudraPetBonus,
                v -> config.croesusKuudraPetBonus = v, 1).desc("Kuudra pet bonus applied to essence value");
        b.toggle("Kuudra Armor at Salvage Value", () -> config.croesusKuudraSalvage, v -> config.croesusKuudraSalvage = v).desc("Values Kuudra armor by its salvage drops");
        b.toggle("Warn Without Kuudra Key", () -> config.croesusKuudraNoKeyWarn, v -> config.croesusKuudraNoKeyWarn = v).desc("Flags Kuudra chests you have no key for");
    }
}
