package com.veryplace.account.internal.block;

import com.veryplace.account.AccountBlockReason;
import com.veryplace.common.SupportProperties;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Tells a user why we blocked the account, and what to do about it. The login and the email say the same. */
@Component
@RequiredArgsConstructor
class BlockExplanation {

    private final SupportProperties support;

    List<String> forReason(AccountBlockReason reason) {
        String why = "We blocked your account, because it looks like %s.".formatted(describe(reason));

        Stream<String> help = support.hasEmail()
                ? Stream.of("If you think this is a mistake, write to %s and tell us why.".formatted(support.email()))
                : Stream.empty();

        return Stream.concat(Stream.of(why), help).toList();
    }

    private static String describe(AccountBlockReason reason) {
        return switch (reason) {
            case SPAM -> "somebody used it for spam";
            case PHISHING -> "somebody used it to steal data from people";
            case HARMFUL -> "somebody used it to share something harmful";
            case OTHER -> "somebody used it against our rules";
        };
    }
}
