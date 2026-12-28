/** What we know about one thing, as a list of names and values. */
export function Facts({ children }: { children: React.ReactNode }) {
    return <dl className="flex flex-col gap-3">{children}</dl>;
}

export function Fact({
    name,
    children,
}: {
    name: string;
    children: React.ReactNode;
}) {
    return (
        <div className="@xl:grid @xl:grid-cols-[11rem_minmax(0,1fr)] @xl:gap-x-6">
            <dt className="text-muted-foreground">{name}</dt>
            <dd className="wrap-anywhere">{children}</dd>
        </div>
    );
}
