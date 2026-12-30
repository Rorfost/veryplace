import { afterEach, beforeEach, expect, test, vi } from "vitest";
import { ApiError, type ApiErrorCode } from "@/lib/api-client";
import type { NoteContent } from "../editor/note-content";
import type { Note } from "../queries";
import {
    NoteSaver,
    type SaverHelpers,
    type SaverStart,
    type WrittenNote,
} from "./note-saver";
import { emptyText, type NoteText } from "./note-text";
import { toAnOwnThing } from "@/features/access/own-thing";

const words = (text: string): NoteText => ({
    title: "",
    content: {
        type: "doc",
        content: [{ type: "paragraph", content: [{ type: "text", text }] }],
    } satisfies NoteContent,
});

const noteOf = (text: NoteText, version: number): Note => ({
    ...text,
    id: "note-1",
    access: toAnOwnThing,
    isWrittenByMe: true,
    writtenBy: null,
    tagIds: [],
    pinned: false,
    share: null,
    version,
    createdAt: "2027-01-01T10:00:00Z",
    changedAt: "2027-01-01T10:00:00Z",
});

const problem = (code: ApiErrorCode, status: number, retryAfter?: number) =>
    new ApiError(`Problem: ${code}`, {
        code,
        status,
        retryAfterSeconds: retryAfter,
    });

const offline = problem("NO_CONNECTION", 0);

const answer = (version: number): WrittenNote => ({
    version,
    changedAt: "2027-01-01T10:00:00Z",
});

let helpers: { [Name in keyof SaverHelpers]: ReturnType<typeof vi.fn> };

function startWith(start: Partial<SaverStart> = {}) {
    const saver = new NoteSaver(
        { text: words("Trip"), version: 1, isUnsent: false, ...start },
        helpers as unknown as SaverHelpers,
    );
    saver.open();

    return saver;
}

const statusOf = (saver: NoteSaver) => saver.getState().status;
const sentTexts = () =>
    helpers.write.mock.calls.map(([text, version]) => [
        (text as NoteText).content.content![0].content![0].text,
        version,
    ]);

const wait = (milliseconds: number) =>
    vi.advanceTimersByTimeAsync(milliseconds);

beforeEach(() => {
    vi.useFakeTimers();

    helpers = {
        create: vi.fn(async () => answer(0)),
        write: vi.fn(async (_text, version: number) => answer(version + 1)),
        loadNewest: vi.fn(),
        onSaved: vi.fn(),
        keepDraft: vi.fn(() => true),
        deleteDraft: vi.fn(),
    };
});

afterEach(() => void vi.useRealTimers());

test("saves one second after the last letter", async () => {
    const saver = startWith();

    saver.write(words("Trip t"));
    await wait(900);
    saver.write(words("Trip to"));
    await wait(900);
    expect(helpers.write).not.toHaveBeenCalled();
    expect(statusOf(saver)).toBe("saving");

    await wait(100);
    expect(sentTexts()).toEqual([["Trip to", 1]]);
    expect(statusOf(saver)).toBe("saved");
    expect(helpers.deleteDraft).toHaveBeenCalled();
    expect(helpers.onSaved).toHaveBeenCalledWith(words("Trip to"), answer(2));

    saver.write({ title: "Goa" });
    await wait(1000);
    expect(helpers.write).toHaveBeenLastCalledWith(
        { ...words("Trip to"), title: "Goa" },
        2,
        { isLeaving: false },
    );
});

test("saves at the latest every ten seconds while the user writes without a break", async () => {
    const saver = startWith();

    for (let letter = 0; letter < 40; letter++) {
        saver.write(words(`Trip ${letter}`));
        await wait(500);
    }

    expect(helpers.write).toHaveBeenCalledTimes(2);
    expect(sentTexts()).toEqual([
        ["Trip 19", 1],
        ["Trip 39", 2],
    ]);
});

