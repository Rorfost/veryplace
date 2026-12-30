import { Logo } from "@/components/logo";
import { ThemeToggle } from "@/components/theme-toggle";
import { Toaster } from "@/components/ui/toast";
import { ButtonExamples } from "./button-examples";
import { DialogExamples, MenuExamples } from "./dialog-examples";
import { FieldAreaExamples } from "./field-area-examples";
import { FieldExamples } from "./field-examples";
import {
    ColorExamples,
    LogoExamples,
    LeafExamples,
    TypeExamples,
} from "./foundation-examples";
import {
    BrokenMessageExample,
    LoadingExamples,
    MessageExamples,
    PageMessageExamples,
    ToastExamples,
} from "./message-examples";
import { Section, ThemePair } from "./section";

export function DesignReference() {
    return (
        <>
            <header className="mx-auto flex h-16 w-full max-w-6xl items-center justify-between px-5 sm:px-8">
                <Logo className="h-7 w-auto" />
                <ThemeToggle />
            </header>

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
                    description="Four leaves, one for each kind of thing, held at one point: the very place. The Logo component picks the right colors by itself, in both themes."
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
                    title="Leaves"
                    description="A leaf that stands on a line says how a thing is, without words. Its color has no meaning."
                >
                    <ThemePair>
                        <LeafExamples />
                    </ThemePair>
                </Section>

                <Section
                    title="Large areas"
                    description="Everything inside gets its colors by itself. The open page has the color of the leaf at the front of the logo."
                >
                    <ThemePair>
                        <FieldAreaExamples />
                    </ThemePair>
                </Section>

                <Section
                    title="Type"
                    description="Familjen Grotesk for headings, Atkinson Hyperlegible Next for everything else."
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
                    description="When there is no page to show. A leaf, a few large words, and what the user can do now. When something is broken, the leaf lies on its side."
                >
                    <ThemePair>
                        <PageMessageExamples />
                    </ThemePair>
                    <div className="mt-4">
                        <ThemePair>
                            <BrokenMessageExample />
                        </ThemePair>
                    </div>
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
