import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import { ReportThingButton } from "./report-thing-button";

async function openForm() {
    render(<ReportThingButton thing={{ kind: "NOTE", itemId: "note-1" }} />, {
        wrapper: QueryProvider,
    });
    const user = userEvent.setup();
    await user.click(screen.getByRole("button", { name: "Report this note" }));
    await screen.findByRole("dialog", { name: "Report this note" });

    return user;
}

test("reports a note that has no link", async () => {
    const requests = fakeBackend({ status: 201 });
    const user = await openForm();

    // Otherwise the person would think that a reason alone is enough.
    expect(screen.getByRole("dialog")).toHaveTextContent(
        /Our team cannot see the note/,
    );
    await user.click(screen.getByRole("radio", { name: "Harmful" }));
    await fillIn(user, "Details", "It has threats.");
    await user.click(screen.getByRole("button", { name: "Send report" }));

    expect(
        await screen.findByRole("heading", { name: "Your report has arrived" }),
    ).toHaveFocus();
    expect(requests).toEqual([
        {
            path: "/content-reports/things",
            body: {
                kind: "NOTE",
                itemId: "note-1",
                reason: "HARMFUL",
                details: "It has threats.",
                email: "",
            },
        },
    ]);
});

test("always needs details", async () => {
    const requests = fakeBackend();
    const user = await openForm();

    await user.click(screen.getByRole("radio", { name: "Spam" }));
    await user.click(screen.getByRole("button", { name: "Send report" }));

    expect(await screen.findByText("Write what is wrong.")).toBeVisible();
    expect(requests).toEqual([]);
});
