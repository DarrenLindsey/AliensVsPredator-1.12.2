package org.avp.entity.joe;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Method;

/** Reads the installed mod's constructor energy setting without linking AVP to NeoSync. */
final class NeoSyncConstructorPower {
    private static final int DEFAULT_REQUIREMENT = 256_000;
    private static Method instance;
    private static Method requirement;
    private static boolean resolved;

    private NeoSyncConstructorPower() {}

    static int forNewJob() {
        try {
            if (!resolved) {
                resolved = true;
                var config = Class.forName("com.breakinblocks.neosync.common.config.SyncConfig");
                instance = config.getMethod("getInstance");
                requirement = config.getMethod("shellConstructorEnergyRequirement");
            }
            if (requirement != null && requirement.invoke(instance.invoke(null)) instanceof Number value) {
                return (int)Math.clamp(value.longValue(), 1L, Integer.MAX_VALUE);
            }
        } catch (ReflectiveOperationException | LinkageError failure) {
            requirement = null;
            LogUtils.getLogger().warn("NeoSync constructor energy setting unavailable; using {} FE for Joes", DEFAULT_REQUIREMENT, failure);
        }
        return DEFAULT_REQUIREMENT;
    }
}

