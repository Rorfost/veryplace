declare global {
    interface Window {
        /** The form that the user sent before our code was loaded. */
        earlyForm?: HTMLFormElement;
    }
}

/**
 * Runs in the <head>. On a slow connection, the user can send a form before our code is loaded. Then
 * the browser would send it by itself and open the page again, and everything in it would be lost.
 *
 * A form that React knows already stops the browser itself, so it never comes to this place.
 */
export const holdEarlySubmitScript = `
addEventListener("submit", (event) => {
    if (!event.defaultPrevented) {
        event.preventDefault();
        window.earlyForm = event.target;
    }
});
`;

/** For a form that is ready now. Sends it when the user did that before. */
export function sendEarlySubmit(form: HTMLFormElement | null) {
    if (form && window.earlyForm === form) {
        delete window.earlyForm;
        form.requestSubmit();
    }
}
