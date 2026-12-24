import type { Metadata } from "next";
import { FreshVisit } from "@/features/account/fresh-visit";
import { SignUpScreen } from "@/features/account/sign-up/sign-up-screen";

export const metadata: Metadata = {
    title: "Create your account",
};

export default function SignUpPage() {
    return (
        <FreshVisit>
            <SignUpScreen />
        </FreshVisit>
    );
}
