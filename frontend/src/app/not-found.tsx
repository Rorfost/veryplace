import { Suspense } from "react";
import type { Metadata } from "next";
import { cookies } from "next/headers";
import { Message, MessagePage } from "@/components/message";
import { ButtonLink } from "@/components/ui/button-link";
import { LOGIN_COOKIE } from "@/features/account/session/login-state";

export const metadata: Metadata = {
    title: "Page not found",
};

/** For every address that does not exist. */
export default function NotFound() {
    return (
        <MessagePage>
            <Message
                drawing="apart"
                color="sky"
                title="There is nothing in this place"
                text="The link may be old, or the address has a small mistake."
            >
                <Suspense>
                    <WayBack />
                </Suspense>
            </Message>
        </MessagePage>
    );
}

async function WayBack() {
    // Does not ask the backend. If the login has ended, the dashboard opens the login page.
    const mayBeLoggedIn = (await cookies()).has(LOGIN_COOKIE);

    return mayBeLoggedIn ? (
        <ButtonLink href="/dashboard" size="lg">
            Go to the dashboard
        </ButtonLink>
    ) : (
        <ButtonLink href="/" size="lg">
            Go to the home page
        </ButtonLink>
    );
}
