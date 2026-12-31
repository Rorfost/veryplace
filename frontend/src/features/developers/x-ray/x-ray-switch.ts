import { useSyncExternalStore } from "react";
import { keepRequestsForWatcher } from "@/lib/request-log";
import { withStorage } from "@/lib/storage";

/** Only this browser remembers it. */
const KEY = "veryplace-x-ray";

const listeners = new Set<() => void>();

const isOn = () =>
    withStorage((storage) => storage.getItem(KEY) !== null) ?? false;

if (isOn()) {
    keepRequestsForWatcher();
}

function subscribe(listener: () => void) {
    listeners.add(listener);

    return () => listeners.delete(listener);
}

export function setXRay(shouldBeOn: boolean) {
    withStorage((storage) =>
        shouldBeOn ? storage.setItem(KEY, "on") : storage.removeItem(KEY),
    );
    listeners.forEach((listener) => listener());
}

/** The server cannot know it, so a page starts without X-ray. */
export const useIsXRayOn = () =>
    useSyncExternalStore(subscribe, isOn, () => false);
