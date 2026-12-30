import { CodeXmlIcon } from "lucide-react";
import { Message, MessagePage } from "@/components/message";
import { ButtonLink } from "@/components/ui/button-link";

export const SOURCE_CODE = "https://github.com/Rorfost/veryplace";

/** For everybody. It says that developer mode exists, and gives a hint where it is. */
export function HintPage() {
    return (
        <MessagePage>
            <Message
                icon={CodeXmlIcon}
                title="There is a hidden part for developers"
                text="VeryPlace has a developer mode. It opens a guide to our whole API, every part of our design, and an X-ray that shows what the app does while you use it."
            >
                <p className="mb-3 max-w-prose text-lg text-pretty">
                    We do not say exactly how to turn it on. But it is in your
                    settings, near the version. If you ever opened the developer
                    options of an Android phone, your finger knows what to do.
                </p>
                <ButtonLink href="/settings#about" size="lg">
                    Look for it
                </ButtonLink>
                <ButtonLink href={SOURCE_CODE} variant="outline" size="lg">
                    Source code
                </ButtonLink>
            </Message>
        </MessagePage>
    );
}
