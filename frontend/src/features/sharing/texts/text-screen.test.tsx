import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { asha } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import { someText } from "@/test/some-text";
import type { SharedText } from "./queries";
import { TextScreen } from "./text-screen";

const replace = vi.fn();
vi.mock("next/navigation", async () => ({
    ...(await import("@/test/next-address")),
    useRouter: () => ({ replace }),
}));

beforeEach(() => void replace.mockReset());

const answer = (changes: Partial<SharedText> = {}) => ({
    status: 200,
    body: { ...someText, ...changes },
});

async function openText() {
    render(
        <LoginWatcher account={asha}>
            <TextScreen textId={someText.id} />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );
    await screen.findByRole("heading", { level: 1 });

    return userEvent.setup();
}

const press = (name: string) => screen.getByRole("button", { name });

test("changes only the text", async () => {
    const requests = fakeBackend(
        answer({ name: "packing", maxOpens: 5 }),
        answer({ name: "packing", maxOpens: 5, content: "Passport" }),
    );
    const user = await openText();

    expect(screen.getByRole("heading", { name: "Packing list" })).toBeVisible();
    expect(screen.getByLabelText("Your text")).toHaveValue(
        "Passport\nSunscreen",
    );

    await user.clear(screen.getByLabelText("Your text"));
    await fillIn(user, "Your text", "Passport");
    await user.click(press("Save text"));

    await waitFor(() => expect(requests).toHaveLength(2));
    expect(requests[1]).toEqual({
        path: `/texts/${someText.id}`,
        body: { content: "Passport" },
    });
});

test("removes the title and changes how the text looks", async () => {
    const requests = fakeBackend(
        answer(),
        answer({ title: null, format: "CODE" }),
    );
    const user = await openText();

    await user.clear(screen.getByLabelText("Title"));
    await user.click(screen.getByRole("radio", { name: "Code" }));
    await user.click(press("Save text"));

    expect(
        await screen.findByRole("heading", { name: "Text without a title" }),
    ).toBeVisible();
    expect(requests[1].body).toEqual({ title: null, format: "CODE" });
});

test("keeps what the user typed when saving does not work", async () => {
    fakeBackend(answer(), "no connection");
    const user = await openText();

    await fillIn(user, "Your text", " and a hat");
    await user.click(press("Save text"));

    expect(await screen.findByRole("alert")).toBeVisible();
    expect(screen.getByLabelText("Your text")).toHaveValue(
        "Passport\nSunscreen and a hat",
    );
});

test("stops sharing the text", async () => {
    const requests = fakeBackend(answer(), answer({ status: "TURNED_OFF" }));
    const user = await openText();

    await user.click(press("Only me"));

    expect(await screen.findByText("Only you")).toBeVisible();
    expect(requests[1].body).toEqual({ turnedOff: true });
});

test("deletes the text after a question", async () => {
    const requests = fakeBackend(answer(), { status: 204 });
    const user = await openText();

    await user.click(press("Delete text"));
    await user.click(
        within(await screen.findByRole("alertdialog")).getByRole("button", {
            name: "Delete text",
        }),
    );

    await waitFor(() => expect(replace).toHaveBeenCalledWith("/texts"));
    expect(requests).toHaveLength(2);
});

test("a blocked text cannot be changed", async () => {
    fakeBackend(answer({ status: "BLOCKED", blockReason: "HARMFUL" }));
    await openText();

    expect(screen.getByText("VeryPlace blocked this link")).toBeVisible();
    expect(screen.queryByRole("button")).toBeNull();
});

test("a text that does not exist", async () => {
    fakeBackend({
        status: 404,
        body: { code: "SHARED_ITEM_NOT_FOUND", detail: "Not found." },
    });
    await openText();

    expect(
        screen.getByRole("heading", { name: "This text does not exist" }),
    ).toBeVisible();
    expect(screen.getByRole("link", { name: "Show my texts" })).toHaveAttribute(
        "href",
        "/texts",
    );
});
