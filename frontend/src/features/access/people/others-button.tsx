import { useState } from "react";
import { UsersIcon } from "lucide-react";
import { LoadingProblem } from "@/components/loading-problem";
import { Button } from "@/components/ui/button";
import {
    Dialog,
    DialogContent,
    DialogDescription,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { LoadingIndicator } from "@/components/ui/spinner";
import { UserTile } from "@/components/user-tile";
import { type OwnThing, useOthers } from "../queries";
import { PersonLine } from "./person-row";
import { nameOfRight } from "./right-menu";

/** For somebody who can edit a thing of another person: who else works on it. */
export function OthersButton({ thing }: { thing: OwnThing }) {
    const [isOpen, setIsOpen] = useState(false);

    return (
        <>
            <Button
                variant="ghost"
                size="sm"
                onClick={() => setIsOpen(true)}
                className="-ml-3 text-muted-foreground"
            >
                <UsersIcon aria-hidden="true" />
                Who is here
            </Button>

            <Dialog open={isOpen} onOpenChange={setIsOpen}>
                <DialogContent className="max-w-lg">
                    <DialogHeader>
                        <DialogTitle>Who is here</DialogTitle>
                        <DialogDescription>
                            Only the owner can add or remove people.
                        </DialogDescription>
                    </DialogHeader>
                    <Others thing={thing} />
                </DialogContent>
            </Dialog>
        </>
    );
}

function Others({ thing }: { thing: OwnThing }) {
    const others = useOthers(thing);

    if (others.isPending) {
        return <LoadingIndicator>Loading the people…</LoadingIndicator>;
    }

    if (others.isError) {
        return (
            <LoadingProblem
                title="We could not load the people"
                message={others.error.message}
                loading={others.isFetching}
                onTryAgain={() => others.refetch()}
            />
        );
    }

    const { owner, people } = others.data;
    const lines = [
        { person: owner, isMe: false, role: "Owner" },
        ...people.map(({ person, isMe, right }) => ({
            person,
            isMe,
            role: nameOfRight(right),
        })),
    ];

    return (
        <ul className="-my-1 max-h-96 overflow-y-auto overscroll-contain">
            {lines.map(({ person, isMe, role }, index) => (
                <PersonLine
                    // Not everybody has a username, and two people can have the same name.
                    key={index}
                    tile={
                        <UserTile
                            name={person.name}
                            photoUrl={person.photoUrl}
                        />
                    }
                    name={isMe ? `${person.name} (you)` : person.name}
                    details={person.username ? `@${person.username}` : ""}
                >
                    <span className="text-muted-foreground">{role}</span>
                </PersonLine>
            ))}
        </ul>
    );
}
