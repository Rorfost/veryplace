import { useState } from "react";
import Link from "next/link";
import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { CheckEmail } from "../check-email";
import { EmailLinkForm } from "../email-link-form";
import { FormHeading } from "../form-heading";
import { EmailAddress, textLink } from "../form-parts";
import { useResendVerification } from "../mutations";
import { emailLinkSchema, type EmailValues } from "../schemas";

/** For a link that does not work. */
export function NewConfirmationLink() {
    const sendLink = useResendVerification();
    const [sentTo, setSentTo] = useState<string>();

    const form = useForm<EmailValues>({
        resolver: zodResolver(emailLinkSchema),
        defaultValues: { email: "" },
    });

    if (sentTo !== undefined) {
        return (
            <CheckEmail
                email={sentTo}
                sendLink={sendLink}
                sentAgain="If this email still needs to be confirmed, we sent a new link."
                onUseOtherEmail={() => setSentTo(undefined)}
            >
                If <EmailAddress>{sentTo}</EmailAddress> still needs to be
                confirmed, we sent a link.
            </CheckEmail>
        );
    }

    return (
        <>
            <FormHeading title="Ask for a new link" takesFocus>
                This link does not work. A link works once, and only for 24
                hours.
            </FormHeading>

            <EmailLinkForm form={form} sendLink={sendLink} onSent={setSentTo} />

            <p className="mt-6 text-pretty text-muted-foreground">
                Is your email already confirmed?{" "}
                <Link href="/login" className={textLink}>
                    Log in
                </Link>
            </p>
        </>
    );
}
