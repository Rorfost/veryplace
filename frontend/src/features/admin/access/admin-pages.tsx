import { notFound } from "next/navigation";
import { getLoginState } from "@/features/account/session/login-state";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { NotAvailable } from "@/features/account/session/not-available";
import { AccountTheme } from "@/features/account/settings/account-theme";
import { AdminGate } from "./admin-gate";

/** Around every page of the admin area. For everybody else, these pages do not exist. */
export async function AdminPages({ children }: { children: React.ReactNode }) {
    const login = await getLoginState();

    if (login.status === "unknown") {
        return <NotAvailable />;
    }

    if (login.status === "logged out" || !login.account.isAdmin) {
        notFound();
    }

    return (
        <LoginWatcher account={login.account}>
            <AccountTheme />
            <AdminGate>{children}</AdminGate>
        </LoginWatcher>
    );
}
