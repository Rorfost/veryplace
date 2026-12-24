import type { Metadata } from "next";
import { FreshVisit } from "@/features/account/fresh-visit";
import { ForgotPasswordScreen } from "@/features/account/password-reset/forgot-password-screen";

export const metadata: Metadata = {
    title: "Forgot your password?",
};

export default function ForgotPasswordPage() {
    return (
        <FreshVisit>
            <ForgotPasswordScreen />
        </FreshVisit>
    );
}
