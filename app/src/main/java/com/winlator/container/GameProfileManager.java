// Created by Binamar, 2026-12: Per-game profile export/import (.json) and Honor X7c / VBFI presets
package com.winlator.container;

import android.content.Context;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Environment;

import com.winlator.box64.Box64Preset;
import com.winlator.core.DefaultVersion;
import com.winlator.core.FileUtils;
import com.winlator.core.StringUtils;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.nio.charset.StandardCharsets;

public abstract class GameProfileManager {
    public static final String ASSET_VBFI_PROFILE = "profiles/vbfi.json";

    public static File getProfilesExportDir() {
        File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        return new File(downloadsDir, "Winlator/profiles");
    }

    public static JSONObject createProfileJson(
            String name,
            String performanceMode,
            String screenSize,
            String graphicsDriver,
            String graphicsDriverConfig,
            String dxwrapper,
            String dxwrapperConfig,
            String audioDriver,
            String audioDriverConfig,
            String box64Preset,
            String wincomponents,
            String envVars,
            String execArgs,
            boolean forceFullscreen,
            int dinputMapperType
    ) throws JSONException {
        JSONObject data = new JSONObject();
        data.put("name", name != null ? name : "");
        data.put("performanceMode", PerformanceModeHelper.normalize(performanceMode));
        data.put("screenSize", screenSize != null ? screenSize : Container.DEFAULT_SCREEN_SIZE);
        data.put("graphicsDriver", graphicsDriver != null ? graphicsDriver : "");
        data.put("graphicsDriverConfig", graphicsDriverConfig != null ? graphicsDriverConfig : "");
        data.put("dxwrapper", dxwrapper != null ? dxwrapper : Container.DEFAULT_DXWRAPPER);
        data.put("dxwrapperConfig", dxwrapperConfig != null ? dxwrapperConfig : "");
        data.put("audioDriver", audioDriver != null ? audioDriver : Container.DEFAULT_AUDIO_DRIVER);
        data.put("audioDriverConfig", audioDriverConfig != null ? audioDriverConfig : "");
        data.put("box64Preset", box64Preset != null ? box64Preset : Box64Preset.DEFAULT);
        data.put("wincomponents", wincomponents != null ? wincomponents : Container.DEFAULT_WINCOMPONENTS);
        data.put("envVars", envVars != null ? envVars : "");
        data.put("execArgs", execArgs != null ? execArgs : "");
        data.put("forceFullscreen", forceFullscreen);
        data.put("dinputMapperType", dinputMapperType);
        return data;
    }

    public static File exportProfile(Context context, String name, JSONObject data) {
        if (context == null || data == null) return null;
        File dir = getProfilesExportDir();
        if (!dir.isDirectory() && !dir.mkdirs()) return null;

        String safeName = StringUtils.clearReservedChars(name != null ? name.trim() : "");
        if (safeName.isEmpty()) safeName = "game_profile";
        File outFile = new File(dir, safeName + ".json");
        try {
            if (FileUtils.writeString(outFile, data.toString(2))) {
                MediaScannerConnection.scanFile(context, new String[]{outFile.getAbsolutePath()}, null, null);
                return outFile;
            }
        }
        catch (JSONException e) {
            return null;
        }
        return null;
    }

    public static JSONObject importProfile(Context context, Uri uri) {
        if (context == null || uri == null) return null;
        String raw = FileUtils.readString(context, uri);
        if (raw == null || raw.trim().isEmpty()) return null;
        try {
            JSONObject obj = new JSONObject(raw);
            if (!obj.has("screenSize") && !obj.has("graphicsDriver") && !obj.has("dxwrapper")
                    && !obj.has("performanceMode") && !obj.has("box64Preset") && !obj.has("wincomponents")) {
                return null;
            }
            return obj;
        }
        catch (JSONException e) {
            return null;
        }
    }

    public static JSONObject createStablePreset(Context context) {
        try {
            JSONObject data = new JSONObject();
            data.put("name", "Stable (Honor X7c)");
            data.put("performanceMode", PerformanceModeHelper.MODE_STABLE);
            data.put("screenSize", Container.DEFAULT_SCREEN_SIZE);
            data.put("graphicsDriver", GraphicsDrivers.getDefaultDriver(context));
            data.put("graphicsDriverConfig", "version=" + DefaultVersion.TURNIP + ",maxDeviceMemory=0,directRendering=1,presentMode=1|");
            data.put("dxwrapper", DXWrappers.DXVK);
            data.put("dxwrapperConfig", "version=" + DefaultVersion.MINOR_DXVK + ",framerate=30,maxDeviceMemory=0|");
            data.put("audioDriver", AudioDrivers.ALSA);
            data.put("box64Preset", Box64Preset.CONSERVATIVE);
            return data;
        }
        catch (JSONException e) {
            return null;
        }
    }

    public static JSONObject createPerformancePreset(Context context) {
        try {
            JSONObject data = new JSONObject();
            data.put("name", "Performance (Honor X7c)");
            data.put("performanceMode", PerformanceModeHelper.MODE_PERFORMANCE);
            data.put("screenSize", "960x544");
            data.put("graphicsDriver", GraphicsDrivers.getDefaultDriver(context));
            data.put("graphicsDriverConfig", "version=" + DefaultVersion.TURNIP + ",maxDeviceMemory=0,directRendering=1,presentMode=0|");
            data.put("dxwrapper", DXWrappers.DXVK);
            data.put("dxwrapperConfig", "version=" + DefaultVersion.MAJOR_DXVK + ",framerate=60,maxDeviceMemory=0|");
            data.put("audioDriver", AudioDrivers.ALSA);
            data.put("box64Preset", Box64Preset.PERFORMANCE);
            return data;
        }
        catch (JSONException e) {
            return null;
        }
    }

    public static JSONObject loadBundledVbfiPreset(Context context) {
        if (context == null) return null;
        byte[] bytes = FileUtils.read(context, ASSET_VBFI_PROFILE);
        if (bytes == null || bytes.length == 0) return null;
        try {
            return new JSONObject(new String(bytes, StandardCharsets.UTF_8));
        }
        catch (JSONException e) {
            return null;
        }
    }
}
