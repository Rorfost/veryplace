import { useId, useState } from "react";
import type { LucideIcon } from "lucide-react";
import { cn } from "cn";
import { type ItemKind, itemIcons } from "@/components/item-kinds";
import { FreshVisit } from "@/components/fresh-visit";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import { useAccount } from "@/features/account/session/login-watcher";
import { SaveBookmark } from "@/features/bookmarks/save-bookmark";
import { useEditBookmark } from "@/features/bookmarks/use-edit-bookmark";
import { NewLink } from "@/features/sharing/links/new-link";
import { NewTask } from "@/features/tasks/list/new-task";

/** The things with a form that is short enough for this page. */
type Form = "task" | "bookmark" | "link";

/** On a small phone, "New bookmark" has no place for its icon. */
const buttonLook = "@max-lg:gap-1.5 @max-lg:px-2.5 @max-xs:[&_svg]:hidden";

/** Adds something without leaving the dashboard. The forms are the same as on the other pages. */
export function QuickAdd({ className }: { className?: string }) {
    const [open, setOpen] = useState<Form>();
    const formId = useId();

    const buttonFor = (form: Form) => (
        <Button
            variant="outline"
            aria-expanded={open === form}
            aria-controls={open === form ? formId : undefined}
            onClick={() => setOpen(open === form ? undefined : form)}
            className={cn(
                buttonLook,
                "aria-expanded:border-transparent aria-expanded:bg-soft aria-expanded:text-soft-foreground",
            )}
        >
            <KindIcon kind={form} />
            New {form}
        </Button>
    );

    return (
        <section aria-label="Quick add" className={className}>
            <div className="grid max-w-3xl grid-cols-2 gap-2 @lg:flex">
                {buttonFor("task")}

                {/* A note needs the whole page. */}
                <ButtonLink
                    href="/notes/new"
                    variant="outline"
                    className={buttonLook}
                >
                    <KindIcon kind="note" />
                    New note
                </ButtonLink>

                {buttonFor("bookmark")}
                {buttonFor("link")}
            </div>

            {open && (
                // The key gives each form its own box, so the focus moves to every new one.
                <div
                    key={open}
                    id={formId}
                    ref={focusFirstField}
                    className="max-w-3xl motion-safe:animate-appear"
                >
                    {open === "task" && <NewTask filter={{ view: "SOON" }} />}
                    {open === "bookmark" && <NewBookmark />}
                    {open === "link" && <LinkCard />}
                </div>
            )}
        </section>
    );
}

function KindIcon({ kind }: { kind: ItemKind }) {
    const Icon: LucideIcon = itemIcons[kind];

    return <Icon aria-hidden="true" />;
}

function focusFirstField(box: HTMLElement | null) {
    box?.querySelector("input")?.focus();
}

function NewBookmark() {
    const { edit, dialog } = useEditBookmark();

    return (
        <>
            <SaveBookmark filter={{}} onEdit={edit} />
            {dialog}
        </>
    );
}

function LinkCard() {
    const username = useAccount().username ?? undefined;

    return (
        <div className="mt-6 rounded-xl border bg-card p-5 sm:p-6">
            {/* The form can have a password. */}
            <FreshVisit>
                <NewLink username={username} />
            </FreshVisit>
        </div>
    );
}
