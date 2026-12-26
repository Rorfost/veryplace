"use client";

import { useState } from "react";
import { BackLink } from "@/components/back-link";
import { PageHeading } from "@/components/page-heading";
import { Button } from "@/components/ui/button";
import { ReadyLink } from "../owner/ready-link";
import { CreateSecretForm } from "./create-secret-form";

/** Makes a link that opens one time, and then shows it in the same place. */
export function NewSecretScreen() {
    const [link, setLink] = useState<string | null>(null);
    const [madeOne, setMadeOne] = useState(false);

    return (
        <>
            <BackLink href="/secrets">Secrets</BackLink>
            <PageHeading>New secret</PageHeading>

            <div className="mt-6 max-w-3xl rounded-xl border bg-card p-5 sm:p-6">
                {link ? (
                    <ReadyLink
                        title="Your secret link is ready"
                        url={link}
                        text={
                            <>
                                <strong className="font-semibold text-foreground">
                                    Copy it now, because nobody can show it to
                                    you again.
                                </strong>{" "}
                                The end of the link is the only key to your
                                secret. The link opens one time, and then the
                                secret is deleted. So do not open it yourself.
                            </>
                        }
                    >
                        <Button variant="outline" onClick={() => setLink(null)}>
                            Create another
                        </Button>
                    </ReadyLink>
                ) : (
                    <CreateSecretForm
                        // The button "Create another" is gone, so the focus needs a new place.
                        autoFocus={madeOne}
                        onCreated={(created) => {
                            setLink(created);
                            setMadeOne(true);
                        }}
                    />
                )}
            </div>
        </>
    );
}
