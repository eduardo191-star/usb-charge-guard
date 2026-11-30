# Keep Shizuku binders and the AIDL stub intact.
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }
-keep class io.github.eduardo191.usbchargeguard.IUsbGuard { *; }
-keep class io.github.eduardo191.usbchargeguard.IUsbGuard$Stub { *; }
-keep class io.github.eduardo191.usbchargeguard.UsbGuardService { *; }
-keep class io.github.eduardo191.usbchargeguard.AccessorySinkActivity { *; }
-dontwarn rikka.shizuku.**
