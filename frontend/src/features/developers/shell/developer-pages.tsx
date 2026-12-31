import { notFound } from "next/navigation";
import { getLoginState } from "@/features/account/session/login-state";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { NotAvailable } from "@/features/account/session/not-available";
import { AccountTheme } from "@/features/account/settings/account-theme";

/** Around the pages of developer mode. Without it, these pages do not exist. */
export async function DeveloperPages({
    children,
}: {
    children: React.ReactNode;
}) {
    const login = await getLoginState();

    if (login.status === "unknown") {
        return <NotAvailable />;
    }

    if (login.status === "logged out" || !login.account.isDeveloper) {
        notFound();
    }

    return (
        <LoginWatcher account={login.account}>
            <AccountTheme />
            {children}
        </LoginWatcher>
    );
}
