import {
    type QueryClient,
    useMutation,
    useQueryClient,
} from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { BodyAndOptions } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import {
    MY_PROFILE_KEY,
    type MyProfile,
    type ProfileLink,
    type ProfileThingKind,
} from "./queries";

export type ProfileChanges = BodyAndOptions<"patch", "/my-profile", never>[0];

export type ThingOnProfile = { kind: ProfileThingKind; thingId: string };

const reload = (queryClient: QueryClient) =>
    queryClient.invalidateQueries({ queryKey: MY_PROFILE_KEY });

export function useChangeProfile() {
    const queryClient = useQueryClient();

    return useMutation<MyProfile, ApiError, ProfileChanges>({
        mutationFn: (changes) => api.patch("/my-profile", changes),
        onSuccess: (profile) =>
            queryClient.setQueryData(MY_PROFILE_KEY, profile),
    });
}

/** The new links take the place of all links before. */
export function useSaveProfileLinks() {
    const queryClient = useQueryClient();

    return useMutation<MyProfile, ApiError, ProfileLink[]>({
        mutationFn: (links) =>
            api.put("/my-profile/links", {
                links: links.map(({ url, label }) => ({
                    url,
                    ...(label && { label }),
                })),
            }),
        onSuccess: (profile) =>
            queryClient.setQueryData(MY_PROFILE_KEY, profile),
    });
}

/** Puts one thing on the page or takes it off. The thing and its link stay as they are. */
export function useShowOnProfile() {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, ThingOnProfile & { isShown: boolean }>({
        mutationFn: ({ isShown, ...thing }) => {
            const address = withIds(
                "/my-profile/things/{kind}/{thingId}",
                thing,
            );

            return isShown ? api.put(address) : api.delete(address);
        },
        onSettled: () => reload(queryClient),
    });
}

/** The list has its new order at once, and the old one comes back when saving fails. */
export function useSortProfileThings() {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, string[]>({
        mutationFn: (thingIds) => api.put("/my-profile/things", { thingIds }),
        onMutate: async (thingIds) => {
            await queryClient.cancelQueries({ queryKey: MY_PROFILE_KEY });

            queryClient.setQueryData<MyProfile>(
                MY_PROFILE_KEY,
                (profile) =>
                    profile && {
                        ...profile,
                        things: profile.things.toSorted(
                            (first, second) =>
                                thingIds.indexOf(first.id) -
                                thingIds.indexOf(second.id),
                        ),
                    },
            );
        },
        onSettled: () => reload(queryClient),
    });
}
