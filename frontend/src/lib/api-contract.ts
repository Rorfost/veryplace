import type { components, paths } from "./api-types";

/*
 * Reads the generated types, so that a call to the API can be checked while you write it. Everything
 * here is only for TypeScript. Nothing of it reaches the browser.
 */

type Method = "get" | "post" | "put" | "patch" | "delete";

/** The browser opens these with a normal link, so they are not for the API client. */
type Page = "/auth/google";

type Json<T> = { content: { "application/json": T } };

/** Every address with this method, without "/api/v1". */
export type ApiPath<M extends Method> = {
    [Address in keyof paths]: paths[Address] extends Record<M, object>
        ? Address extends `/api/v1${infer Path}`
            ? Exclude<Path, Page>
            : never
        : never;
}[keyof paths];

type Operation<
    M extends Method,
    Path extends string,
> = `/api/v1${Path}` extends keyof paths ? paths[`/api/v1${Path}`][M] : never;

/** Every address that takes a file. */
export type UploadPath = {
    [Path in ApiPath<"post">]: Operation<"post", Path> extends {
        requestBody: { content: { "multipart/form-data": unknown } };
    }
        ? Path
        : never;
}[ApiPath<"post">];

/** What the address answers when it works. Many answers are empty. */
export type ApiAnswer<M extends Method, Path extends string> =
    Operation<M, Path> extends { responses: { 200: Json<infer Answer> } }
        ? Answer
        : Operation<M, Path> extends { responses: { 201: Json<infer Answer> } }
          ? Answer
          : Operation<M, Path> extends {
                  responses: { 202: Json<infer Answer> };
              }
            ? Answer
            : void;

/** The last parameters of a change. The body may be left out only when the address has none. */
export type BodyAndOptions<M extends Method, Path extends string, Options> =
    Operation<M, Path> extends { requestBody: Json<infer Body> }
        ? [body: Body, options?: Options & ExtraQuery<M, Path>]
        : [body?: undefined, options?: Options & ExtraQuery<M, Path>];

/** Such as "?collectionId=...". An empty value is left out. */
type ExtraQuery<M extends Method, Path extends string> =
    Operation<M, Path> extends { parameters: { query?: infer Query } }
        ? { query?: { [Name in keyof Query]?: string | undefined } }
        : unknown;

/**
 * The last parameter of a request that reads. Some addresses need a question, such as "?username=raj".
 * In others, such as "?cursor=...", it can be left out.
 */
export type OptionsWithQuery<M extends Method, Path extends string, Options> =
    Operation<M, Path> extends {
        parameters: { query: infer Query extends Record<string, string> };
    }
        ? [options: Options & { query: Query }]
        : Operation<M, Path> extends { parameters: { query?: infer Query } }
          ? // In an address, everything is a text, also a number.
            [options?: Options & { query?: { [Name in keyof Query]: string } }]
          : [options?: Options];

/** The error format of the backend. See "Errors" in docs/CODE_RULES.md. */
export type Problem = components["schemas"]["Problem"];

/** One wrong field. The field is missing when the error is about the whole request. */
export type FieldError = NonNullable<Problem["errors"]>[number];
