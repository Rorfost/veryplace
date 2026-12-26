import type { Metadata } from "next";
import { FreshVisit } from "@/components/fresh-visit";
import { NewSecretScreen } from "@/features/sharing/secrets/new-secret-screen";

export const metadata: Metadata = {
    title: "New secret",
};

export default function NewSecretPage() {
    return (
        <FreshVisit>
            <NewSecretScreen />
        </FreshVisit>
    );
}
