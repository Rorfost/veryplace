package com.veryplace.export.internal.service;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** The first file in the export. It explains the others to people who are not programmers. */
final class ExportText {

    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern(
                    "d MMMM yyyy 'at' HH:mm", Locale.ENGLISH)
            .withZone(ZoneOffset.UTC);

    private static final String TEXT = """
            YOUR DATA FROM VERYPLACE

            Made on %s (UTC). All times in these files are in UTC too.


            WHAT IS HERE

            account.json            Your name, email, usernames and settings, and the last day you used VeryPlace
            photo.jpg               Your profile photo
            public-profile.json     Your public profile, with its text, links and things
            security-history.json   What happened with the security of your account in the last 90 days
            collections.json        Your collections, and what is in each one, in your order
            waiting-things.json     What people sent for your collections, and you did not decide yet
            sent-things.json        What you sent for collections of others, and nobody decided yet
            followed-collections.json  The collections of others that you follow
            covers                  Your own pictures on collections
            notes                   Your notes. Each one is a Markdown file, and says in which collections it is
            tasks.json              Your tasks, open and done
            bookmarks.html          Your bookmarks. Every browser can import this file
            files                   Your files, exactly as you uploaded them
            files.json              When you uploaded each file, and its link
            links.json              Your short links
            texts                   The texts that you shared
            texts.json              The link and the rules of each text
            secrets.json            The label and the rules of each secret
            feedback.json           The messages that you sent to us
            feedback                The pictures that you sent with a message

            Something is missing from this list? Then you have nothing of this kind.


            HOW TO OPEN IT

            Every text editor opens .md, .txt and .json files.
            Apps for notes, such as Obsidian, can open the folder "notes".
            To import the bookmarks, look for "Import bookmarks" in the settings of your browser.


            WHAT IS NOT HERE

            Your password. We save only a code of it, and nobody can turn this code back.
            The text of your secrets. Your browser locked it, so we cannot read it.
            Things in your trash. Restore them first, if you want them here.
            Files that we could not read. If there are any, files-not-included.txt has their names.
            """;

    private ExportText() {}

    static String writtenAt(Instant now) {
        return TEXT.formatted(MOMENT.format(now));
    }
}
