import { z } from "zod";
import { withStorage } from "@/lib/storage";

const STORAGE_KEY = "veryplace-wanted-tap";

const ONE_HOUR = 60 * 60 * 1000;

const tapSchema = z
    .discriminatedUnion("kind", [
        z.object({
            kind: z.literal("vote"),
            visitKey: z.string(),
            voteId: z.string(),
            choices: z.array(
                z.object({
                    answerId: z.string(),
                    choice: z.enum(["YES", "MAYBE", "NO"]),
                }),
            ),
        }),
        z.object({
            kind: z.literal("take"),
            visitKey: z.string(),
            placeId: z.string(),
        }),
        z.object({ kind: z.literal("follow"), visitKey: z.string() }),
        z.object({ kind: z.literal("followPerson"), username: z.string() }),
        z.object({ kind: z.literal("thank"), collectionId: z.string() }),
    ])
    .and(
        z.object({
            /** The shared page, so the person comes back to it. */
            page: z.string().regex(/^\/(?!\/)/),
            tappedAt: z.number(),
            /** The dashboard sends the person back only one time. */
            wentBack: z.boolean(),
        }),
    );

/**
 * What a visitor tapped without a login. This browser remembers it for one hour, also when the email
 * of the sign-up opens in another tab.
 */
type SavedTap = z.infer<typeof tapSchema>;

type NewTap<Tap = SavedTap> = Tap extends unknown
    ? Omit<Tap, "page" | "tappedAt" | "wentBack">
    : never;

function save(tap: SavedTap | null) {
    withStorage((storage) =>
        tap
            ? storage.setItem(STORAGE_KEY, JSON.stringify(tap))
            : storage.removeItem(STORAGE_KEY),
    );
}

function read() {
    const text = withStorage((storage) => storage.getItem(STORAGE_KEY));

    try {
        const tap = tapSchema.parse(JSON.parse(text ?? "null"));

        return tap.tappedAt + ONE_HOUR > Date.now() ? tap : null;
    } catch {
        // Nothing is there, or it is from a very old version.
        return null;
    }
}

/** Only the last one, so nothing happens that the person forgot. */
export const rememberTap = (tap: NewTap) =>
    save({
        ...tap,
        page: window.location.pathname,
        tappedAt: Date.now(),
        wentBack: false,
    } as SavedTap);

/** The tap of this page, one time. After that, the browser forgets it. */
export function takeTap() {
    const tap = read();

    if (tap?.page !== window.location.pathname) {
        return null;
    }

    save(null);

    return tap;
}

/** Where the person tapped something before the login, one time. */
export function takeWayBack() {
    const tap = read();

    if (!tap || tap.wentBack) {
        return null;
    }

    save({ ...tap, wentBack: true });

    return tap.page;
}
