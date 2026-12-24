"use client";

import { createContext, use, useEffect } from "react";
import { useQuery } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import { openFreshPage, reloadPage } from "@/lib/fresh-page";
import { ACCOUNT_KEY } from "@/lib/query-client";
import { LoginEndedDialog } from "./login-ended-dialog";
import type { Account } from "./login-state";
import { onLogoutInAnotherTab } from "./logout-signal";

const AccountContext = createContext<Account | null>(null);

/** The user who is logged in. Only for the pages in "app/(app)". */
export function useAccount() {
    const account = use(AccountContext);

    if (!account) {
        throw new Error("useAccount needs a page that is inside (app)");
    }

    return account;
}

type LoginWatcherProps = {
    /** From the server, so the first view already knows the user. */
    account: Account;
    children: React.ReactNode;
};

/** Notices when the login of an open page ends, or when someone else logs in on this browser. */
export function LoginWatcher({ account, children }: LoginWatcherProps) {
    const check = useQuery<Account, ApiError>({
        queryKey: ACCOUNT_KEY,
        queryFn: ({ signal }) => api.get("/accounts/me", { signal }),
        initialData: account,
        refetchOnMount: false,
        refetchOnWindowFocus: "always",
    });

    const isSomeoneElse = check.data.id !== account.id;

    useEffect(() => {
        if (isSomeoneElse) {
            reloadPage();
        }
    }, [isSomeoneElse]);

    useEffect(() => onLogoutInAnotherTab(() => openFreshPage("/login")), []);

    useEffect(() => {
        // The Back button can show a page from before the logout without asking the server.
        function handlePageShow(event: PageTransitionEvent) {
            if (event.persisted) {
                reloadPage();
            }
        }

        window.addEventListener("pageshow", handlePageShow);

        return () => window.removeEventListener("pageshow", handlePageShow);
    }, []);

    if (isSomeoneElse) {
        return null;
    }

    return (
        <AccountContext value={check.data}>
            {children}

            {check.error?.code === "UNAUTHORIZED" && (
                // The next failed check shows the message again.
                <LoginEndedDialog key={check.errorUpdateCount} />
            )}
        </AccountContext>
    );
}
