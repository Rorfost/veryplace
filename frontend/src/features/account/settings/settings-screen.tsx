"use client";

import { PageHeading } from "@/components/page-heading";
import { DeviceSection } from "./device-section";
import { EmailSection } from "./email-section";
import { PasswordSection } from "./password-section";
import { SecurityActivitySection } from "./security-activity-section";
import { ThemePicker } from "./theme-picker";

/** What the user prefers, and who can open the account. The name and username are in the profile. */
export function SettingsScreen() {
    return (
        <>
            <PageHeading>Settings</PageHeading>

            <div className="mt-8 flex flex-col gap-14 md:mt-10 md:gap-16">
                <ThemePicker />
                <EmailSection />
                <PasswordSection />
                <DeviceSection />
                <SecurityActivitySection />
            </div>
        </>
    );
}
