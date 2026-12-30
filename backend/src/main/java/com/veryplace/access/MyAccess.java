package com.veryplace.access;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.veryplace.account.Person;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What the user who is logged in may do with a thing.
 *
 * @param owner whose thing it is. Empty for an own thing
 * @param canSaveCopy the user can save an own copy. The owner of the thing can turn this off
 */
public record MyAccess(Right right, @Schema(nullable = true) Person owner, boolean canSaveCopy) {

    /** For the lists that have only own things. */
    public static final MyAccess TO_AN_OWN_THING = new MyAccess(Right.OWNER, null, true);

    /** Not a field of the answer, because "right" says the same. */
    @JsonIgnore
    public boolean isToAnOwnThing() {
        return right == Right.OWNER;
    }
}
