import { CodeXmlIcon } from "lucide-react";
import { Message, MessagePage } from "@/components/message";
import { ButtonLink } from "@/components/ui/button-link";
import { buttonVariants } from "@/components/ui/button-variants";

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
                    You need an account. Go to the end of your settings, and tap
                    the version until something happens, like for the developer
                    options of an Android phone.
                </p>
                {/* Not a Link, because only the browser keeps "#about" on the way over the login. */}
                <a
                    href="/settings#about"
                    className={buttonVariants({ size: "lg" })}
                >
                    Look for it
                </a>
                <ButtonLink href={SOURCE_CODE} variant="outline" size="lg">
                    Source code
                </ButtonLink>
            </Message>
        </MessagePage>
    );
}
