import { render } from "@testing-library/react";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { ConfirmEmailScreen } from "./confirm-email/confirm-email-screen";
import { AccountDeletedScreen } from "./deletion/account-deleted-screen";
import { RestoreAccountScreen } from "./deletion/restore-account-screen";
import { UndoEmailChangeScreen } from "./email-change/undo-email-change-screen";
import { LoginScreen } from "./login/login-screen";
import { ForgotPasswordScreen } from "./password-reset/forgot-password-screen";
import { ResetPasswordScreen } from "./password-reset/reset-password-screen";
import { SignUpScreen } from "./sign-up/sign-up-screen";

test.each([
    { page: "/login", Screen: LoginScreen },
    { page: "/signup", Screen: SignUpScreen },
    { page: "/forgot-password", Screen: ForgotPasswordScreen },
    { page: "/reset-password", Screen: ResetPasswordScreen },
    { page: "/confirm-email", Screen: ConfirmEmailScreen },
    { page: "/restore-account", Screen: RestoreAccountScreen },
    { page: "/account-deleted", Screen: AccountDeletedScreen },
    { page: "/undo-email-change", Screen: UndoEmailChangeScreen },
])("on $page, every leaf of the fan has an icon", ({ Screen }) => {
    const { container } = render(<Screen />, { wrapper: QueryProvider });

    const icons = [...container.querySelectorAll(".fan-leaf")].map((leaf) =>
        leaf.querySelector(".lucide"),
    );

    expect(icons).toHaveLength(4);
    expect(icons).not.toContain(null);
});
