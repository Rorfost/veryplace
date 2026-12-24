import { Suspense } from "react";
import type { Metadata } from "next";
import { Bricolage_Grotesque, Figtree } from "next/font/google";
import { headers } from "next/headers";
import { QueryProvider } from "@/components/query-provider";
import { ThemeSync } from "@/components/theme-sync";
import { applySavedThemeScript } from "@/lib/theme-script";
import "./globals.css";

const bricolage = Bricolage_Grotesque({
    variable: "--font-bricolage",
    subsets: ["latin"],
    // Large headings get narrower letters with finer details. Browsers do this by themselves.
    axes: ["opsz"],
});

const figtree = Figtree({
    variable: "--font-figtree",
    subsets: ["latin"],
});

export const metadata: Metadata = {
    title: {
        default: "VeryPlace",
        template: "%s | VeryPlace",
    },
    description:
        "The very place for everything. Save your things, find them quickly and share them safely.",
};

/**
 * Every visit has its own code for scripts (see "proxy.ts"), so the server makes every page when
 * someone opens it. The empty Suspense tells Next.js that it cannot prepare any part before.
 */
export default function RootLayout({ children }: LayoutProps<"/">) {
    return (
        <Suspense>
            <HtmlPage>{children}</HtmlPage>
        </Suspense>
    );
}

async function HtmlPage({ children }: { children: React.ReactNode }) {
    const nonce = (await headers()).get("x-nonce") ?? undefined;

    return (
        <html
            lang="en"
            // Links on a page scroll smoothly, and a new page starts at the top at once.
            data-scroll-behavior="smooth"
            className={`${bricolage.variable} ${figtree.variable} h-full antialiased`}
            // The script below sets the theme on this element before React starts.
            suppressHydrationWarning
        >
            <head>
                <script
                    nonce={nonce}
                    // Browsers hide the code from JavaScript, so React would see a difference.
                    suppressHydrationWarning
                    dangerouslySetInnerHTML={{ __html: applySavedThemeScript }}
                />
            </head>
            <body className="flex min-h-full flex-col">
                <QueryProvider>{children}</QueryProvider>
                <ThemeSync />
            </body>
        </html>
    );
}
