import Link from "next/link";
import { FreshVisit } from "@/components/fresh-visit";
import { PageSection } from "@/components/page-section";
import { DataDownload } from "../data-download/data-download";
import { textLink } from "../form-parts";

export function DataSection() {
    return (
        <PageSection
            id="data"
            title="Your data"
            help={
                <>
                    Everything that you keep here, as one ZIP file that other
                    apps can open. What is in the trash is not in it. The{" "}
                    <Link href="/privacy" className={textLink}>
                        privacy policy
                    </Link>{" "}
                    says what we save, and how long.
                </>
            }
        >
            <FreshVisit>
                <DataDownload />
            </FreshVisit>
        </PageSection>
    );
}
