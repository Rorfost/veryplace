import "@testing-library/jest-dom/vitest";
import { cleanup } from "@testing-library/react";
import { afterEach, beforeEach, vi } from "vitest";
import { installDeviceTheme } from "@/test/device-theme";

// The test browser has no layout, so nothing in it changes its size.
vi.stubGlobal(
    "ResizeObserver",
    class {
        observe() {}
        unobserve() {}
        disconnect() {}
    },
);

beforeEach(() => {
    installDeviceTheme();
});

afterEach(() => {
    cleanup();
    localStorage.clear();

    document.documentElement.className = "";
    delete document.documentElement.dataset.theme;
});
