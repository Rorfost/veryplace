package com.veryplace.sharing;

/**
 * For a shared item with many parts, such as a collection. Opening the link counts as one open and asks for the password
 * once. Then the visitor can look at all parts for some hours.
 */
public interface SharedVisits {

    /**
     * Call it for every part that a visitor gets, because the owner can close the link at any time.
     *
     * @param key what the browser got when it opened the link
     */
    Visit check(String key);

    /**
     * The same for somebody who opened a link of the role {@link LinkRole#COLLECT}. Such a visit shows nothing that is in the
     * collection, so {@link #check} refuses it.
     */
    Visit checkCollecting(String key);

    /**
     * The same as {@link #check}, with the key that opens only pictures.
     *
     * @see Visit#pictureKey
     */
    Visit checkPictures(String pictureKey);
}
