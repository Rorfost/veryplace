package com.veryplace.sharing.internal.access;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;

/** Says which rule of the database refused a change. */
final class BrokenRule {

    private BrokenRule() {}

    /** @param rule the name of the constraint, such as "shared_items_name_unique" */
    static boolean is(String rule, DataIntegrityViolationException exception) {
        return exception.getCause() instanceof ConstraintViolationException broken
                && rule.equals(broken.getConstraintName());
    }
}
