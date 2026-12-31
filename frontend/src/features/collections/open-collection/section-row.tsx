import { useState } from "react";
import { cn } from "cn";
import { Reorder } from "motion/react";
import {
    ArrowDownIcon,
    ArrowUpIcon,
    EllipsisIcon,
    LinkIcon,
    PencilIcon,
    Trash2Icon,
} from "lucide-react";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import {
    Menu,
    MenuContent,
    MenuItem,
    MenuSeparator,
    MenuTrigger,
} from "@/components/ui/menu";
import { toast } from "@/components/ui/toast";
import { canEdit } from "@/features/access/own-thing";
import { useSections } from "../mutations";
import type { Collection, Section } from "../queries";
import { hasOpenLink } from "../share/share-collection";
import { SectionDialog } from "./section-dialogs";
import { SectionHeading } from "./section-heading";

type SectionRowProps = {
    collection: Collection;
    section: Section;
    isOpen: boolean;
    onToggle: () => void;
    /** In a gallery, nothing moves with the pointer. */
    isInGallery?: boolean;
};

/** A heading in the list. Things can move over it, but it moves only with its menu. */
export function SectionRow({
    collection,
    section,
    isOpen,
    onToggle,
    isInGallery = false,
}: SectionRowProps) {
    const { id, title } = section;
    const look = "flex items-center gap-2 border-b pt-6 pb-1";

    const content = (
        <>
            <SectionHeading
                title={title}
                count={
                    collection.things.filter(
                        ({ sectionId }) => sectionId === id,
                    ).length
                }
                isOpen={isOpen}
                onToggle={onToggle}
            />
            {canEdit(collection.access) && (
                <SectionActions collection={collection} section={section} />
            )}
        </>
    );

    return isInGallery ? (
        <div className={look}>{content}</div>
    ) : (
        <Reorder.Item
            value={id}
            dragListener={false}
            className={cn(look, "px-3")}
        >
            {content}
        </Reorder.Item>
    );
}

function SectionActions({
    collection,
    section,
}: Pick<SectionRowProps, "collection" | "section">) {
    const { id: collectionId, sections, share } = collection;
    const { change, remove } = useSections(collectionId);
    const [isRenaming, setIsRenaming] = useState(false);
    const index = sections.findIndex(({ id }) => id === section.id);

    /** @param afterSectionId null for the start */
    const move = (afterSectionId: string | null) =>
        change.mutate(
            { sectionId: section.id, afterSectionId },
            { onError: showProblem },
        );

    async function copyLink() {
        try {
            await navigator.clipboard.writeText(`${share!.url}#${section.id}`);
            toast.add({ type: "success", title: "Link copied" });
        } catch {
            showProblem(new Error("Your browser did not let us copy it."));
        }
    }

    return (
        <>
            <Menu>
                <MenuTrigger
                    aria-label={`More for the section ${section.title}`}
                    title="More"
                    render={
                        <Button
                            variant="ghost"
                            size="icon"
                            className="-mr-2 text-muted-foreground"
                        />
                    }
                >
                    <EllipsisIcon aria-hidden="true" />
                </MenuTrigger>

                <MenuContent align="end">
                    {hasOpenLink(collection) && (
                        <>
                            <MenuItem onClick={copyLink}>
                                <LinkIcon aria-hidden="true" />
                                Copy link to this section
                            </MenuItem>
                            <MenuSeparator />
                        </>
                    )}

                    <MenuItem onClick={() => setIsRenaming(true)}>
                        <PencilIcon aria-hidden="true" />
                        Rename
                    </MenuItem>
                    <MenuItem
                        disabled={index === 0}
                        onClick={() => move(sections[index - 2]?.id ?? null)}
                    >
                        <ArrowUpIcon aria-hidden="true" />
                        Move up
                    </MenuItem>
                    <MenuItem
                        disabled={index === sections.length - 1}
                        onClick={() => move(sections[index + 1].id)}
                    >
                        <ArrowDownIcon aria-hidden="true" />
                        Move down
                    </MenuItem>

                    <MenuSeparator />

                    <MenuItem
                        disabled={remove.isPending}
                        onClick={() =>
                            remove.mutate(section.id, { onError: showProblem })
                        }
                    >
                        <Trash2Icon aria-hidden="true" />
                        Delete only this heading
                    </MenuItem>
                </MenuContent>
            </Menu>

            <SectionDialog
                collectionId={collectionId}
                section={section}
                isOpen={isRenaming}
                onClose={() => setIsRenaming(false)}
            />
        </>
    );
}
