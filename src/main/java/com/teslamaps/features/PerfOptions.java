package com.teslamaps.features;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.registry.Feature;
import com.teslamaps.render.IrisCompat;
import com.teslamaps.render.MapTexture;
import com.teslamaps.utils.HypixelModApi;

/** Config rows for the performance / compat switches of w12-03. */
public final class PerfOptions {

    private PerfOptions() {}

    private static TeslaMapsConfig cfg() { return TeslaMapsConfig.get(); }

    public static void register() {
        if (cfg().irisCompat) IrisCompat.apply();
        HypixelModApi.register();

        Feature.of("PerfOptions")
                .config("Dev & Debug", b -> {
                    TeslaMapsConfig c = cfg();
                    b.label("Performance & Compat");
                    b.button("Toggle All Rendering (temporary)", GlobalRender::toggle)
                            .desc("All mod rendering off until pressed again, /tmap rendertoggle")
                            .tags("render", "disable", "conflict", "rendertoggle");
                    b.toggle("Quiet Hypixel Log Spam", () -> c.suppressLogSpam, v -> c.suppressLogSpam = v)
                            .desc("Drops common Hypixel warnings from latest.log")
                            .tags("log", "spam", "console");
                    b.toggle("Use Hypixel Mod API", () -> c.hypixelModApi, v -> c.hypixelModApi = v)
                            .desc(HypixelModApi.present()
                                    ? "Server type and party straight from Hypixel"
                                    : "Needs the Hypixel Mod API mod (not found)")
                            .tags("modapi", "location", "party");
                    b.toggle("Iris Shader Compat", () -> c.irisCompat, v -> {
                        c.irisCompat = v;
                        if (v) IrisCompat.apply();
                    }).desc(IrisCompat.irisLoaded()
                            ? "ESP draws with shader packs, turning off needs a restart"
                            : "Only does something with Iris installed (not found).")
                            .tags("iris", "shader");
                })
                .config("ESP", b -> {
                    TeslaMapsConfig c = cfg();
                    b.toggle("GPU Instanced Boxes", () -> c.espInstancing, v -> c.espInstancing = v)
                            .desc("Faster filled ESP boxes, turn off if they look wrong")
                            .tags("instancing", "performance", "fps");
                })
                .config("Map", b -> {
                    TeslaMapsConfig c = cfg();
                    b.toggle("Cache Map As Texture", () -> c.mapTextureCache, v -> {
                        c.mapTextureCache = v;
                        MapTexture.invalidate();
                    }).desc("Map repainted 4x a second, colors can lag 0.25 s")
                            .tags("performance", "fps", "texture");
                });
    }
}
