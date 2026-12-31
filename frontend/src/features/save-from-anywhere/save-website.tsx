import { useState } from "react";
import Link from "next/link";
import { CheckIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { itemIcons } from "@/components/item-kinds";
import { Button } from "@/components/ui/button";
import { Field, FieldLabel } from "@/components/ui/field";
import { FormError } from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { textLink } from "@/features/account/form-parts";
import { useSaveBookmark } from "@/features/bookmarks/mutations";
import { useGroups } from "@/features/groups/group-queries";
import { withoutScheme } from "@/lib/short-address";
import { CollectionChoice } from "./collection-choice";
import { type IncomingThing, MAX_TEXT, MAX_TITLE } from "./incoming-thing";

type SaveWebsiteProps = {
    thing: IncomingThing & { address: string };
    collectionId?: string;
    onChooseCollection: (collectionId: string | undefined) => void;
    onSaved: () => void;
};

/** The user looks at it once more, and one click saves it. */
export function SaveWebsite({
    thing: { address, title: sentTitle = "", text: sentText = "" },
    collectionId,
    onChooseCollection,
    onSaved,
}: SaveWebsiteProps) {
    const save = useSaveBookmark();
    const collections = useGroups("collection");
    const [title, setTitle] = useState(sentTitle.slice(0, MAX_TITLE));
    const [text, setText] = useState(sentText.slice(0, MAX_TEXT));

    const collection = collections.data?.find(({ id }) => id === collectionId);

    function saveWebsite(event: React.FormEvent) {
        event.preventDefault();

        save.mutate(
            {
                url: address,
                title: title.trim() || undefined,
                description: text.trim() || undefined,
                collectionId: collection?.id,
                tagIds: [],
            },
            { onSuccess: onSaved },
        );
    }

    if (save.data) {
        return (
            <div
                role="status"
                className="flex items-start gap-4 rounded-2xl border bg-card p-5 motion-safe:animate-appear sm:p-7"
            >
                <IconBox icon={CheckIcon} tone="strong" />
                <div className="min-w-0">
                    <p className="text-lg font-semibold wrap-anywhere">
                        {save.data.isNew
                            ? `Saved${collection ? ` in ${collection.name}` : ""}`
                            : "You already have this bookmark"}
                    </p>
                    <p className="mt-1 text-pretty text-muted-foreground">
                        {!save.data.isNew && collection
                            ? `It is in ${collection.name} now. `
                            : ""}
                        You can close this page, or{" "}
                        <Link
                            href={
                                collection
                                    ? `/collections/${collection.id}`
                                    : "/bookmarks"
                            }
                            className={textLink}
                        >
                            {collection
                                ? "open the collection"
                                : "open your bookmarks"}
                        </Link>
                        .
                    </p>
                </div>
            </div>
        );
    }

    return (
        <form
            onSubmit={saveWebsite}
            className="flex flex-col gap-5 rounded-2xl border bg-card p-5 sm:p-7"
        >
            <p className="flex min-w-0 items-center gap-3">
                <IconBox icon={itemIcons.bookmark} />
                <span
                    dir="ltr"
                    className="min-w-0 truncate text-muted-foreground"
                >
                    {withoutScheme(address)}
                </span>
            </p>

            <Field>
                <FieldLabel>Title</FieldLabel>
                <Input
                    dir="auto"
                    value={title}
                    maxLength={MAX_TITLE}
                    placeholder="Empty, and the website says it"
                    autoComplete="off"
                    onChange={({ target }) => setTitle(target.value)}
                />
            </Field>

            <Field>
                <FieldLabel>Your words about it</FieldLabel>
                <Textarea
                    dir="auto"
                    rows={3}
                    value={text}
                    maxLength={MAX_TEXT}
                    onChange={({ target }) => setText(target.value)}
                    className="field-sizing-content max-h-72 min-h-20"
                />
            </Field>

            <div className="flex flex-col gap-2">
                <p className="font-medium" aria-hidden="true">
                    Collection
                </p>
                <CollectionChoice
                    collectionId={collectionId}
                    onChoose={onChooseCollection}
                />
            </div>

            <FormError>{save.error?.message}</FormError>

            <Button
                type="submit"
                autoFocus
                loading={save.isPending}
                className="w-full sm:w-fit sm:min-w-40"
            >
                Save
            </Button>
        </form>
    );
}
