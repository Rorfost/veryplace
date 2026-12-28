"use client";

import Link from "next/link";
import { RotateCcwIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import { FormError } from "@/components/ui/form";
import { AuthFrame } from "../auth-frame";
import { FormHeading } from "../form-heading";
import { textLink } from "../form-parts";
import { isInvalidLink } from "../link-problem";
import { useRestoreAccount } from "../mutations";
import { useLinkToken } from "../use-link-token";

/**
 * Opens with the link that we send when an account was deleted. It needs a click, because some mail
 * programs open every link by themselves.
 */
export function RestoreAccountScreen() {
    const token = useLinkToken();
    const restore = useRestoreAccount();

    return (
        <AuthFrame
            side="left"
            words={restore.isSuccess ? "All set" : "Welcome back"}
            text="We kept everything for you."
            leaves={[
                {
                    name: "account",
                    thing: <RotateCcwIcon />,
                    isFilled: restore.isSuccess,
                },
            ]}
            problem={restore.isError ? restore.submittedAt : undefined}
        >
            {restore.isSuccess ? (
                <Restored />
            ) : token === null || isInvalidLink(restore.error) ? (
                <InvalidLink />
            ) : (
                <>
                    <FormHeading title="Restore your account">
                        Your account comes back with everything in it. Then you
                        can log in again.
                    </FormHeading>

                    <div className="flex flex-col gap-5">
                        <FormError>{restore.error?.message}</FormError>

                        <Button
                            loading={restore.isPending}
                            onClick={() => token && restore.mutate(token)}
                        >
                            Restore account
                        </Button>
                    </div>
                </>
            )}
        </AuthFrame>
    );
}

function Restored() {
    return (
        <>
            <FormHeading title="Your account is back" takesFocus>
                Everything is still there. Log in the same way as before.
            </FormHeading>

            <ButtonLink href="/login" className="w-full">
                Log in
            </ButtonLink>

            <p className="mt-6 text-pretty text-muted-foreground">
                Did someone else delete it? Then{" "}
                <Link href="/forgot-password" className={textLink}>
                    choose a new password
                </Link>{" "}
                first, so this person cannot log in again.
            </p>
        </>
    );
}

function InvalidLink() {
    return (
        <>
            <FormHeading title="This link does not work" takesFocus>
                It works once, and only for 30 days after the account was
                deleted. If your account is still deleted, try to log in. Then
                we send you a new link.
            </FormHeading>

            <ButtonLink href="/login" className="w-full">
                Log in
            </ButtonLink>
        </>
    );
}
