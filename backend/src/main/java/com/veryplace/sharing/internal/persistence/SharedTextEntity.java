package com.veryplace.sharing.internal.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;

/**
 * The content of one shared text. Its rules are in {@link SharedItemEntity}.
 *
 * <p>Saves only the columns that changed, because the content can be long.
 */
@Entity
@DynamicUpdate
@Table(name = "shared_texts")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SharedTextEntity {

    @Id
    private UUID sharedItemId;

    /** Empty when the text has no title. */
    private String title;

    @Column(nullable = false)
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TextFormat format;

    public SharedTextEntity(UUID sharedItemId, String title, String content, TextFormat format) {
        this.sharedItemId = sharedItemId;
        this.title = title;
        this.content = content;
        this.format = format;
    }

    /** @param newTitle {@code null} removes the title */
    public void changeTitle(String newTitle) {
        title = newTitle;
    }

    public void changeContent(String newContent) {
        content = newContent;
    }

    public void changeFormat(TextFormat newFormat) {
        format = newFormat;
    }
}
