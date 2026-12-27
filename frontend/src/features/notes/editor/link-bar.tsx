"use client";

import { type Editor, useEditorState } from "@tiptap/react";
import { ExternalLinkIcon, PencilIcon, UnlinkIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { buttonVariants } from "@/components/ui/button-variants";
import { withoutScheme } from "@/lib/short-address";
import { isSafeAddress } from "./link-address";

type LinkBarProps = { editor: Editor; onEditLink: () => void };

/**
 * Opens, changes or removes the link at the cursor, just below it. Without a link there, it shows
 * nothing. Put it into "EditorText".
 */
export function LinkBar({ editor, onEditLink }: LinkBarProps) {
    const link = useEditorState({
        editor,
        selector: ({ editor }) => findLink(editor),
    });

    if (!link || !isSafeAddress(link.address)) {
        return null;
    }

    const { address, top, left } = link;

    return (
        <div
            role="group"
            aria-label="Link"
            style={{ top, left: `min(${left}px, max(0px, 100% - 20rem))` }}
            className="absolute z-10 mt-1.5 flex w-fit max-w-80 cursor-default items-center rounded-xl border bg-popover p-1 text-popover-foreground shadow-overlay motion-safe:animate-appear"
        >
            <a
                href={address}
                target="_blank"
                rel="noopener noreferrer nofollow"
                className={buttonVariants({
                    variant: "ghost",
                    size: "sm",
                    className: "min-w-0 shrink text-link",
                })}
            >
                <ExternalLinkIcon aria-hidden="true" />
                <span className="sr-only">Open</span>
                <span className="truncate">{withoutScheme(address)}</span>
            </a>
            <Button
                variant="ghost"
                size="icon-sm"
                aria-label="Change the link"
                title="Change the link"
                onClick={onEditLink}
            >
                <PencilIcon aria-hidden="true" />
            </Button>
            <Button
                variant="ghost"
                size="icon-sm"
                aria-label="Remove the link"
                title="Remove the link"
                onClick={() =>
                    editor
                        .chain()
                        .focus()
                        .extendMarkRange("link")
                        .unsetLink()
                        .run()
                }
            >
                <UnlinkIcon aria-hidden="true" />
            </Button>
        </div>
    );
}

function findLink(editor: Editor) {
    if (!editor.isActive("link")) {
        return null;
    }

    const { view, state } = editor;
    const cursor = view.coordsAtPos(state.selection.to);
    const text = view.dom.getBoundingClientRect();

    return {
        address: (editor.getAttributes("link").href ?? "") as string,
        top: cursor.bottom - text.top,
        left: Math.max(0, cursor.left - text.left - 24),
    };
}
