package com.veryplace.collections.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.AccessService;
import com.veryplace.access.Right;
import com.veryplace.account.AccountService;
import com.veryplace.account.Person;
import com.veryplace.collections.OpenCollection;
import com.veryplace.collections.OpenCollections;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.collections.internal.persistence.PlaceRepository;
import com.veryplace.collections.internal.persistence.Taking;
import com.veryplace.collections.internal.persistence.Work;
import com.veryplace.collections.internal.persistence.WorkPlace;
import com.veryplace.collections.internal.persistence.WorkRepository;
import com.veryplace.collections.internal.persistence.WorkRules;
import com.veryplace.collections.internal.persistence.WorkState;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharingService;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Who does what in a collection. People take a thing, or the owner and the editors give it to somebody. The things still
 * belong to the owner of the collection.
 *
 * <p>In a secret list, the answers for the owner must never show that something is taken: not in a number, not in an error and
 * not in an email. Only {@link #find} decides what each person sees, so keep it there.
 */
@Service
@RequiredArgsConstructor
public class WorkService {

    private final CollectionRepository collections;
    private final PlaceRepository places;
    private final WorkRepository work;
    private final AllThings things;
    private final OpenCollections doors;
    private final SharingService sharing;
    private final AccessService access;
    private final AccountService accounts;

    @Transactional(readOnly = true)
    public CollectionWork find(OpenCollection me) {
        WorkRules rules = work.findRules(me.id());
        List<PlacedThing> visible = findVisible(me.ownerId(), me.id());
        Map<UUID, WorkPlace> settings =
                work.findPlaces(me.id()).stream().collect(Collectors.toMap(WorkPlace::placeId, Function.identity()));
        Map<UUID, List<Work>> workOf = keepWelcome(me.ownerId(), me.id(), work.findIn(me.id())).stream()
                .collect(Collectors.groupingBy(Work::placeId));
        boolean seesNumbers = seesNumbers(me, rules);
        boolean seesNames = seesNames(me, rules);
        Map<UUID, Person> people = seesNames
                ? accounts.findPeople(workOf.values().stream()
                        .flatMap(List::stream)
                        .map(Work::accountId)
                        .distinct()
                        .toList())
                : Map.of();

        return new CollectionWork(
                rules,
                canTake(me, rules),
                canManage(me),
                me.accountId() == null && rules.taking() != Taking.OFF,
                canManage(me) && !rules.taking().isSecret() ? findCandidates(me) : List.of(),
                visible.stream()
                        .map(placed -> {
                            UUID placeId = placed.place().id();
                            List<Work> workers = workOf.getOrDefault(placeId, List.of());
                            WorkPlace place = settings.getOrDefault(placeId, WorkPlace.simple(placeId));

                            return new CollectionWork.WorkOnThing(
                                    placeId,
                                    place.places(),
                                    untilDayOf(placed, place),
                                    seesNumbers ? workers.size() : null,
                                    isDone(placed) || (seesNames && isAllDone(place, workers)),
                                    toWorkers(me, workers, seesNames, people));
                        })
                        .toList());
    }

    /** Without a login, nobody sees numbers of a secret list. So the owner cannot look with a private window. */
    private static boolean seesNumbers(OpenCollection me, WorkRules rules) {
        return switch (rules.taking()) {
            case OFF, OPEN -> true;
            case SECRET -> !me.isOwner() && me.canTakePart();
            case SECRET_COUNT -> me.isOwner() || me.canTakePart();
        };
    }

    private static boolean seesNames(OpenCollection me, WorkRules rules) {
        return !rules.taking().isSecret() && me.canTakePart();
    }

    private static List<CollectionWork.Worker> toWorkers(
            OpenCollection me, List<Work> workers, boolean seesNames, Map<UUID, Person> people) {
        return workers.stream()
                .filter(worker -> seesNames || worker.accountId().equals(me.accountId()))
                .map(worker -> {
                    boolean isMe = worker.accountId().equals(me.accountId());

                    return new CollectionWork.Worker(
                            worker, isMe ? null : people.get(worker.accountId()), isMe, isMe || canManage(me));
                })
                .toList();
    }

    private List<CollectionWork.Candidate> findCandidates(OpenCollection me) {
        Map<UUID, UUID> personIds = access.findPeopleIn(me.ownerId(), AccessKind.COLLECTION, me.id());
        List<UUID> accountIds = Stream.concat(Stream.of(me.ownerId()), personIds.keySet().stream())
                .toList();
        Map<UUID, Person> people = accounts.findPeople(accountIds);

        return accountIds.stream()
                .filter(people::containsKey)
                .map(accountId -> new CollectionWork.Candidate(
                        personIds.get(accountId), people.get(accountId), accountId.equals(me.accountId())))
                .toList();
    }

    /** From a secret list to any other one, everything that people took is free again. They took it as a secret. */
    @Transactional
    public CollectionWork changeRules(OpenCollection me, WorkRules rules) {
        me.right().mustInclude(Right.OWNER);
        Taking before = work.findRules(me.id()).taking();

        if (before.isSecret() && rules.taking() != before && rules.taking() != Taking.SECRET) {
            work.deleteAllIn(me.id());
        }

        work.saveRules(me.id(), rules);

        return find(me);
    }

    @Transactional
    public CollectionWork changePlace(OpenCollection me, WorkPlace place) {
        me.right().mustInclude(Right.EDIT);
        findPlace(me, place.placeId());
        work.savePlace(me.id(), place);

        return find(me);
    }

    /** I take it. Of two people at the same moment, only one gets the last place. */
    @Transactional
    public CollectionWork take(OpenCollection me, UUID placeId) {
        if (!canTake(me, work.findRules(me.id()))) {
            throw new TakingNotPossibleException();
        }

        findPlace(me, placeId);
        add(me, placeId, me.accountId(), me.linkId(), null, null);

        return find(me);
    }

    /**
     * The owner or an editor gives things to somebody. All of them or none.
     *
     * @param personId the place in the list of people. {@code null} for the owner
     * @param note one sentence, or {@code null}
     */
    @Transactional
    public CollectionWork give(OpenCollection me, List<UUID> placeIds, UUID personId, String note) {
        me.right().mustInclude(Right.EDIT);

        if (work.findRules(me.id()).taking().isSecret()) {
            throw new WorkIsSecretException();
        }

        UUID accountId = personId == null ? me.ownerId() : findPerson(me, personId);
        UUID givenBy = accountId.equals(me.accountId()) ? null : me.accountId();
        // Always in the same order, so two people who give many things never wait for each other forever.
        placeIds.stream().distinct().sorted().forEach(placeId -> {
            findPlace(me, placeId);
            add(me, placeId, accountId, null, givenBy, note);
        });

        return find(me);
    }

    private UUID findPerson(OpenCollection me, UUID personId) {
        return access.findPeopleIn(me.ownerId(), AccessKind.COLLECTION, me.id()).entrySet().stream()
                .filter(person -> person.getValue().equals(personId))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElseThrow(TakingNotPossibleException::new);
    }

    private void add(OpenCollection me, UUID placeId, UUID accountId, UUID linkId, UUID givenBy, String note) {
        work.lock(placeId);
        List<Work> all = work.findIn(me.id()).stream()
                .filter(worker -> worker.placeId().equals(placeId))
                .toList();
        List<Work> counting = keepWelcome(me.ownerId(), me.id(), all);

        // Somebody who lost the access gives the place free for good now. Otherwise it would come back later.
        work.delete(all.stream()
                .filter(worker -> !counting.contains(worker))
                .map(Work::id)
                .toList());

        if (counting.stream().anyMatch(worker -> worker.accountId().equals(accountId))) {
            return;
        }

        int max = work.findPlaces(me.id()).stream()
                .filter(place -> place.placeId().equals(placeId))
                .findFirst()
                .map(WorkPlace::places)
                .orElse(1);

        if (counting.size() >= max) {
            throw new AlreadyTakenException();
        }

        work.add(me.id(), placeId, accountId, linkId, givenBy, note);
    }

    /**
     * The owner or an editor ticks something, checks it, or gives it back to the person.
     *
     * @param answer what is missing, or {@code null}
     */
    @Transactional
    public CollectionWork change(OpenCollection me, UUID workId, boolean isDone, String answer) {
        Work found = findToManage(me, workId);
        changeState(me.ownerId(), found, isDone ? WorkState.DONE : WorkState.TAKEN, isDone ? null : answer);

        return find(me);
    }

    @Transactional
    public CollectionWork takeAway(OpenCollection me, UUID workId) {
        work.delete(List.of(findToManage(me, workId).id()));

        return find(me);
    }

    private Work findToManage(OpenCollection me, UUID workId) {
        me.right().mustInclude(Right.EDIT);

        if (work.findRules(me.id()).taking().isSecret()) {
            throw new WorkIsSecretException();
        }

        return work.find(workId)
                .filter(found -> found.collectionId().equals(me.id()))
                .orElseThrow(WorkNotFoundException::new);
    }

    // My work, in all collections

    /** Everything that this person has now, without things that are gone or hidden. The newest is first. */
    @Transactional(readOnly = true)
    public List<MyWork> findMine(UUID accountId) {
        Map<UUID, List<Work>> mine = work.findOf(accountId).stream()
                .collect(Collectors.groupingBy(Work::collectionId, LinkedHashMap::new, Collectors.toList()));

        return mine.entrySet().stream()
                .flatMap(entry -> collections.findOfAnybody(entry.getKey()).stream()
                        .flatMap(collection -> describeMine(accountId, collection, entry.getValue()).stream()))
                .sorted(Comparator.comparing((MyWork found) -> found.work().takenAt())
                        .reversed())
                .toList();
    }

    private List<MyWork> describeMine(UUID accountId, CollectionEntity collection, List<Work> mine) {
        UUID ownerId = collection.getAccountId();
        List<Work> welcome = keepWelcome(ownerId, collection.getId(), mine);

        if (welcome.isEmpty() || accounts.findById(ownerId).isEmpty()) {
            return List.of();
        }

        Map<UUID, PlacedThing> visible = findVisible(ownerId, collection.getId()).stream()
                .collect(Collectors.toMap(placed -> placed.place().id(), Function.identity()));
        Map<UUID, WorkPlace> settings = work.findPlaces(collection.getId()).stream()
                .collect(Collectors.toMap(WorkPlace::placeId, Function.identity()));
        boolean isInList = accountId.equals(ownerId)
                || doors.findPeopleIn(ownerId, collection.getId()).contains(accountId);
        // Somebody who came with a link can open the collection only with this link.
        Map<UUID, String> pathOfLink = isInList
                ? new HashMap<>()
                : sharing.findAllLinksTo(ownerId, collection.getId()).stream()
                        .collect(Collectors.toMap(SharedItem::id, SharedItem::path));
        String ownPath = "/collections/" + collection.getId();
        Map<UUID, Person> people = accounts.findPeople(Stream.concat(
                        Stream.of(ownerId), welcome.stream().map(Work::givenBy).filter(Objects::nonNull))
                .distinct()
                .toList());

        return welcome.stream()
                .filter(found -> visible.containsKey(found.placeId()))
                .map(found -> {
                    PlacedThing placed = visible.get(found.placeId());
                    WorkPlace place = settings.getOrDefault(found.placeId(), WorkPlace.simple(found.placeId()));

                    return new MyWork(
                            found,
                            placed.thing(),
                            collection.getId(),
                            collection.getName(),
                            accountId.equals(ownerId) ? null : people.get(ownerId),
                            found.givenBy() == null ? null : people.get(found.givenBy()),
                            untilDayOf(placed, place),
                            pathOfLink.getOrDefault(found.linkId(), ownPath),
                            found.state() == WorkState.DONE || isDone(placed));
                })
                .toList();
    }

    /** I finished it, or not yet. When the owner checks the work, it waits for the owner first. */
    @Transactional
    public void changeMine(UUID accountId, UUID workId, boolean isDone) {
        Work found = findMine(accountId, workId);
        CollectionEntity collection =
                collections.findOfAnybody(found.collectionId()).orElseThrow(WorkNotFoundException::new);
        WorkRules rules = work.findRules(collection.getId());
        boolean mustWait = rules.checksWork()
                && !rules.taking().isSecret()
                && access.describe(accountId, collection).right().compareTo(Right.EDIT) < 0;
        changeState(
                collection.getAccountId(),
                found,
                isDone ? (mustWait ? WorkState.WAITING : WorkState.DONE) : WorkState.TAKEN,
                null);
    }

    /** "I can't", or a click by mistake. Then the thing is free again. */
    @Transactional
    public void giveBack(UUID accountId, UUID workId) {
        work.delete(List.of(findMine(accountId, workId).id()));
    }

    /** Nobody else sees it, also not the owner. */
    @Transactional
    public void remindMe(UUID accountId, UUID workId, Instant remindAt) {
        Work found = findMine(accountId, workId);
        Instant now = Instant.now();

        if (remindAt != null && (remindAt.isBefore(now) || remindAt.isAfter(now.plus(Duration.ofDays(731))))) {
            throw new InvalidWorkReminderException();
        }

        work.changeReminder(found.id(), remindAt);
    }

    private Work findMine(UUID accountId, UUID workId) {
        return work.find(workId)
                .filter(found -> found.accountId().equals(accountId))
                .filter(found -> collections
                        .findOfAnybody(found.collectionId())
                        .filter(collection -> !keepWelcome(
                                        collection.getAccountId(), collection.getId(), List.of(found))
                                .isEmpty())
                        .isPresent())
                .orElseThrow(WorkNotFoundException::new);
    }

    /** A task has its own "Done", so it changes together with the last person who has it. */
    private void changeState(UUID ownerId, Work found, WorkState state, String answer) {
        work.lock(found.placeId());
        work.changeState(found.id(), state, answer);

        if (work.findRules(found.collectionId()).taking().isSecret()) {
            // The owner would see it in the own tasks.
            return;
        }

        places.findIn(found.collectionId()).stream()
                .filter(place -> place.id().equals(found.placeId()))
                .findFirst()
                .ifPresent(place -> {
                    List<Work> all = work.findIn(found.collectionId()).stream()
                            .filter(worker -> worker.placeId().equals(place.id()))
                            .toList();
                    WorkPlace settings = work.findPlaces(found.collectionId()).stream()
                            .filter(other -> other.placeId().equals(place.id()))
                            .findFirst()
                            .orElse(WorkPlace.simple(place.id()));
                    things.finish(ownerId, AllThings.referenceOf(place), isAllDone(settings, all));
                });
    }

    private static boolean isAllDone(WorkPlace place, List<Work> workers) {
        return workers.size() >= place.places()
                && workers.stream().allMatch(worker -> worker.state() == WorkState.DONE);
    }

    private static boolean isDone(PlacedThing placed) {
        return placed.thing().task() != null && placed.thing().task().isDone();
    }

    private static LocalDate untilDayOf(PlacedThing placed, WorkPlace place) {
        return placed.thing().task() == null
                ? place.untilDay()
                : placed.thing().task().dueDate();
    }

    private static boolean canManage(OpenCollection me) {
        return me.accountId() != null && me.right().includes(Right.EDIT);
    }

    /** The owner of a wish list cannot take something there, because the answer would say what is free. */
    private static boolean canTake(OpenCollection me, WorkRules rules) {
        return me.canTakePart()
                && switch (rules.taking()) {
                    case OFF -> canManage(me);
                    case OPEN -> true;
                    case SECRET, SECRET_COUNT -> !me.isOwner();
                };
    }

    /** Open work of somebody who lost the access does not count. Finished work stays finished. */
    private List<Work> keepWelcome(UUID ownerId, UUID collectionId, List<Work> found) {
        Map<UUID, UUID> linkOf = new HashMap<>();
        found.forEach(worker -> linkOf.put(worker.accountId(), worker.linkId()));
        Set<UUID> welcome = doors.findStillWelcome(ownerId, collectionId, linkOf);

        return found.stream()
                .filter(worker -> worker.state() == WorkState.DONE || welcome.contains(worker.accountId()))
                .toList();
    }

    private List<PlacedThing> findVisible(UUID ownerId, UUID collectionId) {
        return things.find(
                ownerId,
                places.findIn(collectionId).stream()
                        .filter(place -> !place.isPrivate())
                        .toList());
    }

    private void findPlace(OpenCollection me, UUID placeId) {
        if (doors.findThings(me.ownerId(), me.id()).stream()
                .noneMatch(thing -> thing.placeId().equals(placeId))) {
            throw new PlaceNotFoundException();
        }
    }
}
