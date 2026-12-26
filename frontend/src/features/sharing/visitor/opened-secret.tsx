import { useEffect, useState } from "react";
import { KeyRoundIcon } from "lucide-react";
import { MainHeading } from "@/components/main-heading";
import { Message } from "@/components/message";
import { ButtonLink } from "@/components/ui/button-link";
import { LoadingIndicator } from "@/components/ui/spinner";
import { unlockSecret, useSecretKey } from "../secret-lock";

/** Our server already deleted this secret, so it is only in this page now. */
export function OpenedSecret({ encryptedText }: { encryptedText: string }) {
    const secret = useUnlockedSecret(encryptedText);

    if (secret === undefined) {
        return <LoadingIndicator>Unlocking the secret…</LoadingIndicator>;
    }

    if (secret === null) {
        return (
            <Message
                icon={KeyRoundIcon}
                title="The key in this link is wrong"
                text="Do not close this page, because the secret opens only one time. Copy the whole link from the message again, and put it into the address bar here."
                isBroken
                takesFocus
            >
                <HomeButton />
            </Message>
        );
    }

    return (
        <article className="flex w-full max-w-3xl flex-col gap-6">
            <MainHeading takesFocus className="text-3xl">
                Your secret
            </MainHeading>

            <p
                dir="auto"
                className="rounded-xl border bg-card p-4 text-lg wrap-anywhere whitespace-pre-wrap sm:p-5"
            >
                {secret}
            </p>

            <p className="max-w-prose text-pretty text-muted-foreground">
                Save it now if you need it later. VeryPlace has deleted it, so
                nobody can open this link again.
            </p>
        </article>
    );
}

/** Shown before the secret opens, so nothing is lost. */
export function MissingKey() {
    return (
        <Message
            icon={KeyRoundIcon}
            title="This link is not complete"
            text="The last part is missing, and it is the key to the secret. Copy the whole link from the message again. Nobody has opened the secret yet."
            isBroken
        >
            <HomeButton />
        </Message>
    );
}

function HomeButton() {
    return (
        <ButtonLink href="/" size="lg">
            Go to the home page
        </ButtonLink>
    );
}

/** Undefined while it unlocks, and null when the key is wrong. Another key in the address tries again. */
function useUnlockedSecret(encryptedText: string) {
    const key = useSecretKey();
    const [secret, setSecret] = useState<string | null>();

    useEffect(() => {
        let isOld = false;

        unlockSecret(encryptedText, key ?? "")
            .catch(() => null)
            .then((unlocked) => {
                if (!isOld) {
                    setSecret(unlocked);
                }
            });

        return () => {
            isOld = true;
        };
    }, [encryptedText, key]);

    return secret;
}
