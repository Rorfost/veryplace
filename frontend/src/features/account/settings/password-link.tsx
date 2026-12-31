import { cn } from "cn";
import { Alert } from "@/components/ui/alert";
import { FormError } from "@/components/ui/form";
import { EmailAddress, textLink } from "../form-parts";
import { useForgotPassword } from "../mutations";
import { useAccount } from "../session/login-watcher";
import {
    SECONDS_BETWEEN_LINKS,
    toShortTime,
    useCountdown,
} from "../use-countdown";

type PasswordLink = ReturnType<typeof usePasswordLink>;

/** Sends a link to choose a new password. It goes to the email of the account, never to another one. */
export function usePasswordLink() {
    const { email } = useAccount();
    const sendLink = useForgotPassword();
    const [secondsLeft, startCountdown] = useCountdown(0);

    function send() {
        sendLink.mutate(email, {
            onSuccess: () => startCountdown(SECONDS_BETWEEN_LINKS),
            onError: (error) => startCountdown(error.retryAfterSeconds ?? 0),
        });
    }

    return {
        email,
        send,
        isSending: sendLink.isPending,
        isSent: sendLink.isSuccess,
        error: sendLink.error,
        /** Undefined when the user can send a link now. */
        waitText:
            secondsLeft > 0
                ? `Send again in ${toShortTime(secondsLeft)}`
                : undefined,
    };
}

/** For someone who is logged in. It keeps the focus while it waits. */
export function ForgotPasswordButton({ link }: { link: PasswordLink }) {
    const isWaiting = link.isSending || link.waitText !== undefined;

    return (
        <button
            type="button"
            aria-disabled={isWaiting || undefined}
            onClick={() => !isWaiting && link.send()}
            className={cn(
                textLink,
                "cursor-pointer tabular-nums aria-disabled:cursor-default aria-disabled:text-muted-foreground aria-disabled:no-underline",
                // An invisible area makes it easy to tap.
                "relative after:absolute after:inset-x-0 after:-top-3.5 after:-bottom-1.5",
            )}
        >
            {link.waitText ?? (link.isSent ? "Send again" : "Forgot password?")}
        </button>
    );
}

/** What happened with the link. Shows nothing before the user asks for one. */
export function PasswordLinkResult({ link }: { link: PasswordLink }) {
    if (!link.isSent) {
        return <FormError>{link.error?.message}</FormError>;
    }

    return (
        <Alert variant="success">
            <p>
                We sent a link to <EmailAddress>{link.email}</EmailAddress>. It
                works for 1 hour. After you save the new password, log in again
                on all your devices.
            </p>
        </Alert>
    );
}
