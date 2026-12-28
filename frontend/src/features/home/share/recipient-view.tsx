"use client";

import { useEffect, useRef } from "react";
import { LockIcon, UnlinkIcon } from "lucide-react";
import { DecryptedText } from "@/components/decrypted-text";
import { IconBox } from "@/components/icon-box";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { nameOfKind, type ShareRules } from "./share-rules";

type RecipientViewProps = {
    name: string;
    rules: ShareRules;
    isOpened: boolean;
    onOpen: () => void;
};

/** The page that opens behind the link. */
export function RecipientView({ name, ...props }: RecipientViewProps) {
    const { rules, isOpened } = props;

    // A new key starts the animation again when another page shows.
    const page = `${rules.isOn} ${rules.needsPassword} ${isOpened}`;

    return (
        <div className="w-full overflow-hidden rounded-xl border bg-card">
            <p className="flex items-center gap-2 bg-muted px-4.5 py-3 text-sm text-muted-foreground">
                <LockIcon
                    aria-hidden="true"
                    strokeWidth={2.2}
                    className="size-3.5 shrink-0"
                />
                <span className="truncate">
                    veryplace.example/s/asha/{name}
                </span>
            </p>

            <div
                key={page}
                className="flex min-h-96 flex-col items-start p-6 motion-safe:animate-appear sm:p-8"
            >
                <LinkPage {...props} />
            </div>
        </div>
    );
}

function LinkPage({
    rules,
    isOpened,
    onOpen,
}: Omit<RecipientViewProps, "name">) {
    if (!rules.isOn) {
        return (
            <>
                <IconBox icon={UnlinkIcon} tone="warning" className="size-12" />
                <Title>This link is turned off</Title>
                <p className="text-lg text-pretty text-muted-foreground">
                    Ask the person who sent it for a new one.
                </p>
            </>
        );
    }

    if (isOpened) {
        return <Secret opensOnce={rules.opensOnce} />;
    }

    if (rules.needsPassword) {
        return (
            <form
                className="flex w-full flex-1 flex-col items-start"
                onSubmit={(event) => {
                    event.preventDefault();
                    onOpen();
                }}
            >
                <IconBox icon={LockIcon} className="size-12" />
                <Title>This {nameOfKind(rules)} needs a password</Title>
                <p className="text-lg text-pretty text-muted-foreground">
                    Ask the person who sent it if you do not have one.
                </p>

                {/* Not a real password input, or browsers would offer to fill in the real password of the user. */}
                <Input
                    type="text"
                    aria-label="Example password. Type anything."
                    placeholder="Type anything"
                    autoComplete="off"
                    spellCheck={false}
                    className="mt-4 [-webkit-text-security:disc]"
                />
                <Button type="submit" className="mt-3">
                    Open
                </Button>
                <Limits rules={rules} />
            </form>
        );
    }

    return (
        <>
            <IconBox icon={LockIcon} className="size-12" />
            <Title>This {nameOfKind(rules)} is ready to open</Title>
            <p className="text-lg text-pretty text-muted-foreground">
                {rules.opensOnce
                    ? "It opens only one time and is then gone."
                    : "Open it when nobody is looking at your screen."}
            </p>
            <Button className="mt-6" onClick={onOpen}>
                Show it
            </Button>
            <Limits rules={rules} />
        </>
    );
}

function Secret({ opensOnce }: { opensOnce: boolean }) {
    const title = useRef<HTMLParagraphElement>(null);

    // The button with the focus is gone, so screen readers must learn what is here now.
    useEffect(() => title.current?.focus({ preventScroll: true }), []);

    return (
        <>
            <IconBox icon={LockIcon} className="size-12" />
            <Title ref={title}>Goa hotel Wi-Fi</Title>
            <p className="text-lg text-muted-foreground">SeaBreeze Guest</p>
            <p className="mt-1 text-2xl font-semibold">
                <DecryptedText text="mango-lassi-42" />
            </p>
            <Footnote>
                {opensOnce
                    ? "Save it now if you need it later. It is deleted already."
                    : "The link still works for the next person."}
            </Footnote>
        </>
    );
}

function Title({
    ref,
    children,
}: {
    ref?: React.Ref<HTMLParagraphElement>;
    children: React.ReactNode;
}) {
    return (
        <p
            ref={ref}
            tabIndex={ref ? -1 : undefined}
            className="mt-5 mb-2 font-display text-2xl font-bold tracking-tight outline-none"
        >
            {children}
        </p>
    );
}

function Limits({ rules }: { rules: ShareRules }) {
    const limits = [
        rules.opensOnce && "Opens once",
        rules.closesSoon && "Closes in 7 days",
    ].filter(Boolean);

    return <Footnote>{limits.join(". ")}</Footnote>;
}

function Footnote({ children }: { children: React.ReactNode }) {
    return (
        <p className="mt-auto pt-5 text-sm text-muted-foreground">{children}</p>
    );
}
