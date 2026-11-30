package com.teslamaps.adm;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Hooks the simulator mod (teslamaps-sim) fills in; defaults = no simulator installed. */
public final class SimBridge {
    public static final String ENTRYPOINT = "teslamaps-sim";

    public static volatile BooleanSupplier inSim = () -> false;
    public static volatile BooleanSupplier bossFight = () -> false;
    /** {name, class} per player, self first; null = no sim party. */
    public static volatile Supplier<List<String[]>> team = () -> null;

    private SimBridge() {}

    public static boolean inSim() { return inSim.getAsBoolean(); }

    public static boolean bossFight() { return bossFight.getAsBoolean(); }
}
