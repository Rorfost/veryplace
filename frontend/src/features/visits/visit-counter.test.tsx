import { render } from "@testing-library/react";
import { beforeEach, expect, test, vi } from "vitest";
import { fakeBackend } from "@/test/fake-backend";
import { describeVisit } from "./describe-visit";
import { VisitCounter } from "./visit-counter";

beforeEach(() => {
    sessionStorage.clear();
    vi.stubGlobal("matchMedia", () => ({ matches: false }));
});

test("one tab is one visit, also after a refresh", () => {
    fakeBackend({ status: 204 }, { status: 204 });

    render(<VisitCounter />).unmount();
    render(<VisitCounter />).unmount();
    expect(fetch).toHaveBeenCalledTimes(1);

    // The browser does this when the tab closes.
    sessionStorage.clear();
    render(<VisitCounter />);
    expect(fetch).toHaveBeenCalledTimes(2);
});

test.each([
    ["/", "HOME"],
    ["/s/Ab3dE9", "SHARED"],
    ["/s/f/Ab3dE9", "SHARED"],
    ["/u/asha", "PROFILE"],
    ["/signup", "LOGIN"],
    ["/privacy", "OTHER"],
    ["/share", "OTHER"],
    ["/notes/1", "APP"],
    ["/secrets", "APP"],
])("%s is only counted as %s", (page, area) => {
    expect(describeVisit(page, "", false)).toEqual({
        area,
        device: "COMPUTER",
        source: "DIRECT",
    });
});

test.each([
    ["https://www.google.co.in/", "SEARCH"],
    ["https://duckduckgo.com/", "SEARCH"],
    ["https://l.instagram.com/", "SOCIAL"],
    ["https://t.co/abc", "SOCIAL"],
    ["https://netflix.com/", "OTHER_WEBSITE"],
    ["https://notgoogle.example/", "OTHER_WEBSITE"],
    ["android-app://com.google.android.gm/", "OTHER_WEBSITE"],
])("a visit from %s is %s", (referrer, source) => {
    expect(describeVisit("/", referrer, true).source).toBe(source);
});
