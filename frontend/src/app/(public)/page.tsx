import { getLoginState } from "@/features/account/session/login-state";
import { HomePage } from "@/features/home/home-page";
import { isGuestSharingOn } from "@/features/sharing/guests/guest-sharing-state";

export default async function Page() {
    const isLoggedIn = getLoginState().then(
        ({ status }) => status === "logged in",
    );

    return (
        <HomePage
            isLoggedIn={isLoggedIn}
            isGuestSharingOn={await isGuestSharingOn()}
        />
    );
}
