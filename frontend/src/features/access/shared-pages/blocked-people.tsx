import { MoreDetails } from "@/components/more-details";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { UserTile } from "@/components/user-tile";
import { useThingsOfOthers } from "../mutations";
import { PersonLine } from "../people/person-row";
import { useBlockedPeople } from "../queries";

/** Only for somebody who blocked a person. Everybody else never sees it. */
export function BlockedPeople() {
    const blocked = useBlockedPeople();
    const { unblock } = useThingsOfOthers();

    if (!blocked.data?.length) {
        return null;
    }

    return (
        <div className="mt-8">
            <MoreDetails title={`Blocked people (${blocked.data.length})`}>
                <p className="max-w-prose text-pretty text-muted-foreground">
                    You see nothing that these people share with you, and they
                    do not know about it.
                </p>
                <ul className="mt-2 max-w-xl">
                    {blocked.data.map(({ id, person }) => (
                        <PersonLine
                            key={id}
                            tile={
                                <UserTile
                                    name={person.name}
                                    photoUrl={person.photoUrl}
                                />
                            }
                            name={person.name}
                            details={
                                person.username ? `@${person.username}` : ""
                            }
                        >
                            <Button
                                variant="outline"
                                size="sm"
                                aria-label={`Unblock ${person.name}`}
                                loading={
                                    unblock.isPending &&
                                    unblock.variables === id
                                }
                                onClick={() =>
                                    unblock.mutate(id, { onError: showProblem })
                                }
                            >
                                Unblock
                            </Button>
                        </PersonLine>
                    ))}
                </ul>
            </MoreDetails>
        </div>
    );
}
