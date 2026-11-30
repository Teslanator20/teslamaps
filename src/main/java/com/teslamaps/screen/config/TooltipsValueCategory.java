package com.teslamaps.screen.config;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.render.gui.GuiStyle;
import com.teslamaps.screen.*;
import net.minecraft.client.Minecraft;

public final class TooltipsValueCategory {

    private TooltipsValueCategory() {}

    public static void build(ConfigBuilder b, TeslaMapsConfig config) {
        b.label("Tooltips");
        b.toggle("Scrollable Tooltip", () -> config.scrollableTooltip, v -> config.scrollableTooltip = v)
                .desc("Scroll long tooltips with the mouse wheel");
        b.toggle("  Shift + Scroll Sideways", () -> config.tooltipScrollHorizontal, v -> config.tooltipScrollHorizontal = v);
        b.toggle("  Ctrl + Scroll Zoom", () -> config.tooltipScrollZoom, v -> config.tooltipScrollZoom = v);
        b.toggle("  Invert Scroll", () -> config.tooltipScrollInvert, v -> config.tooltipScrollInvert = v);
        b.toggle("  Keep Offset Between Items", () -> config.tooltipScrollKeep, v -> config.tooltipScrollKeep = v);
        b.slider("  Scroll Step", 1f, 40f,
                () -> (float) config.tooltipScrollStep, v -> config.tooltipScrollStep = Math.round(v), 0);
        b.button("  Reset Tooltip Offset & Zoom", com.teslamaps.features.ScrollableTooltip::reset);
        b.toggle("Fit Tooltip To Screen", () -> config.tooltipFitScreen, v -> config.tooltipFitScreen = v)
                .desc("Shrinks long tooltips to fit on screen");
        b.info("Long tooltips shrink instead of running off the top");
        b.toggle("  Remove Gear Score", () -> config.removeGearScore, v -> config.removeGearScore = v).fresh()
                .desc("Drops the \"Gear Score: ...\" line from dungeon item tooltips");
        b.toggle("Countdown End Time", () -> config.countdownTooltip, v -> config.countdownTooltip = v).fresh()
                .desc("Adds the clock time to Ends in / Starts in lines");
        b.info("Adds the local time to \"Ends in:\", \"Starts in:\", \"Duration:\" ... lines").fresh();
        b.toggle("  24h Clock", () -> config.countdownTooltip24h, v -> config.countdownTooltip24h = v).fresh();
        b.toggle("Broken Dragon Fragment Warning", () -> config.brokenFragmentTooltip, v -> config.brokenFragmentTooltip = v).fresh()
                .desc("Marks used-up dragon fragments as BROKEN");
        b.toggle("Compactor/Deletor Preview", () -> config.compactorPreview, v -> config.compactorPreview = v)
                .desc("Compactor/deletor tooltip lists its status and items");
        b.info("Tooltip shows on/off status and configured items");
        b.toggle("Fix Broken Tooltip Frames", () -> config.fixTooltipStyle, v -> config.fixTooltipStyle = v).fresh()
                .desc("Vanilla frame instead of missing texture without Hypixel pack");
        b.toggle("Next Star Cost", () -> config.starUpgradeCost, v -> config.starUpgradeCost = v).fresh()
                .desc("\"Upgrade to ✪✪✪: 1,200 Wither Essence\", or the dungeonize cost");
        b.toggle("  Always Show Required Items", () -> config.starUpgradeItems, v -> config.starUpgradeItems = v).fresh();
        b.info("Otherwise hold Ctrl for master stars, coins and other items").fresh();
        b.toggle("SkyBlock ID In Tooltip", () -> config.skyblockIdTooltip, v -> config.skyblockIdTooltip = v).fresh()
                .desc("Dark grey skyblock:<ID> line below the F3+H id");
        b.toggle("  Only With F3+H", () -> config.skyblockIdTooltipAdvanced, v -> config.skyblockIdTooltipAdvanced = v).fresh();
        b.toggle("Ravengard: Compare With Equipped", () -> config.ravengardCompare, v -> config.ravengardCompare = v).fresh()
                .desc("Green/red stat deltas and the equipped piece as a second tooltip");
        b.toggle("Ravengard: Weapon DPS", () -> config.ravengardDps, v -> config.ravengardDps = v).fresh()
                .desc("Damage x Attack Speed line under Attack Speed");
        b.toggle("  Status Icon On Item", () -> config.compactorStatusIcon, v -> config.compactorStatusIcon = v).fresh()
                .desc("Green ✔ or red ✖ on compactor/deletor items, no hover");
        b.dropdown("  Show Preview", com.teslamaps.features.CompactorPreview.MODES,
                () -> config.compactorPreviewMode, v -> config.compactorPreviewMode = v).fresh();
        b.keybind("  Preview Key", () -> config.compactorPreviewKey, v -> config.compactorPreviewKey = v).fresh();
        b.label("Item Value");
        b.toggle("Estimated Item Value", () -> config.estimatedValue, v -> config.estimatedValue = v)
                .desc("Adds the item's estimated coin value to its tooltip");
        b.toggle("  Value Pets", () -> config.petValue, v -> config.petValue = v).fresh()
                .desc("Pets valued by lowest BIN, held item and skin");
        b.toggle("  List Gemstones", () -> config.gemstoneList, v -> config.gemstoneList = v).fresh()
                .desc("Every applied gemstone with its quality, e.g. Perfect Ruby");
        b.toggle("Wardrobe Set Value", () -> config.wardrobeValue, v -> config.wardrobeValue = v).fresh()
                .desc("Wardrobe slot tooltip lists each piece's value and the total");
        b.toggle("Value Breakdown Panel (hover)", () -> config.itemValueGui, v -> config.itemValueGui = v)
                .desc("Hover panel listing what makes up an item's value");
        b.slider("  Panel Scale", 0.5f, 2.0f,
                () -> config.itemValueScale, v -> config.itemValueScale = v, 2);
        b.toggle("  Free Position", () -> config.itemValueFixedPos, v -> config.itemValueFixedPos = v);
        b.info("Drag it in /tmap gui instead of pinning it to the container");
        b.toggle("  Only While Key Held", () -> config.itemValueRequireKey, v -> config.itemValueRequireKey = v).fresh()
                .desc("Panel shows only while the key is held, no hover delay");
        b.keybind("    Panel Key", () -> config.itemValueKey, v -> config.itemValueKey = v).fresh();
        b.toggle("  Skip Menu Items", () -> config.itemValueSkipMenus, v -> config.itemValueSkipMenus = v).fresh()
                .desc("No panel on museum sets, delivery rewards, wardrobe slots");
        b.keybind("Value Screen Key (over slot)", () -> config.itemValueScreenKey, v -> config.itemValueScreenKey = v)
                .desc("Opens a pinned value breakdown for the hovered item");
        b.info("Pinned breakdown, sorted by price with % share, scroll to read");
        b.slider("Hover Delay (ms)", 0f, 2000f,
                () -> (float) config.itemValueHoverDelay, v -> config.itemValueHoverDelay = Math.round(v / 50f) * 50)
                .desc("Wait before the value panel appears");
        b.info("Only the first item of a container waits, the rest show instantly");
        b.slider("Enchantments Cap", 1f, 30f,
                () -> (float) config.itemValueEnchantmentsCap, v -> config.itemValueEnchantmentsCap = Math.round(v))
                .desc("Max enchants listed in the value breakdown");
        b.slider("Star Material Cap", 1f, 15f,
                () -> (float) config.itemValueStarMaterialCap, v -> config.itemValueStarMaterialCap = Math.round(v))
                .desc("Max star materials listed in the value breakdown");
        b.dropdown("Price Source",
                new String[]{"BZ Instant Buy", "BZ Instant Sell", "Lowest BIN", "NPC Sell"},
                () -> config.itemValuePriceSource, v -> config.itemValuePriceSource = v)
                .desc("Price used to value items");
        b.toggle("Craft Cost Fallback", () -> config.priceCraftFallback, v -> config.priceCraftFallback = v)
                .desc("Unpriced items count at their raw craft cost");
        b.info("Items with no market price use their raw craft cost (Croesus, trackers, value)");
        b.toggle("Lowest BIN / Bazaar Line", () -> config.itemValueShowBin, v -> config.itemValueShowBin = v)
                .desc("Market price line on every item tooltip");
        b.info("Market price on every tooltip, BZ insta buy/sell or lowest BIN");
        b.toggle("  Hide Insta Buy/Sell", () -> config.priceLineHideInstant, v -> config.priceLineHideInstant = v);
        b.toggle("  Buy Order / Sell Offer", () -> config.priceLineOrders, v -> config.priceLineOrders = v);
        b.toggle("  NPC Sell Price", () -> config.priceLineNpc, v -> config.priceLineNpc = v);
        b.toggle("  Raw Craft Cost", () -> config.priceLineCraft, v -> config.priceLineCraft = v);
        b.toggle("  Bazaar Weekly Volume", () -> config.priceLineVolume, v -> config.priceLineVolume = v).fresh()
                .desc("Bazaar insta-buys and insta-sells of the last 7 days");
        b.toggle("    Cheaper Of Buy / Craft", () -> config.priceLineCraftCheapest, v -> config.priceLineCraftCheapest = v).fresh()
                .desc("Crafting price uses the cheaper of buying or crafting parts");
        b.toggle("  Total + Each, Aligned", () -> config.priceLineEach, v -> config.priceLineEach = v);
        b.info("\"1,200 coins (100 each)\" in two columns, no Shift needed");
        b.toggle("  Only While Key Held", () -> config.priceLineRequireKey, v -> config.priceLineRequireKey = v);
        b.keybind("    Price Key", () -> config.priceLineKey, v -> config.priceLineKey = v);
        b.toggle("    Also Estimated Value", () -> config.priceLineKeyValue, v -> config.priceLineKeyValue = v).fresh();
        b.toggle("Show Exact Price", () -> config.itemValueExactPrice, v -> config.itemValueExactPrice = v)
                .desc("Full coin amounts instead of 1.2M style");
        b.toggle("Ignore Skins, Dyes & Runes", () -> config.itemValueIgnoreHelmetSkins, v -> config.itemValueIgnoreHelmetSkins = v)
                .desc("Skins, dyes and runes add nothing to the value");
        b.toggle("Container Value (Top 5)", () -> config.containerValue, v -> config.containerValue = v)
                .desc("Top items and total value of an open container");
        b.toggle("  Group Same Items", () -> config.containerValueGroup, v -> config.containerValueGroup = v);
        b.toggle("  Hover Breakdown + Slots", () -> config.containerValueHover, v -> config.containerValueHover = v);
        b.slider("  Items Shown", 1f, 20f,
                () -> (float) config.containerValueTop, v -> config.containerValueTop = Math.round(v));
        b.slider("  Hide Below (k coins)", 0f, 1000f,
                () -> (float) config.containerValueHideBelow, v -> config.containerValueHideBelow = Math.round(v / 10f) * 10);
        b.toggle("  Free Position", () -> config.containerValueFreePos, v -> config.containerValueFreePos = v);
        b.info("Drag it in /tmap gui instead of pinning it to the container");
        b.toggle("  Sack Table", () -> config.sackTable, v -> config.sackTable = v).fresh()
                .desc("Sack menus list stored/capacity, unit price and value");
        b.toggle("    Click Row: /bz, Right Click: /gfs 1", () -> config.sackTableClick, v -> config.sackTableClick = v).fresh();
        b.toggle("Sack Value HUD", () -> config.sackValueHud, v -> config.sackValueHud = v).fresh()
                .desc("Total value of all sack contents, move it in /tmap gui");
        b.toggle("  Only In SkyBlock", () -> config.sackValueHudInSkyblockOnly, v -> config.sackValueHudInSkyblockOnly = v).fresh();
        b.label("Enchant Colors");
        b.toggle("Book Abbreviations (Leg I)", () -> config.enchantAbbrev, v -> config.enchantAbbrev = v)
                .desc("Enchant name and level on enchanted book icons");
        b.info("Enchant + level written on enchanted book icons");
        b.color("  Abbreviation Color", () -> config.colorEnchantAbbrev, v -> config.colorEnchantAbbrev = v);
        b.color("  Ultimate Color", () -> config.colorEnchantAbbrevUltimate, v -> config.colorEnchantAbbrevUltimate = v);
        b.color("  Level Color", () -> config.colorEnchantAbbrevLevel, v -> config.colorEnchantAbbrevLevel = v);
        b.toggle("  Bazaar Book Names", () -> config.enchantAbbrevBazaar, v -> config.enchantAbbrevBazaar = v).fresh()
                .desc("Bazaar books named like Sharpness VII get the abbreviation too");
        b.toggle("Enchant Colors", () -> config.enchantColors, v -> config.enchantColors = v)
                .desc("Colours enchant names by level on tooltips");
        b.toggle("Roman Numerals As Numbers", () -> config.romanNumerals, v -> config.romanNumerals = v).fresh()
                .desc("Enchant levels, tiers, floors and more show as digits");
        b.dropdown("Enchant Layout", com.teslamaps.features.EnchantColors.LAYOUTS,
                () -> config.enchantLayout, v -> config.enchantLayout = v)
                .desc("Compressed: 3 per line, Stacked: 1 per line");
        b.info("Compressed = 3 per line, Stacked = 1 per line, both sorted");
        b.toggle("Hide Enchant Descriptions", () -> config.enchantHideDescriptions, v -> config.enchantHideDescriptions = v)
                .desc("Removes the grey enchant description lines");
        b.toggle("Stacking Enchant Progress", () -> config.enchantStackingProgress, v -> config.enchantStackingProgress = v)
                .desc("Progress to the next level for stacking enchants");
        b.info("Expertise, Compact, Cultivating ... progress to the next level");
        b.toggle("Stacking Enchant HUD (held item)", () -> config.stackingEnchantHud, v -> config.stackingEnchantHud = v).fresh()
                .desc("Expertise IX (14.9k / 15k) for the held item, move it in /tmap gui");
        b.toggle("  Compact Numbers", () -> config.stackingEnchantHudCompact, v -> config.stackingEnchantHudCompact = v).fresh();
        b.toggle("Chroma Max Enchants (rainbow)", () -> config.enchantChromaMax, v -> config.enchantChromaMax = v)
                .desc("Rainbow animation on max-level enchants");
        b.slider("  Chroma Size", 5f, 120f,
                () -> config.chromaSize, v -> config.chromaSize = v, 0);
        b.slider("  Chroma Speed", 0f, 30f,
                () -> config.chromaSpeed, v -> config.chromaSpeed = v, 1);
        b.slider("  Chroma Saturation", 0f, 1f,
                () -> config.chromaSaturation, v -> config.chromaSaturation = v, 2);
        b.toggle("  Chroma Slant Forward", () -> config.chromaForward, v -> config.chromaForward = v);
        b.toggle("  Chroma Bold", () -> config.enchantChromaBold, v -> config.enchantChromaBold = v);
        b.color("Max Level Color", () -> config.enchantColorMax, v -> config.enchantColorMax = v);
        b.color("High Level Color", () -> config.enchantColorHigh, v -> config.enchantColorHigh = v);
        b.color("Normal Level Color", () -> config.enchantColorNormal, v -> config.enchantColorNormal = v);
        b.color("Bad Level Color", () -> config.enchantColorBad, v -> config.enchantColorBad = v);
        b.toggle("Custom Enchant Rules", () -> config.enchantCustomRules, v -> config.enchantCustomRules = v)
                .desc("Your own colour rules for specific enchants");
        b.info("First matching rule wins over the level colours");
        b.button("Edit Enchant Rules", () -> Minecraft.getInstance().gui.setScreen(
                new com.teslamaps.screen.EnchantRulesScreen(Minecraft.getInstance().gui.screen())))
                .desc("Open the enchant colour rule editor");
    }
}
