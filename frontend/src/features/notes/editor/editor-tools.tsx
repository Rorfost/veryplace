"use client";

import { Toolbar } from "@base-ui/react/toolbar";
import { type Editor, useEditorState } from "@tiptap/react";
import { cn } from "cn";
import {
    ChevronDownIcon,
    LinkIcon,
    type LucideIcon,
    PlusIcon,
    RedoIcon,
    TypeIcon,
    UndoIcon,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import {
    Menu,
    MenuContent,
    MenuChoiceItem,
    MenuTrigger,
} from "@/components/ui/menu";
import { PictureButton } from "./pictures/picture-button";
import type { NotePictures } from "./pictures/use-note-pictures";
import { lineTools, listTools, moreTools, type Tool, wordTools } from "./tools";

type EditorToolsProps = {
    editor: Editor;
    onEditLink: () => void;
    pictures?: NotePictures;
    className?: string;
};

/** The buttons above a text that change its format. The arrow keys move between them. */
export function EditorTools({
    editor,
    onEditLink,
    pictures,
    className,
}: EditorToolsProps) {
    const { canUndo, canRedo, isLink } = useEditorState({
        editor,
        selector: ({ editor }) => ({
            canUndo: editor.can().undo(),
            canRedo: editor.can().redo(),
            isLink: editor.isActive("link"),
        }),
    });

    return (
        <Toolbar.Root
            aria-label="Format"
            // The cursor stays in the text, and a phone keeps its keyboard open.
            onMouseDown={(event) => event.preventDefault()}
            className={cn(
                "flex items-center gap-0.5 overflow-x-auto overscroll-x-contain [scrollbar-width:none]",
                className,
            )}
        >
            <ToolMenu
                editor={editor}
                label="Kind of text"
                icon={TypeIcon}
                tools={lineTools}
            />

            <Divider />
            {wordTools.map((tool) => (
                <ToggleTool key={tool.name} editor={editor} tool={tool} />
            ))}
            <ToolButton
                name="Link"
                keys="Ctrl+K"
                icon={LinkIcon}
                isOn={isLink}
                onClick={onEditLink}
            />
            {pictures && <PictureButton editor={editor} pictures={pictures} />}

            <Divider />
            {listTools.map((tool) => (
                <ToggleTool key={tool.name} editor={editor} tool={tool} />
            ))}
            <ToolMenu
                editor={editor}
                label="More formats"
                icon={PlusIcon}
                tools={moreTools}
            />

            <Divider />
            <ToolButton
                name="Undo"
                keys="Ctrl+Z"
                icon={UndoIcon}
                disabled={!canUndo}
                onClick={() => editor.chain().focus().undo().run()}
            />
            <ToolButton
                name="Redo"
                keys="Ctrl+Y"
                icon={RedoIcon}
                disabled={!canRedo}
                onClick={() => editor.chain().focus().redo().run()}
            />
        </Toolbar.Root>
    );
}

function Divider() {
    return <Toolbar.Separator className="mx-1 h-5 shrink-0 border-l" />;
}

type ToolButtonProps = {
    name: string;
    keys?: string;
    icon: LucideIcon;
    /** Leave it out for a button that does something once. */
    isOn?: boolean;
    disabled?: boolean;
    onClick: () => void;
};

/** One button in "EditorTools". */
export function ToolButton({
    name,
    keys,
    icon: Icon,
    isOn,
    disabled,
    onClick,
}: ToolButtonProps) {
    return (
        <Toolbar.Button
            aria-label={name}
            aria-pressed={isOn}
            title={keys ? `${name} (${keys})` : name}
            disabled={disabled}
            onClick={onClick}
            className={toolLook}
            render={<Button variant="ghost" size="icon" />}
        >
            <Icon aria-hidden="true" />
        </Toolbar.Button>
    );
}

/** On a computer with a mouse, the buttons are smaller, so all of them fit next to each other. */
const toolLook =
    "text-muted-foreground aria-pressed:bg-soft aria-pressed:text-soft-foreground pointer-fine:size-9 focus-visible:-outline-offset-2";

function ToggleTool({ editor, tool }: { editor: Editor; tool: Tool }) {
    const isOn = useEditorState({
        editor,
        selector: ({ editor }) => tool.isOn?.(editor),
    });

    return (
        <ToolButton
            name={tool.name}
            keys={tool.keys}
            icon={tool.icon}
            isOn={isOn}
            onClick={() => tool.use(editor.chain().focus()).run()}
        />
    );
}

type ToolMenuProps = {
    editor: Editor;
    label: string;
    icon: LucideIcon;
    tools: Tool[];
};

function ToolMenu({ editor, label, icon: Icon, tools }: ToolMenuProps) {
    const isOn = useEditorState({
        editor,
        selector: ({ editor }) => tools.map((tool) => tool.isOn?.(editor)),
    });

    return (
        <Menu>
            <Toolbar.Button
                aria-label={label}
                title={label}
                className={cn(toolLook, "gap-0.5 px-2 pointer-fine:w-auto")}
                render={
                    <MenuTrigger
                        render={<Button variant="ghost" className="shrink-0" />}
                    />
                }
            >
                <Icon aria-hidden="true" />
                <ChevronDownIcon aria-hidden="true" className="size-4" />
            </Toolbar.Button>

            {/* After a choice, the cursor goes back into the text and not to this button. */}
            <MenuContent finalFocus={() => editor.view.dom}>
                {tools.map((tool, index) => (
                    <MenuChoiceItem
                        key={tool.name}
                        checked={isOn[index] ?? false}
                        onClick={() => tool.use(editor.chain()).run()}
                    >
                        <tool.icon aria-hidden="true" />
                        {tool.name}
                    </MenuChoiceItem>
                ))}
            </MenuContent>
        </Menu>
    );
}
