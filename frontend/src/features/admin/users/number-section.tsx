import { PageSection } from "@/components/page-section";
import { fileSize } from "@/lib/file-size";
import { Figures } from "../overview/figures";
import { SharedKinds } from "../overview/shared-kinds";
import type { UserDetails } from "./queries";

/** How much this user shares and saves. */
export function NumberSection({
    details: { sharing, files },
}: {
    details: UserDetails;
}) {
    return (
        <PageSection
            title="Numbers"
            help="You never see what is inside. “New” means the last 7 days, and traffic is from the last 30 days."
        >
            <div className="flex flex-col gap-8">
                <Figures
                    figures={[
                        {
                            name: "Space for files",
                            value: fileSize(files.usedBytes),
                        },
                        {
                            name: "Traffic",
                            value: fileSize(files.trafficBytes),
                        },
                        { name: "New opens", value: sharing.newOpens },
                        {
                            name: "Files",
                            value: files.files,
                            detail:
                                files.filesInTheTrash > 0
                                    ? `${files.filesInTheTrash.toLocaleString("en")} in the trash`
                                    : undefined,
                        },
                    ]}
                />
                <SharedKinds kinds={sharing.kinds} />
            </div>
        </PageSection>
    );
}
