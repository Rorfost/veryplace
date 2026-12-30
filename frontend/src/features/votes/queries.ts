import {
    type QueryClient,
    useMutation,
    useQuery,
    useQueryClient,
} from "@tanstack/react-query";
import {
    type CollectionPlace,
    idOfPlace,
} from "@/features/collections/collection-place";
import { withVisit } from "@/features/sharing/visitor/collection/queries";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer, BodyAndOptions } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";

export type Vote = ApiAnswer<"get", "/votes/{voteId}">;

export type Answer = Vote["answers"][number];

export type Choice = NonNullable<Answer["mine"]>;

/** What a person chose, for each answer that they chose. */
export type Choices = BodyAndOptions<
    "put",
    "/votes/{voteId}/my-vote",
    never
>[0]["choices"];

export type NewVote = BodyAndOptions<
    "post",
    "/collections/{collectionId}/votes",
    never
>[0];

export type VoteRules = NewVote["rules"];

export type NewAnswer = BodyAndOptions<
    "post",
    "/votes/{voteId}/answers",
    never
>[0];

type Votes = ApiAnswer<"get", "/collections/{collectionId}/votes">;

export const VOTES_KEY = ["votes"];

const votesKey = (place: CollectionPlace) => [...VOTES_KEY, idOfPlace(place)];

export function useVotes(place: CollectionPlace) {
    return useQuery<Votes, ApiError>({
        queryKey: votesKey(place),
        queryFn: ({ signal }) =>
            "visitKey" in place
                ? api.get("/shared-collection/votes", {
                      signal,
                      headers: withVisit(place.visitKey),
                  })
                : api.get(withIds("/collections/{collectionId}/votes", place), {
                      signal,
                  }),
    });
}

export const sendVote = (
    place: CollectionPlace,
    voteId: string,
    choices: Choices,
): Promise<Vote> =>
    "visitKey" in place
        ? api.put(
              "/shared-collection/my-vote",
              { voteId, vote: { choices } },
              { headers: withVisit(place.visitKey) },
          )
        : api.put(withIds("/votes/{voteId}/my-vote", { voteId }), { choices });

/** What everybody can do with one vote. The person sees the own tap at once. */
export function useMyVote(place: CollectionPlace, voteId: string) {
    const queryClient = useQueryClient();
    const queryKey = votesKey(place);

    return useMutation<Vote, ApiError, Choices>({
        // One after the other, so the last tap wins.
        scope: { id: `vote ${voteId}` },
        mutationFn: (choices) => sendVote(place, voteId, choices),
        onMutate: async (choices) => {
            await queryClient.cancelQueries({ queryKey });
            changeVote(queryClient, place, voteId, (vote) => ({
                ...vote,
                answers: vote.answers.map((answer) => ({
                    ...answer,
                    mine:
                        choices.find(({ answerId }) => answerId === answer.id)
                            ?.choice ?? null,
                })),
            }));
        },
        onSuccess: (vote) => {
            // An older answer must not take back a newer tap.
            if (
                queryClient.isMutating({
                    predicate: ({ options }) =>
                        options.scope?.id === `vote ${voteId}`,
                }) === 1
            ) {
                showVote(queryClient, place, vote);
            }
        },
        onError: () => queryClient.invalidateQueries({ queryKey }),
    });
}

export function useAddAnswer(place: CollectionPlace, voteId: string) {
    const queryClient = useQueryClient();

    return useMutation<Vote, ApiError, NewAnswer>({
        mutationFn: (answer) =>
            "visitKey" in place
                ? api.post(
                      "/shared-collection/vote-answers",
                      { voteId, answer },
                      { headers: withVisit(place.visitKey) },
                  )
                : api.post(
                      withIds("/votes/{voteId}/answers", { voteId }),
                      answer,
                  ),
        onSuccess: (vote) => showVote(queryClient, place, vote),
    });
}

export function useStartVote(collectionId: string) {
    const queryClient = useQueryClient();

    return useMutation<Vote, ApiError, NewVote>({
        mutationFn: (vote) =>
            api.post(
                withIds("/collections/{collectionId}/votes", { collectionId }),
                vote,
            ),
        onSuccess: (vote) =>
            queryClient.setQueryData<Votes>(
                votesKey({ collectionId }),
                (all) => ({ votes: [vote, ...(all?.votes ?? [])] }),
            ),
    });
}

/** What the person who started a vote, or the owner of the collection, can do with it. */
export function useManageVote(collectionId: string, voteId: string) {
    const queryClient = useQueryClient();
    const place = { collectionId };
    const onSuccess = (vote: Vote) => showVote(queryClient, place, vote);
    const ids = { voteId };

    const changeRules = useMutation<Vote, ApiError, VoteRules>({
        mutationFn: (rules) => api.put(withIds("/votes/{voteId}", ids), rules),
        onSuccess,
    });

    const end = useMutation<Vote, ApiError, void>({
        mutationFn: () => api.post(withIds("/votes/{voteId}/end", ids)),
        onSuccess,
    });

    const reopen = useMutation<Vote, ApiError, void>({
        mutationFn: () => api.post(withIds("/votes/{voteId}/reopen", ids)),
        onSuccess,
    });

    const remind = useMutation<Vote, ApiError, void>({
        mutationFn: () => api.post(withIds("/votes/{voteId}/reminders", ids)),
        onSuccess,
    });

    const choose = useMutation<Vote, ApiError, string>({
        mutationFn: (answerId) =>
            api.put(withIds("/votes/{voteId}/chosen", ids), { answerId }),
        onSuccess,
    });

    const removeAnswer = useMutation<Vote, ApiError, string>({
        mutationFn: (answerId) =>
            api.delete(
                withIds("/votes/{voteId}/answers/{answerId}", {
                    voteId,
                    answerId,
                }),
            ),
        onSuccess,
    });

    const reload = () =>
        queryClient.invalidateQueries({ queryKey: votesKey(place) });

    const remove = useMutation<void, ApiError, void>({
        mutationFn: () => api.delete(withIds("/votes/{voteId}", ids)),
        onSuccess: reload,
    });

    const restore = useMutation<unknown, ApiError, void>({
        mutationFn: () => api.post(withIds("/votes/{voteId}/restore", ids)),
        onSuccess: reload,
    });

    return {
        changeRules,
        end,
        reopen,
        remind,
        choose,
        removeAnswer,
        remove,
        restore,
    };
}

export const showVote = (
    queryClient: QueryClient,
    place: CollectionPlace,
    vote: Vote,
) => changeVote(queryClient, place, vote.id, () => vote);

function changeVote(
    queryClient: QueryClient,
    place: CollectionPlace,
    voteId: string,
    change: (vote: Vote) => Vote,
) {
    queryClient.setQueryData<Votes>(
        votesKey(place),
        (all) =>
            all && {
                votes: all.votes.map((vote) =>
                    vote.id === voteId ? change(vote) : vote,
                ),
            },
    );
}
