# Multiple Roles and Sub-Roles Implementation

## Overview
The application now supports multiple role and sub-role selection for users. This allows users to have multiple roles (e.g., ADMIN + MODERATOR) and multiple sub-roles (e.g., Leaders + Servant) simultaneously.

## Changes Made

### 1. User Data Model (AuthController.kt)
**Added Fields:**
- `roles: List<String> = emptyList()` - Stores multiple role names
- `subRoles: List<String> = emptyList()` - Stores multiple sub-role names

**Backward Compatibility:**
- Kept existing `role: UserRole` and `subRole: String?` fields for compatibility
- Primary role is stored in `role` field
- Sub-roles are stored as comma-separated string in `subRole` field

### 2. RoleManager Helper Functions (data/RoleManager.kt)
**New Functions:**
```kotlin
// Check if user has a specific role
fun hasRole(user: User?, role: UserRole): Boolean

// Check if user has any of the specified roles
fun hasAnyRole(user: User?, vararg roles: UserRole): Boolean

// Check if user has a specific sub-role
fun hasSubRole(user: User?, subRole: String): Boolean

// Check if user has any of the specified sub-roles
fun hasAnySubRole(user: User?, vararg subRoles: String): Boolean

// Updated isAdmin to check for SUPERUSER or ADMIN
fun isAdmin(user: User?): Boolean
```

**How It Works:**
- Checks both the primary `role` field and the `roles` list
- Checks both the `subRole` string (split by comma) and `subRoles` list
- Provides backward compatibility with existing single-role checks

### 3. User Management Screen (ui/admin/UserManagementScreen.kt)

#### Create User Dialog
**Before:** Single role (radio button), single sub-role (dropdown)
**After:** 
- Single role (radio button) - kept for primary role
- Multiple sub-roles (checkboxes)
- Sub-roles stored as comma-separated string

#### Role Change Dialog
**Before:** Single role (radio button), single sub-role (dropdown)
**After:**
- Multiple roles (checkboxes)
- Multiple sub-roles (checkboxes)
- Primary role taken as first selected role
- Sub-roles stored as comma-separated string

#### User Card Display
**Before:** Single sub-role badge
**After:** Multiple sub-role badges displayed separately

### 4. MainActivity.kt
**Updated Admin Access Check:**
```kotlin
// Before
val hasAdminAccess = isConnected && authController.isLoggedIn && 
    (authController.currentUser?.role == UserRole.SUPERUSER || 
     authController.currentUser?.role == UserRole.ADMIN)

// After
val hasAdminAccess = isConnected && authController.isLoggedIn && 
    RoleManager.isAdmin(authController.currentUser)
```

**Updated Sub-Role Checks:**
```kotlin
// Before
if (subRole == "Leaders") { ... }

// After
if (RoleManager.hasSubRole(authController.currentUser, "Leaders")) { ... }
```

### 5. ServantSchedulerScreen.kt
**Updated Leader Check:**
```kotlin
// Before
val isLeader = currentUserSubRole == "Leaders"

// After
val isLeader = RoleManager.hasSubRole(authController.currentUser, "Leaders")
```

**Updated User Filtering:**
```kotlin
// Before
allUsers.filter { user ->
    user.subRole == "Servant" || user.subRole == "Leaders"
}

// After
allUsers.filter { user ->
    RoleManager.hasAnySubRole(user, "Servant", "Leaders")
}
```

## Usage Examples

### Checking Single Role
```kotlin
if (RoleManager.hasRole(user, UserRole.ADMIN)) {
    // User has ADMIN role
}
```

### Checking Multiple Roles
```kotlin
if (RoleManager.hasAnyRole(user, UserRole.ADMIN, UserRole.MODERATOR)) {
    // User has either ADMIN or MODERATOR role
}
```

### Checking Single Sub-Role
```kotlin
if (RoleManager.hasSubRole(user, "Leaders")) {
    // User has Leaders sub-role
}
```

### Checking Multiple Sub-Roles
```kotlin
if (RoleManager.hasAnySubRole(user, "Leaders", "Servant")) {
    // User has either Leaders or Servant sub-role
}
```

### Checking Admin Access
```kotlin
if (RoleManager.isAdmin(user)) {
    // User is either SUPERUSER or ADMIN
}
```

## Data Storage Format

### Firestore Document
```json
{
  "role": "ADMIN",
  "roles": ["ADMIN", "MODERATOR"],
  "subRole": "Leaders,Servant,Activity",
  "subRoles": ["Leaders", "Servant", "Activity"]
}
```

### Display Format
- **User Card:** Shows primary role badge + multiple sub-role badges
- **Role Dialog:** Checkboxes for multiple selection
- **Sub-Role Dialog:** Checkboxes for multiple selection

## Backward Compatibility

The implementation maintains backward compatibility:
1. Existing single-role checks still work through RoleManager
2. Primary role stored in `role` field
3. Sub-roles stored as comma-separated string in `subRole` field
4. New `roles` and `subRoles` lists for future expansion

## Benefits

1. **Flexibility:** Users can have multiple roles and responsibilities
2. **Granular Permissions:** More precise access control
3. **Scalability:** Easy to add new roles and sub-roles
4. **Maintainability:** Centralized role checking through RoleManager
5. **Backward Compatible:** Existing code continues to work

## Migration Notes

- Existing users with single roles will continue to work
- Admin can update users to have multiple roles/sub-roles
- No database migration required
- Gradual adoption possible

## Testing Checklist

- [ ] Create user with multiple sub-roles
- [ ] Update user to have multiple roles
- [ ] Verify admin access with ADMIN or SUPERUSER role
- [ ] Verify Leaders sub-role access to Servant Scheduler
- [ ] Verify Servant sub-role appears in assignment picker
- [ ] Verify multiple sub-role badges display correctly
- [ ] Verify role/sub-role checkboxes work in dialogs
- [ ] Verify backward compatibility with existing users
