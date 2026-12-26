import { Leaf, Shelf } from "@/components/leaf";

type NoItemsYetProps = {
    text: string;
    /** The button that adds the first thing. */
    action?: React.ReactNode;
};

/** In place of an empty list. */
export function NoItemsYet({ text, action }: NoItemsYetProps) {
    return (
        <div className="flex max-w-md flex-col items-start gap-5">
            <div className="w-full">
                <Shelf>
                    <Leaf position="low" />
                </Shelf>
            </div>

            <p className="text-lg text-pretty text-muted-foreground">{text}</p>
            {action}
        </div>
    );
}
