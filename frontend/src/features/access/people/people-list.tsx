import Link from "next/link";
import { LoadingProblem } from "@/components/loading-problem";
import { LoadingIndicator } from "@/components/ui/spinner";
import { UserTile } from "@/components/user-tile";
import { useAccount } from "@/features/account/session/login-watcher";
import { type OwnThing, type ThingAccess, useThingAccess } from "../queries";
import { AddPersonForm } from "./add-person-form";
import { describeOthers } from "./describe-others";
import { PersonLine, PersonRow } from "./person-row";

type PeopleListProps = {
    thing: OwnThing;
    /** Only while the thing has an open link. A removed person can still use it. */
    turnOffLink?: () => Promise<unknown>;
};

/** Who can open one thing of the user, and a way to add somebody. */
export function PeopleList({ thing, turnOffLink }: PeopleListProps) {
    const access = useThingAccess(thing);

    return (
        <div className="flex flex-col gap-4">
            <AddPersonForm thing={thing} />

            {access.isPending && (
                <LoadingIndicator>Loading the people…</LoadingIndicator>
            )}

            {access.isLoadingError && (
                <LoadingProblem
                    title="We could not load the people"
                    message={access.error.message}
                    loading={access.isFetching}
                    onTryAgain={() => access.refetch()}
                />
            )}

            {access.data && (
                <>
                    <ul aria-label="People with access">
                        <OwnerLine />
                        {access.data.people.map((person) => (
                            <PersonRow
                                key={person.id}
                                thing={thing}
                                access={person}
                                turnOffLink={turnOffLink}
                            />
                        ))}
                    </ul>
                    <ThroughCollections through={access.data.through} />
                </>
            )}
        </div>
    );
}

function OwnerLine() {
    const { name, username, photoUrl } = useAccount();

    return (
        <PersonLine
            tile={<UserTile name={name} photoUrl={photoUrl} />}
            name={`${name} (you)`}
            details={username ? `@${username}` : ""}
        >
            <span className="px-3 text-muted-foreground">Owner</span>
        </PersonLine>
    );
}

/** More people can come in through these, so the owner has to know them. */
function ThroughCollections({ through }: Pick<ThingAccess, "through">) {
    if (through.length === 0) {
        return null;
    }

    return (
        <div className="rounded-lg bg-muted px-4 py-3">
            <p className="font-medium">
                Also open for others through a collection
            </p>
            <ul>
                {through.map(({ id, name, people, hasLink }) => (
                    <li key={id} className="text-sm text-muted-foreground">
                        <Link
                            href={`/collections/${id}`}
                            className="inline-block min-h-8 content-center text-link underline underline-offset-4 wrap-anywhere focus-visible:outline-2 focus-visible:outline-ring"
                        >
                            {name}
                        </Link>
                        : {describeOthers(people, hasLink)}
                    </li>
                ))}
            </ul>
        </div>
    );
}
