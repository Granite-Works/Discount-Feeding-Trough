package com.polymer.feedingtrough.util;

import org.geysermc.floodgate.api.FloodgateApi;
import org.geysermc.geyser.api.GeyserApi;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Bedrock detection: Floodgate first, then Geyser {@code connectionByUuid}, then optional {@code isBedrockPlayer} via
 * reflection (API differs by Geyser version). All lookups are guarded so missing optional mods never crash.
 */
public final class BedrockPlayerHelper {
    private static final Method GEYSER_IS_BEDROCK = resolveGeyserIsBedrock();

    private BedrockPlayerHelper() {
    }

    private static Method resolveGeyserIsBedrock() {
        try {
            Method m = GeyserApi.class.getMethod("isBedrockPlayer", UUID.class);
            m.setAccessible(true);
            return m;
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    public static boolean isBedrockPlayer(UUID uuid) {
        try {
            FloodgateApi floodgate = FloodgateApi.getInstance();
            if (floodgate != null && floodgate.isFloodgatePlayer(uuid)) {
                return true;
            }
        } catch (Throwable ignored) {
        }
        try {
            GeyserApi geyser = GeyserApi.api();
            if (geyser == null) {
                return false;
            }
            if (geyser.connectionByUuid(uuid) != null) {
                return true;
            }
            if (GEYSER_IS_BEDROCK != null) {
                Object r = GEYSER_IS_BEDROCK.invoke(geyser, uuid);
                return r instanceof Boolean b && b;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }
}
