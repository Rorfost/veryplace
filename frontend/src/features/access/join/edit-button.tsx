import { PencilIcon } from "lucide-react";
import { ButtonLink } from "@/components/ui/button-link";
import { saveJoinKey } from "./join-key";

/** For a visitor of a link with "Can edit". The next page asks for a login when it is necessary. */
export function EditButton({ visitKey }: { visitKey: string }) {
    return (
        <ButtonLink
            href="/shared/join"
            prefetch={false}
            variant="outline"
            onClick={() => saveJoinKey(visitKey)}
        >
            <PencilIcon aria-hidden="true" />
            Edit
        </ButtonLink>
    );
}
