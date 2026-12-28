import { screen } from "@testing-library/react";
import type { UserEvent } from "@testing-library/user-event";

/**
 * Fills a field in one step, like a password manager. Typing every letter is slow, so use
 * `user.type` only when the test is about typing.
 */
export async function fillIn(user: UserEvent, label: string, text: string) {
    await user.click(screen.getByLabelText(label));
    await user.paste(text);
}
