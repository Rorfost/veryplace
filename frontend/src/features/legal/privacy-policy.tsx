import { ContactEmail } from "./contact-email";
import { Facts, LegalPage, Points } from "./legal-page";
import { operator } from "./operator";

/**
 * Only true sentences belong here. When you change what we save, how long we keep it or which
 * company works for us, change this page in the same task. The times are also in "What We Keep, and
 * How Long" in docs/ARCHITECTURE.md.
 */
export function PrivacyPolicy() {
    return (
        <LegalPage
            title="Privacy policy"
            changedOn="1 January 2027"
            summary={[
                "We save only what VeryPlace needs to work. No advertising, no tracking, and we never sell your data.",
                "What you save is private until you share it yourself. People you share with see your name, username and photo.",
                "Your secrets are locked in your browser, so we cannot read them. Your notes, tasks and files are not locked in this way, but we open them only in the few special cases below.",
                "You can download all your data or delete your account at any time, in the settings.",
                "30 days after you delete your account, your data is gone.",
            ]}
            parts={[
                { id: "who", title: "Who we are", content: <Who /> },
                { id: "what", title: "What we save", content: <What /> },
                {
                    id: "shared",
                    title: "When you share or open a link",
                    content: <Shared />,
                },
                {
                    id: "who-sees",
                    title: "Who can see your things",
                    content: <WhoSees />,
                },
                {
                    id: "companies",
                    title: "Companies that work for us",
                    content: <Companies />,
                },
                {
                    id: "how-long",
                    title: "How long we keep it",
                    content: <HowLong />,
                },
                {
                    id: "browser",
                    title: "Cookies and your browser",
                    content: <Browser />,
                },
                { id: "why", title: "Why we may do this", content: <Why /> },
                { id: "rights", title: "What you can do", content: <Rights /> },
                {
                    id: "safety",
                    title: "How we protect it",
                    content: <Safety />,
                },
                { id: "changes", title: "Changes", content: <Changes /> },
            ]}
        />
    );
}

function Who() {
    return (
        <>
            <p>
                VeryPlace is run by {operator.name} in {operator.country}. This
                person decides what happens with your data.
            </p>
            <p>
                Questions about your data? Write to <ContactEmail />. We answer
                within 30 days.
            </p>
            <p>
                VeryPlace is for people who are at least 18 years old. If you
                know that somebody younger has an account, please tell us, and
                we delete it.
            </p>
        </>
    );
}

function What() {
    return (
        <>
            <p>With an account, we save:</p>
            <Points>
                <li>
                    <strong>Your account:</strong> name, email, username, a
                    profile photo if you add one, and settings such as the theme
                    and the time zone. We never save your password, only a code
                    of it that nobody can turn back.
                </li>
                <li>
                    <strong>From Google,</strong> only if you log in with it:
                    your name, your email and the ID that Google has for you.
                    Your Google photo only when you choose it.
                </li>
                <li>
                    <strong>What you put in:</strong> notes, tasks, bookmarks,
                    files, links, texts, tags and collections.
                </li>
                <li>
                    <strong>The security of your account:</strong> logins and
                    changes, with the time, the browser and the system, such as
                    Chrome on Windows. No network address and no place. You see
                    this list in the settings.
                </li>
                <li>
                    <strong>The last day on which you used VeryPlace.</strong>{" "}
                    Only this one date. It tells us how many people come back,
                    and how many use VeryPlace on one day.
                </li>
                <li>
                    <strong>How much you upload and download,</strong> because
                    our space and traffic have limits.
                </li>
                <li>
                    <strong>Messages that you send to us:</strong> your words,
                    your account, the page you were on, the browser and system,
                    the size of the window, and a picture if you add one.
                </li>
            </Points>
            <p>
                When you save a bookmark, our server opens the page once to read
                its title. The website sees our server, not you.
            </p>
            <p>
                When you choose a new password, we check if it is known from a
                data leak. For this, we send the first 5 characters of a code of
                your password to Have I Been Pwned. Nobody can find out your
                password from them.
            </p>
            <p>
                To stop attacks, we count tries for each network address. We
                save the address only as a code, for at most about one day.
            </p>
        </>
    );
}

