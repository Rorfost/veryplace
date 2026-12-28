import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import type { Group } from "@/features/notes/groups/group-kinds";
import type { Task } from "@/features/tasks/queries";
import { TasksScreen } from "@/features/tasks/tasks-screen";
import { asha } from "./asha";

type Request = {
    method: string;
    path: string;
    query: URLSearchParams;
    body?: Partial<Task> & { done?: boolean };
};

/** A small backend for tasks and tags. */
export const backend = {
    tasks: new Map<string, Task>(),
    trash: new Map<string, Task>(),
    tags: [] as Group[],
    requests: [] as Request[],
    /** Every change fails, such as during a problem on our side. */
    isBroken: false,
};

export const taskOf = (
    id: string,
    title: string,
    details: Partial<Task> = {},
): Task => ({
    id,
    title,
    description: null,
    tagIds: [],
    priority: "NONE",
    due: null,
    reminder: null,
    doneAt: null,
    createdAt: "2027-01-01T10:00:00Z",
    ...details,
});

/** Two open tasks and one done task are there. Call it at the top of a test file. */
export function installTasksApp() {
    beforeEach(() => {
        setTasks(
            taskOf("t1", "Buy milk", { tagIds: ["home"] }),
            taskOf("t2", "Call the bank"),
            taskOf("t3", "Book a hotel", { doneAt: "2027-01-02T10:00:00Z" }),
        );
        backend.trash = new Map();
        backend.tags = [{ id: "home", name: "Home" }];
        backend.requests = [];
        backend.isBroken = false;
        document.cookie = "XSRF-TOKEN=token; path=/";

        vi.stubGlobal("scrollTo", vi.fn());
        vi.stubGlobal(
            "fetch",
            vi.fn(async (address: string, options: RequestInit) => {
                const url = new URL(address, "http://localhost");
                const request = {
                    method: options.method ?? "GET",
                    path: url.pathname.replace("/api/v1", ""),
                    query: url.searchParams,
                    body: options.body
                        ? JSON.parse(String(options.body))
                        : undefined,
                };
                backend.requests.push(request);

                return answer(request);
            }),
        );
    });
}

export function setTasks(...tasks: Task[]) {
    backend.tasks = new Map(tasks.map((task) => [task.id, task]));
}

function answer(request: Request) {
    const { method, path, body } = request;
    const [, , id, action] = path.split("/");

    if (path === "/tags") {
        return Response.json({ items: backend.tags });
    }

    if (backend.isBroken && method !== "GET") {
        return problem(500, "INTERNAL_ERROR");
    }

    if (path === "/tasks") {
        return method === "GET" ? findTasks(request) : addTask(body!);
    }

    if (action === "restore") {
        backend.tasks.set(id, backend.trash.get(id)!);

        return Response.json(backend.tasks.get(id));
    }

    const task = backend.tasks.get(id);

    if (!task) {
        return problem(404, "TASK_NOT_FOUND");
    }

    if (method === "DELETE") {
        backend.tasks.delete(id);
        backend.trash.set(id, task);

        return new Response(null, { status: 204 });
    }

    if (method === "PATCH") {
        const { done, ...values } = body!;
        const doneAt = done ? "2027-01-03T10:00:00Z" : null;

        backend.tasks.set(id, {
            ...task,
            ...values,
            ...(done !== undefined && { doneAt }),
        });
    }

    return Response.json(backend.tasks.get(id));
}

function findTasks({ query }: Request) {
    const isDone = query.get("view") === "DONE";
    const tag = query.get("tagId");

    const items = [...backend.tasks.values()]
        .filter(({ doneAt }) => (doneAt !== null) === isDone)
        .filter(({ tagIds }) => !tag || tagIds.includes(tag));

    return Response.json({ items, nextCursor: null });
}

function addTask(body: Partial<Task>) {
    const task = taskOf(`new-${backend.tasks.size}`, body.title!, body);
    backend.tasks.set(task.id, task);

    return Response.json(task, { status: 201 });
}

const problem = (status: number, code: string) =>
    Response.json({ code, detail: `Problem: ${code}` }, { status });

/** Opens the page as Asha. */
export function openTasks(address: string) {
    window.history.replaceState(null, "", address);

    render(
        <LoginWatcher account={asha}>
            <TasksScreen />
            <Toaster />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

/** A task in the list. */
export const taskRow = (name: string | RegExp) =>
    screen.findByRole("link", { name });

/** The circle in front of a task. An open task has two: one in the list, and one next to its title. */
export const checkboxOf = (title: string) =>
    screen.findByRole("checkbox", { name: `Done: ${title}` });

export const changesOf = (taskId: string) =>
    backend.requests
        .filter(({ method }) => method === "PATCH")
        .filter(({ path }) => path === `/tasks/${taskId}`)
        .map(({ body }) => body);
