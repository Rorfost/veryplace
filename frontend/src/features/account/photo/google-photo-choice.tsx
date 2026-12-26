import { queryOptions, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { Checkbox } from "@/components/ui/checkbox";
import { Field, FieldLabel } from "@/components/ui/field";
import { toast } from "@/components/ui/toast";
import { UserTile } from "@/components/user-tile";
import { api, type ApiError } from "@/lib/api-client";
import { useSavePhoto } from "../mutations";
import { useAccount } from "../session/login-watcher";

type GooglePhoto = { file: File; address: string };

const googlePhoto = queryOptions<GooglePhoto, ApiError>({
    queryKey: ["google-photo"],
    // It must continue when the user is faster and this step closes, so it takes no "signal".
    queryFn: async () => {
        const photo = await api.getFile("/accounts/me/google-photo");

        return {
            file: new File([photo], "photo.jpg", { type: photo.type }),
            address: URL.createObjectURL(photo),
        };
    },
    staleTime: Infinity,
});

/** Offers the photo of the Google account to a new user. It is chosen until the user says no. */
export function useGooglePhotoChoice() {
    const { photosEnabled, hasGooglePhoto, photoUrl } = useAccount();
    const queryClient = useQueryClient();
    const save = useSavePhoto();
    const [isChosen, setIsChosen] = useState(true);

    const isPossible = photosEnabled && hasGooglePhoto && !photoUrl;
    const photo = useQuery({ ...googlePhoto, enabled: isPossible });
    const isOffered = isPossible && !photo.isError;

    /** A problem with the photo never stops the user. */
    function savePhoto() {
        if (!isOffered || !isChosen) {
            return;
        }

        const file = queryClient
            .ensureQueryData(googlePhoto)
            .then((loaded) => loaded.file);

        save.mutateAsync(file).catch(() =>
            toast.add({
                type: "error",
                title: "We could not save your photo",
                description: "You can add it on your profile.",
            }),
        );
    }

    return {
        isOffered,
        address: photo.data?.address,
        isChosen,
        setIsChosen,
        savePhoto,
    };
}

/** Shows how the user will look with the photo, or without it. */
export function GooglePhotoChoice({
    isOffered,
    address,
    isChosen,
    setIsChosen,
}: Omit<ReturnType<typeof useGooglePhotoChoice>, "savePhoto">) {
    const { name } = useAccount();

    if (!isOffered) {
        return null;
    }

    return (
        <Field>
            <FieldLabel className="flex min-h-14 cursor-pointer items-center gap-3 font-normal">
                <Checkbox checked={isChosen} onCheckedChange={setIsChosen} />
                <span className="flex-1">Use my Google photo</span>
                <UserTile
                    name={name}
                    photoUrl={isChosen ? address : null}
                    className="size-14 text-2xl"
                />
            </FieldLabel>
        </Field>
    );
}
