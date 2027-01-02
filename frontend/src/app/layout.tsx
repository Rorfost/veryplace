import { Suspense } from "react";
import type { Metadata } from "next";
import { headers } from "next/headers";
import { QueryProvider } from "@/components/query-provider";
import { ThemeSync } from "@/components/theme-sync";
import { ConsoleGreeting } from "@/components/console-greeting";
import { AnnouncementBar } from "@/features/announcement/announcement-bar";
import { VisitCounter } from "@/features/visits/visit-counter";
import { fontClasses } from "@/lib/fonts";
import { keepInstallOfferScript } from "@/lib/early-install";
import { holdEarlySubmitScript } from "@/lib/early-submit";
import { applySavedThemeScript } from "@/lib/theme-script";
import { websiteAddress } from "@/lib/website-address";
import "./globals.css";

export const metadata: Metadata = {
    metadataBase: new URL(websiteAddress),
    title: {
        default: "VeryPlace",
        template: "%s | VeryPlace",
    },
    description:
        "Put anything together. Share it with one link. Notes, files, websites and tasks about one topic stand in one collection.",
    // For the preview in a chat. The picture is "opengraph-image.png".
    openGraph: { siteName: "VeryPlace", type: "website" },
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
            className={`${fontClasses} h-full antialiased`}
            // The script below sets the theme on this element before React starts.
            suppressHydrationWarning
        >
            <head>
                <script
                    nonce={nonce}
                    // Browsers hide the code from JavaScript, so React would see a difference.
                    suppressHydrationWarning
                    dangerouslySetInnerHTML={{
                        __html:
                            applySavedThemeScript +
                            holdEarlySubmitScript +
                            keepInstallOfferScript,
                    }}
                />
            </head>
            <body className="flex min-h-full flex-col">
                <QueryProvider>
                    <AnnouncementBar />
                    {children}
                </QueryProvider>
                <ThemeSync />
                <VisitCounter />
                <ConsoleGreeting />
            </body>
        </html>
    );
}
