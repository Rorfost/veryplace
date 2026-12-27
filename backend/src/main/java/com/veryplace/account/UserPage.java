package com.veryplace.account;

import java.util.List;
import java.util.UUID;

/** @param nextCursor the last user of this page. {@code null} on the last page */
public record UserPage(List<User> users, UUID nextCursor) {}
