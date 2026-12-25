import { useMutation } from "@tanstack/react-query";
import { toast } from "@/components/ui/toast";
import { api, type ApiError } from "@/lib/api-client";
import { openFreshPage } from "@/lib/fresh-page";
import { tellOtherTabsAboutLogout } from "./logout-signal";

/** Logs out in all tabs of this browser and opens the login page. */
export function useLogOut(loginPage = "/login") {
    const request = useMutation<void, ApiError>({
        mutationFn: () => api.post("/auth/logout"),
    });

    // Also after it worked, until the login page is there.
    const isLeaving = request.isPending || request.isSuccess;

    function logOut() {
        if (isLeaving) {
            return;
        }

        request.mutate(undefined, {
            onSuccess: () => {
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
    }

    return { logOut, isLeaving };
}
