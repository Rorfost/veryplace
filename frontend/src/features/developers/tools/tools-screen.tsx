import { PageHeading } from "@/components/page-heading";
import { PageSection } from "@/components/page-section";
import { ContrastTool } from "./contrast-tool";
import { IdTool } from "./id-tool";
import { TextToolBox } from "./text-tool-box";
import { TimeTool } from "./time-tool";

/** Small helpers that every developer looks for sometimes. */
export function ToolsScreen() {
    return (
        <>
            <PageHeading>Tools</PageHeading>
            <p className="mt-2 mb-6 max-w-prose text-lg text-pretty text-muted-foreground">
                Small helpers for your own work. Everything happens in this
                browser, and nothing goes to our server.
            </p>

            <div className="flex flex-col gap-8">
                <PageSection
                    title="Text"
                    help="Formats JSON, and changes a text for an address, for Base64 or into a hash."
                >
                    <TextToolBox />
                </PageSection>
                <PageSection
                    title="Contrast"
                    help="Can people read this text on this background? Our own colors have a test for it."
                >
                    <ContrastTool />
                </PageSection>
                <PageSection
                    title="Time"
                    help="Reads seconds, milliseconds, a date, or the time inside an ID of version 7."
                >
                    <TimeTool />
                </PageSection>
                <PageSection
                    title="IDs"
                    help="Version 7, like in our database. They start with the time, so new ones come last in a list."
                >
                    <IdTool />
                </PageSection>
            </div>
        </>
    );
}
