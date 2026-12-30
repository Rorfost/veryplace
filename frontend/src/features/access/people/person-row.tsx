import { MailIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { showProblem } from "@/components/show-problem";
import { toast } from "@/components/ui/toast";
import { UserTile } from "@/components/user-tile";
import { usePeople } from "../mutations";
import type { OwnThing, PersonWithAccess } from "../queries";
import { RightMenu } from "./right-menu";

type PersonRowProps = { thing: OwnThing; access: PersonWithAccess };

/** One person in the list of the owner. A click changes the right at once. */
export function PersonRow({
    thing,
    access: { id: personId, person, email, right, cameWithLink },
}: PersonRowProps) {
    const { change, remove, bringBack } = usePeople(thing);
    const name = person?.name ?? email ?? "";

    function removePerson() {
        remove.mutate(personId, {
            onSuccess: () =>
                toast.add({
                    type: "success",
                    title: `${name} cannot open this anymore`,
                    actionProps: {
                        children: "Undo",
                        onClick: () =>
                            bringBack.mutateAsync(personId).catch(showProblem),
                    },
                }),
            onError: showProblem,
        });
    }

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
