"use client";

import {
    LockIcon,
    MailCheckIcon,
    MailIcon,
    MailOpenIcon,
    UnlinkIcon,
} from "lucide-react";
import { Message } from "@/components/message";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import { FormError } from "@/components/ui/form";
import { isInvalidLink } from "../link-problem";
import { useConfirmNewEmail } from "../mutations";
import { loginAddress } from "../next-page";
import { useEmailChange } from "../queries";
import { useLogOut } from "../session/log-out";
import { useAccount } from "../session/login-watcher";
import { useLinkToken } from "../use-link-token";

/**
 * Opens with the link that we sent to the new email. The change needs a click, because some mail
 * programs open every link by themselves.
 */
export function ConfirmNewEmailScreen() {
    const token = useLinkToken();
    const waiting = useEmailChange();
    const newEmail = waiting.data?.newEmail;
    const confirm = useConfirmNewEmail();

    if (confirm.isSuccess) {
        return <Confirmed />;
    }

    if (isInvalidLink(confirm.error)) {
        return <InvalidLink takesFocus />;
    }

    if (token === null) {
        if (waiting.isPending) {
            return null;
        }

        return newEmail ? <OpenAgain newEmail={newEmail} /> : <InvalidLink />;
    }

    if (token && confirm.error?.code === "LINK_OF_ANOTHER_ACCOUNT") {
        return <OtherAccount token={token} />;
    }

    return (
        <Message
            icon={MailIcon}
            title="Confirm your new email"
            text={`From now on, you log in with ${newEmail ?? "your new email"}.`}
        >
            {confirm.error && (
                <div className="w-full max-w-prose">
                    <FormError>{confirm.error.message}</FormError>
                </div>
            )}

            <Button
                size="lg"
                loading={confirm.isPending}
                onClick={() => token && confirm.mutate(token)}
            >
                Confirm new email
            </Button>
        </Message>
    );
}

function Confirmed() {
    return (
        <Message
            icon={MailCheckIcon}
            title="Your new email works"
            text="You log in with it from now on. We told your old email about the change."
            takesFocus
        >
            <ButtonLink href="/settings" size="lg">
                Open settings
            </ButtonLink>
        </Message>
    );
}

/** A login with Google leaves our website, so the code of the link is lost on the way. */
function OpenAgain({ newEmail }: { newEmail: string }) {
    return (
        <Message
            icon={MailOpenIcon}
            title="Open the link once more"
            text={`You are logged in now. Open the link that we sent to ${newEmail} again, and confirm it.`}
        >
            <ButtonLink href="/settings" size="lg" variant="outline">
                Open settings
            </ButtonLink>
        </Message>
    );
}

function InvalidLink({ takesFocus }: { takesFocus?: boolean }) {
    return (
        <Message
            icon={UnlinkIcon}
            isBroken
            title="This link does not work"
            text="It works once, and only for 24 hours. In the settings, you see your email and can change it again."
            takesFocus={takesFocus}
        >
            <ButtonLink href="/settings" size="lg">
                Open settings
            </ButtonLink>
        </Message>
    );
}

function OtherAccount({ token }: { token: string }) {
    const { email } = useAccount();

    // The code comes after "#", so it never reaches a server. The login gives it back to this page.
    const { logOut, isLeaving } = useLogOut(
        `${loginAddress("/confirm-new-email")}#token=${token}`,
    );

    return (
        <Message
            icon={LockIcon}
            isBroken
            title="This link is for another account"
            text={`You are logged in as ${email}. Log out, then log in to the account that gets the new email.`}
            takesFocus
        >
            <Button size="lg" loading={isLeaving} onClick={logOut}>
                Log out
            </Button>
            <ButtonLink href="/dashboard" size="lg" variant="outline">
                Stay logged in
            </ButtonLink>
        </Message>
    );
}
