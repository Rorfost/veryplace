"use client";

import { Button } from "@/components/ui/button";
import { toast } from "@/components/ui/toast";
import { openFreshPage } from "@/lib/fresh-page";
import { useLogOut } from "../mutations";
import { tellOtherTabsAboutLogout } from "./logout-signal";

export function LogOutButton() {
    const logOut = useLogOut();

    function handleClick() {
        logOut.mutate(undefined, {
            onSuccess: () => {
                tellOtherTabsAboutLogout();
                openFreshPage("/login");
            },
            onError: (error) =>
                toast.add({
                    type: "error",
                    title: "You are still logged in",
                    description: error.message,
                }),
        });
    }

    return (
        <Button
            variant="outline"
            // Also after it worked, until the login page is there.
            loading={logOut.isPending || logOut.isSuccess}
            onClick={handleClick}
        >
            Log out
        </Button>
    );
}
