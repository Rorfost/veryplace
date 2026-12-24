"use client";

import { useAccount } from "../session/login-watcher";
import { ChooseUsernameScreen } from "./choose-username-screen";

/**
 * Around every page that needs a login. A user without a username chooses one first, in place of the
 * page. The address does not change, so the page that the user wanted opens right after it.
 */
export function UsernameGate({ children }: { children: React.ReactNode }) {
    const { username } = useAccount();

    return username === null ? <ChooseUsernameScreen /> : children;
}
