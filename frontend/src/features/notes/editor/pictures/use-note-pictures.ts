import { useEffect, useState } from "react";
import type { Editor } from "@tiptap/react";
import { toast } from "@/components/ui/toast";
import { api } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import { shrinkPicture } from "@/lib/picture";
import type { NoteSaver } from "../../saving/note-saver";
import { picturesAddressOf } from "./note-picture";
import { startWaiting, stopWaiting } from "./waiting-pictures";

const MAX_WIDTH = 1600;
/** A picture of a long page can be this high. */
const MAX_HEIGHT = 8000;
/** Our backend accepts a little more. */
const MAX_PIXELS = 4_000_000;
/** Somebody could drop a whole folder. */
const MAX_AT_ONCE = 10;

/** Adds pictures to a note, and knows where the browser finds them. */
export class NotePictures {
    /**
     * Pictures from this visit. For somebody who is not the owner, a picture opens only after the
     * text with it is saved, so until then it comes from this browser.
     */
    private readonly fromHere = new Map<string, string>();

    constructor(
        private readonly noteId: string,
        private readonly saver: NoteSaver,
    ) {}

    addressOf = (pictureId: string) =>
        this.fromHere.get(pictureId) ??
        picturesAddressOf(this.noteId) + pictureId;

    /** Puts them one below the other. "at" is a place in the text, such as the cursor. */
    async add(editor: Editor, files: File[], at: number) {
        const pictures = files.filter(({ type }) => type.startsWith("image/"));

        if (pictures.length < files.length) {
            toast.add({
                type: "error",
                title: "A note can only have pictures",
                description: "Upload other files on the page Files.",
            });
        }

        const waiting = pictures.slice(0, MAX_AT_ONCE).map((file) => {
            const id = crypto.randomUUID();
            startWaiting(editor.view, id, at);

            return { id, file };
        });

        if (pictures.length > MAX_AT_ONCE) {
            toast.add({
                title: `We add the first ${MAX_AT_ONCE} pictures`,
                description: "Add the others after that.",
            });
        }

        for (const { id, file } of waiting) {
            await this.addOne(editor, id, file);
        }
    }

    forget() {
        this.fromHere.forEach((address) => URL.revokeObjectURL(address));
        this.fromHere.clear();
    }

    private async addOne(editor: Editor, waitingId: string, file: File) {
        try {
            const attrs = await this.send(file);

            if (editor.isDestroyed) {
                return;
            }

            const place = stopWaiting(editor.view, waitingId);

            if (place !== undefined) {
                editor
                    .chain()
                    .insertContentAt(place, { type: "picture", attrs })
                    .run();
            }
        } catch (error) {
            if (editor.isDestroyed) {
                return;
            }

            stopWaiting(editor.view, waitingId);
            toast.add({
                type: "error",
                title: "We could not add the picture",
                description: (error as Error).message,
            });
        }
    }

    private async send(file: File) {
        const smaller = await shrinkPicture(file, scaleFor);

        if (!(await this.saver.makeSureItExists())) {
            throw new Error(
                "The note is not saved yet. Try again when it is saved.",
            );
        }

        const picture = await api.upload(
            withIds("/notes/{noteId}/pictures", { noteId: this.noteId }),
            new File([smaller], "picture.jpg", { type: smaller.type }),
        );

        this.fromHere.set(picture.pictureId, URL.createObjectURL(smaller));

        return picture;
    }
}

export function useNotePictures(noteId: string, saver: NoteSaver) {
    const [pictures] = useState(() => new NotePictures(noteId, saver));

    useEffect(() => () => pictures.forget(), [pictures]);

    return pictures;
}

export const scaleFor = ({
    width,
    height,
}: {
    width: number;
    height: number;
}) =>
    Math.min(
        1,
        MAX_WIDTH / width,
        MAX_HEIGHT / height,
        Math.sqrt(MAX_PIXELS / (width * height)),
    );
