import { useState } from "react";
import { Button } from "@/components/ui/button";
import { toast } from "@/components/ui/toast";
import { EmailAddress } from "../form-parts";
import { FreshVisit } from "@/components/fresh-visit";
import { PageSection } from "@/components/page-section";
import { useAccount } from "../session/login-watcher";
import { ChangePasswordForm } from "./change-password-form";
import {
    ForgotPasswordButton,
    PasswordLinkResult,
    usePasswordLink,
} from "./password-link";

export function PasswordSection() {
    const { hasPassword } = useAccount();

    if (!hasPassword) {
        return <FirstPassword />;
    }

    return (
        <FreshVisit>
            <ChangePassword />
        </FreshVisit>
    );
}

function ChangePassword() {
    const [form, setForm] = useState<"not opened" | "open" | "closed">(
        "not opened",
    );
    const link = usePasswordLink();

    function closeAfterChange() {
        setForm("closed");
        toast.add({
            type: "success",
            title: "Password changed",
            description: "All your other devices are logged out.",
        });
    }

    return (
        <PageSection
            id="password"
            title="Password"
            help="After a change, only this device stays logged in."
        >
            {form === "open" ? (
                <ChangePasswordForm
                    onChanged={closeAfterChange}
                    onCancel={() => setForm("closed")}
                />
            ) : (
                <div className="flex max-w-md flex-col gap-5">
                    <div className="flex flex-wrap items-center gap-x-6 gap-y-3">
                        <Button
                            variant="outline"
                            // The form had the focus, so the button gets it back.
                            autoFocus={form === "closed"}
                            onClick={() => setForm("open")}
                        >
                            Change password
                        </Button>
                        <ForgotPasswordButton link={link} />
                    </div>

                    <PasswordLinkResult link={link} />
                </div>
            )}
        </PageSection>
    );
}

/**
 * For people who only log in with Google. The link proves that the email is theirs. Without it,
 * anyone at an open laptop could add a password and come back later.
 */
function FirstPassword() {
    const link = usePasswordLink();

    return (
        <PageSection
            id="password"
            title="Password"
            help={
                <>
                    You log in with Google and have no password yet. To choose
                    one, get a link at <EmailAddress>{link.email}</EmailAddress>
                    . Then you can log in both ways.
                </>
            }
        >
            <div className="flex max-w-md flex-col items-start gap-5">
                <PasswordLinkResult link={link} />

                <Button
                    variant="outline"
                    loading={link.isSending}
                    disabled={link.waitText !== undefined}
                    focusableWhenDisabled
                    onClick={link.send}
                    className="tabular-nums"
                >
                    {link.waitText ??
                        (link.isSent ? "Send again" : "Send link")}
                </Button>
            </div>
        </PageSection>
    );
}
