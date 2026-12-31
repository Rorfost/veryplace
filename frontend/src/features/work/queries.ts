import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
    type CollectionPlace,
    idOfPlace,
} from "@/features/collections/collection-place";
import { reloadCollections } from "@/features/collections/mutations";
import { withVisit } from "@/features/sharing/visitor/collection/queries";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer, BodyAndOptions } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";

/** Who does what in one collection. */
export type Work = ApiAnswer<"get", "/collections/{collectionId}/work">;

export type WorkPlace = Work["places"][number];

export type Worker = WorkPlace["workers"][number];

export type Candidate = Work["people"][number];

export type Taking = Work["taking"];

type WorkRules = BodyAndOptions<
    "put",
    "/collections/{collectionId}/work-rules",
    never
>[0];

type GivenWork = BodyAndOptions<
    "post",
    "/collections/{collectionId}/given-work",
    never
>[0];

/** Everything that this person has to do, in all collections. */
export type MyWork = ApiAnswer<"get", "/my-work">["work"][number];

export const WORK_KEY = ["work"];

export const MY_WORK_KEY = [...WORK_KEY, "mine"];

const workKey = (place: CollectionPlace) => [
    ...WORK_KEY,
    "in",
    idOfPlace(place),
];

export function useWork(place: CollectionPlace) {
    return useQuery<Work, ApiError>({
        queryKey: workKey(place),
        queryFn: ({ signal }) =>
            "visitKey" in place
                ? api.get("/shared-collection/work", {
                      signal,
                      headers: withVisit(place.visitKey),
                  })
                : api.get(withIds("/collections/{collectionId}/work", place), {
                      signal,
                  }),
    });
}

export const sendTake = (
    place: CollectionPlace,
    placeId: string,
): Promise<Work> =>
    "visitKey" in place
        ? api.post(
              "/shared-collection/taken-things",
              { placeId },
              { headers: withVisit(place.visitKey) },
          )
        : api.post(
              withIds("/collections/{collectionId}/things/{placeId}/take", {
                  collectionId: place.collectionId,
                  placeId,
              }),
          );

/** Every answer is the new state of the whole list, so two people never see an old one for long. */
function useWorkAnswer(place: CollectionPlace) {
    const queryClient = useQueryClient();
    const queryKey = workKey(place);

    return {
        onSuccess: (work: Work) => {
            queryClient.setQueryData(queryKey, work);
            void queryClient.invalidateQueries({ queryKey: MY_WORK_KEY });
        },
        // Somebody else can be faster, and then the page has to show it.
        onError: () => queryClient.invalidateQueries({ queryKey }),
        /** A task in the collection is done together with its work. */
        onSettled: () => void reloadCollections(queryClient),
    };
}

export function useTake(place: CollectionPlace) {
    const answer = useWorkAnswer(place);

    return useMutation<Work, ApiError, string>({
        mutationFn: (placeId) => sendTake(place, placeId),
        ...answer,
    });
}

type WorkChange = { workId: string; isDone: boolean; answer?: string };

/** For the owner and for people who can edit. */
export function useManageWork(collectionId: string) {
    const answer = useWorkAnswer({ collectionId });

    const give = useMutation<Work, ApiError, GivenWork>({
        mutationFn: (work) =>
            api.post(
                withIds("/collections/{collectionId}/given-work", {
                    collectionId,
                }),
                work,
            ),
        ...answer,
    });

    const change = useMutation<Work, ApiError, WorkChange>({
        mutationFn: ({ workId, ...change }) =>
            api.put(
                withIds("/collections/{collectionId}/work/{workId}", {
                    collectionId,
                    workId,
                }),
                change,
            ),
        ...answer,
    });

    const takeAway = useMutation<Work, ApiError, string>({
        mutationFn: (workId) =>
            api.delete(
                withIds("/collections/{collectionId}/work/{workId}", {
                    collectionId,
                    workId,
                }),
            ),
        ...answer,
    });

    const changePlace = useMutation<
        Work,
        ApiError,
        { placeId: string; places: number; untilDay?: string }
    >({
        mutationFn: ({ placeId, ...place }) =>
            api.put(
                withIds(
                    "/collections/{collectionId}/things/{placeId}/work-place",
                    { collectionId, placeId },
                ),
                place,
            ),
        ...answer,
    });

    const changeRules = useMutation<Work, ApiError, WorkRules>({
        mutationFn: (rules) =>
            api.put(
                withIds("/collections/{collectionId}/work-rules", {
                    collectionId,
                }),
                rules,
            ),
        ...answer,
    });

    return { give, change, takeAway, changePlace, changeRules };
}

export function useMyWork() {
    return useQuery<{ work: MyWork[] }, ApiError>({
        queryKey: MY_WORK_KEY,
        queryFn: ({ signal }) => api.get("/my-work", { signal }),
    });
}

/** For the person who does it. It works the same in the collection and in the own list. */
export function useChangeMyWork() {
    const queryClient = useQueryClient();
    const onSettled = async () => {
        void reloadCollections(queryClient);
        await queryClient.invalidateQueries({ queryKey: WORK_KEY });
    };

    const finish = useMutation<
        void,
        ApiError,
        { workId: string; isDone: boolean }
    >({
        mutationFn: ({ workId, isDone }) =>
            api.put(withIds("/my-work/{workId}", { workId }), { isDone }),
        onSettled,
    });

    const giveBack = useMutation<void, ApiError, string>({
        mutationFn: (workId) =>
            api.delete(withIds("/my-work/{workId}", { workId })),
        onSettled,
    });

    const remind = useMutation<
        void,
        ApiError,
        { workId: string; remindAt?: string }
    >({
        mutationFn: ({ workId, remindAt }) =>
            api.put(withIds("/my-work/{workId}/reminder", { workId }), {
                remindAt,
            }),
        onSettled,
    });

    return { finish, giveBack, remind };
}
