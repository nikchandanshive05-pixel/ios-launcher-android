package com.resilient.ioslauncher.shizuku;

interface IPrivilegedBridge {
    int getUid();
    boolean setWifiEnabled(boolean enabled);
    boolean setMobileDataEnabled(boolean enabled);
    boolean setBluetoothEnabled(boolean enabled);
    boolean setAirplaneModeEnabled(boolean enabled);
    boolean setStatusBarIconBlacklist(String blacklistCsv);
    String getStatusBarIconBlacklist();
    boolean lockScreenNow();
    boolean uninstallPackageSilently(String packageName);
    boolean setAppHidden(String packageName, boolean hidden);
    boolean grantRuntimePermission(String packageName, String permission);
    void destroy();
}
