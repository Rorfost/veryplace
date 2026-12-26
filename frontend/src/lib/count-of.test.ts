import { expect, test } from "vitest";
import { countOf } from "./count-of";

test("uses the right word for the number", () => {
    expect(countOf(0, "open")).toBe("0 opens");
    expect(countOf(1, "open")).toBe("1 open");
    expect(countOf(1200, "open")).toBe("1,200 opens");
});
