import { useState } from "react";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { FormError } from "@/components/ui/form";
import { toast } from "@/components/ui/toast";
import { EmailAddress } from "../form-parts";
import { FreshVisit } from "@/components/fresh-visit";
import { useForgotPassword } from "../mutations";
import { useAccount } from "../session/login-watcher";
import {
    SECONDS_BETWEEN_LINKS,
    toShortTime,
    useCountdown,
} from "../use-countdown";
import { ChangePasswordForm } from "./change-password-form";
import { SettingsSection } from "./settings-section";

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

    function closeAfterChange() {
        setForm("closed");
        toast.add({
            type: "success",
            title: "Password changed",
            description: "All your other devices are logged out.",
        });
    }

    return (
        <SettingsSection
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
                <Button
                    variant="outline"
                    // The form had the focus, so the button gets it back.
                    autoFocus={form === "closed"}
                    onClick={() => setForm("open")}
                >
                    Change password
                </Button>
            )}
        </SettingsSection>
    );
}

/**
 * For people who only log in with Google. The link proves that the email is theirs. Without it,
 * anyone at an open laptop could add a password and come back later.
 */
function FirstPassword() {
    const { email } = useAccount();
    const sendLink = useForgotPassword();
    const [secondsLeft, startCountdown] = useCountdown(0);

    function send() {
        sendLink.mutate(email, {
            onSuccess: () => startCountdown(SECONDS_BETWEEN_LINKS),
            onError: (error) => startCountdown(error.retryAfterSeconds ?? 0),
        });
    }

    return (
        <SettingsSection
            title="Password"
            help={
                <>
                    You log in with Google and have no password yet. To choose
                    one, get a link at <EmailAddress>{email}</EmailAddress>.
                    Then you can log in both ways.
                </>
            }
        >
            <div className="flex max-w-md flex-col items-start gap-5">
                <FormError>{sendLink.error?.message}</FormError>

                {sendLink.isSuccess && (
                    <Alert variant="success">
                        We sent you a link. It works for 1 hour. After you save
                        the password, log in again on all your devices.
                    </Alert>
                )}

                <Button
                    variant="outline"
                    loading={sendLink.isPending}
                    disabled={secondsLeft > 0}
                    focusableWhenDisabled
                    onClick={send}
                    className="tabular-nums"
                >
                    {secondsLeft > 0
                        ? `Send again in ${toShortTime(secondsLeft)}`
                        : sendLink.isSuccess
                          ? "Send again"
                          : "Send link"}
                </Button>
            </div>
        </SettingsSection>
    );
}
