import { PageHeading } from "@/components/page-heading";
import { PageSection } from "@/components/page-section";
import { BrowserButton } from "./browser-button";

/** How to save from any website and any app. */
export function Explanation() {
    return (
        <>
            <PageHeading>Save from anywhere</PageHeading>

            <div className="@container mt-8 flex flex-col gap-10 md:gap-12">
                <PageSection
                    title="On a computer"
                    help="A button in your browser. It works on every website, and you install nothing."
                >
                    <BrowserButton />
                </PageSection>

                <PageSection
                    title="On an Android phone"
                    help="VeryPlace appears in the Share menu of all your apps."
                >
                    <Steps
                        steps={[
                            "Open VeryPlace in Chrome.",
                            "Open the menu of Chrome (the three dots) and choose “Add to Home screen”, then “Install”.",
                            "In any app, choose “Share” and then “VeryPlace”.",
                        ]}
                    />
                </PageSection>

                <PageSection
                    title="On an iPhone or iPad"
                    help="Apple does not let websites into the Share menu. This is the shortest way."
                >
                    <Steps
                        steps={[
                            "Copy the link in the other app.",
                            "Open VeryPlace.",
                            "Paste it into the box on the first page.",
                        ]}
                    />
                </PageSection>
            </div>
        </>
    );
}

function Steps({ steps }: { steps: string[] }) {
    return (
        <ol className="flex max-w-prose list-decimal flex-col gap-2 pl-5 marker:text-muted-foreground">
            {steps.map((step) => (
                <li key={step} className="pl-1.5 text-pretty">
                    {step}
                </li>
            ))}
        </ol>
    );
}
