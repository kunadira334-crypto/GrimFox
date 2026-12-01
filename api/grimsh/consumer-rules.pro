# Hidden APIs (ActivityThread, IActivityManager, ServiceManager…): compiled against stubs, given
# by the framework on the device; they're never in the APK, so R8 can't find them.
-dontwarn android.app.**
-dontwarn android.content.**
-dontwarn android.os.**
-dontwarn android.view.**
-dontwarn android.hardware.**
-dontwarn android.permission.**
-dontwarn android.ddm.**
-dontwarn com.android.internal.**

# GrimShellService: app_process starts the remote side by name, which makes the service by name.
-keep class com.grimfox.shell.ShellServiceRemote {
    public static void main(java.lang.String[]);
}
-keep class * extends com.grimfox.shell.GrimShellService {
    <init>();
}

# libgrimsh.so starts this by name through app_process.
-keep class com.grimfox.shell.Bootstrap {
    public static void main(java.lang.String[]);
}
