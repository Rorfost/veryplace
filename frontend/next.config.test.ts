import {
    PHASE_DEVELOPMENT_SERVER,
    PHASE_PRODUCTION_BUILD,
} from "next/constants";
import { expect, test } from "vitest";
import nextConfig from "./next.config";

test("pages named page.dev.tsx exist only while developing", () => {
    expect(nextConfig(PHASE_DEVELOPMENT_SERVER).pageExtensions).toContain(
        "dev.tsx",
    );
    expect(nextConfig(PHASE_PRODUCTION_BUILD).pageExtensions).toEqual([
        "tsx",
        "ts",
    ]);
});
