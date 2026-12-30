import { afterEach, beforeEach, expect, test, vi } from "vitest";
import { z } from "zod";
import {
    noShareOptions,
    shareOptionsShape,
    toChangedRules,
    toNewRules,
    toShareOptions,
} from "./share-options-values";

const schema = z.object(shareOptionsShape);

beforeEach(() => vi.useFakeTimers({ now: Date.parse("2027-01-10T12:00:00Z") }));
afterEach(() => vi.useRealTimers());

const check = (changes: object) =>
    schema.safeParse({ ...noShareOptions, ...changes });

test("everything is optional", () => {
    expect(check({}).data).toEqual(noShareOptions);
    expect(toNewRules(noShareOptions)).toEqual({});
});

test.each(["a", "my-trip", "goa_2026", "a".repeat(50)])(
    "accepts the name %s",
    (name) => expect(check({ name }).data?.name).toBe(name),
);

test("cleans a name", () => {
    expect(check({ name: " My-Trip- " }).data?.name).toBe("my-trip");
});

test.each(["-trip", "my trip", "my/trip", "यात्रा", "a".repeat(51)])(
    "refuses the name %s",
    (name) => expect(check({ name }).success).toBe(false),
);

test.each(["0", "-1", "1.5", "ten", "1000001"])(
    "refuses the limit %s",
    (maxOpens) => expect(check({ maxOpens }).success).toBe(false),
);

test("an own end date needs a day and a time, also when another field is wrong", () => {
    const { error } = check({
        end: { choice: "own date", date: "" },
        password: "short",
    });

    expect(error?.issues.map(({ path }) => path.join("."))).toEqual([
        "end.date",
        "password",
    ]);
});

test("sends only the options that the user chose", () => {
    const rules = toNewRules({
        name: "my-trip",
        start: noShareOptions.start,
        end: { choice: "7 days", date: "" },
        password: "goa 2026",
        removesPassword: false,
        maxOpens: "10",
    });

    expect(rules).toEqual({
        name: "my-trip",
        expiresAt: "2027-01-17T12:00:00.000Z",
        password: "goa 2026",
        maxOpens: 10,
    });
});

test("an own end date is in the time zone of the user", () => {
    const rules = toNewRules({
        ...noShareOptions,
        end: { choice: "own date", date: "2027-02-01T18:30" },
    });

    expect(rules.expiresAt).toBe(new Date(2027, 1, 1, 18, 30).toISOString());
});

const saved = {
    name: "my-trip",
    opensAt: null,
    // The seconds are not in the field.
    expiresAt: "2027-01-01T10:30:45.123Z",
    maxOpens: 10,
};

test("an opening day goes away again", () => {
    const withDay = { ...saved, opensAt: "2027-01-05T10:00:00.000Z" };

    expect(
        toChangedRules(
            { ...toShareOptions(withDay), start: noShareOptions.start },
            withDay,
        ),
    ).toEqual({ opensAt: null });
});

test("a change has nothing in it when the user changed nothing", () => {
    expect(toChangedRules(toShareOptions(saved), saved)).toEqual({});
});

test("a change has only what is different", () => {
    const values = {
        ...toShareOptions(saved),
        name: "goa",
        password: "abcdef",
    };

    expect(toChangedRules(values, saved)).toEqual({
        name: "goa",
        password: "abcdef",
    });
});

test("an empty field removes the rule", () => {
    const values = { ...noShareOptions, removesPassword: true };

    expect(toChangedRules(values, saved)).toEqual({
        name: null,
        expiresAt: null,
        password: null,
        maxOpens: null,
    });
});
