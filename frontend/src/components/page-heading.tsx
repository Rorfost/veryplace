import { WithFullStop } from "@/components/full-stop";

/** The name of the page, at the top of a page after the login. The ball falls down when it opens. */
export function PageHeading({ children }: { children: string }) {
    return (
        <h1 className="font-display text-3xl font-bold tracking-tight md:text-4xl">
            <WithFullStop ballClassName="motion-safe:animate-drop motion-safe:[animation-delay:0.35s]">
                {children}
            </WithFullStop>
        </h1>
    );
}
