"use client";

import { LoadingProblem } from "@/components/loading-problem";
import { PageSection } from "@/components/page-section";
import { Meter } from "@/components/ui/meter";
import { LoadingIndicator } from "@/components/ui/spinner";
import { fileSize } from "@/lib/file-size";
import { type Database, useDatabase } from "./queries";
import { SystemHeading, systemSections } from "./system-heading";

/** How large the database is. The admin can only look, because one mistake could destroy everything. */
export function DatabaseScreen() {
    const { data, error, isFetching, refetch } = useDatabase();

    return (
        <>
            <SystemHeading />

            {data ? (
                <Sizes database={data} />
            ) : error ? (
                <LoadingProblem
                    title="We could not load the database"
                    message={error.message}
                    loading={isFetching}
                    onTryAgain={() => refetch()}
                />
            ) : (
                <LoadingIndicator>Loading the database…</LoadingIndicator>
            )}
        </>
    );
}

function Sizes({
    database: { usedBytes, maxBytes, tables },
}: {
    database: Database;
}) {
    return (
        <div className={systemSections}>
            <PageSection
                title="Space"
                help="What our plan allows. The team gets an email at 80% and at 95%."
            >
                <div className="max-w-xl">
                    <Meter
                        label="Database"
                        used={usedBytes}
                        max={maxBytes}
                        detail={`${fileSize(usedBytes)} of ${fileSize(maxBytes)}`}
                    />
                </div>
            </PageSection>

            <PageSection
                title="Tables"
                help="The largest is first. The database counts the rows only now and then, so their number is not exact."
            >
                <table className="w-full max-w-xl">
                    <caption className="sr-only">
                        The size of each table
                    </caption>

                    <thead className="border-b text-sm text-muted-foreground">
                        <tr>
                            <th
                                scope="col"
                                className="py-2 text-left font-medium"
                            >
                                Name
                            </th>
                            <th
                                scope="col"
                                className="py-2 pl-3 text-right font-medium"
                            >
                                Rows, about
                            </th>
                            <th
                                scope="col"
                                className="py-2 pl-3 text-right font-medium"
                            >
                                Size
                            </th>
                        </tr>
                    </thead>

                    <tbody className="divide-y">
                        {tables.map(({ name, rows, bytes }) => (
                            <tr key={name}>
                                <th
                                    scope="row"
                                    translate="no"
                                    className="py-2.5 text-left font-medium wrap-anywhere"
                                >
                                    {name}
                                </th>
                                <td className="py-2.5 pl-3 text-right tabular-nums">
                                    {rows.toLocaleString("en")}
                                </td>
                                <td className="py-2.5 pl-3 text-right whitespace-nowrap tabular-nums">
                                    {fileSize(bytes)}
                                </td>
                            </tr>
                        ))}
                    </tbody>
                </table>
            </PageSection>
        </div>
    );
}
