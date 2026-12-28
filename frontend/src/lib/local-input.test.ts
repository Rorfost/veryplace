import { expect, test } from "vitest";
import { toLocalInput } from "./local-input";

test("writes a moment in the time zone of the user", () => {
    const evening = new Date(2027, 0, 5, 18, 30, 45);

    expect(toLocalInput(evening.toISOString())).toBe("2027-01-05T18:30");
    expect(toLocalInput(evening.getTime())).toBe("2027-01-05T18:30");
});
