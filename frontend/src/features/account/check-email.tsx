"use client";

import { useEffect, useRef } from "react";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { FormError, FormHeading, textLink } from "./form-parts";
import { useResendVerification } from "./mutations";
import { useCountdown } from "./use-countdown";

/** The backend sends at most one link per minute. */
const SECONDS_BETWEEN_LINKS = 60;

type CheckEmailProps = {
    email: string;
    onUseOtherEmail: () => void;
};

/**
 * Takes the place of the form after we sent an email. The answer of the backend is the same for
 * every address, so the text only says that we sent an email, and not which one.
 */
export function CheckEmail({ email, onUseOtherEmail }: CheckEmailProps) {
    const heading = useRef<HTMLHeadingElement>(null);
    const resend = useResendVerification();
    const [secondsLeft, startCountdown] = useCountdown(SECONDS_BETWEEN_LINKS);

    // The form with the focus is gone, so screen readers must learn what is here now.
    useEffect(() => heading.current?.focus(), []);

    function sendAgain() {
        resend.mutate(email, {
            onSuccess: () => startCountdown(SECONDS_BETWEEN_LINKS),
            onError: (error) => startCountdown(error.retryAfterSeconds ?? 0),
        });
    }

    return (
        <>
            <FormHeading title="Check your email" ref={heading}>
                We sent an email to{" "}
                <strong className="font-semibold wrap-anywhere text-foreground">
                    {email}
                </strong>
                . Open it to finish your account. If you cannot find it, look in
                your spam folder.
            </FormHeading>

            <div className="flex flex-col items-stretch gap-5">
                <FormError>{resend.error?.message}</FormError>

                {resend.isSuccess && (
                    <Alert variant="success">
                        If this email still needs to be confirmed, we sent a new
                        link.
                    </Alert>
                )}

                <Button
                    variant="outline"
                    loading={resend.isPending}
                    disabled={secondsLeft > 0}
                    onClick={sendAgain}
                    className="tabular-nums"
                >
                    {secondsLeft > 0
                        ? `Send again in ${secondsLeft} s`
                        : "Send again"}
                </Button>

                <button
                    type="button"
                    onClick={onUseOtherEmail}
                    className={`${textLink} min-h-11 cursor-pointer self-start`}
                >
                    Use another email
                </button>
            </div>
        </>
    );
}
