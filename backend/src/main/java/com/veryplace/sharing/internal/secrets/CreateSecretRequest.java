package com.veryplace.sharing.internal.secrets;

import com.veryplace.common.UserInput;
import com.veryplace.common.ValidPassword;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * @param label helps the owner to know which secret it is. Visitors never see it
 * @param encryptedText the locked secret. Our server cannot check if it is really locked, only its form
 * @param expiresAt nobody can open the secret after this time. Without it, this is in 7 days
 * @param password people need it to open the secret, together with the complete link
 */
record CreateSecretRequest(
        @Size(max = 100, message = "must have at most 100 characters")
        String label,

        @Schema(
                description =
                        "The browser locks the text (UTF-8) with AES-256-GCM and a new random key, and sends 12 random"
                                + " bytes (the nonce), then the locked bytes, as base64url. The key must never go to the"
                                + " server. It is only in the link that people share, after \"#\". 53,371 characters are"
                                + " enough for a text with 10,000 characters.")
        @NotNull
        @Size(min = 39, max = 53_371, message = "must have between 39 and 53,371 characters")
        @Pattern(regexp = "^[A-Za-z0-9_-]*$", message = "must be base64url")
        String encryptedText,

        Instant expiresAt,
        @ValidPassword(optional = true) String password) {

    CreateSecretRequest {
        label = UserInput.onOneLine(label);
    }

    /** Leaves out the password and the secret, because this could appear in the logs. */
    @Override
    public String toString() {
        return "CreateSecretRequest[hidden]";
    }
}
