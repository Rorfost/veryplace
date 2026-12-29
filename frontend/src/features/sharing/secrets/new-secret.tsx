import { useState } from "react";
import { Button } from "@/components/ui/button";
import { ReadyLink } from "../owner/ready-link";
import { CreateSecretForm } from "./create-secret-form";

type NewSecretProps = {
    /** What the user already typed somewhere else. */
    secret?: string;
    onCreated?: () => void;
};

/** Makes a link that opens one time, and then shows it in the same place. */
export function NewSecret({ secret, onCreated }: NewSecretProps) {
    const [link, setLink] = useState<string | null>(null);
    const [madeOne, setMadeOne] = useState(false);

    if (!link) {
        return (
            <CreateSecretForm
                secret={madeOne ? undefined : secret}
                // The button "Create another" is gone, so the focus needs a new place.
                autoFocus={madeOne}
                onCreated={(created) => {
                    setLink(created);
                    setMadeOne(true);
                    onCreated?.();
                }}
            />
        );
    }

    return (
        <ReadyLink
            title="Your secret link is ready"
            url={link}
            text={
                <>
                    <strong className="font-semibold text-foreground">
                        Copy it now, because nobody can show it to you again.
                    </strong>{" "}
                    The end of the link is the only key to your secret. The link
                    opens one time, and then the secret is deleted. So do not
                    open it yourself.
                </>
            }
        >
            <Button variant="outline" onClick={() => setLink(null)}>
                Create another
            </Button>
        </ReadyLink>
    );
}
