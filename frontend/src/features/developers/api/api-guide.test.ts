import { expect, test } from "vitest";
import { operations, schemas } from "./contract";
import { exampleOf, fieldsOf } from "./describe-schema";
import { findOperations } from "./find-operations";
import { toCurl } from "./to-curl";

const operation = (id: string) =>
    operations.find((candidate) => candidate.id === id)!;

const found = (search: string) =>
    findOperations(operations, search).map(({ id }) => id);

test("the search finds words, and an address with a real ID in it", () => {
    expect(found("short link create")).toContain("createLink");
    expect(found("GET /api/v1/notes/0190c6e2-5b7a-7c11")).toEqual(["showNote"]);
    expect(found("https://veryplace.example/api/v1/csrf-token")).toHaveLength(
        1,
    );
    expect(found("no such thing at all")).toEqual([]);
});

test("explains the fields of a request in words", () => {
    const [announcement] = fieldsOf(schemas.AnnouncementResponse, schemas);

    expect(announcement.type).toBe("object, or null");
    expect(announcement.fields).toEqual(
        expect.arrayContaining([
            expect.objectContaining({ name: "kind", type: "INFO | WARNING" }),
            expect.objectContaining({
                name: "shownUntil",
                type: "date and time, or null",
            }),
        ]),
    );
});

test("every operation has an example for curl", () => {
    for (const one of operations) {
        expect(toCurl(one, schemas)).toContain(one.path);

        if (one.body?.type === "application/json" && one.body.schema) {
            expect(exampleOf(one.body.schema, schemas)).toBeDefined();
        }
    }

    expect(toCurl(operation("createLink"), schemas)).toMatch(
        /^curl -X POST \\\n {2}-b cookies.txt/,
    );
});
