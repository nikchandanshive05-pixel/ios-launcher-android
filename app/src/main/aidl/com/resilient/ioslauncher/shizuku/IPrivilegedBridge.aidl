package com.resilient.ioslauncher.shizuku;

interface IPrivilegedBridge {
    int getUid();
    boolean setWifiEnabled(boolean enabled);
    boolean setMobileDataEnabled(boolean enabled);
    boolean setBluetoothEnabled(boolean enabled);
    boolean setAirplaneModeEnabled(boolean enabled);
    boolean setDarkModeEnabled(boolean enabled);
    boolean setAutoRotateEnabled(boolean enabled);
    boolean setDndEnabled(boolean enabled);
    boolean setLowPowerModeEnabled(boolean enabled);
    boolean setScreenBrightness(int value0To255);
    boolean expandStatusBarPanel(boolean settingsPanel);
    String getQuickSystemState();
    boolean setStatusBarIconBlacklist(String blacklistCsv);
    String getStatusBarIconBlacklist();
    boolean lockScreenNow();
    boolean uninstallPackageSilently(String packageName);
    boolean setAppHidden(String packageName, boolean hidden);
    boolean grantRuntimePermission(String packageName, String permission);
    boolean grantSpecialAppOp(String packageName, String appOp, String mode);
    boolean allowNotificationListener(String componentName);
    void destroy();
}
