import { expect, test } from "vitest";
import { withIds } from "./api-path";

test("puts the ID into the address", () => {
    expect(withIds("/sessions/{sessionId}", { sessionId: "42" })).toBe(
        "/sessions/42",
    );
});

test("fills more than one place", () => {
    const ids = { noteId: "1", fileId: "2" };

    expect(withIds("/notes/{noteId}/files/{fileId}", ids)).toBe(
        "/notes/1/files/2",
    );
});

test("an ID cannot change the rest of the address", () => {
    expect(
        withIds("/sessions/{sessionId}", { sessionId: "../accounts?a=$&" }),
    ).toBe("/sessions/..%2Faccounts%3Fa%3D%24%26");
});
