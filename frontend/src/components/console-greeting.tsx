"use client";

import { useEffect } from "react";

const GREETING = `Hello, developer!
VeryPlace has a developer mode with an API guide and an X-ray of the app.
Here is a hint: /developers`;

/** For people who open the console of the browser. They are the ones who like developer mode. */
export function ConsoleGreeting() {
    useEffect(() => {
        console.info(GREETING);
    }, []);

    return null;
}
