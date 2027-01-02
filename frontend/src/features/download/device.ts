/** What decides how the app gets onto a device: its system, and sometimes its browser. */
export type Device = "computer" | "android" | "iphone" | "mac-safari";

/** @param touchPoints how many fingers the screen knows. Only the browser can tell, and not the server */
export function findDevice(userAgent: string, touchPoints = 0): Device {
    if (/android/i.test(userAgent)) {
        return "android";
    }

    // An iPad says that it is a Mac, but no Mac has a screen for fingers.
    if (
        /iphone|ipad|ipod/i.test(userAgent) ||
        (/macintosh/i.test(userAgent) && touchPoints > 1)
    ) {
        return "iphone";
    }

    // Chrome and Edge also have the word "Safari" in their names.
    const isSafari =
        /safari/i.test(userAgent) && !/chrome|chromium/i.test(userAgent);

    return /macintosh/i.test(userAgent) && isSafari ? "mac-safari" : "computer";
}