test("sends only one text at a time, and then the newest one", async () => {
    const saver = startWith();
    let finish!: (written: WrittenNote) => void;
    helpers.write.mockReturnValueOnce(
        new Promise((resolve) => (finish = resolve)),
    );

    saver.write(words("one"));
    await wait(1000);
    saver.write(words("two"));
    await wait(1000);
    saver.write(words("three"));
    await wait(5000);
    expect(helpers.write).toHaveBeenCalledTimes(1);

    finish(answer(2));
    await wait(1000);
    expect(sentTexts()).toEqual([
        ["one", 1],
        ["three", 2],
    ]);
    expect(statusOf(saver)).toBe("saved");
});

test("creates a new note with its first text, and never an empty one", async () => {
    const saver = startWith({ text: emptyText, version: null });

    saver.write(words("T"));
    saver.write(emptyText);
    await wait(1000);
    expect(helpers.create).not.toHaveBeenCalled();
    expect(statusOf(saver)).toBe("saved");
    expect(saver.isInVeryPlace).toBe(false);

    saver.write(words("Trip"));
    await wait(1000);
    saver.write(words("Trip to Goa"));
    await wait(1000);
    expect(helpers.create).toHaveBeenCalledTimes(1);
    expect(sentTexts()).toEqual([["Trip to Goa", 0]]);
});

test("without a connection, it keeps the text and tries again later and later", async () => {
    const saver = startWith();
    helpers.write.mockRejectedValue(offline);

    saver.write(words("Goa"));
    await wait(1000);
    expect(saver.getState()).toEqual({
        status: "waiting",
        isKept: true,
        needsLogin: false,
    });
    expect(helpers.keepDraft).toHaveBeenCalledWith(words("Goa"), 1);
    expect(helpers.deleteDraft).not.toHaveBeenCalled();

    await wait(3000);
    expect(helpers.write).toHaveBeenCalledTimes(2);
    await wait(9000);
    expect(helpers.write).toHaveBeenCalledTimes(2);

    helpers.write.mockResolvedValue(answer(2));
    await wait(1000);
    expect(statusOf(saver)).toBe("saved");
    expect(helpers.deleteDraft).toHaveBeenCalled();
});

test("says when the browser cannot keep the text either", async () => {
    const saver = startWith();
    helpers.write.mockRejectedValue(offline);
    helpers.keepDraft.mockReturnValue(false);

    saver.write(words("Goa"));
    await wait(1000);

    expect(saver.getState()).toEqual({
        status: "waiting",
        isKept: false,
        needsLogin: false,
    });
});

test("waits as long as the backend wants", async () => {
    const saver = startWith();
    helpers.write.mockRejectedValueOnce(problem("TOO_MANY_REQUESTS", 429, 120));

    saver.write(words("Goa"));
    await wait(120_000);
    expect(helpers.write).toHaveBeenCalledTimes(1);

    await wait(1000);
    expect(helpers.write).toHaveBeenCalledTimes(2);
});

test("after the login ended, it asks only one time and keeps the text", async () => {
    const saver = startWith();
    helpers.write.mockRejectedValueOnce(problem("UNAUTHORIZED", 401));

    saver.write(words("Goa"));
    await wait(60_000);
    saver.write(words("Goa in May"));
    await wait(60_000);
    expect(helpers.write).toHaveBeenCalledTimes(1);
    expect(helpers.keepDraft).toHaveBeenLastCalledWith(words("Goa in May"), 1);
    expect(saver.getState()).toMatchObject({ needsLogin: true });

    // For example after a login in another tab.
    await saver.tryAgain();
    expect(statusOf(saver)).toBe("saved");
});

test("a text that VeryPlace refuses waits for the next letter", async () => {
    const saver = startWith();
    helpers.write.mockRejectedValueOnce(problem("NOTE_TOO_LONG", 400));

    saver.write(words("long"));
    await wait(100_000);
    await saver.saveNow();
    expect(helpers.write).toHaveBeenCalledTimes(1);
    expect(saver.getState()).toEqual({
        status: "refused",
        message: "Problem: NOTE_TOO_LONG",
    });

    saver.write(words("short"));
    await wait(1000);
    expect(statusOf(saver)).toBe("saved");
});

