"use client";

import { PlusIcon, SearchIcon, Trash2Icon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { CopyButton } from "@/components/ui/copy-button";
import { DownloadLink } from "@/components/ui/download-link";
import { Example } from "./section";

const variants = [
    { variant: "default", label: "Save note" },
    { variant: "secondary", label: "Preview" },
    { variant: "outline", label: "Cancel" },
    { variant: "ghost", label: "Skip" },
    { variant: "destructive", label: "Delete note" },
    { variant: "link", label: "Learn more" },
] as const;

export function ButtonExamples() {
    return (
        <>
            <Example title="Variants: default, secondary, outline, ghost, destructive, link">
                <div className="flex flex-wrap gap-3">
                    {variants.map(({ variant, label }) => (
                        <Button key={variant} variant={variant}>
                            {label}
                        </Button>
                    ))}
                </div>
            </Example>

            <Example title="Disabled">
                <div className="flex flex-wrap gap-3">
                    {variants.map(({ variant, label }) => (
                        <Button key={variant} variant={variant} disabled>
                            {label}
                        </Button>
                    ))}
                </div>
            </Example>

            <Example title="Loading">
                <div className="flex flex-wrap gap-3">
                    <Button loading>Saving…</Button>
                    <Button variant="outline" loading>
                        Loading more…
                    </Button>
                    <Button variant="destructive" loading>
                        Deleting…
                    </Button>
                </div>
            </Example>

            <Example title="Sizes: sm, default, lg">
                <div className="flex flex-wrap items-center gap-3">
                    <Button size="sm">New note</Button>
                    <Button>New note</Button>
                    <Button size="lg">New note</Button>
                </div>
            </Example>

            <Example title="Copy: it says on the button if it worked">
                <div className="flex flex-wrap items-center gap-3">
                    <CopyButton text="example.com/s/7f3k9" label="Copy link" />
                    <CopyButton
                        text="example.com/s/7f3k9"
                        label="Copy link"
                        hasOnlyIcon
                        variant="ghost"
                    />
                </div>
            </Example>

            <Example title="Download: a link that looks like a button">
                <div className="flex flex-wrap items-center gap-3">
                    <DownloadLink href="/icon.svg" label="Download" />
                    <DownloadLink
                        href="/icon.svg"
                        label="Download"
                        hasOnlyIcon
                        variant="ghost"
                    />
                </div>
            </Example>

            <Example title="With an icon">
                <div className="flex flex-wrap items-center gap-3">
                    <Button>
                        <PlusIcon aria-hidden="true" />
                        New note
                    </Button>
                    <Button variant="outline">
                        <SearchIcon aria-hidden="true" />
                        Search
                    </Button>
                    <Button variant="ghost" size="icon" aria-label="Search">
                        <SearchIcon aria-hidden="true" />
                    </Button>
                    <Button
                        variant="outline"
                        size="icon-sm"
                        aria-label="Delete"
                    >
                        <Trash2Icon aria-hidden="true" />
                    </Button>
                </div>
            </Example>
        </>
    );
}
