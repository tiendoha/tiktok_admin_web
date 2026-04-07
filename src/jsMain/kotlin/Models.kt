import kotlinx.serialization.Serializable

// ─────────────────────────────────────────────────────────────────────────────
// Models.kt
// Định nghĩa tất cả data class dùng để serialize/deserialize JSON từ API,
// các request body gửi lên backend, enum điều hướng màn hình,
// và bảng màu (design tokens) dùng chung trong toàn bộ UI.
// ─────────────────────────────────────────────────────────────────────────────

// ── API response models ────────────────────────────────────────────────────

// Thống kê tổng quan hiển thị trên Dashboard (3 card số liệu)
@Serializable
data class AdminDashboardStats(
    val total_users: Int,
    val new_users: Int,
    val active_users: Int
)

// Đại diện cho một dòng trong bảng user
@Serializable
data class AdminUserItem(
    val id: String,
    val stt: String,
    val name: String,
    val handle: String,
    val email: String,
    val date: String,
    val avatarUrl: String = "",
    val bio: String = "",
    val followers: String = "0",
    val following: String = "0",
    val likes: String = "0",
    val isVerified: Boolean = false,
    val isBanned: Boolean = false
)

// Wrapper phân trang trả về khi gọi GET /admin/users
@Serializable
data class AdminUserListResponse(
    val items: List<AdminUserItem>,
    val total: Int,
    val page: Int,
    val limit: Int,
    val total_pages: Int
)

// ── Request body models ────────────────────────────────────────────────────

// Body gửi lên khi ban/verify user — chỉ truyền field cần thay đổi
@Serializable
data class UpdateStatusRequest(
    val is_banned: Boolean? = null,
    val is_verified: Boolean? = null
)

// Body gửi lên khi Admin tạo user mới (POST /admin/users)
@Serializable
data class AdminCreateUserRequest(
    val full_name: String,
    val username: String,
    val email: String,
    val bio: String = "",
    val avatar_url: String = ""
)

// Body gửi lên khi Admin chỉnh sửa thông tin user (PUT /admin/users/{id}/profile)
@Serializable
data class AdminUpdateUserRequest(
    val full_name: String? = null,
    val username: String? = null,
    val email: String? = null,
    val bio: String? = null,
    val avatar_url: String? = null
)

// Body cho login admin
@Serializable
data class AdminLoginRequest(
    val username: String,
    val password: String
)

@Serializable
data class AdminLoginResponse(
    val success: Boolean,
    val message: String = ""
)

// ── Navigation ─────────────────────────────────────────────────────────────
// Các màn hình điều hướng trong Admin App (không dùng router, chỉ dùng state)
enum class Screen { LOGIN, DASHBOARD, USER_DETAIL, CONTENT }

// ── Design tokens ──────────────────────────────────────────────────────────
// Bảng màu dùng chung cho toàn bộ UI
object Colors {
    const val BG           = "#F0F5FF"
    const val WHITE        = "#FFFFFF"
    const val SIDEBAR_BG   = "#1E3A8A"
    const val SIDEBAR_TEXT = "#BFDBFE"
    const val SIDEBAR_TEXT_ACTIVE = "#FFFFFF"
    const val SIDEBAR_ACTIVE = "#2563EB"
    const val BORDER       = "#DBEAFE"
    const val TEXT_BLACK   = "#1E3A8A"
    const val TEXT_GRAY    = "#64748B"
    const val BLUE         = "#2563EB"
    const val BLUE_DARK    = "#1D4ED8"
    const val RED          = "#EF4444"
    const val GREEN        = "#10B981"
    const val BLUE_LIGHT   = "#EFF6FF"
    const val RED_LIGHT    = "#FEF2F2"
    const val GREEN_LIGHT  = "#ECFDF5"
    const val HEADER_BG    = "#F8FAFF"
    const val ORANGE       = "#F97316"
    const val ORANGE_LIGHT = "#FFF7ED"
}

// ── Content Management models ──────────────────────────────────────────────

// Đại diện cho một bài post trong bảng Content Management
@Serializable
data class AdminPostItem(
    val id: String,
    val stt: String,
    val user_id: String,
    val username: String,
    val caption: String,
    val type: String,           // "VIDEO" hoặc "IMAGE"
    val status: String,         // "PROCESSING" / "READY" / "FAILED"
    val thumbnail_url: String,
    val media_url: String,
    val like_count: Int,
    val comment_count: Int,
    val date: String
)

// Wrapper phân trang cho GET /admin/posts
@Serializable
data class AdminPostListResponse(
    val items: List<AdminPostItem>,
    val total: Int,
    val page: Int,
    val limit: Int,
    val total_pages: Int
)

// Chi tiết đầy đủ của một bài post (dùng cho GET /admin/posts/{id})
@Serializable
data class AdminPostDetail(
    val id: String,
    val user_id: String,
    val username: String,
    val caption: String,
    val type: String,
    val status: String,
    val thumbnail_url: String,
    val media_url: String,
    val music_name: String,
    val like_count: Int,
    val comment_count: Int,
    val duration: Int? = null,
    val file_size: Long? = null,
    val original_filename: String? = null,
    val error_message: String? = null,
    val date: String
)

// Body gửi lên khi Admin cập nhật bài post (PUT /admin/posts/{id})
@Serializable
data class AdminUpdatePostRequest(
    val caption: String? = null,
    val status: String? = null,
    val music_name: String? = null,
    val thumbnail_url: String? = null,
    val media_url: String? = null
)

// Body gửi lên khi Admin tạo bài post mới (POST /admin/posts/create)
@Serializable
data class AdminCreatePostRequest(
    val user_id: String,
    val caption: String = "",
    val type: String = "VIDEO",
    val media_url: String,
    val thumbnail_url: String = "",
    val music_name: String = "Original Sound"
)