function Shared() {
    return (
        <>
            <p>
                <strong>When somebody opens VeryPlace,</strong> we count one
                visit of this day, also without an account. We save only totals:
                which part was opened first, such as the home page or a shared
                link, the kind of device, and if the person came from a search,
                a social network, another website or directly. We save no
                address, no time and nothing that says who it was. So we cannot
                see if somebody came before.
            </p>
            <p>
                <strong>When somebody opens a shared link,</strong> we count it.
                We save the time in steps of 15 minutes, the website the person
                came from, such as instagram.com, and the kind of device: phone,
                tablet or computer. We save no name, no network address, no
                country and no cookie. The owner of the link sees these numbers
                for each day.
            </p>
            <p>
                <strong>When a shared collection has steps,</strong> only you
                see what you tick off. With an account, we save it. Without one,
                only your browser remembers it.
            </p>
            <p>
                <strong>When you share something without an account,</strong> we
                save the link or the text, and no name. Your browser keeps a
                list of what you shared, with a key for each thing. With this
                key, you can delete it.
            </p>
            <p>
                <strong>When you share something with a person,</strong> we save
                who it is, what this person may do, and when the person opened
                it for the first time. If you type an email, we send one
                invitation to it with your name. When nobody opens it, we delete
                the email after 30 days. We never tell you if the email has an
                account.
            </p>
            <p>
                <strong>People who can open it can save a copy.</strong> The
                copy is theirs, so it stays when you delete yours or stop
                sharing. You can turn off the button for this, but nobody can
                stop a person from copying a text by hand. We tell you how many
                people saved a copy, and not who.
            </p>
            <p>
                <strong>When you put a collection on Discover,</strong>{" "}
                everybody can find it, together with your name, username and
                photo. You can take it off at any time.
            </p>
            <p>
                <strong>When you follow a person,</strong> we save it. This
                person sees your name, username and photo, and everybody sees
                how many people follow. When you say thank you for a collection,
                we save it only to count you one time. Nobody sees that it was
                you.
            </p>
            <p>
                <strong>When you write a comment,</strong> the owner of the
                collection and the people in its list see it with your name.
                Visitors with a link do not.
            </p>
            <p>
                <strong>When several people change one collection,</strong> we
                save who added, changed or took out what, and who wrote the last
                text of a note. This is a list of actions and never has the old
                text, except for the old versions of a note.
            </p>
            <p>
                <strong>When you report something,</strong> we save the link or
                the thing, your reason, your words and the time. We do not save
                who you are. Your email is optional. We use it only to answer
                you, and delete it after our decision.
            </p>
        </>
    );
}

function WhoSees() {
    return (
        <>
            <Points>
                <li>
                    <strong>Other people</strong> see only what you share. Your
                    username is public: it is a part of a link when you give the
                    link a name. A shared collection shows your name only when
                    you switch it on.
                </li>
                <li>
                    <strong>Your public profile</strong> is off until you turn
                    it on. Then everybody can see your name, your username, your
                    photo if you show it, how many people follow you, and the
                    text, links and things that you put there. Your email is
                    only there when you add it yourself. We ask search engines
                    not to list the page.
                </li>
                <li>
                    <strong>People you share with,</strong> and people who share
                    with you, see your name, username and photo. The owner of a
                    collection also sees what you added, changed or took out,
                    and people who can edit see each other. When you delete your
                    account, your name goes, and what you added stays with the
                    owner.
                </li>
                <li>
                    <strong>We</strong> see your account, how much you use and
                    what people reported, so we can help you and stop misuse.
                    When your profile is public, we also see its photo and text,
                    like everybody else. Our admin pages never show your notes,
                    tasks, bookmarks, files or their names, also not when
                    somebody reports them.
                </li>
                <li>
                    <strong>Secrets</strong> are locked in your browser before
                    they reach us. The key is only in the link. We cannot read a
                    secret, and we cannot bring it back.
                </li>
                <li>
                    <strong>Everything else is not locked in this way.</strong>{" "}
                    The search needs to read your notes, for example. We do not
                    look through your notes, tasks, bookmarks or files. A person
                    from our team opens one only when it is really necessary:
                    when you ask us for help, when we must repair a serious
                    problem or stop serious harm, or when the law makes us do
                    it. Then we open only what we need for this. Do not keep
                    passwords in a note.
                </li>
                <li>
                    <strong>Authorities</strong> get data only when the law
                    makes us give it.
                </li>
            </Points>
            <p>We never sell your data, and we show no advertising.</p>
        </>
    );
}

function Companies() {
    return (
        <>
            <p>
                VeryPlace does not have its own computers. These companies store
                or carry data for us, and may use it only for this:
            </p>
            <Facts
                rows={[
                    [
                        "Vercel",
                        "Runs the website. Every page and request goes through it, together with your network address.",
                    ],
                    [
                        "Render",
                        "Runs our server. It keeps technical logs for a few days. They have IDs and errors, but not your words.",
                    ],
                    [
                        "Aiven",
                        "Stores our database, with everything but files.",
                    ],
                    ["ImageKit", "Stores files and pictures."],
                    [
                        "Google (Gmail)",
                        "Sends our emails, such as a reminder with the name of your task.",
                    ],
                    [
                        "Google (login)",
                        "Only if you log in with Google. Google then knows that you use VeryPlace.",
                    ],
                    [
                        "Have I Been Pwned",
                        "Gets 5 characters of a code of a new password, and nothing about you.",
                    ],
                    [
                        "GitHub",
                        "Keeps copies of our database for an emergency. They are locked, and GitHub cannot read them.",
                    ],
                ]}
            />
            <p>
                Their computers are in different countries, such as Singapore
                and the United States. So your data can leave your country.
            </p>
        </>
    );
}

