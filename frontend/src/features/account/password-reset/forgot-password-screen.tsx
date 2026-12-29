"use client";

import { useState } from "react";
import Link from "next/link";
import { zodResolver } from "@hookform/resolvers/zod";
import { useForm, useWatch } from "react-hook-form";
import { AuthFrame } from "../auth-frame";
import { newPasswordLeaves } from "../auth-leaves";
import { CheckEmail } from "../check-email";
import { EmailLinkForm } from "../email-link-form";
import { FormHeading } from "../form-heading";
import { EmailAddress, textLink } from "../form-parts";
import { useForgotPassword } from "../mutations";
import { emailLinkSchema, emailSchema, type EmailValues } from "../schemas";

export function ForgotPasswordScreen() {
    const sendLink = useForgotPassword();
    const [sentTo, setSentTo] = useState<string>();

    const form = useForm<EmailValues>({
        resolver: zodResolver(emailLinkSchema),
        defaultValues: { email: "" },
    });

    const email = useWatch({ control: form.control, name: "email" });

    return (
        <AuthFrame
            side="left"
            words={sentTo === undefined ? "No problem" : "Almost there"}
            text="It happens to everyone. Your things stay where they are."
            leaves={newPasswordLeaves({
                hasEmail: emailSchema.safeParse(email).success,
                hasLink: sentTo !== undefined,
                hasPassword: false,
                isSaved: false,
            })}
            leafUp={sentTo && "link"}
        >
            {sentTo === undefined ? (
                <>
                    <FormHeading title="Forgot your password?">
                        Enter the email of your account. Only this address gets
                        the link to choose a new password.
                    </FormHeading>

                    <EmailLinkForm
                        form={form}
                        sendLink={sendLink}
                        onSent={setSentTo}
                    />

                    <p className="mt-6 text-pretty text-muted-foreground">
                        Do you remember it?{" "}
                        <Link href="/login" className={textLink}>
                            Log in
                        </Link>
                        <br />
                        No account yet?{" "}
                        <Link href="/signup" className={textLink}>
                            Create one
                        </Link>
                    </p>
                </>
            ) : (
                <CheckEmail
                    email={sentTo}
                    sendLink={sendLink}
                    sentAgain="We sent a new link."
                    onUseOtherEmail={() => setSentTo(undefined)}
                >
                    We sent a link to <EmailAddress>{sentTo}</EmailAddress>. It
                    works for 1 hour, and only for this account.
                </CheckEmail>
            )}
        </AuthFrame>
    );
}
