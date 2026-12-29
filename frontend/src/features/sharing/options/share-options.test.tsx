import { zodResolver } from "@hookform/resolvers/zod";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { useForm } from "react-hook-form";
import { expect, test, vi } from "vitest";
import { z } from "zod";
import { Form } from "@/components/ui/form";
import { fillIn } from "@/test/fill-in";
import { HiddenShareOptions, ShareOptions } from "./share-options";
import {
    noShareOptions,
    shareOptionsShape,
    type ShareOptionsValues,
} from "./share-options-values";

const schema = z.object(shareOptionsShape);

type TestFormProps = {
    save?: (values: ShareOptionsValues) => void;
    children: React.ReactNode;
};

function TestForm({ save = () => {}, children }: TestFormProps) {
    const form = useForm<ShareOptionsValues>({
        resolver: zodResolver(schema),
        defaultValues: noShareOptions,
    });

    return (
        <Form
            form={form}
            onSubmit={form.handleSubmit((values) => save(values))}
        >
            {children}
            <button>Save</button>
        </Form>
    );
}

function show(options: React.ReactNode) {
    const save = vi.fn();
    render(<TestForm save={save}>{options}</TestForm>);

    return { user: userEvent.setup(), save };
}

const names = () => [
    screen.queryByLabelText("Name") && "name",
    screen.queryByRole("radiogroup", { name: "How long it works" }) && "end",
    screen.queryByRole("radio", { name: "Always" }) && "always",
    screen.queryByLabelText("Password") && "password",
    screen.queryByLabelText("Open limit") && "limit",
];

test("each kind shows only the options that it supports", () => {
    const { unmount } = render(
        <TestForm>
            <ShareOptions kind="link" username="raj" />
        </TestForm>,
    );
    expect(names()).toEqual(["name", "end", "always", "password", "limit"]);
    unmount();

    render(
        <TestForm>
            <ShareOptions kind="secret" username="raj" />
        </TestForm>,
    );
    expect(names()).toEqual([null, "end", null, "password", null]);
});

test("a file has a limit for downloads", () => {
    show(
        <ShareOptions
            kind="file"
            username="raj"
            saved={{ name: null, hasPassword: false, openCount: 3 }}
        />,
    );

    expect(names()).toEqual(["name", "end", "always", "password", null]);
    expect(screen.getByLabelText("Download limit")).toBeVisible();
    expect(
        screen.getByText(
            "Every download counts, also when the same person downloads it again. It already has 3 downloads.",
        ),
    ).toBeVisible();
});

test("somebody without an account cannot choose a name", () => {
    show(<ShareOptions kind="link" />);

    expect(names()).toEqual([null, "end", "always", "password", "limit"]);
});

test("a name becomes a part of the address while the user types", async () => {
    const { user, save } = show(<ShareOptions kind="link" username="raj" />);

    await user.type(screen.getByLabelText("Name"), "My Trip");

    expect(screen.getByLabelText("Name")).toHaveValue("my-trip");
    expect(screen.getByText("/s/raj/my-trip")).toBeVisible();

    await user.click(screen.getByText("Save"));
    expect(save).toHaveBeenCalledExactlyOnceWith({
        ...noShareOptions,
        name: "my-trip",
    });
});

test("an own date asks for the day and the time", async () => {
    const { user, save } = show(<ShareOptions kind="link" username="raj" />);

    await user.click(screen.getByRole("radio", { name: "7 days" }));
    expect(screen.queryByLabelText("Works until")).toBeNull();

    await user.click(screen.getByRole("radio", { name: "Own date" }));
    await user.click(screen.getByText("Save"));

    expect(await screen.findByText("Choose a day and a time.")).toBeVisible();
    expect(screen.getByLabelText("Works until")).toHaveFocus();
    expect(save).not.toHaveBeenCalled();
});

test("removes a password only when the user wants it", async () => {
    const { user, save } = show(
        <ShareOptions
            kind="link"
            username="raj"
            saved={{ name: "goa", hasPassword: true, openCount: 1 }}
        />,
    );

    expect(screen.getByText(/It already has 1 open\./)).toBeVisible();
    expect(screen.getByText(/stops at once when you save/)).toBeVisible();

    await user.click(
        screen.getByRole("checkbox", { name: "Remove the password" }),
    );
    expect(screen.getByLabelText("New password")).toBeDisabled();

    await user.click(screen.getByText("Save"));
    expect(save.mock.calls[0][0].removesPassword).toBe(true);
});

test("hidden options open when one of them has an error", async () => {
    const { user } = show(
        <HiddenShareOptions kind="link" username="raj">
            <span />
        </HiddenShareOptions>,
    );
    const button = screen.getByRole("button", { name: "Options" });

    expect(button).toHaveAttribute("aria-expanded", "false");
    expect(screen.getByLabelText("Password")).not.toBeVisible();

    await user.click(button);
    await fillIn(user, "Password", "short");
    await user.click(button);
    expect(screen.getByLabelText("Password")).not.toBeVisible();

    await user.click(screen.getByText("Save"));

    expect(await screen.findByText("Use at least 6 characters.")).toBeVisible();
    expect(button).toHaveAttribute("aria-expanded", "true");
});

test("the browser does not fill in the login of the user", () => {
    show(<ShareOptions kind="link" username="asha" />);

    // Browsers do not listen to "off" here. They put the email into the name, too.
    expect(screen.getByLabelText("Password")).toHaveAttribute(
        "autocomplete",
        "new-password",
    );
});
