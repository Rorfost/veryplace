import { FolderIcon, TagIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { GroupPicker } from "../groups/group-picker";
import { useGroups } from "../groups/group-queries";
import { useChangeNote } from "../mutations";
import type { Note } from "../queries";

/** The same limit as in the backend. */
const MAX_TAGS = 20;

/** The folder and the tags of a note, below its title. */
export function NoteGroups({ note }: { note: Note }) {
    const change = useChangeNote(note.id);
    const folders = useGroups("folder");
    const tags = useGroups("tag");

    // One that was deleted on another device is not in these lists anymore.
    const folder = folders.data?.find(({ id }) => id === note.folderId);
    const ownTags = tags.data?.filter(({ id }) => note.tagIds.includes(id));

    return (
        <>
            <GroupPicker
                kind="folder"
                none="No folder"
                chosen={folder ? [folder.id] : []}
                onChoose={([folderId = null]) => change.mutate({ folderId })}
                trigger={
                    <Button
                        variant="ghost"
                        aria-label={
                            folder
                                ? `Folder: ${folder.name}`
                                : "Move to a folder"
                        }
                        className={look}
                    >
                        <FolderIcon aria-hidden="true" className="size-4" />
                        <span dir="auto" className="min-w-0 truncate">
                            {folder?.name ?? "Folder"}
                        </span>
                    </Button>
                }
            />

            <GroupPicker
                kind="tag"
                max={MAX_TAGS}
                chosen={ownTags?.map(({ id }) => id) ?? []}
                onChoose={(tagIds) => change.mutate({ tagIds })}
                trigger={
                    <Button
                        variant="ghost"
                        aria-label={
                            ownTags?.length
                                ? `Tags: ${ownTags.map(({ name }) => name).join(", ")}`
                                : "Add tags"
                        }
                        className={look}
                    >
                        <TagIcon
                            aria-hidden="true"
                            className="mt-2.5 size-4 self-start"
                        />

                        {ownTags?.length ? (
                            <span className="flex min-w-0 flex-wrap gap-1.5 py-1.5">
                                {ownTags.map(({ id, name }) => (
                                    <span
                                        key={id}
                                        dir="auto"
                                        className="max-w-full truncate rounded-md bg-soft px-2 py-0.5 text-soft-foreground"
                                    >
                                        {name}
                                    </span>
                                ))}
                            </span>
                        ) : (
                            <span>Tags</span>
                        )}
                    </Button>
                }
            />
        </>
    );
}

const look =
    "h-auto min-h-11 max-w-full min-w-0 px-2.5 text-sm font-medium text-muted-foreground pointer-fine:min-h-9";
