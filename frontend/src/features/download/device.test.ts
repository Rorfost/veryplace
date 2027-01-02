import { expect, test } from "vitest";
import { findDevice } from "./device";

const MAC = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1";

test.each([
    [
        "Chrome on Windows",
        "(Windows NT 10.0) Chrome/148 Safari/537",
        10,
        "computer",
    ],
    ["Chrome on a Mac", `${MAC} Chrome/148 Safari/537`, 0, "computer"],
    ["Safari on a Mac", `${MAC} Version/26 Safari/605`, 0, "mac-safari"],
    [
        "an iPad, which says that it is a Mac",
        `${MAC} Version/26 Safari/605`,
        5,
        "iphone",
    ],
    [
        "Chrome on an iPhone",
        "(iPhone; CPU iPhone OS 26) CriOS/148 Safari/604",
        5,
        "iphone",
    ],
    [
        "Android",
        "(Linux; Android 16) Chrome/148 Mobile Safari/537",
        5,
        "android",
    ],
])("knows %s", (_, userAgent, touchPoints, device) => {
    expect(findDevice(userAgent, touchPoints)).toBe(device);
});
