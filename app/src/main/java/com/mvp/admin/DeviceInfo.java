package com.mvp.admin;

/** Ek device ki poori details (UserLogsData.php se). */
public class DeviceInfo {
    public String androidId = "";
    public String deviceName = "—";      // DeviceName (brand/model)
    public String androidVersion = "—";  // AndroidVersion
    public String gmail = "—";           // GoogleGmail
    public String googleName = "—";      // GoogleName
    public String cpuName = "—";         // CpuName
    public String cpuTemp = "—";         // CpuTemp
    public String batteryLevel = "—";    // BatteryLevel
    public String batteryTemp = "—";     // BatteryTemp
    public String isCharging = "—";      // IsCharging
    public String totalRam = "—";        // TotalRam
    public String freeRam = "—";         // FreeRam
    public String usedRam = "—";         // UsedRam
    public String networkType = "—";     // NetworkType
    public String timesOpened = "—";     // TimesOpened
    public String appVersion = "—";      // AppVersionName
    public String lastCrash = "";        // LastCrashLog
    public boolean hasDetails = false;   // USERLOGS mein entry thi ya nahi
}
