import { ButtonLink } from "@/components/ui/button-link";
import { SettingsSection } from "./settings-section";

export function SecurityActivitySection() {
    return (
        <SettingsSection
            title="Security activity"
            help="Your logins and the changes to your account in the last 90 days. Look here when you think that someone else was in your account."
        >
            <ButtonLink href="/settings/activity" variant="outline">
                Show activity
            </ButtonLink>
        </SettingsSection>
    );
}
