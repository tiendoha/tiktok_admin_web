import kotlinx.browser.window
import kotlinx.coroutines.await
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

// ─────────────────────────────────────────────────────────────────────────────
// ApiService.kt
// Tầng giao tiếp với REST API backend.
// Mọi lời gọi HTTP (GET/POST/PUT/DELETE) đều đi qua file này.
// Các hàm đều là suspend function → gọi bên trong coroutine/LaunchedEffect.
// ─────────────────────────────────────────────────────────────────────────────

// URL gốc của backend. Đổi thành IP thực nếu chạy trên thiết bị khác.
const val BASE_URL = "http://localhost:8000"

// JSON parser dùng chung: bỏ qua field không khai báo, cho phép cú pháp lỏng
private val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true }

// ── Generic fetch helpers ──────────────────────────────────────────────────
// Các hàm HTTP nội bộ — wrap window.fetch() của JS thành Kotlin suspend.

// Gửi GET, trả về body dạng String thô để caller tự parse
private suspend fun getJson(path: String): String {
    val response = window.fetch("$BASE_URL$path").await()
    if (!response.ok) throw Exception("HTTP ${response.status}")
    return response.text().await()
}

// Gửi PUT với JSON body, chỉ trả về true/false (dùng khi không cần response body)
private suspend fun putJson(path: String, body: String): Boolean {
    val init: dynamic = js("{}")
    init["method"] = "PUT"
    init["headers"] = js("{}")
    init["headers"]["Content-Type"] = "application/json"
    init["body"] = body
    @Suppress("UNCHECKED_CAST")
    val response = window.fetch(
        "$BASE_URL$path",
        init as org.w3c.fetch.RequestInit
    ).await()
    return response.ok
}

// Gửi PUT với JSON body, trả về response body dạng String (dùng khi cần parse kết quả)
private suspend fun putJsonBody(path: String, body: String): String {
    val init: dynamic = js("{}")
    init["method"] = "PUT"
    init["headers"] = js("{}")
    init["headers"]["Content-Type"] = "application/json"
    init["body"] = body
    @Suppress("UNCHECKED_CAST")
    val response = window.fetch(
        "$BASE_URL$path",
        init as org.w3c.fetch.RequestInit
    ).await()
    if (!response.ok) throw Exception("HTTP ${response.status}")
    return response.text().await()
}

// Gửi POST với JSON body, trả về response body dạng String
private suspend fun postJson(path: String, body: String): String {
    val init: dynamic = js("{}")
    init["method"] = "POST"
    init["headers"] = js("{}")
    init["headers"]["Content-Type"] = "application/json"
    init["body"] = body
    @Suppress("UNCHECKED_CAST")
    val response = window.fetch(
        "$BASE_URL$path",
        init as org.w3c.fetch.RequestInit
    ).await()
    if (!response.ok) throw Exception("HTTP ${response.status}")
    return response.text().await()
}

// Gửi DELETE không có body, trả về true/false
private suspend fun deleteJson(path: String): Boolean {
    val init: dynamic = js("{}")
    init["method"] = "DELETE"
    @Suppress("UNCHECKED_CAST")
    val response = window.fetch(
        "$BASE_URL$path",
        init as org.w3c.fetch.RequestInit
    ).await()
    return response.ok
}

// ── Admin API calls ────────────────────────────────────────────────────────
// Các hàm public gọi đúng endpoint của backend, bọc trong Result để
// caller dùng .onSuccess / .onFailure xử lý lỗi an toàn.

// Lấy số liệu tổng quan: tổng user, user mới 30 ngày, user đang hoạt động
suspend fun loadStats(): Result<AdminDashboardStats> = runCatching {
    jsonParser.decodeFromString(getJson("/api/v1/admin/dashboard/stats"))
}

// Lấy danh sách user có phân trang (mặc định 10 user/trang)
suspend fun loadUsers(page: Int = 1, limit: Int = 10): Result<AdminUserListResponse> = runCatching {
    jsonParser.decodeFromString(getJson("/api/v1/admin/users?page=$page&limit=$limit"))
}

