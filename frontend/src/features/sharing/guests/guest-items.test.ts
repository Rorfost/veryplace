import { act, renderHook } from "@testing-library/react";
import { afterEach, expect, test, vi } from "vitest";
import { someGuestItem } from "@/test/some-guest-item";
import {
    describeEnd,
    forgetGuestItems,
    rememberGuestItem,
    useGuestItems,
} from "./guest-items";

const KEY = "veryplace-guest-items";

const item = (id: string, expiresAt = someGuestItem.expiresAt) => ({
    ...someGuestItem,
    id,
    expiresAt,
});

function openPage() {
    const { result } = renderHook(useGuestItems);

    return () => result.current?.map(({ id }) => id);
}

afterEach(() => {
    vi.useRealTimers();
    vi.unstubAllGlobals();
});

test("remembers things, the newest one first, and forgets them", () => {
    const ids = openPage();
    expect(ids()).toEqual([]);

    act(() => rememberGuestItem(item("1")));
    act(() => rememberGuestItem(item("2")));
    expect(ids()).toEqual(["2", "1"]);
    expect(openPage()()).toEqual(["2", "1"]);

    act(() => forgetGuestItems(["2"]));
    expect(ids()).toEqual(["1"]);
});

test("remembers at most 100 things", () => {
    localStorage.setItem(
        KEY,
        JSON.stringify(Array.from({ length: 100 }, (_, i) => item(`${i}`))),
    );
    const ids = openPage();

    act(() => rememberGuestItem(item("new")));

    expect(ids()).toHaveLength(100);
    expect(ids()?.[0]).toBe("new");
    expect(ids()).not.toContain("99");
});

test("shows at once what another tab shared, and does not lose it", () => {
    const ids = openPage();

    localStorage.setItem(KEY, JSON.stringify([item("other tab")]));
    act(() => void window.dispatchEvent(new StorageEvent("storage")));
    expect(ids()).toEqual(["other tab"]);

    act(() => rememberGuestItem(item("this tab")));
    expect(ids()).toEqual(["this tab", "other tab"]);
});

test.each(["not json", '{"a":1}', '[{"id":"1"}]'])(
    "starts again when the saved list is broken: %s",
    (saved) => {
        localStorage.setItem(KEY, saved);

        expect(openPage()()).toEqual([]);
    },
);

test("without storage, the list lasts as long as the tab", () => {
    vi.stubGlobal("localStorage", undefined);
    const ids = openPage();

    act(() => rememberGuestItem(item("1")));
    expect(ids()).toEqual(["1"]);

    act(() => forgetGuestItems(["1"]));
    expect(ids()).toEqual([]);
});

test("keeps something for 30 days after its end, because an account can still save it", () => {
    vi.useFakeTimers({ now: new Date("2027-03-01T12:00:00Z") });

    const working = item("working", "2027-03-02T12:00:00Z");
    const ended = item("ended", "2027-01-31T12:00:01Z");
    const deleted = item("deleted", "2027-01-30T11:59:59Z");
    localStorage.setItem(KEY, JSON.stringify([working, ended, deleted]));

    expect(openPage()()).toEqual(["working", "ended"]);
    expect(describeEnd(working)).toBe("Works until 2 March 2027");
    expect(describeEnd(ended)).toBe("Ended on 31 January 2027");
});
