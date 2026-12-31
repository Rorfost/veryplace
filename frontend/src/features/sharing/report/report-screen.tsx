"use client";

import { FlagIcon } from "lucide-react";
import { MainHeading } from "@/components/main-heading";
import { Message } from "@/components/message";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import { Form } from "@/components/ui/form";
import { describeOutcome } from "./outcomes";
import { ReportFields } from "./report-fields";
import { useReport } from "./use-report";

/**
 * The page to report any link. Most short links open the website at once, so there is no page of
 * ours that could have a button for it.
 */
export function ReportScreen() {
    const { form, submit, isSending, outcome, startAgain, ...what } =
        useReport();

    if (outcome) {
        return (
            <Message
                icon={FlagIcon}
                {...describeOutcome(outcome, what.name)}
                takesFocus
            >
                <ButtonLink href="/" size="lg">
                    Go to the home page
                </ButtonLink>
                <Button variant="outline" size="lg" onClick={startAgain}>
                    Report another link
                </Button>
            </Message>
        );
    }

    return (
        <div className="flex w-full max-w-160 flex-col gap-10 pt-6 lg:pt-10">
            <div className="flex flex-col gap-4">
                <MainHeading className="text-5xl">Report a link</MainHeading>
                <p className="max-w-prose text-lg text-pretty text-muted-foreground">
                    Did you open a link or a profile on VeryPlace that is spam
                    or harmful? Tell us, and we will look at it. You need no
                    account.
                </p>
            </div>

            <Form form={form} onSubmit={submit} className="gap-7">
                <ReportFields {...what} />

                <Button
                    type="submit"
                    size="lg"
                    loading={isSending}
                    className="sm:self-start"
                >
                    Send report
                </Button>
            </Form>
        </div>
    );
}
