import { expect, test } from "vitest";
import { describeNote, toShortMoment } from "./describe-note";

test("without a title, the first line is the name", () => {
    expect(
        describeNote({
            title: "Trip",
            preview: "Passport\n\nTickets\n",
            found: null,
        }),
    ).toEqual({ name: "Trip", text: "Passport Tickets" });

    expect(
        describeNote({
            title: null,
            preview: "\n Passport\nTickets",
            found: null,
        }),
    ).toEqual({ name: "Passport", text: "Tickets" });

    expect(describeNote({ title: null, preview: "", found: null })).toEqual({
        name: "Empty note",
        text: "",
    });
});

test("shows the place of a found word that is not at the start", () => {
    const note = { title: null, preview: "Passport\nTickets" };

    expect(describeNote({ ...note, found: "…the last\ntrain" })).toEqual({
        name: "Passport",
        text: "…the last train",
    });
    expect(describeNote({ ...note, found: note.preview })).toEqual({
        name: "Passport",
        text: "Tickets",
    });
});

test("shows the time only for today", () => {
    const now = new Date(2027, 0, 23, 18, 0).getTime();
    const at = (day: number) => new Date(2027, 0, day, 14, 5).toISOString();

    expect(toShortMoment(at(23), now)).toBe("14:05");
    expect(toShortMoment(at(22), now)).toBe("Yesterday");
    expect(toShortMoment(at(3), now)).toBe("3 January");
});
