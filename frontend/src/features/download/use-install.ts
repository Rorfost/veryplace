import { useEffect, useState, useSyncExternalStore } from "react";
import { INSTALL_CHANGE } from "@/lib/early-install";
import { type Device, findDevice } from "./device";

const APP_WINDOW = "(display-mode: standalone)";

function watchOffer(onChange: () => void) {
    window.addEventListener(INSTALL_CHANGE, onChange);

    return () => window.removeEventListener(INSTALL_CHANGE, onChange);
}

const noChanges = () => () => {};

/** Where the visitor is, and if the browser can install the app with a button. */
export function useInstall(deviceFromServer: Device) {
    const device = useSyncExternalStore(
        noChanges,
        () => findDevice(navigator.userAgent, navigator.maxTouchPoints),
        () => deviceFromServer,
    );
    const isInApp = useSyncExternalStore(
        noChanges,
        () => window.matchMedia(APP_WINDOW).matches,
        () => false,
    );
    const offer = useSyncExternalStore(
        watchOffer,
        () => window.installOffer,
        () => undefined,
    );
    const [isInstalled, setIsInstalled] = useState(false);

    useEffect(() => {
        const sayInstalled = () => setIsInstalled(true);
        window.addEventListener("appinstalled", sayInstalled);

        return () => window.removeEventListener("appinstalled", sayInstalled);
    }, []);

    /** Returns false when the browser has no window for it, so the visitor needs the steps. */
    function install() {
        if (!offer) {
            return false;
        }

        // Each offer works only one time. After a "no", the browser sends a new one.
        delete window.installOffer;
        window.dispatchEvent(new Event(INSTALL_CHANGE));
        // It fails only when the browser changed its mind, and then the next click shows the steps.
        offer.prompt().catch(() => {});

        return true;
    }

    return { device, isInApp, isInstalled, install };
}
