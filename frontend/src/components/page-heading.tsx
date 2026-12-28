/** The name of the page, at the top of a page after the login. */
export function PageHeading({ children }: { children: string }) {
    return (
        <h1 className="font-display text-3xl font-bold tracking-tight md:text-4xl">
            {children}
        </h1>
    );
}
