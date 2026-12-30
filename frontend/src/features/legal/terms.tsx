import Link from "next/link";
import { textLink } from "@/features/account/form-parts";
import { ContactEmail } from "./contact-email";
import { LegalPage, Points } from "./legal-page";
import { operator } from "./operator";

/** The reasons for a block are the same as in the emails of the backend ("BlockExplanation"). */
export function Terms() {
    return (
        <LegalPage
            title="Terms"
            changedOn="30 December 2026"
            summary={[
                "VeryPlace is free. You must be at least 18 years old.",
                "Your things belong to you.",
                "No spam, no stealing of data, and nothing harmful or illegal.",
                "We do our best, but VeryPlace is a young and free project. Keep your own copy of important things.",
            ]}
            parts={[
                { id: "about", title: "What this is", content: <About /> },
                { id: "account", title: "Your account", content: <Account /> },
                { id: "things", title: "Your things", content: <Things /> },
                {
                    id: "not-allowed",
                    title: "What is not allowed",
                    content: <NotAllowed />,
                },
                {
                    id: "decisions",
                    title: "Reports and our decisions",
                    content: <Decisions />,
                },
                {
                    id: "complaints",
                    title: "Complaints",
                    content: <Complaints />,
                },
                {
                    id: "limits",
                    title: "What you can expect",
                    content: <Limits />,
                },
                { id: "end", title: "When it ends", content: <End /> },
                { id: "law", title: "The law", content: <Law /> },
            ]}
        />
    );
}

function About() {
    return (
        <>
            <p>
                VeryPlace is a place for your notes, tasks, bookmarks, files and
                shared links. It is run by {operator.name} in {operator.country}
                . You can write to <ContactEmail />.
            </p>
            <p>
                These terms count when you make an account, share something
                without one, or open a shared link. The{" "}
                <Link href="/privacy" className={textLink}>
                    privacy policy
                </Link>{" "}
                says what happens with your data.
            </p>
        </>
    );
}

function Account() {
    return (
        <Points>
            <li>You must be at least 18 years old.</li>
            <li>
                Use an email that belongs to you. We need it to help you back
                into your account.
            </li>
            <li>
                Keep your password to yourself, and tell us when somebody else
                used your account.
            </li>
            <li>
                Your username, your photo and your public profile must not
                pretend that you are another person or a company. We can take
                away such a name or photo, and turn off such a profile.
            </li>
        </Points>
    );
}

function Things() {
    return (
        <>
            <p>
                Everything that you save stays yours. You only allow us to store
                it, copy it for safety, and show it to you and to the people you
                share it with. When you allow copies, these people can also keep
                their own copy. We need this so VeryPlace can work, and we use
                it for nothing else.
            </p>
            <p>
                You are responsible for what you save and share. Share only what
                you may share, for example your own photos and texts.
            </p>
            <p>
                What you add to the collection of another person belongs to this
                person, and uses the space of this person. The owner decides who
                can see and change it, and can delete it.
            </p>
        </>
    );
}

function NotAllowed() {
    return (
        <Points>
            <li>
                <strong>Spam:</strong> advertising that nobody asked for, also
                as an invitation.
            </li>
            <li>
                <strong>Stealing data:</strong> pages, links or texts that trick
                people into giving away passwords, money or other data.
            </li>
            <li>
                <strong>Harmful things:</strong> viruses, threats, hate, or
                anything that hurts people. Pictures of the sexual abuse of
                children are always reported to the police.
            </li>
            <li>
                <strong>Illegal things,</strong> and things that belong to
                somebody else.
            </li>
            <li>
                <strong>Attacks on VeryPlace:</strong> going around limits,
                reading the data of others, or making it slow for everybody. Did
                you find a security problem? Tell us, and please do not use it.
            </li>
        </Points>
    );
}

function Decisions() {
    return (
        <>
            <p>
                Everybody can{" "}
                <Link href="/report" className={textLink}>
                    report a link
                </Link>
                . Everybody can also report something that another person shares
                only with them. A person reads the report and decides, not a
                computer. If you leave your email, we tell you what we decided.
            </p>
            <p>
                When something is against these terms, we can turn off the link
                or the file, or end the access of everybody except the owner.
                When it is serious or happens again, we can block the account.
                One thing happens without a person: nobody can upload a file
                again that we blocked before.
            </p>
            <p>
                We always tell the owner by email what we did and why. Is it a
                mistake? Use “Send feedback” in VeryPlace, or write to{" "}
                <ContactEmail />. A person looks at it again. It costs nothing.
                You can also go to a court.
            </p>
        </>
    );
}

/** The law of India asks for a named person and for these times. */
function Complaints() {
    return (
        <>
            <p>
                {operator.name} takes care of complaints about VeryPlace, and
                about things that somebody shared here. The law of India calls
                this person the “Grievance Officer”. Write to <ContactEmail />,
                and say what happened and which link it is about.
            </p>
            <Points>
                <li>
                    Within 24 hours, we tell you that we got your complaint.
                </li>
                <li>Within 7 days, we solve it and tell you what we did.</li>
                <li>
                    Did somebody share an intimate picture of you without your
                    permission? Say this first. We look at it before everything
                    else.
                </li>
            </Points>
            <p>
                Are you in India and not happy with our answer, or did you get
                none? Then you can ask the{" "}
                <a href="https://gac.gov.in" className={textLink}>
                    Grievance Appellate Committee
                </a>{" "}
                of the government within 30 days.
            </p>
        </>
    );
}

function Limits() {
    return (
        <>
            <p>
                VeryPlace is free, and it has limits, for example for the size
                of a file and for how much you upload in one day. The app tells
                you when you reach one. We can change them.
            </p>
            <p>
                We want VeryPlace to work all the time, but we cannot promise
                it. It can be slow, stop for a while, or have mistakes. Keep
                your own copy of everything that you cannot lose. “Download my
                data” in the settings makes this easy.
            </p>
            <p>
                Nobody can bring back a secret that was opened, or things that
                you deleted for good.
            </p>
            <p>
                We are responsible for damage that we cause on purpose or by
                being very careless, and wherever the law does not let us say
                no. For everything else, we are not responsible, as far as the
                law allows it.
            </p>
        </>
    );
}

function End() {
    return (
        <>
            <p>
                You can delete your account at any time, without a reason. For
                30 days you can change your mind.
            </p>
            <p>
                If we ever close VeryPlace, we tell you by email at least 30
                days before, so you have the time to download your data.
            </p>
            <p>
                When we change these terms, we change the date at the top. If
                the change is important for you, we tell you by email before it
                counts. If you do not agree, you can delete your account.
            </p>
        </>
    );
}

function Law() {
    return (
        <>
            <p>
                The law of {operator.country} counts for these terms. If the law
                of the country where you live protects you better, you keep this
                protection.
            </p>
            <p>
                The code of VeryPlace is open. Its own license, the AGPL-3.0,
                counts for the code.
            </p>
        </>
    );
}
