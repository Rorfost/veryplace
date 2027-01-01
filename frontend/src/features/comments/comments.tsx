import { useId, useState } from "react";
import { Trash2Icon } from "lucide-react";
import { ListEnd } from "@/components/list-end";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { UserTile } from "@/components/user-tile";
import { useAccount } from "@/features/account/session/login-watcher";
import { timeAgo } from "@/lib/time-ago";
import { type Comment, useChangeComments, useComments } from "./queries";

/** The same limit as in the backend. */
const MAX_LENGTH = 1000;

type CommentsProps = {
    collectionId: string;
    /** False for an own collection that nobody else can open. Old comments still show. */
    hasPeople: boolean;
};

/** Below a collection: what its owner and the invited people say. Visitors with a link never see it. */
export function Comments({ collectionId, hasPeople }: CommentsProps) {
    const headingId = useId();
    const found = useComments(collectionId);
    const comments = found.data?.pages.flatMap((page) => page.comments) ?? [];
    const total = found.data?.pages[0].total ?? 0;

    if (!found.data || (!hasPeople && total === 0)) {
        return null;
    }

    return (
        <section aria-labelledby={headingId} className="mt-10 border-t pt-6">
            <h2 id={headingId} className="text-lg font-semibold">
                Comments{" "}
                {total > 0 && (
                    <span className="font-normal text-muted-foreground tabular-nums">
                        {total.toLocaleString("en")}
                    </span>
                )}
            </h2>

            {hasPeople && <NewComment collectionId={collectionId} />}

            <ul className="mt-5 flex flex-col gap-5">
                {comments.map((comment) => (
                    <CommentRow
                        key={comment.id}
                        collectionId={collectionId}
                        comment={comment}
                        now={found.dataUpdatedAt}
                    />
                ))}
            </ul>

            {found.hasNextPage && (
                <ListEnd
                    className="mt-5"
                    query={found}
                    shown=""
                    problem="We could not load older comments"
                >
                    {null}
                </ListEnd>
            )}
        </section>
    );
}

function NewComment({ collectionId }: { collectionId: string }) {
    const { name, photoUrl } = useAccount();
    const { write } = useChangeComments(collectionId);
    const [typed, setTyped] = useState("");
    const text = typed.trim();

    async function send() {
        if (!text || write.isPending) {
            return;
        }

        try {
            await write.mutateAsync(text);
            setTyped("");
        } catch (error) {
            showProblem(error as Error);
        }
    }

    function sendWithEnter(event: React.KeyboardEvent) {
        // On a phone, Enter is the only way to a new line. Some languages also need it to finish a word.
        const hasKeyboard = !window.matchMedia?.("(pointer: coarse)").matches;

        if (
            event.key === "Enter" &&
            !event.shiftKey &&
            !event.nativeEvent.isComposing &&
            hasKeyboard
        ) {
            event.preventDefault();
            void send();
        }
    }

    return (
        <form
            onSubmit={(event) => {
                event.preventDefault();
                void send();
            }}
            className="mt-4 flex items-start gap-3"
        >
            <UserTile name={name} photoUrl={photoUrl} className="mt-0.5" />

            <div className="flex min-w-0 flex-1 items-end rounded-lg border border-input bg-card p-0.5 transition-[border-color,box-shadow] duration-150 hover:border-input-hover has-[textarea:focus-visible]:border-ring has-[textarea:focus-visible]:ring-1 has-[textarea:focus-visible]:ring-ring motion-reduce:transition-none">
                <textarea
                    dir="auto"
                    rows={1}
                    aria-label="Write a comment"
                    placeholder="Write a comment"
                    maxLength={MAX_LENGTH}
                    value={typed}
                    onChange={({ target }) => setTyped(target.value)}
                    onKeyDown={sendWithEnter}
                    className="field-sizing-content block max-h-60 min-w-0 flex-1 resize-none rounded-lg bg-transparent px-2.5 py-2 text-base outline-none placeholder:text-muted-foreground"
                />
                {text && (
                    <Button
                        type="submit"
                        size="sm"
                        loading={write.isPending}
                        className="m-1"
                    >
                        Post
                    </Button>
                )}
            </div>
        </form>
    );
}

type CommentRowProps = {
    collectionId: string;
    comment: Comment;
    /** When the comments arrived, in milliseconds. */
    now: number;
};

function CommentRow({
    collectionId,
    comment: { id, isMine, person, text, writtenAt, canDelete },
    now,
}: CommentRowProps) {
    const { remove } = useChangeComments(collectionId);
    const account = useAccount();
    // The backend sends no name for an own comment, and none when the account does not work now.
    const writer = isMine ? account : person;
    const name = writer?.name ?? "Somebody";

    return (
        <li className="flex items-start gap-3">
            <UserTile name={name} photoUrl={writer?.photoUrl} />

            <div className="min-w-0 flex-1">
                <p className="leading-snug">
                    <span className="font-semibold wrap-anywhere">{name}</span>{" "}
                    <time
                        dateTime={writtenAt}
                        className="ml-1 text-muted-foreground"
                    >
                        {timeAgo(writtenAt, now)}
                    </time>
                </p>
                <p
                    dir="auto"
                    className="mt-0.5 wrap-anywhere whitespace-pre-line"
                >
                    {text}
                </p>
            </div>

            {canDelete && (
                <ConfirmDialog
                    trigger={
                        <Button
                            variant="ghost"
                            size="icon-sm"
                            aria-label={`Delete the comment of ${name}`}
                            title="Delete"
                            className="text-muted-foreground"
                        >
                            <Trash2Icon aria-hidden="true" />
                        </Button>
                    }
                    title="Delete this comment?"
                    description="It is gone for everybody. You cannot get it back."
                    confirmLabel="Delete comment"
                    destructive
                    onConfirm={() => remove.mutateAsync(id)}
                />
            )}
        </li>
    );
}
