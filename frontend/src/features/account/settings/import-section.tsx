import { PageSection } from "@/components/page-section";
import { ButtonLink } from "@/components/ui/button-link";

/** How things from other places come in. */
export function ImportSection() {
    return (
        <PageSection
            id="import"
            title="Bring things in"
            help="Bookmarks and notes from other apps, and one click to save from any website or phone app."
        >
            <div className="flex flex-wrap gap-3">
                <ButtonLink href="/import" variant="outline">
                    Import bookmarks and notes
                </ButtonLink>
                <ButtonLink href="/save" variant="outline">
                    Save from anywhere
                </ButtonLink>
            </div>
        </PageSection>
    );
}
