package com.veryplace.admin.internal.overview;

import com.veryplace.account.AccountNumbers;
import com.veryplace.feedback.FeedbackNumbers;
import com.veryplace.files.FileNumbers;
import com.veryplace.sharing.SharingNumbers;
import com.veryplace.visits.VisitNumbers;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Only numbers about all users together, and nothing about one of them.
 *
 * @param collections the collections of all users, without the trash
 * @param notes the private notes of all users, without the trash
 * @param tasks the private tasks of all users, open and done, without the trash
 * @param bookmarks the private bookmarks of all users, without the trash
 * @param jobsWithProblems how many background jobs failed the last time, or did not run for a long time
 * @param logsAddress the page with the logs. Empty when the setting for it is empty
 */
record OverviewResponse(
        VisitNumbers visits,
        AccountNumbers accounts,
        SharingNumbers sharing,
        FileNumbers files,
        long collections,
        long notes,
        long tasks,
        long bookmarks,
        FeedbackNumbers feedback,
        long jobsWithProblems,
        @Schema(nullable = true) String logsAddress) {}
