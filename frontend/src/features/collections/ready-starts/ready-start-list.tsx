import {
    BookOpenTextIcon,
    BriefcaseIcon,
    CalendarDaysIcon,
    ChevronRightIcon,
    ClipboardListIcon,
    GiftIcon,
    GraduationCapIcon,
    type LucideIcon,
    PlaneIcon,
    UsersRoundIcon,
} from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { LoadingProblem } from "@/components/loading-problem";
import { LoadingIndicator } from "@/components/ui/spinner";
import { type ReadyStart, useReadyStarts } from "./use-ready-starts";

const icons: Record<ReadyStart["id"], LucideIcon> = {
    MY_WORK: BriefcaseIcon,
    GUIDE: BookOpenTextIcon,
    COURSE: GraduationCapIcon,
    GROUP_PROJECT: UsersRoundIcon,
    EVENT: CalendarDaysIcon,
    TRIP: PlaneIcon,
    SIGN_UP_LIST: ClipboardListIcon,
    WISH_LIST: GiftIcon,
};

/** The examples to choose from. A click only shows what is in one of them. */
export function ReadyStartList({
    onChoose,
}: {
    onChoose: (start: ReadyStart) => void;
}) {
    const starts = useReadyStarts();

    if (starts.isPending) {
        return <LoadingIndicator>Loading the examples…</LoadingIndicator>;
    }

    if (starts.isLoadingError) {
        return (
            <LoadingProblem
                title="We could not load the examples"
                message={starts.error.message}
                loading={starts.isFetching}
                onTryAgain={() => starts.refetch()}
            />
        );
    }

    return (
        <ul aria-label="Examples" className="-mx-3 flex flex-col">
            {starts.data?.map((start) => (
                <li key={start.id}>
                    <button
                        type="button"
                        onClick={() => onChoose(start)}
                        className="flex w-full cursor-pointer items-center gap-4 rounded-lg px-3 py-2.5 text-left transition-colors duration-150 hover:bg-muted focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring motion-reduce:transition-none"
                    >
                        <IconBox icon={icons[start.id]} />
                        <span className="min-w-0 flex-1">
                            <span className="block font-semibold">
                                {start.name}
                            </span>
                            <span className="block text-sm text-pretty text-muted-foreground">
                                {start.description}
                            </span>
                        </span>
                        <ChevronRightIcon
                            aria-hidden="true"
                            className="size-5 shrink-0 text-muted-foreground"
                        />
                    </button>
                </li>
            ))}
        </ul>
    );
}
