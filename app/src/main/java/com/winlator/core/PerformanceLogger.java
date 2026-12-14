// Created by Binamar, 2026-12: Session Performance Logger for Winlator X7c (Honor X7c diagnostics)
package com.winlator.core;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.MediaScannerConnection;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.SystemClock;

import com.winlator.widget.FrameRating;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class PerformanceLogger {
    private static final long SAMPLE_INTERVAL_SECONDS = 2L;
    private final Context context;
    private ScheduledExecutorService executor;
    private BufferedWriter writer;
    private File logFile;
    private FrameRating frameRating;
    private long startTimeMs;
    private long prevCpuTotal = -1;
    private long prevCpuIdle = -1;
    private volatile boolean running = false;

    public PerformanceLogger(Context context) {
        this.context = context.getApplicationContext();
    }

    public boolean isRunning() {
        return running;
    }

    public File getLogFile() {
        return logFile;
    }

    public synchronized boolean start(
            String sessionLabel,
            String performanceMode,
            String graphicsDriverInfo,
            String dxWrapperInfo,
            String box64Info,
            EnvVars effectiveEnvVars,
            FrameRating frameRating
    ) {
        if (running) return true;

        File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        File logDir = new File(downloadsDir, "Winlator/perf_logs");
        if (!logDir.isDirectory() && !logDir.mkdirs()) return false;

        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ENGLISH).format(new Date());
        logFile = new File(logDir, "Winlator_Perf_" + timestamp + ".txt");

        try {
            writer = new BufferedWriter(new FileWriter(logFile, false));
            this.frameRating = frameRating;
            this.startTimeMs = SystemClock.elapsedRealtime();
            this.prevCpuTotal = -1;
            this.prevCpuIdle = -1;

            String isoTime = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ENGLISH).format(new Date());
            String abi = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : "unknown";

            writer.write("=== Winlator X7c (Unofficial) Performance Log ===\n");
            writer.write("Started: " + isoTime + "\n");
            writer.write("Device: " + Build.MANUFACTURER + " " + Build.MODEL + " (Hardware: " + Build.HARDWARE + ", ABI: " + abi + ")\n");
            writer.write("Android: API " + Build.VERSION.SDK_INT + " (" + Build.VERSION.RELEASE + ")\n");
            writer.write("Session: " + (sessionLabel != null ? sessionLabel : "Container") + "\n");
            writer.write("Performance Mode: " + (performanceMode != null ? performanceMode : "default") + "\n");
            writer.write("Graphics Driver: " + (graphicsDriverInfo != null ? graphicsDriverInfo : "unknown") + "\n");
            writer.write("DX Wrapper: " + (dxWrapperInfo != null ? dxWrapperInfo : "unknown") + "\n");
            writer.write("Box64: " + (box64Info != null ? box64Info : "unknown") + "\n");
            writer.write("EnvVars: " + (effectiveEnvVars != null ? effectiveEnvVars.toString() : "") + "\n");
            writer.write("--- Samples (interval: " + SAMPLE_INTERVAL_SECONDS + "s) ---\n");
            writer.write("Elapsed(s) | FPS | CPU(%) | MaxClk | Temp(Bat/SoC) | RAM(Used/Total)\n");
            writer.flush();

            running = true;
            executor = Executors.newSingleThreadScheduledExecutor();
            executor.scheduleAtFixedRate(this::writeSampleSafely, SAMPLE_INTERVAL_SECONDS, SAMPLE_INTERVAL_SECONDS, TimeUnit.SECONDS);
            return true;
        }
        catch (IOException e) {
            closeWriterQuietly();
            return false;
        }
    }

    public synchronized File stop() {
        if (!running) return logFile;
        running = false;

        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }

        if (writer != null) {
            try {
                long elapsedSec = Math.max(0L, (SystemClock.elapsedRealtime() - startTimeMs) / 1000L);
                writer.write("=== Session Ended (Duration: " + elapsedSec + "s) ===\n");
                writer.flush();
            }
            catch (IOException e) {}
            closeWriterQuietly();
        }

        if (logFile != null && logFile.isFile()) {
            MediaScannerConnection.scanFile(context, new String[]{logFile.getAbsolutePath()}, null, null);
        }
        return logFile;
    }

    private synchronized void writeSampleSafely() {
        if (!running || writer == null) return;
        try {
            long elapsedSec = Math.max(0L, (SystemClock.elapsedRealtime() - startTimeMs) / 1000L);
            float fps = frameRating != null ? frameRating.getLastFPS() : 0.0f;
            String cpuLoad = readCpuLoadPercent();
            String maxClk = readMaxClockFormatted();
            String temp = readTemperatures();
            String ram = readRamUsage();

            writer.write(String.format(
                    Locale.ENGLISH,
                    "%4ds | %5.1f | %6s | %9s | %15s | %s\n",
                    elapsedSec, fps, cpuLoad, maxClk, temp, ram
            ));
            writer.flush();
        }
        catch (Exception e) {}
    }

    private String readCpuLoadPercent() {
        try (BufferedReader reader = new BufferedReader(new FileReader("/proc/stat"))) {
            String line = reader.readLine();
            if (line != null && line.startsWith("cpu ")) {
                String[] tokens = line.trim().split("\\s+");
                if (tokens.length >= 5) {
                    long user = Long.parseLong(tokens[1]);
                    long nice = Long.parseLong(tokens[2]);
                    long system = Long.parseLong(tokens[3]);
                    long idle = Long.parseLong(tokens[4]);
                    long iowait = tokens.length > 5 ? Long.parseLong(tokens[5]) : 0;
                    long irq = tokens.length > 6 ? Long.parseLong(tokens[6]) : 0;
                    long softirq = tokens.length > 7 ? Long.parseLong(tokens[7]) : 0;
                    long steal = tokens.length > 8 ? Long.parseLong(tokens[8]) : 0;

                    long totalIdle = idle + iowait;
                    long total = user + nice + system + totalIdle + irq + softirq + steal;

                    if (prevCpuTotal >= 0 && total > prevCpuTotal) {
                        long totalDiff = total - prevCpuTotal;
                        long idleDiff = totalIdle - prevCpuIdle;
                        float usage = Math.max(0f, Math.min(100f, ((totalDiff - idleDiff) * 100.0f) / totalDiff));
                        prevCpuTotal = total;
                        prevCpuIdle = totalIdle;
                        return String.format(Locale.ENGLISH, "%.1f%%", usage);
                    }
                    prevCpuTotal = total;
                    prevCpuIdle = totalIdle;
                    return "--";
                }
            }
        }
        catch (Exception e) {}
        return "N/A";
    }

    private String readMaxClockFormatted() {
        try {
            short[] clocks = CPUStatus.getCurrentClockSpeeds();
            int maxClock = 0;
            for (short c : clocks) maxClock = Math.max(maxClock, c);
            return maxClock > 0 ? CPUStatus.formatClockSpeed(maxClock) : "N/A";
        }
        catch (Exception e) {
            return "N/A";
        }
    }

    private String readTemperatures() {
        String batTempStr = "N/A";
        try {
            Intent batteryIntent = context.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (batteryIntent != null) {
                int rawTemp = batteryIntent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Integer.MIN_VALUE);
                if (rawTemp != Integer.MIN_VALUE) {
                    batTempStr = String.format(Locale.ENGLISH, "%.1fC", rawTemp / 10.0f);
                }
            }
        }
        catch (Exception e) {}

        int socTemp = 0;
        try {
            socTemp = CPUStatus.getTemperature();
        }
        catch (Exception e) {}
        String socTempStr = socTemp > 0 ? socTemp + "C" : "N/A";

        return "Bat:" + batTempStr + "/SoC:" + socTempStr;
    }

    private String readRamUsage() {
        try {
            ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(mi);
                long used = mi.totalMem - mi.availMem;
                return StringUtils.formatBytes(used, false) + "/" + StringUtils.formatBytes(mi.totalMem);
            }
        }
        catch (Exception e) {}
        return "N/A";
    }

    private void closeWriterQuietly() {
        if (writer != null) {
            try {
                writer.close();
            }
            catch (IOException e) {}
            writer = null;
        }
    }
}
