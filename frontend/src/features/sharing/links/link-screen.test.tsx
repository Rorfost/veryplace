import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { asha } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import { someLink } from "@/test/some-link";
import { LinkScreen } from "./link-screen";
import type { Link } from "./queries";

const replace = vi.fn();
vi.mock("next/navigation", async () => ({
    ...(await import("@/test/next-address")),
    useRouter: () => ({ replace }),
}));

beforeEach(() => void replace.mockReset());

const answer = (changes: Partial<Link> = {}) => ({
    status: 200,
    body: { ...someLink, ...changes },
});

async function openLink() {
    render(
        <LoginWatcher account={asha}>
            <LinkScreen linkId={someLink.id} />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );
    await screen.findByRole("heading", { level: 1 });

    return userEvent.setup();
}

const press = (name: string) => screen.getByRole("button", { name });

test("shows the short link and where it goes", async () => {
    const requests = fakeBackend(answer());
    await openLink();

    expect(
        screen.getByRole("heading", { name: "veryplace.example/s/k7m2xq9r" }),
    ).toBeVisible();
    expect(
        screen.getByRole("link", { name: /goa-hotels\.example\/rooms/ }),
    ).toHaveAttribute("href", someLink.targetUrl);
    expect(requests[0].path).toBe(`/links/${someLink.id}`);
});

test("saves only what the user changed", async () => {
    const saved = { name: "goa", expiresAt: "2020-01-01T10:00:20Z" };
    const requests = fakeBackend(
        answer({ ...saved, status: "EXPIRED", hasPassword: true }),
        answer({ ...saved, targetUrl: "https://example.com/new" }),
    );
    const user = await openLink();

    expect(screen.getByText("This link has expired")).toBeVisible();

    await user.clear(screen.getByLabelText("Long address"));
    await fillIn(user, "Long address", "example.com/new");
    await user.click(press("Save address"));

    await waitFor(() =>
        expect(screen.getByLabelText("Long address")).toHaveValue(
            "https://example.com/new",
        ),
    );
    expect(requests[1].body).toEqual({ targetUrl: "example.com/new" });
});

test("removes options", async () => {
    const requests = fakeBackend(
        answer({
            name: "goa",
            expiresAt: "2030-01-01T10:00:00Z",
            maxOpens: 10,
            hasPassword: true,
        }),
        answer(),
    );
    const user = await openLink();

    await user.clear(screen.getByLabelText("Name"));
    await user.clear(screen.getByLabelText("Open limit"));
    await user.click(screen.getByRole("radio", { name: "Always" }));
    await user.click(
        screen.getByRole("checkbox", { name: "Remove the password" }),
    );
    await user.click(press("Save options"));

    await waitFor(() => expect(requests).toHaveLength(2));
    expect(requests[1].body).toEqual({
        name: null,
        expiresAt: null,
        maxOpens: null,
        password: null,
    });
});

test("a new password is not in the field anymore after saving", async () => {
    fakeBackend(answer(), answer({ hasPassword: true }));
    const user = await openLink();

    await fillIn(user, "Password", "goa 2026");
    await user.click(press("Save options"));

    expect(await screen.findByLabelText("New password")).toHaveValue("");
});

test("a name that is taken is shown next to the name", async () => {
    fakeBackend(answer(), {
        status: 409,
        body: { code: "SHARE_NAME_TAKEN", detail: "You already use it." },
    });
    const user = await openLink();

    await user.click(screen.getByText("Options"));
    await fillIn(user, "Name", "goa");
    await user.click(press("Save options"));

    expect(await screen.findByText("You already use it.")).toBeVisible();
    expect(screen.getByLabelText("Name")).toBeInvalid();
});

test("stops sharing, and shares the same link again", async () => {
    const requests = fakeBackend(
        answer(),
        answer({ status: "TURNED_OFF" }),
        answer(),
    );
    const user = await openLink();

    expect(screen.getByText("Anyone with the link")).toBeVisible();

    await user.click(press("Only me"));
    expect(await screen.findByText("Only you")).toBeVisible();
    expect(screen.getByText(/the same link works again/)).toBeVisible();
    expect(screen.queryByRole("button", { name: "Copy link" })).toBeNull();
    expect(press("Share again")).toHaveFocus();

    await user.click(press("Share again"));
    expect(await screen.findByText("Anyone with the link")).toBeVisible();
    expect(press("Copy link")).toHaveFocus();

    expect(requests.slice(1).map(({ body }) => body)).toEqual([
        { turnedOff: true },
        { turnedOff: false },
    ]);
});

test("asks before it deletes the link", async () => {
    const requests = fakeBackend(answer(), { status: 204 });
    const user = await openLink();

    await user.click(press("Delete link"));

    const dialog = await screen.findByRole("alertdialog");
    expect(dialog).toHaveTextContent("You cannot undo this.");
    expect(dialog).toHaveTextContent("Only me");
    expect(requests).toHaveLength(1);

    await user.click(
        within(dialog).getByRole("button", { name: "Delete link" }),
    );

    await waitFor(() => expect(replace).toHaveBeenCalledWith("/links"));
    expect(requests[1].path).toBe(`/links/${someLink.id}`);
});

test("a blocked link has no buttons to change it", async () => {
    fakeBackend(answer({ status: "BLOCKED", blockReason: "PHISHING" }));
    await openLink();

    expect(screen.getByText("VeryPlace blocked this link")).toBeVisible();
    expect(screen.getByText(/steal data/)).toBeVisible();
    expect(screen.queryByRole("button")).toBeNull();
});

test("a warning of Google says where it comes from, and that it can end", async () => {
    fakeBackend(
        answer({ status: "BLOCKED", blockReason: "DANGEROUS_WEBSITE" }),
    );
    await openLink();

    expect(
        screen.getByText("The website of this link may be dangerous"),
    ).toBeVisible();
    expect(screen.getByText(/works again when Google/)).toBeVisible();
    expect(
        screen.getByRole("link", { name: "Advisory provided by Google" }),
    ).toBeVisible();
});

test("a blocked link shows its address, but nobody can click it", async () => {
    fakeBackend(answer({ status: "BLOCKED", blockReason: "PHISHING" }));
    await openLink();

    expect(screen.getByText("Address: goa-hotels.example/rooms")).toBeVisible();
    expect(screen.queryByRole("link", { name: /new tab/ })).toBeNull();
});

test("shows the block when VeryPlace stopped the link a moment ago", async () => {
    fakeBackend(
        answer(),
        {
            status: 403,
            body: { code: "SHARED_ITEM_LOCKED", detail: "Blocked." },
        },
        answer({ status: "BLOCKED", blockReason: "SPAM" }),
    );
    const user = await openLink();

    await user.click(press("Only me"));

    expect(
        await screen.findByText("VeryPlace blocked this link"),
    ).toBeVisible();
});

test.each([
    [404, "SHARED_ITEM_NOT_FOUND"],
    [400, "BAD_REQUEST"],
])("a link that is not there (%i)", async (status, code) => {
    fakeBackend({ status, body: { code, detail: "Not found." } });
    await openLink();

    expect(
        screen.getByRole("heading", { name: "This link does not exist" }),
    ).toBeVisible();
    expect(screen.getByRole("link", { name: "Show my links" })).toHaveAttribute(
        "href",
        "/links",
    );
});
