import { useRef } from "react";
import type { Editor } from "@tiptap/react";
import { ImageIcon } from "lucide-react";
import { ToolButton } from "../editor-tools";
import type { NotePictures } from "./use-note-pictures";

type PictureButtonProps = { editor: Editor; pictures: NotePictures };

export function PictureButton({ editor, pictures }: PictureButtonProps) {
    const input = useRef<HTMLInputElement>(null);

    return (
        <>
            <ToolButton
                name="Picture"
                icon={ImageIcon}
                onClick={() => input.current?.click()}
            />
            <input
                ref={input}
                type="file"
                accept="image/*"
                multiple
                hidden
                aria-label="Pictures for the note"
                onChange={({ target }) => {
                    void pictures.add(
                        editor,
                        [...(target.files ?? [])],
                        editor.state.selection.to,
                    );
                    // So the same picture works a second time.
                    target.value = "";
                }}
            />
        </>
    );
}
