import type { LucideIcon } from "lucide-react";
import { Leaf, Shelf } from "@/components/leaf";
import { MainHeading } from "@/components/main-heading";
import { PublicHeader } from "@/components/public-header";

type MessageProps = {
    /** On the leaf above the words. Without an icon, the leaf stays low. */
    icon?: LucideIcon;
    /** For something that does not work. The leaf then lies on its side. */
    isBroken?: boolean;
    title: string;
    text: string;
    /** When it takes the place of something that the user just used. */
    takesFocus?: boolean;
    /** The buttons. Say what the user can do now. */
    children: React.ReactNode;
};

/** In place of a page that we cannot show. */
export function Message({
    icon: Icon,
    isBroken = false,
    title,
    text,
    takesFocus,
    children,
}: MessageProps) {
    return (
        <div className="my-auto flex w-full max-w-160 flex-col items-start gap-6">
            <Shelf className="mb-2 w-full">
                <Leaf position={isBroken ? "fallen" : Icon ? "up" : "low"}>
                    {Icon && <Icon />}
                </Leaf>
            </Shelf>

            <MainHeading takesFocus={takesFocus} className="text-5xl">
                {title}
            </MainHeading>

            <p className="max-w-prose text-lg wrap-anywhere text-pretty text-muted-foreground">
                {text}
            </p>

            <div className="flex w-full flex-wrap gap-3">{children}</div>
        </div>
    );
}

/** The whole page around a Message, for places without the menu of the app. */
export function MessagePage({ children }: { children: React.ReactNode }) {
    return (
        <div className="flex flex-1 flex-col">
            <PublicHeader />

            <main className="flex flex-1 flex-col items-center px-5 pt-6 pb-16 sm:px-8 lg:px-12">
                {children}
            </main>
        </div>
    );
}
