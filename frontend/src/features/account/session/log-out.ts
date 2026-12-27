import { useMutation } from "@tanstack/react-query";
import { toast } from "@/components/ui/toast";
import { api, type ApiError } from "@/lib/api-client";
import { openFreshPage } from "@/lib/fresh-page";
import { closePrivateStorage, saveOpenTexts } from "@/lib/private-storage";
import { tellOtherTabsAboutLogout } from "./logout-signal";

type Answer = "logged out" | "not saved";

/**
 * Logs out in all tabs of this browser and opens the login page. A text that VeryPlace does not have
 * yet would be gone, so the user must say yes to that.
 */
export function useLogOut(loginPage = "/login") {
    // The callbacks are here and not in "mutate", so they also run when the menu is closed again.
    const request = useMutation<Answer, ApiError, { mayLoseText: boolean }>({
        mutationFn: async ({ mayLoseText }) => {
            if (!mayLoseText && !(await saveOpenTexts())) {
                return "not saved";
            }

            await api.post("/auth/logout");

            return "logged out";
        },
        onSuccess: (answer) => {
            if (answer === "not saved") {
                askFirst(() => request.mutate({ mayLoseText: true }));
                return;
            }

            closePrivateStorage();
            tellOtherTabsAboutLogout();
            openFreshPage(loginPage);
        },
        onError: (error) =>
            toast.add({
                type: "error",
                title: "You are still logged in",
                description: error.message,
            }),
    });

    // Also after it worked, until the login page is there.
    const isLeaving = request.isPending || request.data === "logged out";

    function logOut() {
        if (!isLeaving) {
            request.mutate({ mayLoseText: false });
        }
    }

    return { logOut, isLeaving };
}

function askFirst(onLogOut: () => void) {
    toast.add({
        type: "warning",
        title: "One of your texts is not saved yet",
        description: "Open it in Notes to save it. A logout deletes it.",
        // Enough time to read it, and to decide.
        timeout: 20_000,
        actionProps: { children: "Log out anyway", onClick: onLogOut },
    });
}
