"use client";

import { useLayoutEffect } from "react";
import { MessagePage } from "@/components/message";
import { PageError } from "@/components/page-error";
import { fontClasses } from "@/lib/fonts";
import { reloadPage } from "@/lib/fresh-page";
import { showSavedTheme } from "@/lib/theme";
import "./globals.css";

/** The last help, when even the root layout failed. It takes the place of the whole page. */
export default function GlobalError() {
    useLayoutEffect(showSavedTheme, []);

    return (
        <html lang="en" className={`${fontClasses} h-full antialiased`}>
            <body className="flex min-h-full flex-col">
                <title>This page did not open | VeryPlace</title>

                <MessagePage>
                    <PageError
                        retry={reloadPage}
                        otherPage={{ address: "/", name: "home page" }}
                    />
                </MessagePage>
            </body>
        </html>
    );
}
