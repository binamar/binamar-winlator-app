// Created by Binamar, 2026-12: Global Stable / Performance Mode helper for Honor X7c (Snapdragon 685 / Adreno 610)
package com.winlator.container;

import com.winlator.box64.Box64Preset;
import com.winlator.core.EnvVars;
import com.winlator.core.KeyValueSet;

import java.util.Locale;

public abstract class PerformanceModeHelper {
    public static final String MODE_DEFAULT = "default";
    public static final String MODE_STABLE = "stable";
    public static final String MODE_PERFORMANCE = "performance";

    public static String normalize(String mode) {
        if (mode == null) return MODE_DEFAULT;
        String lower = mode.trim().toLowerCase(Locale.ENGLISH);
        if (MODE_STABLE.equals(lower)) return MODE_STABLE;
        if (MODE_PERFORMANCE.equals(lower)) return MODE_PERFORMANCE;
        return MODE_DEFAULT;
    }

    public static int toSpinnerIndex(String mode) {
        switch (normalize(mode)) {
            case MODE_STABLE:
                return 1;
            case MODE_PERFORMANCE:
                return 2;
            default:
                return 0;
        }
    }

    public static String fromSpinnerIndex(int index) {
        if (index == 1) return MODE_STABLE;
        if (index == 2) return MODE_PERFORMANCE;
        return MODE_DEFAULT;
    }

    public static String getDisplayName(String mode) {
        switch (normalize(mode)) {
            case MODE_STABLE:
                return "Stable";
            case MODE_PERFORMANCE:
                return "Performance";
            default:
                return "Default";
        }
    }

    public static String resolveBox64Preset(String mode, String configuredPreset) {
        String normalized = normalize(mode);
        if (MODE_STABLE.equals(normalized)) {
            return Box64Preset.CONSERVATIVE;
        }
        if (MODE_PERFORMANCE.equals(normalized)) {
            return Box64Preset.PERFORMANCE;
        }
        return configuredPreset != null && !configuredPreset.isEmpty() ? configuredPreset : Box64Preset.DEFAULT;
    }

    public static void applyRuntimeEnvVars(String mode, EnvVars envVars) {
        String normalized = normalize(mode);
        if (MODE_STABLE.equals(normalized)) {
            if (!envVars.has("DXVK_FRAME_RATE")) {
                envVars.put("DXVK_FRAME_RATE", "30");
            }
            if (!envVars.has("MESA_SHADER_CACHE_DISABLE")) {
                envVars.put("MESA_SHADER_CACHE_DISABLE", "false");
            }
        }
        else if (MODE_PERFORMANCE.equals(normalized)) {
            envVars.put("BOX64_DYNAREC_BIGBLOCK", "2");
            envVars.put("BOX64_DYNAREC_SAFEFLAGS", "0");
            envVars.put("BOX64_DYNAREC_FASTNAN", "1");
            envVars.put("BOX64_DYNAREC_FASTROUND", "1");
            envVars.put("BOX64_DYNAREC_CALLRET", "1");
            envVars.put("BOX64_DYNAREC_STRONGMEM", "0");
            if (!envVars.has("DXVK_FRAME_RATE")) {
                envVars.put("DXVK_FRAME_RATE", "60");
            }
        }
    }

    public static void applyRuntimeDXVKConfig(String mode, String dxwrapper, KeyValueSet dxvkConfig) {
        if (dxvkConfig == null || !DXWrappers.DXVK.equals(dxwrapper)) return;
        String normalized = normalize(mode);
        String existingFramerate = dxvkConfig.get("framerate", "0");
        if (existingFramerate.isEmpty() || "0".equals(existingFramerate)) {
            if (MODE_STABLE.equals(normalized)) {
                dxvkConfig.put("framerate", "30");
            }
            else if (MODE_PERFORMANCE.equals(normalized)) {
                dxvkConfig.put("framerate", "60");
            }
        }
    }
}
