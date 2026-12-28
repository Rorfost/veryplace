import { act } from "@testing-library/react";
import { vi } from "vitest";

/**
 * The test browser has no layout, so it does not know what is on the screen. Call the returned
 * function to scroll to an element.
 */
export function installVisibleArea() {
    const observers = new Set<{
        targets: Set<Element>;
        tell: (target: Element) => void;
    }>();

    vi.stubGlobal(
        "IntersectionObserver",
        class {
            private readonly entry;

            constructor(callback: IntersectionObserverCallback) {
                this.entry = {
                    targets: new Set<Element>(),
                    tell: (target: Element) =>
                        callback(
                            [
                                { target, isIntersecting: true },
                            ] as IntersectionObserverEntry[],
                            this as unknown as IntersectionObserver,
                        ),
                };
                observers.add(this.entry);
            }

            observe(target: Element) {
                this.entry.targets.add(target);
            }

            disconnect() {
                observers.delete(this.entry);
            }
        },
    );

    return function scrollTo(target: Element) {
        act(() => {
            for (const { targets, tell } of [...observers]) {
                if (targets.has(target)) {
                    tell(target);
                }
            }
        });
    };
}
