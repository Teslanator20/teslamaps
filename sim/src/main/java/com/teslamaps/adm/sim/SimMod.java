package com.teslamaps.adm.sim;

import com.teslamaps.adm.Adm;
import com.teslamaps.adm.SimBridge;
import com.teslamaps.registry.FeatureRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

/** Entry of the simulator mod, run by TeslaMaps while it registers ADM. */
public final class SimMod implements Runnable {
    @Override
    public void run() {
        SimBridge.inSim = P3Sim::inSim;
        SimBridge.bossFight = () -> P3Sim.bridgeState() != null;
        SimBridge.team = SimMod::team;
        FeatureRegistry.category("ADM Simulator", Adm.SECTION, false);
        AdmSim.register();
    }

    private static List<String[]> team() {
        DungeonClass me = PartyClient.me;
        List<PartyClient.Mate> team = PartyClient.team;
        Minecraft mc = Minecraft.getInstance();
        if (me == null || team.isEmpty() || mc.player == null) return null;
        List<String[]> all = new ArrayList<>();
        all.add(new String[]{mc.player.getName().getString(), name(me)});
        for (PartyClient.Mate m : team) all.add(new String[]{m.name, name(m.clazz)});
        return all;
    }

    private static String name(DungeonClass c) {
        String n = c.name();
        if (c == DungeonClass.EMPTY) return n;
        return n.charAt(0) + n.substring(1).toLowerCase();
    }
}
