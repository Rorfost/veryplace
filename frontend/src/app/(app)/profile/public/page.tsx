import type { Metadata } from "next";
import { ProfileEditorScreen } from "@/features/public-profile/editor/profile-editor-screen";

export const metadata: Metadata = {
    title: "Public profile",
};

export default function PublicProfileEditorPage() {
    return <ProfileEditorScreen />;
}
