import { expect, test } from "vitest";
import { describeNote, toShortMoment } from "./describe-note";

test("without a title, the first line is the name", () => {
    expect(
        describeNote({ title: "Trip", preview: "Passport\n\nTickets\n" }),
    ).toEqual({ name: "Trip", text: "Passport Tickets" });

    expect(
        describeNote({ title: null, preview: "\n Passport\nTickets" }),
    ).toEqual({ name: "Passport", text: "Tickets" });

    expect(describeNote({ title: null, preview: "" })).toEqual({
        name: "Empty note",
        text: "",
    });
});

test("shows the time only for today", () => {
    const now = new Date(2027, 0, 23, 18, 0).getTime();
    const at = (day: number) => new Date(2027, 0, day, 14, 5).toISOString();

    expect(toShortMoment(at(23), now)).toBe("14:05");
    expect(toShortMoment(at(22), now)).toBe("Yesterday");
    expect(toShortMoment(at(3), now)).toBe("3 January");
});
