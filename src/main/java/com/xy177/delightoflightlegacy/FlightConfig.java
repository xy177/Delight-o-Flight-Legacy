package com.xy177.delightoflightlegacy;

import java.io.File;
import net.minecraftforge.common.config.Configuration;

final class FlightConfig {
    static int thunderDamage = 3;
    static boolean hurtPassiveMobs = true;
    static int stardropRecoveryTicks = 6000;

    static void load(File path) {
        Configuration config = new Configuration(path);
        config.load();
        thunderDamage = config.getInt("thunderDamage", "general", 3, 0, Integer.MAX_VALUE,
            "电弧每次命中的基础伤害。\nBase damage applied by each Arc hit.");
        hurtPassiveMobs = config.getBoolean("hurtPassiveMobs", "general", true,
            "电弧可伤害周围的被动生物。\nArc can hurt nearby passive creatures.");
        stardropRecoveryTicks = config.getInt("stardropRecoveryTicks", "general", 6000, 0, Integer.MAX_VALUE,
            "星之果实保护所需的晴朗露天夜间刻数。\nClear night ticks under open sky required to recharge Stardrop protection.");
        if (config.hasChanged()) {
            config.save();
        }
    }

    private FlightConfig() {
    }
}
