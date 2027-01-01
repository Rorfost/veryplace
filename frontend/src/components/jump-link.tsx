import Link from "next/link";

type JumpLinkProps = Omit<
    React.ComponentProps<typeof Link>,
    "href" | "replace"
> & {
    /** The ID of a part of this page. */
    to: string;
};

/**
 * Scrolls to a part of the same page. It takes the place of the last jump in the history, so the Back
 * button leaves the page at once, and does not go through every part that somebody looked at.
 */
export function JumpLink({ to, ...props }: JumpLinkProps) {
    return <Link href={`#${to}`} replace {...props} />;
}
