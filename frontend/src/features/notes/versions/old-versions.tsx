import { useState } from "react";
import { ArrowLeftIcon, Trash2Icon } from "lucide-react";
import { cn } from "cn";
import { LoadingProblem } from "@/components/loading-problem";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import {
    Dialog,
    DialogContent,
    DialogDescription,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { LoadingIndicator } from "@/components/ui/spinner";
import { toast } from "@/components/ui/toast";
import { NoteReader } from "@/features/sharing/visitor/note-reader";
import { toDayName } from "@/lib/day-name";
import { picturesAddressOf } from "../editor/pictures/note-picture";
import type { NoteSaver } from "../saving/note-saver";
import {
    type OldVersion,
    useBringBack,
    useDeleteVersions,
    useOldText,
    useOldVersions,
} from "./use-old-versions";

type OldVersionsProps = {
    noteId: string;
    saver: NoteSaver;
    isOpen: boolean;
    onClose: () => void;
};

/** The window with the older texts of a note. The list is on the left, and the chosen text next to it. */
export function OldVersions({
    noteId,
    saver,
    isOpen,
    onClose,
}: OldVersionsProps) {
    return (
        <Dialog open={isOpen} onOpenChange={(open) => !open && onClose()}>
            <DialogContent className="h-[min(44rem,calc(100dvh-2rem))] max-w-4xl gap-0 overflow-hidden p-0">
                <DialogHeader className="border-b p-6">
                    <DialogTitle>Old versions</DialogTitle>
                    <DialogDescription>
                        We keep about one text for each 10 minutes of writing,
                        for 30 days. It can hold words that you deleted on
                        purpose. Only you see it.
                    </DialogDescription>
                </DialogHeader>

                <Versions noteId={noteId} saver={saver} onClose={onClose} />
            </DialogContent>
        </Dialog>
    );
}

function Versions({
    noteId,
    saver,
    onClose,
}: Omit<OldVersionsProps, "isOpen">) {
    const versions = useOldVersions(noteId);
    const [chosenId, setChosenId] = useState<string>();

    if (versions.isError) {
        return (
            <div className="p-6">
                <LoadingProblem
                    title="We could not load the old versions"
                    message={versions.error.message}
                    loading={versions.isFetching}
                    onTryAgain={() => versions.refetch()}
                />
            </div>
        );
    }

    if (!versions.data) {
        return (
            <LoadingIndicator className="m-auto p-8">
                Loading the old versions…
            </LoadingIndicator>
        );
    }

    const { items } = versions.data;

    if (items.length === 0) {
        return (
            <p className="m-auto max-w-sm p-8 text-center text-pretty text-muted-foreground">
                There is no old version yet. The first one comes when you change
                a note that is older than 10 minutes.
            </p>
        );
    }

    const chosen = items.find(({ id }) => id === chosenId);

    return (
        <div className="flex min-h-0 flex-1">
            <div
                className={cn(
                    "flex w-full shrink-0 flex-col md:w-72 md:border-r",
                    // A phone shows the list or the text, and not both.
                    chosen && "max-md:hidden",
                )}
            >
                <VersionList
                    versions={items}
                    now={versions.dataUpdatedAt}
                    chosenId={(chosen ?? items[0]).id}
                    onChoose={setChosenId}
                />
                <DeleteAll noteId={noteId} />
            </div>

            <OldText
                key={(chosen ?? items[0]).id}
                noteId={noteId}
                version={chosen ?? items[0]}
                saver={saver}
                onBack={() => setChosenId(undefined)}
                onClose={onClose}
                className={cn(!chosen && "max-md:hidden")}
            />
        </div>
    );
}

type VersionListProps = {
    versions: OldVersion[];
    /** When the list arrived, in milliseconds. */
    now: number;
    chosenId: string;
    onChoose: (id: string) => void;
};

function VersionList({ versions, now, chosenId, onChoose }: VersionListProps) {
    return (
        <ul
            aria-label="Old versions"
            className="flex min-h-0 flex-1 flex-col gap-0.5 overflow-y-auto overscroll-contain p-3"
        >
            {versions.map((version) => (
                <li key={version.id}>
                    <button
                        type="button"
                        aria-current={version.id === chosenId || undefined}
                        onClick={() => onChoose(version.id)}
                        className="flex min-h-control w-full flex-col gap-0.5 rounded-lg px-3 py-2.5 text-left hover:bg-muted focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring md:aria-[current]:bg-soft md:aria-[current]:text-soft-foreground"
                    >
                        <span className="font-semibold tabular-nums">
                            {toDayName(version.writtenAt, now)},{" "}
                            {toTime(version.writtenAt)}
                        </span>
                        <span className="w-full truncate text-sm text-muted-foreground">
                            {version.isMine
                                ? version.text || version.title
                                : `By ${version.writtenBy?.name ?? "somebody who left"}`}
                        </span>
                    </button>
                </li>
            ))}
        </ul>
    );
}

const toTime = (date: string) =>
    new Date(date).toLocaleTimeString("en-GB", { timeStyle: "short" });

type OldTextProps = {
    noteId: string;
    version: OldVersion;
    saver: NoteSaver;
    /** Only on a phone. */
    onBack: () => void;
    onClose: () => void;
    className?: string;
};

function OldText({
    noteId,
    version,
    saver,
    onBack,
    onClose,
    className,
}: OldTextProps) {
    const text = useOldText(noteId, version.id);
    const bringBack = useBringBack(noteId);
    const remove = useDeleteVersions(noteId);

    async function takeThisOne() {
        // The last words also become an old version, so nothing is lost.
        await saver.saveNow();

        bringBack.mutate(version.id, {
            onSuccess: () => {
                onClose();
                toast.add({
                    type: "success",
                    title: "The old version is back",
                    description:
                        "The text from before is now in the old versions.",
                });
            },
        });
    }

    return (
        <div className={cn("flex min-w-0 flex-1 flex-col", className)}>
            <div className="flex items-center border-b p-2 md:hidden">
                <Button variant="ghost" size="sm" onClick={onBack}>
                    <ArrowLeftIcon aria-hidden="true" />
                    All versions
                </Button>
            </div>

            <div
                tabIndex={0}
                role="region"
                aria-label="Text of the old version"
                className="min-h-0 flex-1 overflow-y-auto overscroll-contain p-6 focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring"
            >
                {text.isError && (
                    <LoadingProblem
                        title="We could not load this version"
                        message={text.error.message}
                        loading={text.isFetching}
                        onTryAgain={() => text.refetch()}
                    />
                )}

                {text.data && (
                    <article className="animate-appear motion-reduce:animate-none">
                        {text.data.title && (
                            <h3
                                dir="auto"
                                className="mb-4 font-display text-2xl font-bold tracking-tight wrap-anywhere"
                            >
                                {text.data.title}
                            </h3>
                        )}
                        <NoteReader
                            content={text.data.content}
                            picturesAddress={picturesAddressOf(noteId)}
                        />
                    </article>
                )}
            </div>

            <div className="flex flex-wrap justify-end gap-3 border-t p-4">
                <ConfirmDialog
                    trigger={
                        <Button variant="ghost">
                            <Trash2Icon aria-hidden="true" />
                            Delete
                        </Button>
                    }
                    title="Delete this version?"
                    description="Nobody can bring it back. The note stays as it is."
                    confirmLabel="Delete version"
                    destructive
                    onConfirm={() => remove.mutateAsync(version.id)}
                />
                <Button loading={bringBack.isPending} onClick={takeThisOne}>
                    Bring back
                </Button>
            </div>
        </div>
    );
}

function DeleteAll({ noteId }: { noteId: string }) {
    const remove = useDeleteVersions(noteId);

    return (
        <div className="border-t p-4">
            <ConfirmDialog
                trigger={
                    <Button variant="ghost" className="w-full">
                        <Trash2Icon aria-hidden="true" />
                        Delete all
                    </Button>
                }
                title="Delete all old versions?"
                description="Nobody can bring them back. The note stays as it is."
                confirmLabel="Delete all"
                destructive
                onConfirm={() => remove.mutateAsync(undefined)}
            />
        </div>
    );
}
