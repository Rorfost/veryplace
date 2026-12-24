"use client";

import { useState } from "react";
import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { ButtonLink } from "@/components/ui/button-link";
import { showServerError } from "@/lib/form-errors";
import { AuthFrame } from "../auth-frame";
import { FormHeading } from "../form-heading";
import { FreshVisit } from "../fresh-visit";
import { isInvalidLink } from "../link-problem";
import { LockWall } from "../lock-wall";
import { useResetPassword } from "../mutations";
import { resetPasswordSchema, type ResetPasswordValues } from "../schemas";
import { useLinkToken } from "../use-link-token";
import { ResetPasswordForm } from "./reset-password-form";

/** The code and the result stay when the user comes back to this page. The password does not. */
export function ResetPasswordScreen() {
    const token = useLinkToken();
    const [isChanged, setIsChanged] = useState(false);

    return (
        <FreshVisit>
            <ResetPassword
                token={token}
                isChanged={isChanged}
                onChanged={() => setIsChanged(true)}
            />
        </FreshVisit>
    );
}

type ResetPasswordProps = {
    token: string | null | undefined;
    isChanged: boolean;
    onChanged: () => void;
};

function ResetPassword({ token, isChanged, onChanged }: ResetPasswordProps) {
    const resetPassword = useResetPassword();
    const [isPasswordVisible, setIsPasswordVisible] = useState(false);

    const form = useForm<ResetPasswordValues>({
        resolver: zodResolver(resetPasswordSchema),
        defaultValues: { newPassword: "" },
    });

    const needsNewLink = token === null || isInvalidLink(resetPassword.error);

    const submit = form.handleSubmit(({ newPassword }) => {
        if (!token) {
            return;
        }

        resetPassword.mutate(
            { token, newPassword },
            {
                onSuccess: onChanged,
                onError: (error) =>
                    showServerError(form, error, {
                        LEAKED_PASSWORD: "newPassword",
                    }),
            },
        );
    });

    return (
        <AuthFrame
            wallSide="left"
            wall={
                <LockWall
                    words={isChanged ? "All set" : "Fresh start"}
                    isMailSealed
                    isEyeOpen={isPasswordVisible}
                    status={isChanged ? "success" : resetPassword.status}
                    submittedAt={resetPassword.submittedAt}
                />
            }
        >
            {isChanged ? (
                <>
                    <FormHeading title="Your password is changed" takesFocus>
                        We logged you out on all devices. Log in with your new
                        password.
                    </FormHeading>

                    <ButtonLink href="/login" className="w-full">
                        Log in
                    </ButtonLink>
                </>
            ) : needsNewLink ? (
                <>
                    <FormHeading title="This link does not work" takesFocus>
                        A link works once, and only for 1 hour.
                    </FormHeading>

                    <ButtonLink href="/forgot-password" className="w-full">
                        Ask for a new link
                    </ButtonLink>
                </>
            ) : (
                <>
                    <FormHeading title="Choose a new password">
                        We will log you out on all devices.
                    </FormHeading>

                    <ResetPasswordForm
                        form={form}
                        isPending={resetPassword.isPending}
                        onSubmit={submit}
                        onPasswordVisibilityChange={setIsPasswordVisible}
                    />
                </>
            )}
        </AuthFrame>
    );
}
