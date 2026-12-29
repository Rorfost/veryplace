"use client";

import { WrenchIcon } from "lucide-react";
import { Message } from "@/components/message";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { Meter } from "@/components/ui/meter";
import { Progress } from "@/components/ui/progress";
import { LoadingIndicator, Spinner } from "@/components/ui/spinner";
import { toast } from "@/components/ui/toast";
import { Example } from "./section";

export function MessageExamples() {
    return (
        <div className="flex flex-col gap-4">
            <Alert variant="info">
                <AlertTitle>This link ends tomorrow</AlertTitle>
                <AlertDescription>
                    After that, nobody can open the note with it.
                </AlertDescription>
            </Alert>

            <Alert variant="success">
                <AlertTitle>Your email is confirmed</AlertTitle>
                <AlertDescription>You can log in now.</AlertDescription>
            </Alert>

            <Alert variant="warning">
                <AlertTitle>Your storage is almost full</AlertTitle>
                <AlertDescription>
                    Delete files you do not need, or empty the trash.
                </AlertDescription>
            </Alert>

            <Alert variant="error">
                <AlertTitle>The file was not uploaded</AlertTitle>
                <AlertDescription>
                    It is larger than 20 MB. Choose a smaller file.
                </AlertDescription>
            </Alert>

            <Alert variant="error">
                <AlertTitle>Check the two fields marked in red.</AlertTitle>
            </Alert>
        </div>
    );
}

export function PageMessageExamples() {
    return (
        <div className="@container">
            <Message
                title="There is nothing in this place"
                text="The link may be old, or the address has a small mistake."
            >
                <Button size="lg">Go to the start page</Button>
            </Message>
        </div>
    );
}

export function BrokenMessageExample() {
    return (
        <div className="@container">
            <Message
                icon={WrenchIcon}
                isBroken
                title="Something broke on our side"
                text="Your things are safe. Try again in a minute."
            >
                <Button size="lg">Try again</Button>
            </Message>
        </div>
    );
}

export function LoadingExamples() {
    return (
        <>
            <Example title="With words">
                <LoadingIndicator>Loading your notes…</LoadingIndicator>
            </Example>

            <Example title="Ring only, next to other words">
                <div className="flex items-center gap-5 text-link">
                    <Spinner className="size-4" />
                    <Spinner />
                    <Spinner className="size-8" />
                </div>
            </Example>

            <Example title="Progress, when we know how much is done">
                <div className="flex flex-col gap-6">
                    <Progress
                        label="Uploading photo.jpg"
                        value={42}
                        detail="8 MB of 19 MB"
                    />

                    <Progress label="Exporting your notes" value={100} />
                </div>
            </Example>

            <Example title="Progress, when we do not know it yet">
                <Progress label="Preparing your files…" value={null} />
            </Example>

            <Example title="Meter, for something that has a limit">
                <div className="flex flex-col gap-6">
                    <Meter
                        label="Files"
                        used={12}
                        max={40}
                        detail="1.2 GB of 4 GB"
                    />
                    <Meter
                        label="Database"
                        used={85}
                        max={100}
                        detail="850 MB of 1000 MB"
                    />
                </div>
            </Example>
        </>
    );
}

function showUpload() {
    void toast.promise(new Promise((resolve) => setTimeout(resolve, 2500)), {
        loading: { type: "loading", title: "Uploading photo.jpg…" },
        success: { type: "success", title: "photo.jpg uploaded" },
        error: { type: "error", title: "photo.jpg was not uploaded" },
    });
}

export function ToastExamples() {
    return (
        <div className="flex flex-wrap gap-3">
            <Button
                variant="outline"
                onClick={() =>
                    toast.add({ type: "success", title: "Note saved" })
                }
            >
                Success
            </Button>
            <Button
                variant="outline"
                onClick={() =>
                    toast.add({
                        type: "error",
                        title: "The note was not saved",
                        description:
                            "Check your internet connection and try again.",
                    })
                }
            >
                Error
            </Button>
            <Button
                variant="outline"
                onClick={() =>
                    toast.add({
                        type: "warning",
                        title: "This link ends in 1 hour",
                    })
                }
            >
                Warning
            </Button>
            <Button
                variant="outline"
                onClick={() =>
                    toast.add({
                        type: "info",
                        title: "Note moved to trash",
                        description: "You can bring it back for 30 days.",
                        actionProps: {
                            children: "Undo",
                            onClick: () =>
                                toast.add({
                                    type: "success",
                                    title: "Note is back",
                                }),
                        },
                    })
                }
            >
                Info with an action
            </Button>
            <Button variant="outline" onClick={showUpload}>
                Loading, then success
            </Button>
        </div>
    );
}
