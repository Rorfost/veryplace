import { useState } from "react";
import { MailIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { showProblem } from "@/components/show-problem";
import { toast } from "@/components/ui/toast";
import { UserTile } from "@/components/user-tile";
import { countOf } from "@/lib/count-of";
import { useCollection } from "@/features/collections/queries";
import { usePeople } from "../mutations";
import type { OwnThing, PersonWithAccess } from "../queries";
import { RemovePersonDialog } from "./remove-person-dialog";
import { RightMenu } from "./right-menu";

type PersonRowProps = {
    thing: OwnThing;
    access: PersonWithAccess;
    turnOffLink?: () => Promise<unknown>;
};

/** One person in the list of the owner. A click changes the right at once. */
export function PersonRow({
    thing,
    access: { id: personId, person, email, right, cameWithLink },
    turnOffLink,
}: PersonRowProps) {
    const { change, remove, bringBack } = usePeople(thing);
    const [isAsking, setIsAsking] = useState(false);
    const name = person?.name ?? email ?? "";

    const collection = useCollection(
        thing.kind === "COLLECTION" ? thing.itemId : undefined,
    );
    const added =
        collection.data?.things.filter(
            ({ addedBy }) =>
                person !== null &&
                addedBy?.person?.name === person.name &&
                addedBy.person.username === person.username,
        ).length ?? 0;

    async function removePerson({ deletesAdded = false, closesLink = false }) {
        try {
            await remove.mutateAsync({ personId, deletesAdded });

            if (closesLink) {
                await turnOffLink?.();
            }
        } catch (error) {
            showProblem(error as Error);
            return;
        }

        toast.add({
            type: "success",
            title: `${name} is removed`,
            description: deletesAdded
                ? `${countOf(added, "thing")} went to your trash.`
                : undefined,
            // The rest of the answer has its own way back: the trash and the link.
            actionProps:
                deletesAdded || closesLink
                    ? undefined
                    : {
                          children: "Undo",
                          onClick: () =>
                              bringBack
                                  .mutateAsync(personId)
                                  .catch(showProblem),
                      },
        });
    }

    // An invitation that nobody used needs no question.
    const needsAnswer =
        person !== null && (added > 0 || turnOffLink !== undefined);

    return (
        <PersonLine
            tile={
                person ? (
                    <UserTile name={person.name} photoUrl={person.photoUrl} />
                ) : (
                    <IconBox icon={MailIcon} tone="quiet" />
                )
            }
            name={name}
            details={
                person
                    ? [
                          person.username && `@${person.username}`,
                          cameWithLink && "came with the link",
                      ]
                          .filter(Boolean)
                          .join(", ")
                    : "Invited"
            }
        >
            <RightMenu
                kind={thing.kind}
                right={right === "EDIT" ? "EDIT" : "VIEW"}
                label={name}
                isLoading={change.isPending || remove.isPending}
                onChoose={(right) =>
                    change.mutate({ personId, right }, { onError: showProblem })
                }
                onRemove={() =>
                    needsAnswer ? setIsAsking(true) : void removePerson({})
                }
            />
            <RemovePersonDialog
                name={name}
                added={added}
                hasLink={turnOffLink !== undefined}
                isOpen={isAsking}
                onOpenChange={setIsAsking}
                onRemove={removePerson}
            />
        </PersonLine>
    );
}

type PersonLineProps = {
    tile: React.ReactNode;
    name: string;
    details: string;
    /** On the right. */
    children: React.ReactNode;
};

/** The look of one line, also for the owner. */
export function PersonLine({ tile, name, details, children }: PersonLineProps) {
    return (
        <li className="flex min-h-14 items-center gap-3 py-1.5">
            {tile}
            <div className="min-w-0 flex-1 leading-snug">
                <p dir="auto" className="truncate font-medium">
                    {name}
                </p>
                {details && (
                    <p className="truncate text-sm text-muted-foreground">
                        {details}
                    </p>
                )}
            </div>
            {children}
        </li>
    );
}
