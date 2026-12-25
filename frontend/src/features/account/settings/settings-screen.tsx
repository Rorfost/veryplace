"use client";

import { PageHeading } from "@/components/page-heading";
import { ThemePicker } from "./theme-picker";

/** What the user prefers. Who the user is, such as the name, is in the profile. */
export function SettingsScreen() {
    return (
        <>
            <PageHeading>Settings</PageHeading>

            <div className="mt-8 md:mt-10">
                <ThemePicker />
            </div>
        </>
    );
}
