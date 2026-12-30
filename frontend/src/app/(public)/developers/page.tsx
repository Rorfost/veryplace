import type { Metadata } from "next";
import { HintPage } from "@/features/developers/start/hint-page";

export const metadata: Metadata = {
    title: "For developers",
    description:
        "VeryPlace has a hidden developer mode: a guide to the API, all parts of the design, and a look inside the app while you use it.",
};

export default function Page() {
    return <HintPage />;
}
