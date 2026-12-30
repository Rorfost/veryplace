package com.veryplace.profiles.internal.persistence;

/**
 * @param url a website, or an email address with "mailto:" before it
 * @param label empty when the page shows the name of the website
 */
public record ProfileLink(String url, String label) {

    public boolean isWebsite() {
        return !url.startsWith("mailto:");
    }

    /** Leaves out everything, because this could appear in the logs. */
    @Override
    public String toString() {
        return "ProfileLink[hidden]";
    }
}
