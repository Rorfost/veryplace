import { getLoginState } from "@/features/account/session/login-state";
import { HomePage } from "@/features/home/home-page";

export default function Page() {
    const isLoggedIn = getLoginState().then(
        ({ status }) => status === "logged in",
    );

    return <HomePage isLoggedIn={isLoggedIn} />;
}
