import { headers } from "next/headers";
import { redirect } from "next/navigation";
import { loginAddress, START_PAGE } from "../next-page";
import { AccountTheme } from "../settings/account-theme";
import { AccountTimeZone } from "../time-zone/account-time-zone";
import { UsernameGate } from "../username/username-gate";
import { getLoginState } from "./login-state";
import { LoginWatcher } from "./login-watcher";
import { NotAvailable } from "./not-available";

/**
 * Around every page that needs a login. The server shows the page only when the backend knows the
 * user, so the browser never gets it before.
 */
export async function PrivatePages({
    children,
}: {
    children: React.ReactNode;
}) {
    const login = await getLoginState();

    if (login.status === "logged out") {
        // "proxy.ts" writes the address of every page into this header.
        const page = (await headers()).get("x-page");

        redirect(loginAddress(page ?? START_PAGE));
    }

    if (login.status === "unknown") {
        return <NotAvailable />;
    }

    return (
        <LoginWatcher account={login.account}>
            <AccountTheme />
            <AccountTimeZone />
            <UsernameGate>{children}</UsernameGate>
        </LoginWatcher>
    );
}
