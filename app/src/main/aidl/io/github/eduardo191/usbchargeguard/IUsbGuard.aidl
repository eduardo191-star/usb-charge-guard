// IUsbGuard.aidl
package io.github.eduardo191.usbchargeguard;

interface IUsbGuard {
    /** Runs `svc usb setFunctions` (charging only) and returns the new state. */
    String forceChargeOnly();

    /** Returns the current USB function list, e.g. "accessory" or "". */
    String currentFunctions();

    /** Executes an arbitrary shell command as the Shizuku uid. */
    String exec(String command);
}
