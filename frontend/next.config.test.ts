import {
    PHASE_DEVELOPMENT_SERVER,
    PHASE_PRODUCTION_BUILD,
} from "next/constants";
import { afterEach, expect, test, vi } from "vitest";
import nextConfig from "./next.config";

afterEach(() => {
    vi.unstubAllEnvs();
});

test("pages named page.dev.tsx exist only while developing", () => {
    expect(nextConfig(PHASE_DEVELOPMENT_SERVER).pageExtensions).toContain(
        "dev.tsx",
    );
    expect(nextConfig(PHASE_PRODUCTION_BUILD).pageExtensions).toEqual([
        "tsx",
        "ts",
    ]);
});

test.each([
    ["the address on your own computer", undefined, "http://localhost:8080"],
    ["the address from the settings", "http://backend:9000", undefined],
])("sends API requests on to the backend: %s", async (_, setting, fallback) => {
    vi.stubEnv("BACKEND_ADDRESS", setting);

    const rewrites = await nextConfig(PHASE_PRODUCTION_BUILD).rewrites?.();

    expect(rewrites).toEqual([
        {
            source: "/api/:path*",
            destination: `${setting ?? fallback}/api/:path*`,
        },
    ]);
});
