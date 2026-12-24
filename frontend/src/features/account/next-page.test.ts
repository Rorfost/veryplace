import { expect, test } from "vitest";
import { loginAddress, pageAfterLogin, START_PAGE } from "./next-page";

test.each(["/notes", "/notes/5?tag=a%26b&sort=new#end", "/"])(
    "a page of our own website opens after the login (%s)",
    (page) => {
        expect(pageAfterLogin(page)).toBe(page);
    },
);

test.each([
    undefined,
    "",
    "notes",
    "https://another.example",
    "//another.example",
    "///another.example",
    "/\\another.example",
    "\\\\another.example",
    // Browsers remove tabs and new lines from an address.
    "/\t/another.example",
    "/\n/another.example",
    // Without the dot, this is an address of another website.
    "/.//another.example",
    "/notes/..//another.example",
    " //another.example",
    "javascript:alert(1)",
    "//",
    // The same name twice in the address.
    ["/notes", "/tasks"],
])("everything else opens the start page (%j)", (page) => {
    expect(pageAfterLogin(page)).toBe(START_PAGE);
});

test("the login page gets the page that the user wanted", () => {
    const address = loginAddress("/notes?tag=a&sort=new#end");

    expect(address).toBe("/login?next=%2Fnotes%3Ftag%3Da%26sort%3Dnew%23end");
    expect(
        pageAfterLogin(new URLSearchParams(address.split("?")[1]).get("next")!),
    ).toBe("/notes?tag=a&sort=new#end");
});

test("the start page needs no note, because it opens anyway", () => {
    expect(loginAddress(START_PAGE)).toBe("/login");
});
