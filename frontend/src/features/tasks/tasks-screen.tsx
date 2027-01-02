"use client";

import { cn } from "cn";
import { FreshVisit } from "@/components/fresh-visit";
import { PageHeading } from "@/components/page-heading";
import { BackLink } from "@/components/back-link";
import { useCollectionInAddress } from "@/features/collections/back-to-collection";
import { useScrollPlace } from "@/lib/use-scroll-place";
import { GivenList } from "@/features/work/given-screen";
import { canAddTo, NewTask } from "./list/new-task";
import { TaskFilters } from "./list/task-filters";
import { TaskLists } from "./list/task-lists";
import { TaskList } from "./list/task-list";
import { TaskPane } from "./open-task/task-pane";
import { GIVEN, usePlace, useTaskFilter } from "./tasks-address";

/**
 * The list and the open task. On a large screen, the task opens on the right. On a phone, it takes
 * the place of the list.
 */
export function TasksScreen() {
    const filter = useTaskFilter();
    const place = usePlace();
    // "/tasks/given" is not a task, but the list of what the user does in collections.
    const isGiven = place === GIVEN;
    const openId = isGiven ? undefined : place;
    const collection = useCollectionInAddress();
    const isListOpen = openId === undefined;

    useScrollPlace(isListOpen, openId);

    return (
        <div
            className={cn(
                "-mx-(--page-x) -mt-6 -mb-(--page-bottom) flex flex-1 flex-col md:-mt-10",
                !isListOpen &&
                    "lg:grid lg:grid-cols-[minmax(0,1fr)_24rem] xl:grid-cols-[minmax(0,1fr)_29rem]",
            )}
        >
            <section
                aria-label="Your tasks"
                className={cn(
                    // It scrolls by itself, so it does not move when a task opens.
                    "px-(--page-x) pt-6 pb-(--page-bottom) md:pt-10 lg:h-dvh lg:overflow-y-auto lg:overscroll-contain",
                    !isListOpen && "max-lg:hidden lg:px-8",
                )}
            >
                <div className="@container max-w-5xl">
                    {collection && (
                        <BackLink href={collection.href}>
                            {collection.name}
                        </BackLink>
                    )}
                    <PageHeading>Tasks</PageHeading>

                    <TaskLists isGiven={isGiven} />

                    {isGiven ? (
                        <GivenList />
                    ) : (
                        <>
                            {canAddTo(filter.view) && (
                                <NewTask filter={filter} />
                            )}
                            <TaskFilters filter={filter} />
                            <TaskList filter={filter} openId={openId} />
                        </>
                    )}
                </div>
            </section>

            {openId && (
                <section
                    aria-label="Task"
                    className="flex min-w-0 flex-1 flex-col bg-card lg:h-dvh lg:overflow-y-auto lg:overscroll-contain lg:border-l"
                >
                    {/* On a phone, the list with the heading of the page is not there. */}
                    <h1 className="sr-only lg:hidden">Task</h1>

                    <FreshVisit>
                        <TaskPane key={openId} taskId={openId} />
                    </FreshVisit>
                </section>
            )}
        </div>
    );
}
