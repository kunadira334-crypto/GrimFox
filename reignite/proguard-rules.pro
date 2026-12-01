# The igniter's own dex, libgrimreignite.so (see igniterDex in build.gradle.kts): app_process
# starts Igniter.main, and R8 keeps only what that reaches.
-keep class com.grimfox.reignite.Igniter {
    public static void main(java.lang.String[]);
}

-allowaccessmodification
-repackageclasses

# Hidden framework classes (DdmHandleAppName) are there at runtime.
-dontwarn **
