"use client";

import { PageHeading } from "@/components/page-heading";
import { useOpenPart } from "@/lib/use-open-part";
import { PageSection } from "@/components/page-section";
import { ButtonLink } from "@/components/ui/button-link";
import { AboutSection } from "./about-section";
import { DataSection } from "./data-section";
import { DeletionSection } from "./deletion-section";
import { DeviceSection } from "./device-section";
import { EmailSection } from "./email-section";
import { ImportSection } from "./import-section";
import { NoticeSection } from "./notice-section";
import { PasswordSection } from "./password-section";
import { SecurityActivitySection } from "./security-activity-section";
import { ThemePicker } from "./theme-picker";
import { TimeZoneSection } from "../time-zone/time-zone-section";

/** What the user prefers, who can open the account, and how to leave with everything. The name and username are in the profile. */
export function SettingsScreen() {
    useOpenPart();

    return (
        <>
            <PageHeading>Settings</PageHeading>

            <div className="mt-8 flex flex-col gap-10 md:gap-12">
                <PageSection
                    title="Profile"
                    help="Your photo, name and username, and who can see them."
                >
                    <ButtonLink href="/profile" variant="outline">
                        Edit profile
                    </ButtonLink>
                </PageSection>
                <ThemePicker />
                <TimeZoneSection />
                <EmailSection />
                <NoticeSection />
                <PasswordSection />
                <DeviceSection />
                <SecurityActivitySection />
                <ImportSection />
                <PageSection
                    title="App"
                    help="VeryPlace with its own icon, on your computer and your phone."
                >
                    <ButtonLink href="/download" variant="outline">
                        Get the app
                    </ButtonLink>
                </PageSection>
                <DataSection />
                <DeletionSection />
                <AboutSection />
            </div>
        </>
    );
}
