import { PageSection } from "@/components/page-section";
import { fileSize } from "@/lib/file-size";
import { Figures } from "../overview/figures";
import { SharedKinds } from "../overview/shared-kinds";
import type { UserDetails } from "./queries";

/** Such as "of 500 MB". */
function describeLimit({ maxBytes, hasOwnLimit }: UserDetails["files"]) {
    if (maxBytes === null) {
        return "without a limit";
    }

    return `of ${fileSize(maxBytes)}${hasOwnLimit ? ", own limit" : ""}`;
}

/** How much this user shares and saves. */
export function NumberSection({
    details: { sharing, files, notes, tasks, bookmarks },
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
                            detail: describeLimit(files),
                        },
                        {
                            name: "Traffic",
                            value: fileSize(files.trafficBytes),
                        },
                        { name: "New opens", value: sharing.newOpens },
                        {
                            name: "Files",
                            value: files.files,
                            detail: inTheTrash(files.filesInTheTrash),
                        },
                        {
                            name: "Notes",
                            value: notes.notes,
                            detail: inTheTrash(notes.notesInTheTrash),
                        },
                        {
                            name: "Tasks",
                            value: tasks.tasks,
                            detail: inTheTrash(tasks.tasksInTheTrash),
                        },
                        {
                            name: "Bookmarks",
                            value: bookmarks.bookmarks,
                            detail: inTheTrash(bookmarks.bookmarksInTheTrash),
                        },
                    ]}
                />
                <SharedKinds kinds={sharing.kinds} />
            </div>
        </PageSection>
    );
}

function inTheTrash(count: number) {
    return count > 0 ? `${count.toLocaleString("en")} in the trash` : undefined;
}
