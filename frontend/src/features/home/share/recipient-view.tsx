"use client";

import { useEffect, useRef } from "react";
import { EyeOffIcon, LockIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import type { ShareRules } from "./share-rules";

type RecipientViewProps = {
    name: string;
    rules: ShareRules;
    isOpened: boolean;
    onOpen: () => void;
};

/** The page that opens behind the link, as large as on a phone. */
export function RecipientView({ name, ...props }: RecipientViewProps) {
    const { rules, isOpened } = props;

    // A new key starts the animation again when another page shows.
    const page = `${rules.isOn} ${rules.needsPassword} ${isOpened}`;

    return (
        <div className="m-auto w-full max-w-90 overflow-hidden rounded-xl bg-card text-card-foreground shadow-overlay">
            <p className="flex items-center gap-2 bg-muted px-4.5 py-3 text-sm text-muted-foreground">
                <LockIcon
                    aria-hidden="true"
                    strokeWidth={2.2}
                    className="size-3.5 shrink-0"
                />
                <span className="truncate">veryplace.example/{name}</span>
            </p>

            <div
                key={page}
                className="flex min-h-88 flex-col px-7 pt-8.5 pb-7.5 motion-safe:animate-appear"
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
                <EyeOffIcon aria-hidden="true" className="size-7.5" />
                <Title>This link is turned off</Title>
                <p className="text-muted-foreground">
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
                className="flex flex-1 flex-col"
                onSubmit={(event) => {
                    event.preventDefault();
                    onOpen();
                }}
            >
                <LockIcon aria-hidden="true" className="size-7.5" />
                <Title>Enter the password</Title>
                <p className="text-muted-foreground">
                    Asha protected this link.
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
                <Button type="submit" className="mt-4">
                    Open
                </Button>
                <Limits rules={rules} />
            </form>
        );
    }

    return (
        <>
            <LockIcon aria-hidden="true" className="size-7.5" />
            <Title>Asha sent you a secret</Title>
            <p className="text-muted-foreground">
                {rules.opensOnce
                    ? "You can open it once. After that, it is deleted."
                    : "Open it when nobody is looking at your screen."}
            </p>
            <Button className="mt-4" onClick={onOpen}>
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
            <LockIcon aria-hidden="true" className="size-7.5" />
            <Title ref={title}>Goa hotel Wi-Fi</Title>
            <p className="text-xl leading-normal font-semibold">
                SeaBreeze Guest
            </p>
            <p className="text-xl leading-normal font-semibold">
                mango-lassi-42
            </p>
            <Footnote>
                {opensOnce
                    ? "Copy it now. When you leave this page, it is deleted."
                    : "Shared by Asha"}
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
            className="mt-4.5 mb-2 font-display text-2xl font-bold tracking-tight outline-none"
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
