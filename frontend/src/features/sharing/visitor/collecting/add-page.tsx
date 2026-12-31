import { useState } from "react";
import { EyeOffIcon } from "lucide-react";
import { itemIcons, toItemKind } from "@/components/item-kinds";
import { MainHeading } from "@/components/main-heading";
import { MoreDetails } from "@/components/more-details";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import { loginAddress } from "@/features/account/next-page";
import { countOf } from "@/lib/count-of";
import { fileSize } from "@/lib/file-size";
import { withoutScheme } from "@/lib/short-address";
import { type CollectingPage, type SentThing, useSending } from "./queries";
import { SendBox } from "./send-box";

type AddPageProps = { visitKey: string; page: CollectingPage };

/** For people with a link that only collects. They put things in, and see only their own ones. */
export function AddPage({ visitKey, page }: AddPageProps) {
    const { name, description, owner, needsLogin, isLoggedIn, left, mine } =
        page;
    const whoDecides = owner?.name ?? "The owner";

    return (
        <article className="flex w-full max-w-2xl flex-col gap-8">
            <header className="flex flex-col gap-3">
                <MainHeading
                    takesFocus
                    className="text-3xl wrap-anywhere sm:text-4xl"
                >
                    Add to <span dir="auto">{name}</span>
                </MainHeading>

                {description && (
                    <p
                        dir="auto"
                        className="max-w-prose text-lg wrap-anywhere whitespace-pre-line"
                    >
                        {description}
                    </p>
                )}

                <p className="flex max-w-prose items-start gap-2 text-pretty text-muted-foreground">
                    <EyeOffIcon
                        aria-hidden="true"
                        className="mt-1 size-4 shrink-0"
                    />
                    <span>
                        Only {owner ? owner.name : "the owner"} sees what you
                        add. {whoDecides} decides what goes into the collection.
                    </span>
                </p>
            </header>

            {needsLogin && !isLoggedIn ? (
                <LoginFirst />
            ) : left === 0 ? (
                <Alert variant="info">
                    You added as many things as possible for now. Thank you!
                    Take one back if you want to add another one.
                </Alert>
            ) : (
                <SendBox visitKey={visitKey} page={page} />
            )}

            {mine.length > 0 && <MyThings visitKey={visitKey} mine={mine} />}

            {page.things.length > 0 && (
                <MoreDetails
                    title={`Already in this collection: ${countOf(page.things.length, "thing")}`}
                >
                    <ul className="flex flex-col gap-1.5">
                        {page.things.map(({ kind, name }, index) => {
                            const Icon = itemIcons[toItemKind(kind)];

                            return (
                                // A name can be there two times, and the list never changes its order here.
                                <li
                                    key={index}
                                    className="flex items-start gap-2.5"
                                >
                                    <Icon
                                        aria-hidden="true"
                                        className="mt-1 size-4 shrink-0 text-muted-foreground"
                                    />
                                    <span dir="auto" className="wrap-anywhere">
                                        {name ?? `Empty ${toItemKind(kind)}`}
                                    </span>
                                </li>
                            );
                        })}
                    </ul>
                </MoreDetails>
            )}

            <footer className="border-t pt-6 text-sm text-pretty text-muted-foreground">
                What you add belongs to the owner of this collection. Never send
                a password or something private.
            </footer>
        </article>
    );
}

function LoginFirst() {
    return (
        <section className="flex flex-col items-start gap-4">
            <p className="max-w-prose text-pretty">
                The owner wants to know who adds something, so you need an
                account. You come back to this page after the login.
            </p>
            <div className="flex flex-wrap gap-3">
                <ButtonLink href={loginAddress(window.location.pathname)}>
                    Log in
                </ButtonLink>
                <ButtonLink href="/signup" variant="outline">
                    Create an account
                </ButtonLink>
            </div>
        </section>
    );
}

type MyThingsProps = { visitKey: string; mine: SentThing[] };

function MyThings({ visitKey, mine }: MyThingsProps) {
    const { takeBack } = useSending(visitKey);
    const [problem, setProblem] = useState<string>();

    return (
        <section aria-labelledby="my-things">
            <h2 id="my-things" className="text-lg font-semibold">
                What you added
            </h2>
            {problem && <Alert variant="error">{problem}</Alert>}

            <ul className="mt-1">
                {mine.map((thing) => {
                    const kind = toItemKind(thing.kind);
                    const Icon = itemIcons[kind];
                    const name = nameOfSent(thing);

                    return (
                        <li
                            key={thing.id}
                            className="flex min-h-14 items-center gap-3 border-b py-2 last:border-b-0"
                        >
                            <Icon
                                aria-hidden="true"
                                className="size-5 shrink-0 text-muted-foreground"
                            />
                            <div className="min-w-0 flex-1 leading-snug">
                                <p dir="auto" className="truncate font-medium">
                                    {name}
                                </p>
                                <p className="text-sm text-muted-foreground">
                                    {thing.isKept
                                        ? "In the collection now"
                                        : "Waits for the owner"}
                                    {thing.file &&
                                        `, ${fileSize(thing.file.sizeBytes)}`}
                                </p>
                            </div>
                            {!thing.isKept && (
                                <Button
                                    variant="ghost"
                                    size="sm"
                                    aria-label={`Take back: ${name}`}
                                    loading={
                                        takeBack.isPending &&
                                        takeBack.variables === thing.id
                                    }
                                    onClick={() => {
                                        setProblem(undefined);
                                        takeBack.mutate(thing.id, {
                                            onError: ({ message }) =>
                                                setProblem(message),
                                        });
                                    }}
                                >
                                    Take back
                                </Button>
                            )}
                        </li>
                    );
                })}
            </ul>
        </section>
    );
}

const nameOfSent = ({ title, file, url, text }: SentThing) =>
    title ??
    file?.name ??
    (url ? withoutScheme(url) : (text?.split("\n")[0] ?? "Your note"));
