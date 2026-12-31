import { useMutation, useQueryClient } from "@tanstack/react-query";
import { withVisit } from "@/features/sharing/visitor/collection/queries";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import type { WantedCopy } from "./wanted-copy";

export type SavedCopy = ApiAnswer<"post", "/saved-copies">;

/** With the key of a visit, or directly for somebody in the list of people. */
export type CopySource =
    | Pick<WantedCopy, "visitKey" | "inside">
    | { kind: SavedCopy["kind"]; id: string };

/** Makes a private copy of something that another person shares. */
export function useSaveCopy() {
    const queryClient = useQueryClient();

    return useMutation<SavedCopy, ApiError, CopySource>({
        mutationFn: (source) =>
            "visitKey" in source
                ? api.post(
                      "/saved-copies/from-link",
                      { inside: source.inside },
                      { headers: withVisit(source.visitKey) },
                  )
                : api.post("/saved-copies", source),
        // A copy of a collection can bring something new to every list.
        onSuccess: () => void queryClient.invalidateQueries(),
    });
}
