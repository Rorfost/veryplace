import type { Metadata } from "next";
import { Bricolage_Grotesque, Figtree } from "next/font/google";
import { ThemeSync } from "@/components/theme-sync";
import { applySavedThemeScript } from "@/lib/theme-script";
import "./globals.css";

const bricolage = Bricolage_Grotesque({
    variable: "--font-bricolage",
    subsets: ["latin"],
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

export default function RootLayout({ children }: LayoutProps<"/">) {
    return (
        <html
            lang="en"
            className={`${bricolage.variable} ${figtree.variable} h-full antialiased`}
            // The script below sets the theme on this element before React starts.
            suppressHydrationWarning
        >
            <head>
                <script
                    dangerouslySetInnerHTML={{ __html: applySavedThemeScript }}
                />
            </head>
            <body className="flex min-h-full flex-col">
                {children}
                <ThemeSync />
            </body>
        </html>
    );
}
