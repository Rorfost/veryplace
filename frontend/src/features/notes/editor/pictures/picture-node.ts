import { mergeAttributes, Node } from "@tiptap/react";
import { widthOnThePage } from "./picture-size";

export type PictureOptions = {
    /** Where the browser finds a picture. Only the editor needs it. */
    addressOf: (pictureId: string) => string;
};

/**
 * A picture inside of a note. The text only keeps its ID and its size. A picture of another website
 * never gets into a note, because opening the note would tell that website about it.
 */
export const PictureNode = Node.create<PictureOptions>({
    name: "picture",
    group: "block",
    atom: true,
    draggable: true,

    addOptions: () => ({ addressOf: () => "" }),

    addAttributes: () => ({
        pictureId: fromData("picture-id", (text) => text),
        width: fromData("width", Number),
        height: fromData("height", Number),
        alt: {
            default: null,
            parseHTML: (element) => element.getAttribute("alt") || null,
            renderHTML: ({ alt }) => ({ alt: alt ?? "" }),
        },
    }),

    parseHTML: () => [{ tag: "img[data-picture-id]" }],

    renderHTML: ({ HTMLAttributes }) => [
        "img",
        mergeAttributes(HTMLAttributes),
    ],

    addNodeView() {
        return ({ node }) => {
            const { pictureId, width, height, alt } = node.attrs;
            const frame = document.createElement("figure");
            const image = document.createElement("img");

            image.width = width;
            image.height = height;
            image.style.width = widthOnThePage({ width, height });
            image.alt = alt ?? "";
            image.draggable = false;
            loadAgainAfterProblem(image, () => {
                frame.dataset.missing = "true";
                frame.replaceChildren(
                    alt || "This picture is not here anymore.",
                );
            });
            image.src = this.options.addressOf(pictureId);
            frame.append(image);

            return { dom: frame };
        };
    },
});

/** A picture from another note works only after the note is saved, which takes a moment. */
const TRY_AGAIN_AFTER = [2000, 5000];

function loadAgainAfterProblem(
    image: HTMLImageElement,
    onGivingUp: () => void,
) {
    let tries = 0;

    image.addEventListener("error", () => {
        const wait = TRY_AGAIN_AFTER[tries++];

        if (wait === undefined) {
            onGivingUp();
            return;
        }

        const address = image.src;
        setTimeout(() => {
            image.src = "";
            image.src = address;
        }, wait);
    });
}

function fromData<Value>(name: string, toValue: (text: string) => Value) {
    return {
        default: null,
        parseHTML: (element: HTMLElement) =>
            toValue(element.getAttribute(`data-${name}`) ?? ""),
        renderHTML: (attributes: Record<string, unknown>) => ({
            [`data-${name}`]: attributes[toFieldName(name)],
        }),
    };
}

const toFieldName = (name: string) =>
    name === "picture-id" ? "pictureId" : name;
