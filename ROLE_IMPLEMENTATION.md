# Role-Based Access Control Implementation

## Overview
The Family Church app now supports two user roles:
- **USER**: Regular church members with standard access
- **SUPERUSER**: Administrators with full system access

## How It Works

### Role Assignment
- Roles are determined during login based on email patterns
- Emails containing "admin" or "superuser" get SUPERUSER role
- All other users get USER role
- Role is stored in SharedPreferences and persists across sessions

### UI Differences

#### Regular Users (USER)
- Standard navigation: Home, Songs, Chords, Account
- Can create posts, like, comment
- Can view their own posts in "My Posts"
- Standard drawer menu

#### Superusers (SUPERUSER)
- All USER features PLUS:
- **Admin Dashboard** in drawer menu
- **User Management**: Change user roles, suspend users
- **System Configuration**: Toggle features, set limits
- **Content Moderation**: Review and moderate posts
- Admin sections clearly separated in navigation

### Testing the Roles

#### To test as regular user:
```
Email: user@church.com
Password: any
```

#### To test as admin:
```
Email: admin@church.com
Password: any
```

### Key Features

1. **Conditional Navigation**: Admin menu items only appear for superusers
2. **Role-Based Screens**: Admin screens are completely separate
3. **Security**: Role validation on sensitive operations
4. **Persistent Roles**: Role persists across app restarts
5. **Clean UI**: No admin clutter for regular users

### File Structure
```
data/
├── UserRole.kt - Role enum definition
├── RoleManager.kt - Role-based access control utilities

ui/admin/
├── AdminDashboardScreen.kt - Main admin hub
├── UserManagementScreen.kt - Manage users and roles
├── SystemConfigScreen.kt - System configuration

AuthController.kt - Updated with role support
MainActivity.kt - Role-based navigation
Screens.kt - Admin route definitions
```

### Security Notes
- Client-side role checking is for UX only
- Server-side validation required for production
- Firebase Security Rules should enforce role permissions
- Never trust client-side role validation for sensitive operations

## Next Steps
1. Integrate with Firebase for persistent user roles
2. Add Firebase Security Rules for server-side validation
3. Implement actual user management functionality
4. Add content moderation workflows
5. Create analytics dashboard for admins