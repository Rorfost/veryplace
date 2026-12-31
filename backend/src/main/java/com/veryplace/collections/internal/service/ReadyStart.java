package com.veryplace.collections.internal.service;

import static com.veryplace.collections.NewThing.Format.SIMPLE;

import com.veryplace.collections.NewThing;
import com.veryplace.collections.internal.persistence.Taking;
import java.util.List;
import lombok.Getter;

/**
 * Collections that are ready to start with. The words are only a first help, and the user can change or delete everything.
 * In a note, "# " starts a heading, "- " a list and "[ ] " a box to tick.
 */
@Getter
public enum ReadyStart {
    TRIP(
            "Trip",
            "Tickets, places and plans for one trip.",
            new Part(null, note("The most important things", """
                            # When and where
                            - From:
                            - To:
                            - Who is coming:

                            # Good to know there
                            - Emergency number:
                            - Money and plugs:
                            """), note("Day by day", """
                            # Day 1
                            - Morning:
                            - Afternoon:
                            - Evening:

                            # Day 2
                            - Morning:
                            - Afternoon:
                            - Evening:
                            """)),
            new Part(
                    "Before we go",
                    task("Book the tickets"),
                    task("Book a place to stay"),
                    task("Check passports and visas"),
                    note("Packing list", """
                            [ ] Passport or ID card
                            [ ] Tickets
                            [ ] Medicine
                            [ ] Chargers
                            [ ] Clothes for the weather there
                            """))),
    COURSE(
            "Course",
            "Lessons, homework and exams of one course.",
            new Part(null, note("About the course", """
                            - Teacher:
                            - Days and times:
                            - Room or link:
                            - Date of the exam:
                            """)),
            new Part("Lessons", note("Lesson 1", """
                            # What it was about
                            -\s

                            # New words and ideas
                            -\s

                            # Questions for the next time
                            [ ] My first question
                            """)),
            new Part(
                    "Exam",
                    note("What can come in the exam", """
                            [ ] Topic 1
                            [ ] Topic 2
                            [ ] Topic 3
                            """),
                    task("Make a plan for the last two weeks"),
                    task("Solve an old exam"))),
    GROUP_PROJECT(
            "Group project",
            "One place for everybody who works on it.",
            new Part(null, note("What we want to do", """
                            # The goal in one sentence
                            Write it here, so everybody means the same.

                            # Until when
                            - First version:
                            - Final version:

                            # Who does what
                            - Name:
                            - Name:
                            """), note("Notes of our meetings", """
                            # First meeting
                            - Who was there:
                            - What we decided:

                            Until the next time:
                            [ ] Who does what
                            """)),
            new Part(
                    "First steps",
                    task("Invite everybody to this collection"),
                    task("Agree on the goal"),
                    task("Share the work"),
                    task("Choose a day for the next meeting"))),
    RECIPES(
            "Recipes",
            "What we cook, and what we need for it.",
            new Part("This week", note("Meals for this week", """
                            - Monday:
                            - Tuesday:
                            - Wednesday:
                            - Thursday:
                            - Friday:
                            - Saturday:
                            - Sunday:
                            """), note("Shopping list", """
                            [ ] Vegetables
                            [ ] Fruit
                            [ ] Bread
                            """)),
            new Part("Recipes", note("My first recipe", """
                            For 4 people, 30 minutes

                            # What you need
                            [ ] First ingredient
                            [ ] Second ingredient

                            # How to make it
                            - First step
                            - Second step
                            """), task("Ask the family for their best recipe"))),
    EVENT(
            "Event",
            "A birthday, a party or a day with friends.",
            new Part(null, note("The plan", """
                            # When and where
                            - Date and time:
                            - Place:

                            # Program
                            - Start:
                            - Food:
                            - End:

                            # Money
                            - What we can spend:
                            """), note("Guests", """
                            Tick everybody who said yes.
                            [ ] First guest
                            [ ] Second guest
                            """)),
            new Part(
                    "To do",
                    task("Choose the day and the place"),
                    task("Invite everybody"),
                    task("Take care of food and drinks"),
                    task("Say thank you to everybody who helped"))),
    MOVING_HOME(
            "New home",
            "Everything for the move, from the first box to the last lamp.",
            new Part(
                    "Before the move",
                    task("End the old contract"),
                    task("Find help or a moving company"),
                    note("Who needs my new address", """
                            [ ] Bank
                            [ ] Work or school
                            [ ] Doctor and insurance
                            [ ] Phone and internet
                            [ ] Family and friends
                            """)),
            new Part("On the day", note("Boxes", """
                            Give each box a number, and write here what is in it.
                            - 1:
                            - 2:
                            - 3:
                            """), task("Take photos of the meters in both homes")),
            new Part("In the new home", task("Register the new address"), note("What we still need", """
                            [ ] Lamps
                            [ ] Curtains
                            """))),
    SIGN_UP_LIST(
            Taking.OPEN,
            "Sign-up list",
            "Who brings what, and who helps when. Everybody takes something with one tap.",
            new Part(null, note("About the day", """
                            - Date and time:
                            - Place:
                            - How many people come:
                            """)),
            new Part(
                    "Bring something",
                    several(3, "A salad"),
                    several(2, "A cake"),
                    task("Drinks"),
                    task("Plates and cups")),
            new Part("Help", several(3, "Get everything ready"), several(3, "Clean up at the end"))),
    WISH_LIST(
            Taking.SECRET,
            "Wish list",
            "For a birthday or a wedding. Your guests see what is taken, and you do not.",
            new Part(
                    null,
                    task("A book that you love"),
                    task("Something for the kitchen"),
                    task("An evening together")));

    /** The name of the new collection. */
    private final String title;

    private final String description;

    private final List<Part> parts;

    /** If people can take the things. */
    private final Taking taking;

    ReadyStart(String title, String description, Part... parts) {
        this(Taking.OFF, title, description, parts);
    }

    ReadyStart(Taking taking, String title, String description, Part... parts) {
        this.taking = taking;
        this.title = title;
        this.description = description;
        this.parts = List.of(parts);
    }

    private static Entry note(String title, String text) {
        return new Entry(NewThing.note(title, text, SIMPLE), 1);
    }

    private static Entry task(String title) {
        return several(1, title);
    }

    /** A task that several people can take. */
    private static Entry several(int places, String title) {
        return new Entry(NewThing.task(title, null), places);
    }

    /** @param title the heading, or {@code null} for the things above the first one */
    public record Part(String title, List<Entry> things) {

        Part(String title, Entry... things) {
            this(title, List.of(things));
        }
    }

    /** @param places how many people can take the thing */
    public record Entry(NewThing thing, int places) {}
}
