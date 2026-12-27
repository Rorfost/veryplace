import { useState } from "react";
import { useMutation } from "@tanstack/react-query";
import { prepareScreenshot } from "./screenshot";

/** The picture that the user adds to a message. There is at most one. */
export function usePicture() {
    const [picture, setPicture] = useState<{ file: File; address: string }>();

    const prepare = useMutation<File, Error, File>({
        mutationFn: prepareScreenshot,
        onSuccess: (file) => {
            forget();
            setPicture({ file, address: URL.createObjectURL(file) });
        },
    });

    function forget() {
        if (picture) {
            URL.revokeObjectURL(picture.address);
            setPicture(undefined);
        }
    }

    return {
        ...picture,
        isPreparing: prepare.isPending,
        error: prepare.error,

        choose: (file: File | undefined) => {
            if (file && !prepare.isPending) {
                prepare.mutate(file);
            }
        },

        remove: () => {
            forget();
            prepare.reset();
        },
    };
}

export type Picture = ReturnType<typeof usePicture>;
