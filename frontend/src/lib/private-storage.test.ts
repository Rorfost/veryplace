import { beforeEach, expect, test, vi } from "vitest";

let storage: typeof import("./private-storage");

beforeEach(async () => {
    vi.resetModules();
    vi.restoreAllMocks();
    storage = await import("./private-storage");
});

test("keeps a text until somebody removes it", () => {
    const { privateStorage } = storage;
    localStorage.setItem("veryplace-theme", "dark");

    expect(privateStorage.write("note:1", "Trip")).toBe(true);
    expect(privateStorage.read("note:1")).toBe("Trip");
    expect(privateStorage.names()).toEqual(["note:1"]);

    privateStorage.remove("note:1");
    expect(privateStorage.read("note:1")).toBeUndefined();
    expect(privateStorage.names()).toEqual([]);
});

test("a full storage does not lose the text, but says that it is not safe", () => {
    const { privateStorage } = storage;
    privateStorage.write("note:1", "old");
    vi.spyOn(Storage.prototype, "setItem").mockImplementation(() => {
        throw new DOMException("full", "QuotaExceededError");
    });

    expect(privateStorage.write("note:1", "new")).toBe(false);
    expect(privateStorage.read("note:1")).toBe("new");
    expect(privateStorage.names()).toEqual(["note:1"]);
    expect(localStorage).toHaveLength(0);
});

test("after a logout, nothing private stays or comes back", () => {
    const { closePrivateStorage, privateStorage } = storage;
    localStorage.setItem("veryplace-theme", "dark");
    privateStorage.write("note:1", "Trip");

    closePrivateStorage();
    expect(privateStorage.write("note:1", "Trip to Goa")).toBe(false);

    expect(privateStorage.names()).toEqual([]);
    expect(Object.keys(localStorage)).toEqual(["veryplace-theme"]);
});
