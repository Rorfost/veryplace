import { useQuery } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";

/** The page of the user, also when it is off. */
export type MyProfile = ApiAnswer<"get", "/my-profile">;

/** Something that the user put on the page, also when visitors do not see it now. */
export type MyProfileThing = MyProfile["things"][number];

/** What everybody sees. */
export type PublicProfile = ApiAnswer<"get", "/profiles/{username}">;

export type ProfileLink = PublicProfile["links"][number];

export type ProfileThing = PublicProfile["things"][number];

/** A secret opens only one time, so it never fits on a page. */
export type ProfileThingKind = Exclude<ProfileThing["kind"], "SECRET">;

export const MY_PROFILE_KEY = ["my-profile"];

export function useMyProfile() {
    return useQuery<MyProfile, ApiError>({
        queryKey: MY_PROFILE_KEY,
        queryFn: ({ signal }) => api.get("/my-profile", { signal }),
    });
}
