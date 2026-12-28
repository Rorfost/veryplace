import { act } from "@testing-library/react";
import { useSyncExternalStore } from "react";

/*
 * Next.js follows the address of the browser. This does the same:
 * vi.mock("next/navigation", () => import("@/test/next-address"));
 */

const listeners = new Set<() => void>();

for (const change of ["pushState", "replaceState"] as const) {
    const original = window.history[change].bind(window.history);

    window.history[change] = (...values) => {
        original(...values);
        act(() => listeners.forEach((listener) => listener()));
    };
}

function subscribe(listener: () => void) {
    listeners.add(listener);

    return () => listeners.delete(listener);
}

export const usePathname = () =>
    useSyncExternalStore(subscribe, () => window.location.pathname);

export const useSearchParams = () =>
    new URLSearchParams(
        useSyncExternalStore(subscribe, () => window.location.search),
    );
