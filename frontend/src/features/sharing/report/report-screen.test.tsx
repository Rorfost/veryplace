import { render, screen } from "@testing-library/react";
import userEvent, { type UserEvent } from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import { ReportScreen } from "./report-screen";

const { origin } = window.location;

function openPage() {
    render(<ReportScreen />, { wrapper: QueryProvider });

    return userEvent.setup();
}

async function sendReport(user: UserEvent, link: string) {
    await fillIn(user, "Link", link);
    await user.click(screen.getByRole("radio", { name: "Spam" }));
    await user.click(screen.getByRole("button", { name: "Send report" }));
}

test("reports a pasted link, but never sends the key of a secret", async () => {
    const requests = fakeBackend({ status: 201 });
    const user = openPage();

    await sendReport(user, `${origin}/s/k7m2xq9r#the-key`);

    expect(
        await screen.findByRole("heading", { name: "Your report has arrived" }),
    ).toHaveFocus();
    expect(requests).toEqual([
        {
            path: "/content-reports",
            body: {
                link: "/s/k7m2xq9r",
                reason: "SPAM",
                details: "",
                email: "",
            },
        },
    ]);
});

test("can report another link after the first one", async () => {
    fakeBackend({ status: 201 });
    const user = openPage();
    await sendReport(user, `${origin}/s/k7m2xq9r`);

    await user.click(
        await screen.findByRole("button", { name: "Report another link" }),
    );

    expect(screen.getByLabelText("Link")).toHaveValue("");
    expect(screen.getByRole("radio", { name: "Spam" })).not.toBeChecked();
});

test.each(["", "https://example.com/win-a-prize"])(
    "refuses %j, because it is not a link of ours",
    async (link) => {
        const requests = fakeBackend();
        const user = openPage();

        if (link) {
            await fillIn(user, "Link", link);
        }

        await user.click(screen.getByRole("button", { name: "Send report" }));

        expect(
            await screen.findByText(/^Enter a link from VeryPlace/),
        ).toBeVisible();
        expect(screen.getByLabelText("Link")).toHaveFocus();
        // All problems at once, so nobody has to send the form again and again.
        expect(screen.getByText("Choose what is wrong.")).toBeVisible();
        expect(requests).toEqual([]);
    },
);

test("says next to the link when it does not exist", async () => {
    fakeBackend({
        status: 404,
        body: {
            code: "SHARED_ITEM_NOT_FOUND",
            detail: "This link does not exist.",
        },
    });
    const user = openPage();

    await sendReport(user, `${origin}/s/k7m2xq9r`);

    expect(await screen.findByText("This link does not exist.")).toBeVisible();
    expect(screen.getByLabelText("Link")).toBeInvalid();
    expect(screen.getByLabelText("Link")).toHaveFocus();
});
