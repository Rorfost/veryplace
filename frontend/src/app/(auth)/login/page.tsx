import { Suspense } from "react";
import type { Metadata } from "next";
import { FreshVisit } from "@/features/account/fresh-visit";
import { GoogleLoginError } from "@/features/account/login/google-login-error";
import { LoginScreen } from "@/features/account/login/login-screen";

export const metadata: Metadata = {
    title: "Log in",
};

export default function LoginPage({ searchParams }: PageProps<"/login">) {
    return (
        <FreshVisit>
            <LoginScreen
                googleError={
                    <Suspense>
                        <GoogleLoginError searchParams={searchParams} />
                    </Suspense>
                }
            />
        </FreshVisit>
    );
}
