import { expect, test } from "vitest";
import { describeLink } from "./link-looks";

const look = (url: string, label: string | null = null) => {
    const { name, address } = describeLink({ url, label });

    return [name, address];
};

test("knows websites that many people link to", () => {
    expect(look("https://github.com/raj")).toEqual([
        "GitHub",
        "github.com/raj",
    ]);
    expect(look("https://www.linkedin.com/in/raj/")).toEqual([
        "LinkedIn",
        "linkedin.com/in/raj",
    ]);
});

test("a website cannot look like another one", () => {
    expect(look("https://linkedin.com.example.org/in/raj")[0]).toBe(
        "linkedin.com.example.org",
    );
    expect(look("https://notgithub.com/raj")[0]).toBe("notgithub.com");
    // The name can say anything, so the real address is always below it.
    expect(look("https://example.org", "GitHub")).toEqual([
        "GitHub",
        "example.org",
    ]);
});

test("shows an email address without its technical start", () => {
    expect(look("mailto:raj@example.com")).toEqual([
        "Email",
        "raj@example.com",
    ]);
});
