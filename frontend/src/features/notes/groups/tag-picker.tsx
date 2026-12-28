import { TagIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { GroupPicker } from "./group-picker";
import { useGroups } from "./group-queries";

/** The same limit as in the backend. */
const MAX_TAGS = 20;

/** A button that looks like a part of an open note or task. */
export const quietButton =
    "h-auto min-h-11 max-w-full min-w-0 px-2.5 text-sm font-medium text-muted-foreground pointer-fine:min-h-9";

type TagPickerProps = {
    tagIds: string[];
    onChoose: (tagIds: string[]) => void;
};

/** Shows the tags of a note or a task, and changes them. */
export function TagPicker({ tagIds, onChoose }: TagPickerProps) {
    const tags = useGroups("tag");

    // One that was deleted on another device is not in this list anymore.
    const ownTags = tags.data?.filter(({ id }) => tagIds.includes(id));

    return (
        <GroupPicker
            kind="tag"
            max={MAX_TAGS}
            chosen={ownTags?.map(({ id }) => id) ?? []}
            onChoose={onChoose}
            trigger={
                <Button
                    variant="ghost"
                    aria-label={
                        ownTags?.length
                            ? `Tags: ${ownTags.map(({ name }) => name).join(", ")}`
                            : "Add tags"
                    }
                    className={quietButton}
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
    );
}
