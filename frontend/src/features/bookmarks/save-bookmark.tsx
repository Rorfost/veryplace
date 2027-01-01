import { useState } from "react";
import { PlusIcon } from "lucide-react";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { toast } from "@/components/ui/toast";
import type { GroupFilter } from "@/features/groups/group-filter";
import type { ApiError } from "@/lib/api-client";
import { describeBookmark } from "./describe-bookmark";
import { useSaveBookmark } from "./mutations";
import type { Bookmark } from "./queries";
import { urlErrors } from "./schemas";

type SaveBookmarkProps = {
    /** A new bookmark goes into the chosen collection and gets the chosen tag, so it is in the list. */
    filter: GroupFilter;
    onEdit: (bookmark: Bookmark) => void;
    /** For a place that is not the list of bookmarks. Also for a website that the user already had. */
    onSaved?: (bookmark: Bookmark) => void;
};

/** The user only pastes an address. The title comes from the website, a moment later. */
export function SaveBookmark({ filter, onEdit, onSaved }: SaveBookmarkProps) {
    const save = useSaveBookmark();
    const [url, setUrl] = useState("");
    const [error, setError] = useState<string>();

    async function saveBookmark(event: React.FormEvent) {
        event.preventDefault();

        if (!url.trim() || save.isPending) {
            return;
        }

        try {
            const { bookmark, isNew } = await save.mutateAsync({
                url,
                collectionId: filter.collectionId,
                tagIds: filter.tagId ? [filter.tagId] : [],
            });

            setUrl("");

            if (onSaved) {
                onSaved(bookmark);
            } else if (!isNew) {
                showOldOne(bookmark);
            }
        } catch (problem) {
            const { code, message } = problem as ApiError;

            if (code in urlErrors) {
                setError(message);
            } else {
                showProblem(problem as ApiError);
            }
        }
    }

    function showOldOne(bookmark: Bookmark) {
        toast.add({
            type: "info",
            title: "You already have this bookmark",
            description: describeBookmark(bookmark).name,
            actionProps: { children: "Edit", onClick: () => onEdit(bookmark) },
        });
    }

    return (
        <form onSubmit={saveBookmark} noValidate className="mt-6">
            <Field invalid={error !== undefined}>
                <FieldLabel className="sr-only">
                    Address of a website
                </FieldLabel>

                <div className="flex items-center gap-0.5 rounded-lg border border-input bg-card pr-1.5 pl-3 transition-[border-color,box-shadow] duration-150 hover:border-input-hover has-[input:focus-visible]:border-ring has-[input:focus-visible]:ring-1 has-[input:focus-visible]:ring-ring has-aria-invalid:border-error has-aria-invalid:ring-error motion-reduce:transition-none">
                    <PlusIcon
                        aria-hidden="true"
                        className="size-4.5 shrink-0 text-muted-foreground"
                    />
                    <Input
                        // Not "url", because a browser would then ask for "https://".
                        type="text"
                        inputMode="url"
                        enterKeyHint="done"
                        autoComplete="off"
                        autoCapitalize="none"
                        autoCorrect="off"
                        spellCheck={false}
                        placeholder="Paste a web address"
                        value={url}
                        onChange={({ target }) => {
                            setUrl(target.value);
                            setError(undefined);
                        }}
                        // The box around it shows the focus and the error.
                        className="h-field flex-1 border-0 bg-transparent px-2 focus-visible:ring-0"
                    />
                    <Button
                        type="submit"
                        size="sm"
                        loading={save.isPending}
                        disabled={!url.trim()}
                    >
                        Save
                    </Button>
                </div>

                <FieldError>{error}</FieldError>
            </Field>
        </form>
    );
}
