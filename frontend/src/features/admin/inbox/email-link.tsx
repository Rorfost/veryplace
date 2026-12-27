type EmailLinkProps = { email: string; subject: string };

/** Opens the email program of the admin with a new message. */
export function EmailLink({ email, subject }: EmailLinkProps) {
    // Somebody typed this address, so its characters may not add anything to the message.
    const address = encodeURIComponent(email).replace("%40", "@");

    return (
        <a
            href={`mailto:${address}?subject=${encodeURIComponent(subject)}`}
            className="rounded-sm text-link underline decoration-1 underline-offset-4 wrap-anywhere hover:decoration-2 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
        >
            {email}
        </a>
    );
}
