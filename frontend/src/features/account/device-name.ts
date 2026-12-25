type BrowserAndSystem = { browser: string | null; system: string | null };

/** Such as "Chrome on Windows". */
export function toDeviceName({ browser, system }: BrowserAndSystem) {
    if (browser && system) {
        return `${browser} on ${system}`;
    }

    return browser ?? system ?? "Unknown device";
}
