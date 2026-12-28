package com.veryplace.tags.internal.service;

import com.veryplace.common.BrokenRule;
import com.veryplace.tags.TagDeleted;
import com.veryplace.tags.TagNames;
import com.veryplace.tags.UserTags;
import com.veryplace.tags.internal.persistence.TagEntity;
import com.veryplace.tags.internal.persistence.TagRepository;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** The tags of a user. */
@Service
@RequiredArgsConstructor
public class TagService implements UserTags {

    /** The website shows all tags at once. */
    public static final int MAX_TAGS = 500;

    private static final String UNIQUE_NAME = "tags_name_unique";

    private final TagRepository tags;
    private final ApplicationEventPublisher events;

    @Transactional(readOnly = true)
    public List<TagEntity> findAll(UUID accountId) {
        return tags.findAllOf(accountId);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Set<UUID> findAndLock(UUID accountId, Collection<UUID> tagIds) {
        return tags.findAndLockByIdInAndAccountId(tagIds, accountId).stream()
                .map(TagEntity::getId)
                .collect(Collectors.toSet());
    }

    @Override
    @Transactional(readOnly = true)
    public TagNames findNames(UUID accountId) {
        return new TagNames(
                tags.findAllOf(accountId).stream().collect(Collectors.toMap(TagEntity::getId, TagEntity::getName)));
    }

    @Transactional
    public TagEntity create(UUID accountId, String name) {
        if (tags.countByAccountId(accountId) >= MAX_TAGS) {
            throw new TooManyTagsException();
        }

        return save(new TagEntity(accountId, name));
    }

    @Transactional
    public TagEntity rename(UUID accountId, UUID tagId, String name) {
        TagEntity tag = tags.findByIdAndAccountId(tagId, accountId).orElseThrow(TagNotFoundException::new);
        tag.rename(name);

        return save(tag);
    }

    /** The items stay. They only lose this tag. */
    @Transactional
    public void delete(UUID accountId, UUID tagId) {
        if (tags.deleteByIdAndAccountId(tagId, accountId) == 0) {
            throw new TagNotFoundException();
        }

        events.publishEvent(new TagDeleted(tagId));
    }

    private TagEntity save(TagEntity tag) {
        try {
            return tags.saveAndFlush(tag);
        } catch (DataIntegrityViolationException exception) {
            throw BrokenRule.is(UNIQUE_NAME, exception) ? new TagNameTakenException() : exception;
        }
    }
}
