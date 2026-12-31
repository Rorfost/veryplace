package com.veryplace.votes.internal.web;

import com.veryplace.common.UserInput;
import com.veryplace.votes.internal.service.NewAnswer;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Either some words or a day. */
record NewAnswerRequest(
        @Size(max = 120, message = "must have at most 120 characters")
        String text,

        LocalDate day) {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEEE, d MMMM uuuu", Locale.UK);

    NewAnswerRequest {
        text = UserInput.onOneLine(text);
    }

    @AssertTrue(message = "must have either a text or a day")
    @Schema(hidden = true)
    boolean isEitherTextOrDay() {
        return (text == null) != (day == null);
    }

    NewAnswer toAnswer() {
        return new NewAnswer(day == null ? text : DAY.format(day), day);
    }

    /** Leaves out the text, because this could appear in the logs. */
    @Override
    public String toString() {
        return "NewAnswerRequest[hidden]";
    }
}
