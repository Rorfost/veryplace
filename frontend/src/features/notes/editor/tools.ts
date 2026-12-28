import type { ChainedCommands, Editor } from "@tiptap/react";
import {
    BoldIcon,
    CodeIcon,
    CodeXmlIcon,
    Heading1Icon,
    Heading2Icon,
    Heading3Icon,
    ItalicIcon,
    ListChecksIcon,
    ListIcon,
    ListOrderedIcon,
    type LucideIcon,
    MinusIcon,
    PilcrowIcon,
    QuoteIcon,
    StrikethroughIcon,
    UnderlineIcon,
} from "lucide-react";

export type Tool = {
    name: string;
    icon: LucideIcon;
    /** Such as "Ctrl+B". */
    keys?: string;
    /** Without it, the tool adds something once, such as a line. */
    isOn?: (editor: Editor) => boolean;
    use: (chain: ChainedCommands) => ChainedCommands;
};

/** What a line of the text is. */
export const lineTools: Tool[] = [
    {
        name: "Normal text",
        icon: PilcrowIcon,
        isOn: (editor) => editor.isActive("paragraph"),
        use: (chain) => chain.setParagraph(),
    },
    heading(1, "Large heading", Heading1Icon),
    heading(2, "Heading", Heading2Icon),
    heading(3, "Small heading", Heading3Icon),
];

/** What some words look like. */
export const wordTools: Tool[] = [
    {
        name: "Bold",
        icon: BoldIcon,
        keys: "Ctrl+B",
        isOn: (editor) => editor.isActive("bold"),
        use: (chain) => chain.toggleBold(),
    },
    {
        name: "Italic",
        icon: ItalicIcon,
        keys: "Ctrl+I",
        isOn: (editor) => editor.isActive("italic"),
        use: (chain) => chain.toggleItalic(),
    },
    {
        name: "Underline",
        icon: UnderlineIcon,
        keys: "Ctrl+U",
        isOn: (editor) => editor.isActive("underline"),
        use: (chain) => chain.toggleUnderline(),
    },
];

export const listTools: Tool[] = [
    {
        name: "Checklist",
        icon: ListChecksIcon,
        keys: "Ctrl+Shift+9",
        isOn: (editor) => editor.isActive("taskList"),
        use: (chain) => chain.toggleTaskList(),
    },
    {
        name: "List",
        icon: ListIcon,
        keys: "Ctrl+Shift+8",
        isOn: (editor) => editor.isActive("bulletList"),
        use: (chain) => chain.toggleBulletList(),
    },
    {
        name: "Numbered list",
        icon: ListOrderedIcon,
        keys: "Ctrl+Shift+7",
        isOn: (editor) => editor.isActive("orderedList"),
        use: (chain) => chain.toggleOrderedList(),
    },
];

/** People need these less often, so they are in a menu. */
export const moreTools: Tool[] = [
    {
        name: "Quote",
        icon: QuoteIcon,
        isOn: (editor) => editor.isActive("blockquote"),
        use: (chain) => chain.toggleBlockquote(),
    },
    {
        name: "Code block",
        icon: CodeXmlIcon,
        isOn: (editor) => editor.isActive("codeBlock"),
        use: (chain) => chain.toggleCodeBlock(),
    },
    {
        name: "Code in a line",
        icon: CodeIcon,
        isOn: (editor) => editor.isActive("code"),
        use: (chain) => chain.toggleCode(),
    },
    {
        name: "Strikethrough",
        icon: StrikethroughIcon,
        isOn: (editor) => editor.isActive("strike"),
        use: (chain) => chain.toggleStrike(),
    },
    {
        name: "Dividing line",
        icon: MinusIcon,
        use: (chain) => chain.setHorizontalRule(),
    },
];

function heading(level: 1 | 2 | 3, name: string, icon: LucideIcon): Tool {
    return {
        name,
        icon,
        isOn: (editor) => editor.isActive("heading", { level }),
        use: (chain) => chain.toggleHeading({ level }),
    };
}
