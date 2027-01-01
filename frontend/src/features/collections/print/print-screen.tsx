import { useId, useRef, useState } from "react";
import { PrinterIcon } from "lucide-react";
import { MainHeading } from "@/components/main-heading";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { LoadingIndicator } from "@/components/ui/spinner";
import type { Section } from "../queries";
import { PrintedSheet, type PrintedThing } from "./printed-sheet";
import { type PrintedNote, usePrintedNotes } from "./use-printed-notes";

export type PrintedCollection = {
    name: string;
    description: string | null;
    sections: Section[];
    things: PrintedThing[];
};

type PrintScreenProps = {
    collection: PrintedCollection;
    /** The name of the owner. Empty when the owner does not show it. */
    owner?: string;
    /** The link back to the collection, and its QR code. Without a link, both are empty. */
    link?: { url: string; qrCode: string };
    loadNote: (noteId: string) => Promise<PrintedNote>;
    /** Leads back to the collection. */
    back: React.ReactNode;
};

/** The things above the first heading. */
const WITHOUT_SECTION = "none";

/** A whole collection on one clean page. The browser prints it, or saves it as a PDF. */
export function PrintScreen({
    collection,
    loadNote,
    back,
    ...sheet
}: PrintScreenProps) {
    const { sections, things } = collection;
    const [leftOut, setLeftOut] = useState<string[]>([]);
    const [isPreparing, setIsPreparing] = useState(false);
    const paper = useRef<HTMLDivElement>(null);
    const titleId = useId();

    const isChosen = ({ sectionId }: PrintedThing) =>
        !leftOut.includes(sectionId ?? WITHOUT_SECTION);
    const chosen = things.filter(isChosen);
    const noteIds = chosen
        .filter(({ kind }) => kind === "NOTE")
        .map(({ id }) => id);
    const { notes, ready, isMissing, tryAgain } = usePrintedNotes(
        noteIds,
        loadNote,
    );
    const isLoading = ready < noteIds.length;

    const parts = [
        ...(things.some(({ sectionId }) => sectionId === null)
            ? [{ id: WITHOUT_SECTION, title: "Things without a section" }]
            : []),
        ...sections.filter(({ id }) =>
            things.some(({ sectionId }) => sectionId === id),
        ),
    ];

    async function print() {
        setIsPreparing(true);
        await loadAllPictures(paper.current!);
        setIsPreparing(false);

        // The browser uses it as the name of the PDF.
        const title = document.title;
        document.title = collection.name;
        window.print();
        document.title = title;
    }

    return (
        <div className="w-full max-w-3xl">
            {back}
            <MainHeading takesFocus className="text-3xl md:text-4xl">
                Print or save as PDF
            </MainHeading>
            <p className="mt-3 max-w-prose text-lg text-pretty text-muted-foreground">
                This is the page. To get a PDF, choose “Save as PDF” in the next
                window instead of a printer.
            </p>

            {parts.length > 1 && (
                <fieldset className="mt-6">
                    <legend id={titleId} className="mb-1 font-semibold">
                        What do you want on it?
                    </legend>
                    <div className="flex flex-wrap gap-x-6">
                        {parts.map(({ id, title }) => (
                            <label
                                key={id}
                                className="flex min-h-control cursor-pointer items-center gap-2.5 wrap-anywhere"
                            >
                                <Checkbox
                                    checked={!leftOut.includes(id)}
                                    onCheckedChange={(isOn) =>
                                        setLeftOut(
                                            isOn
                                                ? leftOut.filter(
                                                      (other) => other !== id,
                                                  )
                                                : [...leftOut, id],
                                        )
                                    }
                                />
                                <span dir="auto">{title}</span>
                            </label>
                        ))}
                    </div>
                </fieldset>
            )}

            {isMissing && (
                <Alert variant="error" className="mt-6">
                    <div className="flex flex-col items-start gap-3">
                        We could not load every note.
                        <Button variant="outline" size="sm" onClick={tryAgain}>
                            Try again
                        </Button>
                    </div>
                </Alert>
            )}

            <div className="mt-6 mb-8 flex flex-wrap items-center gap-4">
                <Button
                    size="lg"
                    disabled={isLoading || chosen.length === 0}
                    loading={isPreparing}
                    onClick={print}
                >
                    <PrinterIcon aria-hidden="true" />
                    Print or save as PDF
                </Button>
                {isLoading && (
                    <LoadingIndicator>
                        {`Loading the notes, ${ready} of ${noteIds.length}…`}
                    </LoadingIndicator>
                )}
            </div>

            <PrintedSheet
                ref={paper}
                collection={{
                    ...collection,
                    sections: sections.filter(({ id }) =>
                        chosen.some(({ sectionId }) => sectionId === id),
                    ),
                    things: chosen,
                }}
                notes={notes}
                {...sheet}
            />
        </div>
    );
}

/** A browser loads a picture only when it comes near the screen, but the paper needs all of them. */
async function loadAllPictures(paper: HTMLElement) {
    const pictures = [...paper.querySelectorAll("img")];

    pictures.forEach((picture) => {
        picture.loading = "eager";
    });

    // A picture that does not load must not stop the others.
    await Promise.all(
        pictures.map((picture) => picture.decode().catch(() => {})),
    );
}
