import { act } from "@testing-library/react";
import { vi } from "vitest";

/** One upload that the page started. The test decides what happens with it. */
type FakeUpload = {
    address: string;
    headers: Record<string, string>;
    file: File;
    wasCancelled: boolean;
    /** "part" is from 0 to 1. */
    send: (part: number) => void;
    answer: (
        status: number,
        body: unknown,
        headers?: Record<string, string>,
    ) => Promise<void>;
    loseConnection: () => Promise<void>;
};

/** Takes the place of XMLHttpRequest. Returns the uploads that the page started. */
export function fakeUploads() {
    const uploads: FakeUpload[] = [];

    class FakeRequest {
        upload: Pick<XMLHttpRequest["upload"], "onprogress"> = {
            onprogress: null,
        };
        onload = () => {};
        onerror = () => {};
        onabort = () => {};
        status = 0;
        responseText = "";

        private address = "";
        private headers: Record<string, string> = {};
        private answerHeaders: Record<string, string> = {};
        private started?: FakeUpload;

        open(method: string, address: string) {
            this.address = `${method} ${address}`;
        }

        setRequestHeader(name: string, value: string) {
            this.headers[name] = value;
        }

        getResponseHeader(name: string) {
            return this.answerHeaders[name] ?? null;
        }

        send(form: FormData) {
            this.started = {
                address: this.address,
                headers: this.headers,
                file: form.get("file") as File,
                wasCancelled: false,

                send: (part) =>
                    act(() =>
                        this.upload.onprogress?.call(
                            {} as XMLHttpRequest,
                            {
                                loaded: part * 1000,
                                total: 1000,
                            } as ProgressEvent,
                        ),
                    ),

                answer: (status, body, headers = {}) =>
                    act(async () => {
                        this.status = status;
                        this.responseText = JSON.stringify(body) ?? "";
                        this.answerHeaders = headers;
                        this.onload();
                    }),

                loseConnection: () => act(async () => this.onerror()),
            };

            uploads.push(this.started);
        }

        abort() {
            this.started!.wasCancelled = true;
            this.onabort();
        }
    }

    vi.stubGlobal("XMLHttpRequest", FakeRequest);
    // The API client asks for this cookie before the first change.
    document.cookie = "XSRF-TOKEN=token; path=/";

    return uploads;
}
