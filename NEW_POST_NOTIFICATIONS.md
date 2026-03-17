# New Post Notifications Feature

## Overview
When a user creates a new post, all other active users will receive a notification about it.

## Implementation

### Notification Message Format
```
Title: "New [Post Type]"
Message: "[Author Name] shared a new [Post Type]"
```

### Post Type Display Names
- `DEVOTION` → "Devotion"
- `ANNOUNCEMENT` → "Announcement"
- `PRAYER` → "Prayer Request"
- `TESTIMONY` → "Testimony"
- `EVENT` → "Event"
- Other → "Post"

### Examples
- **Devotion**: "John Doe shared a new Devotion"
- **Announcement**: "Pastor Smith shared a new Announcement"
- **Prayer Request**: "Mary Johnson shared a new Prayer Request"
- **Testimony**: "David Lee shared a new Testimony"

## How It Works

### 1. Post Creation Flow
```
User creates post → Save to Firestore → Get all active users → Send notification to each user (except author)
```

### 2. Notification Recipients
- ✅ All users with `isActive = true` in Firestore
- ❌ Post author (doesn't receive notification about their own post)
- ❌ Inactive users

### 3. Code Flow

**PostsRepository.createPost()**
```kotlin
1. Create post in Firestore
2. Get post ID
3. Call notifyAllUsersAboutNewPost()
   - Query all active users
   - For each user (except author):
     - Create notification with type "NEW_POST"
     - Include post ID, author info, post type
4. Return success
```

## Notification Types Summary

The app now supports 4 notification types:

| Type | Trigger | Recipient | Message |
|------|---------|-----------|---------|
| `LIKE` | User likes a post | Post author | "[User] liked your post" |
| `COMMENT` | User comments on a post | Post author + previous commenters | "[User] commented on your post" |
| `NEW_POST` | User creates a post | All users (except author) | "[User] shared a new [Type]" |

## Testing

### Test 1: Create Devotion Post
1. **User A**: Login → Create a Devotion post
2. **User B**: Check notifications → Should see "User A shared a new Devotion"
3. **User C**: Check notifications → Should see "User A shared a new Devotion"
4. **User A**: Check notifications → Should NOT see notification (own post)

### Test 2: Create Announcement
1. **Admin**: Login → Create an Announcement
2. **All Users**: Check notifications → Should see "Admin shared a new Announcement"

### Test 3: Multiple Post Types
1. Create Devotion → Check notification message
2. Create Announcement → Check notification message
3. Create Prayer Request → Check notification message
4. Verify each shows correct post type

### Test 4: Inactive Users
1. Set User B to `isActive = false` in Firestore
2. User A creates post
3. User B should NOT receive notification
4. User C should receive notification

## Logs to Check

When a post is created, look for these logs:

```
=== NEW POST CREATED ===
Post ID: [post_id]
Author: [author_name] ([author_id])
Type: DEVOTION

=== NOTIFYING ALL USERS ABOUT NEW POST ===
✅ Sent [count] notifications for new post
```

For each notification:
```
Creating notification: userId=[user_id], type=NEW_POST, title=New Devotion
Notification created with ID: [notification_id]
```

## Performance Considerations

### Scalability
- **Current**: Queries all users and creates individual notifications
- **Impact**: For 100 users, creates 99 notifications per post
- **Firestore Cost**: 1 read (get users) + 99 writes (create notifications)

### Optimization Ideas (Future)
1. **Batch Notifications**: Group notifications in batches of 500
2. **Topic-Based**: Use Firebase Cloud Messaging topics
3. **Selective Notifications**: Allow users to opt-in/out of new post notifications
4. **Rate Limiting**: Limit notifications per user per hour

## User Experience

### Notification Behavior
1. **In-App**: Notification appears in notification bell icon
2. **Push Notification**: Shows as system notification (if app in background)
3. **Click Action**: Opens the post detail screen
4. **Badge Count**: Updates unread notification count

### Notification Settings (Future Enhancement)
Allow users to control which notifications they receive:
- [ ] New Posts
- [ ] Likes on my posts
- [ ] Comments on my posts
- [ ] Replies to my comments

## Firestore Structure

### Notification Document
```json
{
  "userId": "recipient_user_id",
  "type": "NEW_POST",
  "title": "New Devotion",
  "message": "John Doe shared a new Devotion",
  "timestamp": "2024-01-15T10:30:00Z",
  "isRead": false,
  "postId": "post_id_123",
  "actorId": "author_user_id",
  "userName": "John Doe",
  "userImage": "https://res.cloudinary.com/..."
}
```

## Error Handling

### Notification Failure
- If notification creation fails, post creation still succeeds
- Error is logged but doesn't block the post
- Users can still see the post in their feed

### No Active Users
- If no active users found, no notifications sent
- Post is still created successfully
- Logs show "Sent 0 notifications"

## Summary

✅ **Implemented**: All users receive notifications when someone creates a new post
✅ **Post Types**: Supports Devotion, Announcement, Prayer Request, Testimony, Event
✅ **Smart Filtering**: Author doesn't receive notification about their own post
✅ **Inactive Users**: Only active users receive notifications
✅ **Error Handling**: Notification failures don't block post creation
✅ **Logging**: Comprehensive logs for debugging

**Result**: Users stay engaged and informed about new content in the community!
