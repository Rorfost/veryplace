import type { Metadata } from "next";
import { NotesScreen } from "@/features/notes/notes-screen";

export const metadata: Metadata = {
    title: "Notes",
};

/**
 * All pages of the notes are one screen, because the list stays next to the open note. The screen
 * reads the address by itself, so the pages below are empty.
 */
export default function NotesLayout({ children }: LayoutProps<"/notes">) {
    return (
        <>
            <NotesScreen />
            {children}
        </>
    );
}
