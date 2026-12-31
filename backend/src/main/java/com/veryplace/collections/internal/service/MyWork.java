package com.veryplace.collections.internal.service;

import com.veryplace.account.Person;
import com.veryplace.collections.Thing;
import com.veryplace.collections.internal.persistence.Work;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Something that a person has in a collection.
 *
 * @param owner {@code null} in an own collection
 * @param givenBy {@code null} when the person took it
 * @param path the page of the collection for this person, on our website
 */
public record MyWork(
        Work work,
        Thing thing,
        UUID collectionId,
        String collectionName,
        Person owner,
        Person givenBy,
        LocalDate untilDay,
        String path,
        boolean isDone) {}
