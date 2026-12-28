import { bookmarks, files, sharedLinks } from "../sample-data";
import { ItemRow, Row, View, ViewTitle } from "./view-parts";

export function BookmarksView() {
    return (
        <View>
            <ViewTitle detail={`${bookmarks.length} links`}>
                Bookmarks
            </ViewTitle>

            <ul>
                {bookmarks.map(({ title, site, group }) => (
                    <li key={site}>
                        <Row detail={group}>
                            <span
                                aria-hidden="true"
                                className="grid size-9 shrink-0 place-items-center rounded-md bg-soft font-display font-bold text-soft-foreground uppercase"
                            >
                                {site.charAt(0)}
                            </span>
                            <span className="min-w-0 py-2.5 leading-snug">
                                <span className="block truncate">{title}</span>
                                <span className="block truncate text-sm text-muted-foreground">
                                    {site}
                                </span>
                            </span>
                        </Row>
                    </li>
                ))}
            </ul>
        </View>
    );
}

export function FilesView() {
    return (
        <View>
            <ViewTitle detail={`${files.length} files`}>Files</ViewTitle>

            <ul>
                {files.map((file) => (
                    <ItemRow key={file.title} item={file} />
                ))}
            </ul>
        </View>
    );
}

export function SharedView() {
    return (
        <View>
            <ViewTitle detail={`${sharedLinks.length} links`}>Shared</ViewTitle>

            <ul>
                {sharedLinks.map((link) => (
                    <ItemRow key={link.title} item={link} />
                ))}
            </ul>
        </View>
    );
}
