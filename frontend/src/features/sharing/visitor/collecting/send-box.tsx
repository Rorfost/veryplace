import { useRef, useState } from "react";
import { PaperclipIcon } from "lucide-react";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import {
    Field,
    FieldDescription,
    FieldError,
    FieldLabel,
} from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { readInput } from "@/features/one-box/read-input";
import type { ApiError } from "@/lib/api-client";
import { countOf } from "@/lib/count-of";
import { withStorage } from "@/lib/storage";
import { useFileDrop } from "@/lib/use-file-drop";
import { type CollectingPage, useSending } from "./queries";

const NAME_KEY = "veryplace-sender-name";

/** The backend has the same limits. */
const MOST_CHARACTERS = 10_000;
const MEGABYTE = 1024 * 1024;

type SendBoxProps = { visitKey: string; page: CollectingPage };

/** Somebody writes a note, pastes a website or chooses files, and sends it to the owner. */
export function SendBox({ visitKey, page }: SendBoxProps) {
    const { isLoggedIn, left, maxThings } = page;
    const { send, sendFile } = useSending(visitKey);
    const [name, setName] = useState(
        () => withStorage((storage) => storage.getItem(NAME_KEY)) ?? "",
    );
    const [typed, setTyped] = useState("");
    const [needsName, setNeedsName] = useState(false);
    const [problems, setProblems] = useState<string[]>([]);
    const [sending, setSending] = useState<string>();
    const [sentText, setSentText] = useState("");
    const nameField = useRef<HTMLInputElement>(null);
    const fileInput = useRef<HTMLInputElement>(null);
    const maxMegabytes = isLoggedIn ? 20 : 10;

    /** Undefined when a name is missing. Then the field says it. */
    function takeSender() {
        const senderName = name.trim();

        if (isLoggedIn) {
            return {};
        }

        if (!senderName) {
            setNeedsName(true);
            nameField.current?.focus();

            return undefined;
        }

        withStorage((storage) => storage.setItem(NAME_KEY, senderName));

        return { senderName };
    }

    async function sendTyped() {
        const text = typed.trim();
        const sender = takeSender();

        if (!text || !sender || sending) {
            return;
        }

        const input = readInput(text);
        const things =
            input.kind === "websites"
                ? input.addresses.map((url) => ({ url }))
                : [{ text }];
        const failed: string[] = [];
        let sent = 0;
        setSending("Sending…");

        for (const thing of things) {
            try {
                await send.mutateAsync({ ...thing, ...sender });
                sent += 1;
            } catch (error) {
                const { message, fieldErrors } = error as ApiError;
                failed.push(fieldErrors[0]?.message ?? message);
            }
        }

        finish(sent, failed);

        if (failed.length === 0) {
            setTyped("");
        }
    }

    async function sendFiles(files: File[]) {
        const sender = takeSender();

        if (files.length === 0 || !sender || sending) {
            return;
        }

        const failed: string[] = [];
        let sent = 0;

        for (const [index, file] of files.entries()) {
            const problem = problemOf(file);

            if (problem) {
                failed.push(problem);
                continue;
            }

            const place =
                files.length > 1 ? ` (${index + 1} of ${files.length})` : "";
            setSending(`Sending ${file.name}${place}…`);

            try {
                await sendFile.mutateAsync({
                    file,
                    ...sender,
                    onProgress: (done) =>
                        setSending(
                            `Sending ${file.name}${place}, ${Math.round(done * 100)}%`,
                        ),
                });
                sent += 1;
            } catch (error) {
                failed.push(`${file.name}: ${(error as ApiError).message}`);
            }
        }

        finish(sent, failed);
    }

    function finish(sent: number, failed: string[]) {
        setSending(undefined);
        setProblems(failed);
        setSentText(
            sent > 0
                ? `Thank you! ${countOf(sent, "thing")} sent to the owner.`
                : "",
        );
    }

    function problemOf({ name, size }: File) {
        if (size === 0) {
            return `${name} is empty.`;
        }

        if (size > maxMegabytes * MEGABYTE) {
            return isLoggedIn
                ? `${name} is larger than 20 MB.`
                : `${name} is larger than 10 MB. With an account, a file can have up to 20 MB.`;
        }
    }

    const isOver = useFileDrop(({ files }) => void sendFiles([...files]));

    return (
        <form
            onSubmit={(event) => {
                event.preventDefault();
                void sendTyped();
            }}
            className="flex flex-col gap-5"
        >
            {!isLoggedIn && (
                <Field invalid={needsName}>
                    <FieldLabel>Your name</FieldLabel>
                    <Input
                        ref={nameField}
                        autoComplete="name"
                        maxLength={60}
                        value={name}
                        onChange={({ target }) => {
                            setName(target.value);
                            setNeedsName(false);
                        }}
                        className="max-w-sm"
                    />
                    <FieldError>
                        {needsName &&
                            "Write your name, so the owner knows who sent it."}
                    </FieldError>
                </Field>
            )}

            <Field>
                <FieldLabel>A note or a website</FieldLabel>
                <Textarea
                    dir="auto"
                    rows={4}
                    maxLength={MOST_CHARACTERS}
                    value={typed}
                    onChange={({ target }) => setTyped(target.value)}
                />
                <FieldDescription>
                    {left < maxThings
                        ? `You can add ${countOf(left, "more thing")}.`
                        : `You can add up to ${countOf(left, "thing")}.`}
                </FieldDescription>
            </Field>

            <div className="flex flex-wrap gap-3">
                <Button
                    type="submit"
                    size="lg"
                    loading={sending !== undefined}
                    disabled={!typed.trim()}
                >
                    Send
                </Button>
                <Button
                    variant="outline"
                    size="lg"
                    disabled={sending !== undefined}
                    onClick={() => fileInput.current?.click()}
                >
                    <PaperclipIcon aria-hidden="true" />
                    {isOver ? "Drop them here" : "Choose files"}
                </Button>
            </div>
            <input
                ref={fileInput}
                type="file"
                multiple
                hidden
                aria-label="Files from this device"
                onChange={({ target }) => {
                    void sendFiles([...(target.files ?? [])]);
                    // Otherwise the browser says nothing when the user chooses the same file again.
                    target.value = "";
                }}
            />

            <p role="status" className="empty:hidden">
                {sending ?? sentText}
            </p>
            {problems.length > 0 && (
                <Alert variant="error">
                    <ul className="flex flex-col gap-1">
                        {problems.map((problem) => (
                            <li key={problem}>{problem}</li>
                        ))}
                    </ul>
                </Alert>
            )}
        </form>
    );
}
