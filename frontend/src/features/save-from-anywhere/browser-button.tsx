import { useState } from "react";
import { BookmarkPlusIcon } from "lucide-react";
import { buttonVariants } from "@/components/ui/button-variants";
import { toBrowserButton } from "./browser-button-program";

/** The user drags it into the bookmarks of the browser. A click there opens our page to save it. */
export function BrowserButton() {
    const [wasClicked, setWasClicked] = useState(false);

    /** React refuses an address that is a program, because it is often an attack. This one is ours. */
    function setProgram(link: HTMLAnchorElement | null) {
        link?.setAttribute("href", toBrowserButton(window.location.origin));
    }

    return (
        <div className="flex flex-col items-start gap-5">
            <a
                ref={setProgram}
                draggable
                onClick={(event) => {
                    event.preventDefault();
                    setWasClicked(true);
                }}
                className={buttonVariants({
                    size: "lg",
                    className: "cursor-grab active:cursor-grabbing",
                })}
            >
                <BookmarkPlusIcon aria-hidden="true" />
                Save to VeryPlace
            </a>

            <ol className="flex max-w-prose list-decimal flex-col gap-2 pl-5 marker:text-muted-foreground">
                <li className="pl-1.5 text-pretty">
                    Show the bookmarks bar of your browser: Ctrl+Shift+B, or
                    ⌘+Shift+B on a Mac.
                </li>
                <li className="pl-1.5 text-pretty">
                    Drag the button above into that bar with your mouse.
                </li>
                <li className="pl-1.5 text-pretty">
                    On any website, click it there. If you mark some words
                    first, they come too.
                </li>
            </ol>

            <p role="status" className="font-medium empty:hidden">
                {wasClicked &&
                    "Here it does nothing. Drag it into the bookmarks bar first."}
            </p>
        </div>
    );
}
