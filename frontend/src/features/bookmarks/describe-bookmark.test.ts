import { expect, test } from "vitest";
import { describeBookmark } from "./describe-bookmark";

test.each([
    ["https://www.bbc.com/", "bbc.com", "bbc.com"],
    ["https://www.bbc.com/news?page=2", "bbc.com/news?page=2", "bbc.com"],
    ["http://a.example:8080/goa/", "a.example:8080/goa", "a.example:8080"],
])("names %s without a title", (url, name, site) => {
    expect(describeBookmark({ title: null, url })).toEqual({ name, site });
});

test("uses the title when there is one", () => {
    const url = "https://www.bbc.com/news";

    expect(describeBookmark({ title: "World news", url })).toEqual({
        name: "World news",
        site: "bbc.com",
    });
});
