import type { NextConfig } from "next";

const nextConfig: NextConfig = {
    // Creates a small self-contained server for the Docker image.
    output: "standalone",
    // The rules for this repo are in the root AGENTS.md, so "next dev" must not create another one.
    agentRules: false,
    experimental: {
        agentUpgrade: false,
    },
    cacheComponents: true,
    partialPrefetching: true,
    turbopack: {
        rules: {
            "*.css": {
                loaders: ["@tailwindcss/turbopack"],
                as: "*.css",
            },
        },
    },
};

export default nextConfig;
