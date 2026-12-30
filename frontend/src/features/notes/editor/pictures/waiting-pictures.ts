import { Extension } from "@tiptap/react";
import { Plugin, PluginKey } from "@tiptap/pm/state";
import { Decoration, DecorationSet, type EditorView } from "@tiptap/pm/view";

type Change = { add: string; at: number } | { remove: string };

const key = new PluginKey<DecorationSet>("waitingPictures");

/**
 * Shows where a picture will be while it is on its way. This is not a part of the text, so an
 * unfinished picture is never saved.
 */
export const WaitingPictures = Extension.create({
    name: "waitingPictures",

    addProseMirrorPlugins: () => [
        new Plugin<DecorationSet>({
            key,
            state: {
                init: () => DecorationSet.empty,
                apply(transaction, old) {
                    const places = old.map(
                        transaction.mapping,
                        transaction.doc,
                    );
                    const change: Change | undefined = transaction.getMeta(key);

                    if (!change) {
                        return places;
                    }

                    if ("remove" in change) {
                        return places.remove(findById(places, change.remove));
                    }

                    return places.add(transaction.doc, [
                        Decoration.widget(change.at, showWaiting, {
                            id: change.add,
                        }),
                    ]);
                },
            },
            props: {
                decorations: (state) => key.getState(state),
            },
        }),
    ],
});

export function startWaiting(view: EditorView, id: string, at: number) {
    change(view, { add: id, at });
}

/** Returns where the picture belongs now. Empty when the user deleted the text around it. */
export function stopWaiting(view: EditorView, id: string) {
    const place = findById(key.getState(view.state)!, id).at(0)?.from;
    change(view, { remove: id });

    return place;
}

function change(view: EditorView, change: Change) {
    view.dispatch(view.state.tr.setMeta(key, change));
}

const findById = (places: DecorationSet, id: string) =>
    places.find(undefined, undefined, (spec) => spec.id === id);

function showWaiting() {
    const box = document.createElement("div");
    box.className = "waiting-picture";
    box.setAttribute("role", "status");
    box.textContent = "Adding the picture…";

    return box;
}
