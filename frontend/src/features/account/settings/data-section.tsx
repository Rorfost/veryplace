import { FreshVisit } from "@/components/fresh-visit";
import { PageSection } from "@/components/page-section";
import { DataDownload } from "../data-download/data-download";

export function DataSection() {
    return (
        <PageSection
            id="data"
            title="Your data"
            help="Everything that you keep here, as one ZIP file that other apps can open. What is in the trash is not in it."
        >
            <FreshVisit>
                <DataDownload />
            </FreshVisit>
        </PageSection>
    );
}