test("when only the answer got lost, it goes on without a question", async () => {
    const saver = startWith();
    helpers.write.mockRejectedValueOnce(offline);

    saver.write(words("Goa"));
    await wait(1000);
    saver.write(words("Goa in May"));

    // The first text did arrive.
    helpers.write.mockRejectedValueOnce(problem("NOTE_CHANGED", 409));
    helpers.loadNewest.mockResolvedValue(noteOf(words("Goa"), 2));
    await wait(2000);

    expect(sentTexts()).toEqual([
        ["Goa", 1],
        ["Goa in May", 1],
        ["Goa in May", 2],
    ]);
    expect(statusOf(saver)).toBe("saved");
});

test("never writes over the text of another device", async () => {
    const saver = startWith();
    const newest = noteOf(words("Mumbai"), 5);
    helpers.write.mockRejectedValueOnce(problem("NOTE_CHANGED", 409));
    helpers.loadNewest.mockResolvedValue(newest);

    saver.write(words("Goa"));
    await wait(1000);
    expect(saver.getState()).toEqual({ status: "changed", newest });

    // Still nothing is lost while the user thinks about it.
    saver.write(words("Goa in May"));
    await wait(60_000);
    await saver.saveNow();
    expect(helpers.write).toHaveBeenCalledTimes(1);
    expect(helpers.keepDraft).toHaveBeenLastCalledWith(words("Goa in May"), 1);

    saver.take(newest);
    expect(statusOf(saver)).toBe("saved");
    expect(saver.text).toEqual(words("Mumbai"));

    saver.write(words("Mumbai in May"));
    await wait(1000);
    expect(sentTexts().at(-1)).toEqual(["Mumbai in May", 5]);
});

test("notices that another device deleted the note, and can go on after that", async () => {
    const saver = startWith();
    helpers.write.mockRejectedValueOnce(problem("NOTE_NOT_FOUND", 404));

    saver.write(words("Goa"));
    await wait(1000);
    expect(statusOf(saver)).toBe("deleted");

    // It came back with the text that this device knows.
    await saver.continueWith(noteOf(words("Trip"), 3));
    expect(sentTexts().at(-1)).toEqual(["Goa", 3]);
    expect(statusOf(saver)).toBe("saved");
});

test("takes a newer text only when the user wrote nothing", async () => {
    const saver = startWith();

    expect(saver.accept(noteOf(words("Trip"), 1))).toBe(false);
    expect(saver.accept(noteOf(words("Mumbai"), 2))).toBe(true);
    expect(saver.text).toEqual(words("Mumbai"));

    saver.write(words("Mumbai in May"));
    expect(saver.accept(noteOf(words("Delhi"), 3))).toBe(false);
    expect(saver.text).toEqual(words("Mumbai in May"));
});

test("saves at once when the user leaves, and does not try again after that", async () => {
    const saver = startWith();
    helpers.write.mockRejectedValue(offline);

    saver.write(words("Goa"));
    saver.close();
    expect(helpers.keepDraft).toHaveBeenCalledWith(words("Goa"), 1);
    await wait(60_000);

    expect(helpers.write).toHaveBeenCalledTimes(1);
    expect(helpers.write).toHaveBeenCalledWith(words("Goa"), 1, {
        isLeaving: true,
    });
    expect(helpers.deleteDraft).not.toHaveBeenCalled();
});

test("sends a draft from the last visit", async () => {
    startWith({ isUnsent: true });
    await wait(1000);

    expect(sentTexts()).toEqual([["Trip", 1]]);
});

test("after the user deleted the note, nothing is saved anymore", async () => {
    const saver = startWith();

    saver.write(words("Goa"));
    saver.stop();
    await wait(10_000);

    expect(helpers.write).not.toHaveBeenCalled();
    expect(helpers.deleteDraft).toHaveBeenCalled();
});
