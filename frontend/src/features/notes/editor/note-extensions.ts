import { TaskItem, TaskList } from "@tiptap/extension-list";
import StarterKit from "@tiptap/starter-kit";
import { isSafeAddress } from "./link-address";
import { PictureNode } from "./pictures/picture-node";

/**
 * Every part that a note can have. The backend has the same list in "NoteReader" and refuses
 * everything else, so change both together.
 */
export const noteExtensions = [
    StarterKit.configure({
        heading: { levels: [1, 2, 3] },
        link: {
            // A click puts the cursor into the words. The bar below the tools opens the link.
            openOnClick: false,
            defaultProtocol: "https",
            isAllowedUri: isSafeAddress,
            HTMLAttributes: {
                target: "_blank",
                rel: "noopener noreferrer nofollow",
            },
        },
        dropcursor: { color: "var(--vp-focus)", width: 2 },
        // It would change a note as soon as the user opens it.
        trailingNode: false,
    }),
    TaskList,
    TaskItem.configure({
        nested: true,
        a11y: {
            checkboxLabel: ({ textContent }) => textContent || "Empty task",
        },
    }),
    PictureNode,
];
