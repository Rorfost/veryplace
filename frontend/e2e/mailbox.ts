import { expect, type APIRequestContext } from "@playwright/test";

/** The test inbox (Mailpit). It gets every email of the app. */
const MAILBOX = process.env.E2E_MAILBOX ?? "http://localhost:8025";

/** Waits for an email and returns the link in it. */
export async function linkFromEmail(
    request: APIRequestContext,
    email: string,
    subject: RegExp,
) {
    let link: string | undefined;

    await expect(async () => {
        const answer = await request.get(`${MAILBOX}/api/v1/search`, {
            params: { query: `to:${email}` },
        });
        const { messages } = await answer.json();
        const message = messages.find((found: { Subject: string }) =>
            subject.test(found.Subject),
        );

        expect(message, `an email with ${subject}`).toBeDefined();

        const content = await request.get(
            `${MAILBOX}/api/v1/message/${message.ID}`,
        );
        const { Text } = await content.json();

        link = Text.match(/https?:\/\/\S+#\S+/)?.[0];
        expect(link).toBeDefined();
    }).toPass({ timeout: 20_000 });

    const { pathname, hash } = new URL(link!);

    // The app may run on another address than the one in its emails.
    return pathname + hash;
}
