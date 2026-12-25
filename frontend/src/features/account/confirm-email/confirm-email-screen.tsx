"use client";

import { useState } from "react";
import Link from "next/link";
import { zodResolver } from "@hookform/resolvers/zod";
import { KeyRoundIcon, MailIcon } from "lucide-react";
import { useForm, useWatch } from "react-hook-form";
import { ButtonLink } from "@/components/ui/button-link";
import { showServerError } from "@/lib/form-errors";
import { AuthFrame } from "../auth-frame";
import { FormHeading } from "../form-heading";
import { textLink } from "../form-parts";
import { FreshVisit } from "@/components/fresh-visit";
import { isInvalidLink } from "../link-problem";
import { useConfirmEmail } from "../mutations";
import { confirmEmailSchema, type ConfirmEmailValues } from "../schemas";
import { useLinkToken } from "../use-link-token";
import { ConfirmEmailForm } from "./confirm-email-form";
import { NewConfirmationLink } from "./new-confirmation-link";

/** The code and the result stay when the user comes back to this page. The password does not. */
export function ConfirmEmailScreen() {
    const token = useLinkToken();
    const [isConfirmed, setIsConfirmed] = useState(false);

    return (
        <FreshVisit>
            <ConfirmEmail
                token={token}
                isConfirmed={isConfirmed}
                onConfirmed={() => setIsConfirmed(true)}
            />
        </FreshVisit>
    );
}

type ConfirmEmailProps = {
    token: string | null | undefined;
    isConfirmed: boolean;
    onConfirmed: () => void;
};

function ConfirmEmail({ token, isConfirmed, onConfirmed }: ConfirmEmailProps) {
    const confirmEmail = useConfirmEmail();

    const form = useForm<ConfirmEmailValues>({
        resolver: zodResolver(confirmEmailSchema),
        defaultValues: { password: "" },
    });

    const password = useWatch({ control: form.control, name: "password" });
    const needsNewLink = token === null || isInvalidLink(confirmEmail.error);

    const submit = form.handleSubmit((values) => {
        if (!token) {
            return;
        }

        confirmEmail.mutate(
            { token, password: values.password },
            {
                onSuccess: onConfirmed,
                onError: (error) =>
                    showServerError(form, error, {
                        WRONG_PASSWORD: "password",
                    }),
            },
        );
    });

    return (
        <AuthFrame
            side="right"
            words={isConfirmed ? "All set" : "Almost there"}
            text="This shows us that the email is really yours. Nobody can use it without you."
            leaves={[
                { name: "email", thing: <MailIcon />, isFilled: isConfirmed },
                {
                    name: "password",
                    thing: <KeyRoundIcon />,
                    isFilled: isConfirmed || password !== "",
                },
            ]}
            problem={
                confirmEmail.isError ? confirmEmail.submittedAt : undefined
            }
        >
            {isConfirmed ? (
                <>
                    <FormHeading title="Your email is confirmed" takesFocus>
                        Your account is ready. You can log in now.
                    </FormHeading>

                    <ButtonLink href="/login" className="w-full">
                        Log in
                    </ButtonLink>
                </>
            ) : needsNewLink ? (
                <NewConfirmationLink />
            ) : (
                <>
                    <FormHeading title="Confirm your email">
                        Enter the password that you chose when you signed up.
                    </FormHeading>

                    <ConfirmEmailForm
                        form={form}
                        isPending={confirmEmail.isPending}
                        onSubmit={submit}
                    />

                    <p className="mt-6 text-pretty text-muted-foreground">
                        Forgot it?{" "}
                        <Link href="/signup" className={textLink}>
                            Sign up again
                        </Link>{" "}
                        with the same email and choose a new one.
                    </p>
                </>
            )}
        </AuthFrame>
    );
}
