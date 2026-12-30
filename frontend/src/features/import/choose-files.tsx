import { useRef } from "react";
import { FolderOpenIcon, UploadIcon } from "lucide-react";
import { cn } from "cn";
import { Button } from "@/components/ui/button";
import { useFileDrop } from "@/lib/use-file-drop";

/** Not every browser can choose a folder. Then the button does the same as the other one. */
const chooseFolder = { webkitdirectory: "" } as Record<string, string>;

export function ChooseFiles({
    onChoose,
}: {
    onChoose: (files: File[]) => void;
}) {
    const fileInput = useRef<HTMLInputElement>(null);
    const folderInput = useRef<HTMLInputElement>(null);

    function take(files: Iterable<File> | null) {
        const chosen = [...(files ?? [])];

        if (chosen.length > 0) {
            onChoose(chosen);
        }
    }

    const isOver = useFileDrop(({ files }) => take(files));

    return (
        <>
            <p className="max-w-prose text-lg text-pretty text-muted-foreground">
                Bring your bookmarks and notes with you. You see everything
                before we save it, and nothing is saved twice.
            </p>

            <div
                className={cn(
                    "mt-6 flex flex-col items-start gap-5 rounded-2xl border bg-card p-5 transition-colors duration-150 motion-reduce:transition-none sm:p-7",
                    isOver && "border-primary bg-soft",
                )}
            >
                <p className="text-lg font-semibold">
                    {isOver
                        ? "Drop them to read them"
                        : "Choose files, or drop them here"}
                </p>
                <div className="flex flex-wrap gap-3">
                    <Button onClick={() => fileInput.current?.click()}>
                        <UploadIcon aria-hidden="true" />
                        Choose files
                    </Button>
                    <Button
                        variant="outline"
                        onClick={() => folderInput.current?.click()}
                    >
                        <FolderOpenIcon aria-hidden="true" />
                        Choose a folder
                    </Button>
                </div>
                <p className="text-sm text-pretty text-muted-foreground">
                    Your browser reads the files. We only get what you choose on
                    the next page.
                </p>

                <input
                    ref={fileInput}
                    type="file"
                    multiple
                    hidden
                    accept=".html,.htm,.md,.markdown,.txt"
                    aria-label="Files to import"
                    onChange={({ target }) => take(target.files)}
                />
                <input
                    ref={folderInput}
                    type="file"
                    multiple
                    hidden
                    {...chooseFolder}
                    aria-label="Folder to import"
                    onChange={({ target }) => take(target.files)}
                />
            </div>

            <dl className="mt-8 flex flex-col gap-6 sm:grid sm:grid-cols-2 sm:gap-8">
                <Help title="Bookmarks of a browser">
                    In Chrome, Edge, Firefox or Safari, open the bookmarks and
                    choose “Export”. You get one HTML file. Each folder becomes
                    a collection.
                </Help>
                <Help title="Notes">
                    Text, Markdown and HTML files work, for example from
                    Obsidian or Notion. Unpack a ZIP file first, and then choose
                    the folder. Pictures stay behind.
                </Help>
            </dl>
        </>
    );
}

function Help({
    title,
    children,
}: {
    title: string;
    children: React.ReactNode;
}) {
    return (
        <div>
            <dt className="font-semibold">{title}</dt>
            <dd className="mt-1 text-pretty text-muted-foreground">
                {children}
            </dd>
        </div>
    );
}
