import { afterEach, expect, test, vi } from "vitest";

afterEach(() => {
    vi.unstubAllEnvs();
    vi.resetModules();
});

test.each([
    ["the address on your own computer", undefined, "http://localhost:8080"],
    ["the address from the settings", "http://backend:9000", undefined],
])(
    "the browser and the pages use one backend: %s",
    async (_, setting, fallback) => {
        vi.stubEnv("BACKEND_ADDRESS", setting);

        const { default: config } = await import("./next.config");
        const address = setting ?? fallback;

        expect(await config.rewrites?.()).toEqual([
            { source: "/api/:path*", destination: `${address}/api/:path*` },
        ]);
        expect(config.env).toMatchObject({ BACKEND_ADDRESS: address });
    },
);
