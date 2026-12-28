import type { Metadata } from "next";
import { BookmarksScreen } from "@/features/bookmarks/bookmarks-screen";

export const metadata: Metadata = {
    title: "Bookmarks",
};

export default function BookmarksPage() {
    return <BookmarksScreen />;
}
