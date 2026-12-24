import "@testing-library/jest-dom/vitest";
import { cleanup } from "@testing-library/react";
import { afterEach, beforeEach } from "vitest";
import { installDeviceTheme } from "@/test/device-theme";

beforeEach(() => {
    installDeviceTheme();
});

afterEach(() => {
    cleanup();
    localStorage.clear();

    document.documentElement.className = "";
    delete document.documentElement.dataset.theme;
});
