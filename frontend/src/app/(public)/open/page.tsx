import type { Metadata, Viewport } from "next";
import { OpeningApp } from "@/features/shell/opening-app";

export const metadata: Metadata = {
    title: "Opening",
    robots: { index: false },
};

/** The bar of the phone has the color of the page. It is "--vp-navy" in "branding/tokens.css". */
export const viewport: Viewport = { themeColor: "#1a2360" };

export default function Page() {
    return <OpeningApp />;
}
