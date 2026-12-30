package com.veryplace.account.internal.photo;

import java.util.UUID;

/** The admin took the photo of this account away. */
record PhotoRemoved(UUID accountId) {}
