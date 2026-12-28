import { PageSection } from "@/components/page-section";
import { ButtonLink } from "@/components/ui/button-link";

/** Only the way to the page that explains it. */
export function DeletionSection() {
    return (
        <PageSection
            id="delete-account"
            title="Delete account"
            help="First you see what happens. After it, you can still bring your account back for 30 days."
        >
            <ButtonLink href="/settings/delete-account" variant="outline">
                Delete my account
            </ButtonLink>
        </PageSection>
    );
}
