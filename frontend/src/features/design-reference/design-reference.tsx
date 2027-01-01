import { PageHeading } from "@/components/page-heading";
import { ButtonExamples } from "./button-examples";
import { ColorExamples } from "./color-examples";
import { DialogExamples, MenuExamples } from "./dialog-examples";
import { FieldAreaExamples } from "./field-area-examples";
import { FieldExamples } from "./field-examples";
import { IconExamples } from "./icon-examples";
import {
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
import { MotionExamples, SizeExamples } from "./size-examples";

export function DesignReference() {
    return (
        <>
            <PageHeading>Design</PageHeading>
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
                description="Click a color to copy it. In our own code, use the class name and never a color code."
            >
                <ColorExamples />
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
                description="Familjen Grotesk for headings, Atkinson Hyperlegible Next for everything else. Click a line to copy its classes."
            >
                <TypeExamples />
            </Section>

            <Section
                title="Icons"
                description="The icons that we use most, from Lucide. Click one to copy it for React."
            >
                <IconExamples />
            </Section>

            <Section
                title="Corners and heights"
                description="A click copies the class name."
            >
                <SizeExamples />
            </Section>

            <Section
                title="Motion"
                description="Short, and only when it explains something. Who asks the device for less motion gets none."
            >
                <MotionExamples />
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
        </>
    );
}
