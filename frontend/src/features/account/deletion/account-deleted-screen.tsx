"use client";

import { MailIcon } from "lucide-react";
import { ButtonLink } from "@/components/ui/button-link";
import { AuthFrame } from "../auth-frame";
import { FormHeading } from "../form-heading";

/** Opens after the deletion. Nobody is logged in anymore, so it cannot know whose account it was. */
export function AccountDeletedScreen() {
    return (
        <AuthFrame
            side="left"
            words="Goodbye"
            text="And welcome back, if you change your mind."
            leaves={[{ name: "email", thing: <MailIcon />, isFilled: true }]}
        >
            <FormHeading title="Your account is deleted" takesFocus>
                We sent you an email with a link. For 30 days, it brings back
                your account with everything in it. After that, everything is
                gone for good.
            </FormHeading>

            <ButtonLink href="/" variant="outline" className="w-full">
                Go to the home page
            </ButtonLink>
        </AuthFrame>
    );
}
