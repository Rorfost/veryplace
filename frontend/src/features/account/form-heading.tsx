import { MainHeading } from "@/components/main-heading";

type FormHeadingProps = {
    title: string;
    /** For a heading that takes the place of a form. Screen readers then learn what is here now. */
    takesFocus?: boolean;
    children: React.ReactNode;
};

/** The heading above a form of an account, with a short text below it. */
export function FormHeading({ title, takesFocus, children }: FormHeadingProps) {
    return (
        <div className="mb-7">
            <MainHeading
                takesFocus={takesFocus}
                className="text-3xl tracking-tight"
            >
                {title}
            </MainHeading>
            <p className="mt-2 text-pretty text-muted-foreground">{children}</p>
        </div>
    );
}
