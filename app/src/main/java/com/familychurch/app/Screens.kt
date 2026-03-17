package com.familychurch.app

import kotlinx.serialization.Serializable

// Route definitions
@Serializable object HomeRoute
@Serializable object DevotionalRoute
@Serializable object SongsRoute  
@Serializable object ChordsRoute
@Serializable object YouTubeVideosRoute
@Serializable object SettingsRoute
@Serializable object AccountRoute
@Serializable object EditAccountRoute
@Serializable object CreatePostRoute
@Serializable data class CreatePostWithDraftRoute(val draftId: String)
@Serializable object NotificationsRoute
@Serializable object MyPostsRoute
@Serializable object SavedPostsRoute
@Serializable object DraftsRoute
@Serializable data class SongDetailRoute(val songId: String, val setlistId: String? = null)
@Serializable data class PostDetailRoute(val postId: String, val scrollToComments: Boolean = false)

// Admin routes
@Serializable object AdminDashboardRoute
@Serializable object UserManagementRoute
@Serializable object SystemConfigRoute
@Serializable object ContentModerationRoute
@Serializable object AdminMigrationRoute
@Serializable object ChurchManagementRoute

// Moderator routes
@Serializable object ContentManagementRoute
@Serializable object DevotionalPlanRoute
@Serializable data class DevotionalPlanDetailRoute(val planId: String)

// Leaders routes
@Serializable object ServantSchedulerRoute
@Serializable data class ServantSchedulerWithIdRoute(val scheduleId: String)
@Serializable object CreateServantScheduleRoute
@Serializable data class EditServantScheduleRoute(val scheduleId: String)
@Serializable object MyScheduleRoute
@Serializable object ServantRequestsRoute

// User profile routes
@Serializable data class UserProfileRoute(val userId: String)
@Serializable object UserSearchRoute
@Serializable object AddSongRoute
@Serializable object EditSongsRoute
@Serializable data class EditSongRoute(val songId: String)
@Serializable object SetlistsRoute
@Serializable object AddSetlistRoute
@Serializable data class SetlistDetailRoute(val setlistId: String)
@Serializable data class AddSongsToSetlistRoute(val setlistId: String)