import { SiteHeader } from "@/components/site-header";
import { Toaster } from "@/components/ui/toast";
import { ButtonExamples } from "./button-examples";
import { DialogExamples, MenuExamples } from "./dialog-examples";
import { FieldExamples } from "./field-examples";
import {
    ColorExamples,
    LogoExamples,
    TileExamples,
    TypeExamples,
} from "./foundation-examples";
import {
    LoadingExamples,
    MessageExamples,
    PageMessageExamples,
    ToastExamples,
} from "./message-examples";
import { Section, ThemePair } from "./section";

export function DesignReference() {
    return (
        <>
            <SiteHeader />

            <main className="mx-auto flex w-full max-w-6xl flex-col px-5 pt-8 pb-24 sm:px-8">
                <h1 className="font-display text-3xl font-bold tracking-tight">
                    Design reference
                </h1>
                <p className="mt-3 max-w-xl text-lg text-pretty text-muted-foreground">
                    All shared parts in every state. Use them as they are, and
                    change them here first when a design changes.
                </p>

                <Section
                    title="Logo"
                    description='The Logo component picks the right colors for the theme. On a Cobalt or Ink block, use the tone "cloud".'
                >
                    <ThemePair>
                        <LogoExamples />
                    </ThemePair>
                </Section>

                <Section
                    title="Color"
                    description="Use the class name, never a color code."
                >
                    <ThemePair>
                        <ColorExamples />
                    </ThemePair>
                </Section>

                <Section
                    title="Tiles and blocks"
                    description="Large flat areas for the home page and the account pages. The app itself stays calm. Point at a tile to see it move."
                >
                    <ThemePair>
                        <TileExamples />
                    </ThemePair>
                </Section>

                <Section
                    title="Type"
                    description="Bricolage Grotesque for headings, Figtree for everything else."
                >
                    <TypeExamples />
                </Section>

                <Section
                    title="Button"
                    description="Use one main button for each screen. Point at a button, or move to it with Tab, to see its other states."
                >
                    <ThemePair>
                        <ButtonExamples />
                    </ThemePair>
                </Section>

                <Section
                    title="Text input, checkbox and field"
                    description="A field connects the label, help text and error to the input for screen readers."
                >
                    <ThemePair>
                        <FieldExamples />
                    </ThemePair>
                </Section>

                <Section
                    title="Message in the page"
                    description="Stays until the reason for it is gone. Say what happened and what to do next."
                >
                    <ThemePair>
                        <MessageExamples />
                    </ThemePair>
                </Section>

                <Section
                    title="Message in place of a page"
                    description="When there is no page to show. One drawing, a few large words, and what the user can do now."
                >
                    <ThemePair>
                        <PageMessageExamples />
                    </ThemePair>
                </Section>

                <Section
                    title="Loading and progress"
                    description="Say what is happening. When the wait is longer and we know how much is done, show the percentage."
                >
                    <ThemePair>
                        <LoadingExamples />
                    </ThemePair>
                </Section>

                <Section
                    title="Menu"
                    description="A list of actions that opens from a button. The arrow keys move in it. A switch keeps it open."
                >
                    <MenuExamples />
                </Section>

                <Section
                    title="Dialog"
                    description="Opens in the theme of the page. Press Escape to close it."
                >
                    <DialogExamples />
                </Section>

                <Section
                    title="Toast"
                    description="A short message that goes away after 6 seconds. It waits while the pointer is on it."
                >
                    <ToastExamples />
                </Section>
            </main>

            <Toaster />
        </>
    );
}