// Cập nhật trạng thái ban/verify của user (chỉ truyền field cần thay đổi, còn lại để null)
suspend fun updateUserStatus(
    userId: String,
    isBanned: Boolean? = null,
    isVerified: Boolean? = null
): Result<Boolean> = runCatching {
    putJson(
        path = "/api/v1/admin/users/$userId/status",
        body = Json.encodeToString(UpdateStatusRequest(is_banned = isBanned, is_verified = isVerified))
    )
}

// Tạo user mới trực tiếp từ Admin panel (không cần đăng ký qua Firebase)
suspend fun createUser(request: AdminCreateUserRequest): Result<AdminUserItem> = runCatching {
    jsonParser.decodeFromString(postJson("/api/v1/admin/users", Json.encodeToString(request)))
}

// Cập nhật thông tin profile của user (họ tên, username, email, bio, avatar)
suspend fun updateUserProfile(userId: String, request: AdminUpdateUserRequest): Result<AdminUserItem> = runCatching {
    jsonParser.decodeFromString(putJsonBody("/api/v1/admin/users/$userId/profile", Json.encodeToString(request)))
}

// ── Content Management API calls ───────────────────────────────────────────

// Lấy danh sách posts có phân trang; post_type = "VIDEO" / "IMAGE" / null (lấy tất cả)
suspend fun loadPosts(page: Int = 1, limit: Int = 10, postType: String? = null): Result<AdminPostListResponse> = runCatching {
    val typeParam = if (postType != null) "&type=$postType" else ""
    jsonParser.decodeFromString(getJson("/api/v1/admin/posts?page=$page&limit=$limit$typeParam"))
}

// Lấy chi tiết đầy đủ của một bài post theo ID
suspend fun getPostDetail(postId: String): Result<AdminPostDetail> = runCatching {
    jsonParser.decodeFromString(getJson("/api/v1/admin/posts/$postId"))
}

// Cập nhật thông tin bài post: caption, status, music_name, thumbnail_url, media_url
suspend fun updatePost(postId: String, request: AdminUpdatePostRequest): Result<AdminPostItem> = runCatching {
    jsonParser.decodeFromString(putJsonBody("/api/v1/admin/posts/$postId", Json.encodeToString(request)))
}

// Tạo bài post mới từ Admin panel (dùng URL, không upload file)
suspend fun createPost(request: AdminCreatePostRequest): Result<AdminPostItem> = runCatching {
    jsonParser.decodeFromString(postJson("/api/v1/admin/posts/create", Json.encodeToString(request)))
}

// Xóa một bài post theo ID (xóa vĩnh viễn)
suspend fun deletePost(postId: String): Result<Boolean> = runCatching {
    deleteJson("/api/v1/admin/posts/$postId")
}

// Tải danh sách users để hiển thị trong dropdown (tối đa 100 users)
suspend fun loadAllUsersForSelect(): Result<List<AdminUserItem>> = runCatching {
    jsonParser.decodeFromString<AdminUserListResponse>(
        getJson("/api/v1/admin/users?page=1&limit=100")
    ).items
}

// Upload file video/image trực tiếp, tự động tạo post trong DB
// Dùng endpoint upload sẵn có của backend (multipart/form-data)
suspend fun uploadPostFile(
    file: org.w3c.files.File,
    userId: String,
    caption: String,
    musicName: String,
    isVideo: Boolean
): Result<Unit> = runCatching {
    // Dùng dynamic để tránh type mismatch với Kotlin/JS FormData API
    val formData: dynamic = js("new FormData()")
    formData.append("file", file, file.name)
    formData.append("user_id", userId)
    if (caption.isNotBlank()) formData.append("caption", caption)
    if (musicName.isNotBlank()) formData.append("music_name", musicName)

    val endpoint = if (isVideo) "/api/v1/posts/upload/video" else "/api/v1/posts/upload/image"
    val init: dynamic = js("{}")
    init["method"] = "POST"
    init["body"] = formData
    // Không set Content-Type — browser tự thêm boundary cho multipart

    @Suppress("UNCHECKED_CAST")
    val response = window.fetch(
        "$BASE_URL$endpoint",
        init as org.w3c.fetch.RequestInit
    ).await()
    if (!response.ok) {
        val errText = response.text().await()
        throw Exception("HTTP ${response.status}: $errText")
    }
}
