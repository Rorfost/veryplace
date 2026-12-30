import type { Metadata } from "next";
import { IncomingScreen } from "@/features/save-from-anywhere/incoming-screen";

export const metadata: Metadata = {
    title: "Save",
    robots: { index: false },
};

/** Works without a login, because the login page would lose what comes after "#". */
export default function IncomingPage() {
    return <IncomingScreen />;
}
