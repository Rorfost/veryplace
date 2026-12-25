import { cn } from "cn";
import { CheckCircle } from "../check-circle";
import type { SampleTask } from "../sample-data";
import { Row } from "./view-parts";

type TaskRowProps = { task: SampleTask; onToggle: (title: string) => void };

export function TaskRow({ task, onToggle }: TaskRowProps) {
    const { title, when, isDone = false, isUrgent } = task;

    return (
        <li>
            <button
                type="button"
                aria-pressed={isDone}
                onClick={() => onToggle(title)}
                className="block w-full cursor-pointer rounded-sm text-left focus-visible:outline-2 focus-visible:outline-ring"
            >
                <Row detail={when} isUrgent={isUrgent && !isDone}>
                    <CheckCircle
                        isChecked={isDone}
                        className={cn(
                            "size-5 border-2",
                            isDone
                                ? "border-primary bg-primary text-primary-foreground"
                                : "border-input",
                        )}
                    />
                    <span
                        className={cn(
                            "truncate",
                            isDone && "text-muted-foreground line-through",
                        )}
                    >
                        {title}
                    </span>
                </Row>
            </button>
        </li>
    );
}