function HowLong() {
    return (
        <>
            <Facts
                rows={[
                    [
                        "Your things",
                        "Until you delete them. Notes, tasks, bookmarks and files then stay in the trash for 30 days, or until you empty it. Links and texts go at once.",
                    ],
                    [
                        "Your account",
                        "Until you delete it. You have 30 days to come back. After that, everything in it is gone.",
                    ],
                    [
                        "Old versions of a note",
                        "30 days. You can delete them at any time.",
                    ],
                    [
                        "Who changed what in a collection",
                        "90 days. The name of who added a thing stays as long as the thing.",
                    ],
                    [
                        "The email of an invited person",
                        "30 days, when nobody opens the invitation.",
                    ],
                    ["A sign-up without a confirmed email", "7 days."],
                    [
                        "A secret",
                        "Until it was opened, or at most 30 days. The name that you gave it goes 30 days later.",
                    ],
                    [
                        "Shared without an account",
                        "It works for 30 days. We delete it 30 days later.",
                    ],
                    [
                        "Comments, follows and thanks",
                        "Until you take them back, or until your account or the collection is gone.",
                    ],
                    ["Security history", "90 days."],
                    [
                        "Numbers about opened links",
                        "One year. The total stays as long as the link.",
                    ],
                    ["Messages to us", "One year. Pictures 90 days."],
                    [
                        "Reports and our decisions",
                        "One year after the last report.",
                    ],
                    ["What our admin did with an account", "One year."],
                    ["Emails that we sent you", "About 5 weeks."],
                    ["Copies for an emergency", "30 days."],
                ]}
            />
            <p>
                After your account is gone, a few records stay without your name
                and email: reports, what our admin did, and how much data was
                used. We also keep codes of files that we blocked, so the same
                file cannot come back.
            </p>
            <p>
                When we block an account, we keep it until its owner asks us to
                delete it.
            </p>
        </>
    );
}

function Browser() {
    return (
        <>
            <p>
                We use two cookies. One keeps you logged in, and one protects
                your forms against other websites. VeryPlace does not work
                without them, so we do not ask you about them.
            </p>
            <p>
                Your browser also remembers your theme, a text that is not saved
                yet, what you shared without an account, what you ticked off in
                a shared collection, what you wanted to save before you had an
                account, and which message of our team you closed. This stays on
                your device. A text that is not saved goes away when you log
                out.
            </p>
            <p>
                An open tab also remembers that we counted its visit, so we do
                not count it again. This is only the word “yes”, and it goes
                away when you close the tab.
            </p>
            <p>
                There is no tracking, and our pages load nothing from other
                websites.
            </p>
        </>
    );
}

function Why() {
    return (
        <Points>
            <li>
                <strong>To give you VeryPlace,</strong> as we agreed in the
                terms: your account and everything that you put in.
            </li>
            <li>
                <strong>To keep it safe and working,</strong> which is in our
                interest and yours: the security history, limits, reports, the
                history of our admin, copies for an emergency, and simple
                numbers.
            </li>
            <li>
                <strong>Because the law asks for it,</strong> for example when
                we must answer an authority.
            </li>
            <li>
                <strong>Because you chose it:</strong> logging in with Google, a
                photo, or an email with a report. You can change your mind at
                any time.
            </li>
        </Points>
    );
}

function Rights() {
    return (
        <>
            <Points>
                <li>
                    <strong>Get a copy:</strong> “Download my data” in the
                    settings gives you everything as one ZIP file.
                </li>
                <li>
                    <strong>Correct it:</strong> you can change your name,
                    email, username and everything that you saved.
                </li>
                <li>
                    <strong>Delete it:</strong> one thing, or your whole account
                    in the settings.
                </li>
                <li>
                    <strong>Ask, or say no:</strong> write to <ContactEmail />{" "}
                    if you want to know what we have about you, or if you do not
                    want us to use it in some way.
                </li>
            </Points>
            <p>
                If you are not satisfied with how we handle your data or your
                request, please contact us first at <ContactEmail />. You also
                have the right to lodge a complaint with your local data
                protection authority, where applicable.
            </p>
        </>
    );
}

function Safety() {
    return (
        <>
            <p>
                All connections are encrypted. Passwords are saved only as a
                code. Files have no public address, and every login shows up in
                your security history. Our code is public, so everybody can
                check it.
            </p>
            <p>
                No system is perfectly safe. If somebody gets your data, we tell
                you and the authorities as the law asks.
            </p>
        </>
    );
}

function Changes() {
    return (
        <p>
            When we change this page, we change the date at the top. If the
            change is important for you, we tell you by email before it counts.
        </p>
    );
}
