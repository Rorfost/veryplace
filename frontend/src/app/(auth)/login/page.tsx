import { Suspense } from "react";
import type { Metadata } from "next";
import { FreshVisit } from "@/features/account/fresh-visit";
import { GoogleLoginError } from "@/features/account/login/google-login-error";
import { LoginScreen } from "@/features/account/login/login-screen";
import { pageAfterLogin } from "@/features/account/next-page";

export const metadata: Metadata = {
    title: "Log in",
};

/** A user who is logged in never sees it. "proxy.ts" opens the next page at once. */
export default function LoginPage({ searchParams }: PageProps<"/login">) {
    // Not awaited here, so that the form does not wait for it.
    const nextPage = searchParams.then(({ next }) => pageAfterLogin(next));

    return (
        <FreshVisit>
            <LoginScreen
                nextPage={nextPage}
                googleError={
                    <Suspense>
                        <GoogleLoginError searchParams={searchParams} />
                    </Suspense>
                }
            />
        </FreshVisit>
    );
}
