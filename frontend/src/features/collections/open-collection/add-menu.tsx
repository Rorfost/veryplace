import { useState } from "react";
import { HeadingIcon, PlusIcon, SearchIcon, VoteIcon } from "lucide-react";
import { FreshVisit } from "@/components/fresh-visit";
import { itemIcons } from "@/components/item-kinds";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import {
    Dialog,
    DialogContent,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import {
    Menu,
    MenuContent,
    MenuItem,
    MenuLinkItem,
    MenuSeparator,
    MenuTrigger,
} from "@/components/ui/menu";
import { isMine } from "@/features/access/own-thing";
import { useAccount } from "@/features/account/session/login-watcher";
import { SaveBookmark } from "@/features/bookmarks/save-bookmark";
import { useEditBookmark } from "@/features/bookmarks/use-edit-bookmark";
import { quietButton } from "@/features/groups/tag-picker";
import { NewLink } from "@/features/sharing/links/new-link";
import { NewTask } from "@/features/tasks/list/new-task";
import { NewVoteDialog } from "@/features/votes/new-vote-dialog";
import { ExistingThingsDialog } from "../existing-things-dialog";
import { inCollection } from "../describe-thing";
import { useAddThings } from "../mutations";
import type { Collection } from "../queries";
import { SectionDialog } from "./section-dialogs";

/** The things with a form that is short enough for a window. */
type Form = "task" | "bookmark" | "link";

const titles: Record<Form, string> = {
    task: "New task",
    bookmark: "New bookmark",
    link: "New short link",
};

const NoteIcon = itemIcons.note;
const TaskIcon = itemIcons.task;
const BookmarkIcon = itemIcons.bookmark;
const LinkIcon = itemIcons.link;
const TextIcon = itemIcons.text;

/** For everything that needs more than the box: a form, the editor, or something that is already there. */
export function AddMenu({ collection }: { collection: Collection }) {
    const isOwner = isMine(collection.access);
    const [form, setForm] = useState<Form>();
    const [isFormOpen, setIsFormOpen] = useState(false);
    const [isChoosing, setIsChoosing] = useState(false);
    const [isNamingSection, setIsNamingSection] = useState(false);
    const [isAsking, setIsAsking] = useState(false);
    const add = useAddThings();
    const close = () => setIsFormOpen(false);

    function open(form: Form) {
        setForm(form);
        setIsFormOpen(true);
    }

    return (
        <>
            <Menu>
                <MenuTrigger
                    render={<Button variant="ghost" className={quietButton} />}
                >
                    <PlusIcon aria-hidden="true" className="size-4" />
                    Add
                </MenuTrigger>

                <MenuContent>
                    <MenuLinkItem
                        href={inCollection("/notes/new", collection.id)}
                    >
                        <NoteIcon aria-hidden="true" />
                        New note
                    </MenuLinkItem>
                    <MenuItem onClick={() => open("bookmark")}>
                        <BookmarkIcon aria-hidden="true" />
                        New bookmark
                    </MenuItem>
                    <MenuItem onClick={() => open("task")}>
                        <TaskIcon aria-hidden="true" />
                        New task
                    </MenuItem>
                    {/* Both have an address of their owner, so nobody makes them for somebody else. */}
                    {isOwner && (
                        <>
                            <MenuItem onClick={() => open("link")}>
                                <LinkIcon aria-hidden="true" />
                                New short link
                            </MenuItem>
                            <MenuLinkItem
                                href={inCollection("/texts/new", collection.id)}
                            >
                                <TextIcon aria-hidden="true" />
                                New text
                            </MenuLinkItem>
                        </>
                    )}

                    <MenuSeparator />

                    <MenuItem onClick={() => setIsChoosing(true)}>
                        <SearchIcon aria-hidden="true" />
                        Something that I have
                    </MenuItem>
                    <MenuItem onClick={() => setIsAsking(true)}>
                        <VoteIcon aria-hidden="true" />
                        Question or vote
                    </MenuItem>
                    <MenuItem onClick={() => setIsNamingSection(true)}>
                        <HeadingIcon aria-hidden="true" />
                        New section
                    </MenuItem>
                </MenuContent>
            </Menu>

            <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
                <DialogContent className="max-w-lg">
                    <DialogHeader>
                        <DialogTitle>{form && titles[form]}</DialogTitle>
                    </DialogHeader>

                    {/* The forms have a space above them, for the pages where they also are. */}
                    <div className="*:first:mt-0">
                        {form === "task" && (
                            <NewTask
                                filter={{ view: "OPEN" }}
                                collectionId={collection.id}
                                onAdded={close}
                            />
                        )}
                        {form === "bookmark" && (
                            <NewBookmark
                                collectionId={collection.id}
                                onSaved={close}
                            />
                        )}
                        {form === "link" && (
                            <LinkForm
                                onCreated={(id) =>
                                    add.mutate(
                                        {
                                            collectionId: collection.id,
                                            things: [{ kind: "LINK", id }],
                                        },
                                        { onError: showProblem },
                                    )
                                }
                            />
                        )}
                    </div>
                </DialogContent>
            </Dialog>

            <ExistingThingsDialog
                collection={collection}
                isOpen={isChoosing}
                onOpenChange={setIsChoosing}
            />
            <NewVoteDialog
                collection={collection}
                isOpen={isAsking}
                onClose={() => setIsAsking(false)}
            />
            <SectionDialog
                collectionId={collection.id}
                isOpen={isNamingSection}
                onClose={() => setIsNamingSection(false)}
            />
        </>
    );
}

type NewBookmarkProps = { collectionId: string; onSaved: () => void };

function NewBookmark({ collectionId, onSaved }: NewBookmarkProps) {
    const { edit, dialog } = useEditBookmark();

    return (
        <>
            <SaveBookmark
                filter={{ collectionId }}
                onEdit={edit}
                onSaved={onSaved}
            />
            {dialog}
        </>
    );
}

function LinkForm({ onCreated }: { onCreated: (id: string) => void }) {
    const username = useAccount().username ?? undefined;

    return (
        // The form can have a password.
        <FreshVisit>
            <NewLink
                username={username}
                onCreated={({ id }) => onCreated(id)}
            />
        </FreshVisit>
    );
}
