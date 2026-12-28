import { describe, expect, test } from "vitest";
import {
    emailSchema,
    loginSchema,
    newPasswordSchema,
    signUpSchema,
    usernameFormSchema,
} from "./schemas";

/** The first message that the user sees, or "ok". */
function messageOf(result: {
    success: boolean;
    error?: { issues: { message: string }[] };
}) {
    return result.error?.issues[0].message ?? "ok";
}

describe("a new password", () => {
    test.each([
        ["12345", "Use at least 6 characters."],
        ["123456", "ok"],
        // An emoji is one character for the user and two for JavaScript.
        ["🔑🔑🔑🔑🔑", "Use at least 6 characters."],
        ["🔑🔑🔑🔑🔑🔑", "ok"],
        ["a".repeat(72), "ok"],
        ["a".repeat(73), "This password is too long. Use a shorter one."],
        // 25 Hindi letters need 75 bytes.
        ["क".repeat(24), "ok"],
        ["क".repeat(25), "This password is too long. Use a shorter one."],
        ["      ", "ok"],
    ])("%s", (password, expected) => {
        expect(messageOf(newPasswordSchema.safeParse(password))).toBe(expected);
    });
});

describe("an email address", () => {
    test.each([
        "asha@example.com",
        "  asha@example.com ",
        "a+b@sub.example.in",
    ])("%s is fine", (email) => {
        expect(emailSchema.parse(email)).toBe(email.trim());
    });

    test.each([
        "",
        "asha",
        "asha@",
        "asha@example",
        "@example.com",
        "a b@c.de",
    ])("%s is not complete", (email) => {
        expect(messageOf(emailSchema.safeParse(email))).toBe(
            "Enter the full email address, such as asha@example.com.",
        );
    });

    test("more than 254 characters are too long", () => {
        const email = `${"a".repeat(250)}@b.de`;

        expect(messageOf(emailSchema.safeParse(email))).toBe(
            "This email address is too long.",
        );
    });
});

test.each([
    ["   ", "Enter your name."],
    ["Asha", "ok"],
    ["a".repeat(101), "Use at most 100 characters."],
])("the name %s", (name, expected) => {
    const values = { name, email: "asha@example.com", password: "123456" };

    expect(messageOf(signUpSchema.safeParse(values))).toBe(expected);
});

describe("a username", () => {
    test.each([
        ["raj", "raj"],
        ["  Raj_7 ", "raj_7"],
        ["a".repeat(30), "a".repeat(30)],
    ])("%s becomes %s", (typed, username) => {
        expect(usernameFormSchema.parse({ username: typed })).toEqual({
            username,
        });
    });

    test.each(["", "ra", "a".repeat(31), "7raj", "_raj", "raj-p", "ráj"])(
        "%j is not possible",
        (username) => {
            expect(messageOf(usernameFormSchema.safeParse({ username }))).toBe(
                "Use 3 to 30 letters, numbers or _, and start with a letter.",
            );
        },
    );
});

test("a login accepts a short password, because the rules may have been different before", () => {
    const values = { email: "asha@example.com", keepLoggedIn: false };

    expect(messageOf(loginSchema.safeParse({ ...values, password: "1" }))).toBe(
        "ok",
    );
    expect(messageOf(loginSchema.safeParse({ ...values, password: "" }))).toBe(
        "Enter your password.",
    );
});
