package com.veryplace.sharing.internal.visitors;

/**
 * A visit to a shared collection. It ends after 24 hours, or when the owner closes the link.
 *
 * @param visitKey send it in the header "X-Visit-Key" to "/shared-collection", to see what is in the collection
 */
record OpenedCollectionResponse(String visitKey) {}
