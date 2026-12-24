import react from "@vitejs/plugin-react";
import { defineConfig } from "vitest/config";

export default defineConfig({
    plugins: [react()],
    resolve: {
        tsconfigPaths: true,
    },
    test: {
        environment: "jsdom",
        include: ["src/**/*.test.{ts,tsx}", "*.test.ts"],
        setupFiles: ["./vitest.setup.ts"],
        restoreMocks: true,
        // Only stops a test that hangs. The first test of a file is slow on a busy computer.
        testTimeout: 15_000,
    },
});
