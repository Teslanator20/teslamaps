package com.teslamaps.features;

// Pet pricing after SkyHelper-Networth (Skyblocker's networth lib) and GanKura's PetBin
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.features.croesus.PriceManager;
import com.teslamaps.profileviewer.data.PetData;
import com.teslamaps.profileviewer.data.PetRepo;

import java.util.Locale;
import java.util.Set;
import java.util.function.ToDoubleFunction;

/** Pet worth by level from the shared lowest-BIN table (LVL_1/100/200 anchors). */
public final class PetValue {

    private static final double CANDY_FACTOR = 0.65;
    private static final Set<String> CANDY_IGNORED = Set.of("ENDER_DRAGON", "GOLDEN_DRAGON", "SCATHA");

    public record Pet(String type, String tier, double exp, int level, int candy, String heldItem, String skin) {}

    private PetValue() {}

    public static boolean enabled() { return TeslaMapsConfig.get().petValue; }

    public static int version() { return PriceManager.version(); }

    /** Reads the item's petInfo json, null when it is not a pet. */
    public static Pet parse(String petInfo) {
        if (petInfo == null || petInfo.isBlank()) return null;
        try {
            JsonObject o = JsonParser.parseString(petInfo).getAsJsonObject();
            String type = o.has("type") ? o.get("type").getAsString() : null;
            String tier = o.has("tier") ? o.get("tier").getAsString().toUpperCase(Locale.ROOT) : null;
            if (type == null || tier == null) return null;
            double exp = o.has("exp") ? o.get("exp").getAsDouble() : 0;
            int candy = o.has("candyUsed") ? o.get("candyUsed").getAsInt() : 0;
            String held = o.has("heldItem") && !o.get("heldItem").isJsonNull() ? o.get("heldItem").getAsString() : null;
            String skin = o.has("skin") && !o.get("skin").isJsonNull() ? o.get("skin").getAsString() : null;
            int level = new PetData(type, tier, exp, false, held, skin, candy).getLevel();
            return new Pet(type, tier, exp, level, candy, held, skin);
        } catch (Exception e) {
            return null;
        }
    }

    public static Pet of(PetData p) {
        return new Pet(p.getType(), p.getTier().toUpperCase(Locale.ROOT), p.getExp(), p.getLevel(), p.getCandyUsed(),
                p.getHeldItem(), p.getSkin());
    }

    /** Pet + held item + skin, priced with the given item price. */
    public static double total(Pet pet, ToDoubleFunction<String> price) {
        Double base = basePrice(pet);
        double v = base == null ? 0 : base;
        if (pet.heldItem() != null) v += price.applyAsDouble(pet.heldItem());
        if (pet.skin() != null) v += price.applyAsDouble(skinId(pet.skin()));
        return v;
    }

    private static Double anchor(Pet pet, int level) {
        return PriceManager.lowestBinOrNull("LVL_" + level + "_" + pet.tier() + "_" + pet.type());
    }

    /** The pet itself without held item or skin, interpolated by xp between the LVL_1/100/200 prices. */
    public static Double basePrice(Pet pet) {
        PriceManager.ensureFresh();
        Double lvl1 = anchor(pet, 1), lvl100 = anchor(pet, 100), lvl200 = anchor(pet, 200);

        Double price;
        if (pet.level() >= 100) {
            if (lvl200 != null && lvl100 != null) {
                price = lvl100 + (lvl200 - lvl100) * Math.min(1.0, (pet.level() - 100) / 100.0);
            } else {
                price = lvl100 != null ? lvl100 : lvl200 != null ? lvl200 : lvl1;
            }
        } else if (lvl1 != null && lvl100 != null) {
            double need = xpTo(pet, 100);
            double f = need > 0 ? Math.min(1.0, pet.exp() / need) : (pet.level() - 1) / 99.0;
            price = lvl1 + (lvl100 - lvl1) * f;
        } else {
            price = lvl1 != null ? lvl1 : lvl100;
        }
        if (price == null) return null;

        if (pet.candy() > 0 && !CANDY_IGNORED.contains(pet.type())
                && pet.exp() - pet.candy() * 1_000_000.0 < xpTo(pet, PetRepo.maxLevel(pet.type()))) {
            price -= Math.min(price * (1 - CANDY_FACTOR), pet.level() >= 100 ? 5_000_000 : 2_500_000);
        }
        return price;
    }

    private static double xpTo(Pet pet, int level) {
        if (!PetRepo.isLoaded()) return 0;
        double sum = 0;
        for (int l = 1; l < level; l++) sum += PetRepo.costFor(pet.type(), pet.tier(), l);
        return sum;
    }

    /** Skin ids carry the PET_SKIN_ prefix on the market. */
    public static String skinId(String skin) {
        return skin.startsWith("PET_SKIN_") ? skin : "PET_SKIN_" + skin;
    }
}
