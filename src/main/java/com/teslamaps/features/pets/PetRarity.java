package com.teslamaps.features.pets;

public final class PetRarity {

    public static final String[] ORDER = {"COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC",
            "DIVINE", "SPECIAL", "VERY_SPECIAL"};
    private static final int MYTHIC = 5;

    private PetRarity() {}

    /** Index in ORDER, -1 when unknown. */
    public static int ordinal(String rarity) {
        if (rarity == null) return -1;
        for (int i = 0; i < ORDER.length; i++) if (ORDER[i].equalsIgnoreCase(rarity)) return i;
        return -1;
    }

    /** One step up (Tier Boost, Kat), never past MYTHIC; null when there is none. */
    public static String next(String rarity) {
        int i = ordinal(rarity);
        return i >= 0 && i < MYTHIC ? ORDER[i + 1] : null;
    }

    public static String code(String rarity) {
        if (rarity == null) return "§7";
        return switch (rarity.toUpperCase(java.util.Locale.ROOT)) {
            case "COMMON" -> "§f";
            case "UNCOMMON" -> "§a";
            case "RARE" -> "§9";
            case "EPIC" -> "§5";
            case "LEGENDARY" -> "§6";
            case "MYTHIC" -> "§d";
            case "DIVINE" -> "§b";
            case "SPECIAL" -> "§c";
            case "VERY_SPECIAL" -> "§4";
            default -> "§7";
        };
    }
}
