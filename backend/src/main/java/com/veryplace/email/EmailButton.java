package com.veryplace.email;

/** The one thing to do in an email. The address must start with http:// or https://. */
public record EmailButton(String label, String address) {

    public EmailButton {
        if (!address.startsWith("https://") && !address.startsWith("http://")) {
            throw new IllegalArgumentException("The address of an email button must start with http:// or https://");
        }
    }

    /** Leaves the address out, because it can hold a secret code. */
    @Override
    public String toString() {
        return "EmailButton[label=%s]".formatted(label);
    }
}
