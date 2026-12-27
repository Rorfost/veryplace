import { expect, test } from "vitest";
import {
    deleteDraft,
    deleteDraftsOfOthers,
    type Draft,
    findDraft,
    findDrafts,
    saveDraft,
} from "./drafts";
import { emptyText } from "./note-text";

const draft = (noteId: string, title: string): Draft => ({
    ...emptyText,
    noteId,
    title,
    version: 3,
});

test("each account has its own drafts", () => {
    saveDraft("asha", draft("1", "Trip"));
    saveDraft("asha", draft("2", "Shopping"));
    saveDraft("ravi", draft("1", "Secret"));

    expect(findDraft("asha", "1")).toEqual(draft("1", "Trip"));
    expect(findDrafts("asha")).toHaveLength(2);

    deleteDraft("asha", "1");
    expect(findDrafts("asha")).toEqual([draft("2", "Shopping")]);

    deleteDraftsOfOthers("asha");
    expect(findDrafts("asha")).toHaveLength(1);
    expect(findDrafts("ravi")).toEqual([]);
});

test("a broken draft does not break the page", () => {
    localStorage.setItem("veryplace-private:note:asha:1", "{oops");

    expect(findDrafts("asha")).toEqual([]);
    expect(localStorage).toHaveLength(0);
});
