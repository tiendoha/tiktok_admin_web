import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.*

// ─────────────────────────────────────────────────────────────────────────────
// ContentScreen.kt
// Màn hình quản lý nội dung (Content Management) trong Admin panel.
// Hiển thị danh sách tất cả bài post (video/image), thống kê tổng số,
// cho phép lọc theo loại, xem chi tiết, chỉnh sửa, tạo mới và xóa bài post.
//
// Shared composables (StatCard, TableCell, PageButton, ToastNotification,
// FormField, ErrorHint) được định nghĩa trong DashboardScreen.kt.
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun ContentScreen() {
    var posts by remember { mutableStateOf<List<AdminPostItem>>(emptyList()) }
    var currentPage by remember { mutableStateOf(1) }
    var totalPages by remember { mutableStateOf(1) }
    var totalPosts by remember { mutableStateOf(0) }
    var totalVideos by remember { mutableStateOf(0) }
    var totalImages by remember { mutableStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedType by remember { mutableStateOf<String?>(null) }  // null = All
    var refreshKey by remember { mutableStateOf(0) }
    var toastMessage by remember { mutableStateOf<String?>(null) }
    var confirmDeleteId by remember { mutableStateOf<String?>(null) }
    // Edit dialog state
    var editingPost by remember { mutableStateOf<AdminPostItem?>(null) }
    // Create dialog state
    var showCreateDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Load posts khi trang, filter hoặc refresh thay đổi
    LaunchedEffect(currentPage, selectedType, refreshKey) {
        isLoading = true
        error = null
        loadPosts(currentPage, postType = selectedType)
            .onSuccess { resp ->
                posts = resp.items
                totalPages = resp.total_pages
                totalPosts = resp.total
            }
            .onFailure { error = "Không tải được danh sách post: ${it.message}" }
        isLoading = false
    }

    // Load tổng số video/image (2 request song song khi load lần đầu hoặc refresh)
    LaunchedEffect(refreshKey) {
        loadPosts(1, limit = 1, postType = "VIDEO")
            .onSuccess { totalVideos = it.total }
        loadPosts(1, limit = 1, postType = "IMAGE")
            .onSuccess { totalImages = it.total }
    }

    Div(attrs = {
        style { padding(40.px) }
    }) {

        // ── Top bar ──────────────────────────────────────────────────────
        Div(attrs = {
            style {
                display(DisplayStyle.Flex)
                justifyContent(JustifyContent.SpaceBetween)
                alignItems(AlignItems.Center)
                marginBottom(40.px)
            }
        }) {
            Div {
                H1(attrs = {
                    style {
                        fontSize(28.px)
                        fontWeight("700")
                        color(Color(Colors.TEXT_BLACK))
                    }
                }) { Text("Content Management") }
                P(attrs = {
                    style {
                        fontSize(14.px)
                        color(Color(Colors.TEXT_GRAY))
                        marginTop(4.px)
                    }
                }) { Text("Quản lý tất cả bài post của người dùng") }
            }

            // Nút Create Post
            Button(attrs = {
                style {
                    backgroundColor(Color(Colors.BLUE))
                    color(Color(Colors.WHITE))
                    property("border", "none")
                    borderRadius(8.px)
                    padding(10.px, 20.px)
                    fontSize(14.px)
                    fontWeight("600")
                    cursor("pointer")
                }
                onClick { showCreateDialog = true }
            }) { Text("＋  Tạo Post") }
        }

        // ── Stat cards ───────────────────────────────────────────────────
        Div(attrs = {
            style {
                display(DisplayStyle.Grid)
                property("grid-template-columns", "repeat(3, 1fr)")
                gap(24.px)
                marginBottom(40.px)
            }
        }) {
            StatCard(value = totalPosts.toString(),  label = "Total Posts", dotColor = Colors.BLUE,  bgColor = Colors.BLUE_LIGHT)
            StatCard(value = totalVideos.toString(), label = "Videos",      dotColor = Colors.RED,   bgColor = Colors.RED_LIGHT)
            StatCard(value = totalImages.toString(), label = "Images",      dotColor = Colors.GREEN, bgColor = Colors.GREEN_LIGHT)
        }

        // ── Content table card ───────────────────────────────────────────
        Div(attrs = {
            style {
                backgroundColor(Color(Colors.WHITE))
                borderRadius(12.px)
                border(1.px, LineStyle.Solid, Color(Colors.BORDER))
                padding(24.px)
            }
        }) {
            // Header row with filter buttons
            Div(attrs = {
                style {
                    display(DisplayStyle.Flex)
                    justifyContent(JustifyContent.SpaceBetween)
                    alignItems(AlignItems.Center)
                    marginBottom(20.px)
                }
            }) {
                H2(attrs = {
                    style {
                        fontSize(20.px)
                        fontWeight("700")
                        color(Color(Colors.TEXT_BLACK))
                    }
                }) { Text("All Posts") }

                // Filter buttons: All / Video / Image
                Div(attrs = {
                    style {
                        display(DisplayStyle.Flex)
                        gap(8.px)
                        alignItems(AlignItems.Center)
                    }
                }) {
                    P(attrs = {
                        style { fontSize(13.px); color(Color(Colors.TEXT_GRAY)) }
                    }) { Text("Total: $totalPosts posts") }

                    listOf(null to "All", "VIDEO" to "Video", "IMAGE" to "Image").forEach { (type, label) ->
                        val isActive = selectedType == type
                        Button(attrs = {
                            style {
                                padding(6.px, 14.px)
                                borderRadius(20.px)
                                border(1.px, LineStyle.Solid, Color(if (isActive) Colors.BLUE else Colors.BORDER))
                                backgroundColor(Color(if (isActive) Colors.BLUE else Colors.WHITE))
                                color(Color(if (isActive) Colors.WHITE else Colors.TEXT_GRAY))
                                fontSize(13.px)
                                fontWeight(if (isActive) "600" else "400")
                                cursor("pointer")
                            }
                            onClick {
                                selectedType = type
                                currentPage = 1
                            }
                        }) { Text(label) }
                    }
                }
            }

            // Error banner
            error?.let { msg ->
                Div(attrs = {
                    style {
                        backgroundColor(Color(Colors.RED_LIGHT))
                        border(1.px, LineStyle.Solid, Color(Colors.RED))
                        borderRadius(8.px)
                        padding(12.px)
                        marginBottom(16.px)
                        color(Color(Colors.RED))
                        fontSize(14.px)
                    }
                }) { Text(msg) }
            }

            // Table
            Div(attrs = {
                style {
                    border(1.px, LineStyle.Solid, Color(Colors.BORDER))
                    borderRadius(8.px)
                    overflow("hidden")
                }
            }) {
                Table(attrs = {
                    style {
                        width(100.percent)
                        property("border-collapse", "collapse")
                    }
                }) {
                    Thead {
                        Tr(attrs = {
                            style { backgroundColor(Color(Colors.HEADER_BG)) }
                        }) {
                            listOf("STT", "Caption", "Author", "Type", "Status", "Likes", "Comments", "Ngày đăng", "Thao tác")
                                .forEach { header ->
                                    Th(attrs = {
                                        style {
                                            padding(14.px, 16.px)
                                            textAlign("left")
                                            fontSize(12.px)
                                            fontWeight("700")
                                            color(Color(Colors.TEXT_GRAY))
                                            property("text-transform", "uppercase")
                                            property("letter-spacing", "0.05em")
                                            property("border-bottom", "1px solid ${Colors.BORDER}")
                                        }
                                    }) { Text(header) }
                                }
                        }
                    }
                    Tbody {
                        if (isLoading) {
                            Tr {
                                Td(attrs = {
                                    attr("colspan", "9")
                                    style {
                                        padding(40.px)
                                        textAlign("center")
                                        color(Color(Colors.TEXT_GRAY))
                                        fontSize(14.px)
                                    }
                                }) { Text("⏳ Đang tải...") }
                            }
                        } else if (posts.isEmpty()) {
                            Tr {
                                Td(attrs = {
                                    attr("colspan", "9")
                                    style {
                                        padding(40.px)
                                        textAlign("center")
                                        color(Color(Colors.TEXT_GRAY))
                                        fontSize(14.px)
                                    }
                                }) { Text("Không có bài post nào.") }
                            }
                        } else {
                            posts.forEach { post ->
                                Tr {
                                    TableCell(post.stt)
                                    // Caption (truncate nếu quá dài)
                                    Td(attrs = {
                                        style {
                                            padding(14.px, 16.px)
                                            property("border-bottom", "1px solid ${Colors.BORDER}")
                                            fontSize(14.px)
                                            color(Color(Colors.TEXT_BLACK))
                                            property("max-width", "200px")
                                            property("white-space", "nowrap")
                                            property("overflow", "hidden")
                                            property("text-overflow", "ellipsis")
                                        }
                                    }) { Text(post.caption.ifBlank { "(no caption)" }) }
                                    // Author
                                    Td(attrs = {
                                        style {
                                            padding(14.px, 16.px)
                                            property("border-bottom", "1px solid ${Colors.BORDER}")
                                            fontSize(14.px)
                                            color(Color(Colors.BLUE))
                                            fontWeight("500")
                                        }
                                    }) { Text(post.username) }
                                    // Type badge
                                    Td(attrs = {
                                        style {
                                            padding(14.px, 16.px)
                                            property("border-bottom", "1px solid ${Colors.BORDER}")
                                        }
                                    }) {
                                        val isVideo = post.type == "VIDEO"
                                        Span(attrs = {
                                            style {
                                                backgroundColor(Color(if (isVideo) Colors.BLUE_LIGHT else Colors.GREEN_LIGHT))
                                                color(Color(if (isVideo) Colors.BLUE else Colors.GREEN))
                                                fontSize(12.px)
                                                fontWeight("600")
                                                padding(3.px, 10.px)
                                                borderRadius(100.px)
                                            }
                                        }) { Text(post.type) }
                                    }
                                    // Status badge
                                    Td(attrs = {
                                        style {
                                            padding(14.px, 16.px)
                                            property("border-bottom", "1px solid ${Colors.BORDER}")
                                        }
                                    }) {
                                        val (bg, fg) = when (post.status) {
                                            "READY"      -> Colors.GREEN_LIGHT to Colors.GREEN
                                            "PROCESSING" -> Colors.ORANGE_LIGHT to Colors.ORANGE
                                            else         -> Colors.RED_LIGHT to Colors.RED
                                        }
                                        Span(attrs = {
                                            style {
                                                backgroundColor(Color(bg))
                                                color(Color(fg))
                                                fontSize(12.px)
                                                fontWeight("600")
                                                padding(3.px, 10.px)
                                                borderRadius(100.px)
                                            }
                                        }) { Text(post.status) }
                                    }
                                    TableCell(post.like_count.toString())
                                    TableCell(post.comment_count.toString())
                                    TableCell(post.date)
                                    // Action buttons: Edit + Delete
                                    Td(attrs = {
                                        style {
                                            padding(10.px, 16.px)
                                            property("border-bottom", "1px solid ${Colors.BORDER}")
                                        }
                                    }) {
                                        Div(attrs = {
                                            style {
                                                display(DisplayStyle.Flex)
                                                gap(6.px)
                                            }
                                        }) {
                                            Button(attrs = {
                                                style {
                                                    backgroundColor(Color(Colors.BLUE_LIGHT))
                                                    border(1.px, LineStyle.Solid, Color(Colors.BLUE))
                                                    color(Color(Colors.BLUE))
                                                    borderRadius(6.px)
                                                    padding(4.px, 10.px)
                                                    cursor("pointer")
                                                    fontSize(12.px)
                                                    fontWeight("600")
                                                }
                                                onClick { editingPost = post }
                                            }) { Text("Edit") }

                                            Button(attrs = {
                                                style {
                                                    backgroundColor(Color(Colors.RED_LIGHT))
                                                    border(1.px, LineStyle.Solid, Color(Colors.RED))
                                                    color(Color(Colors.RED))
                                                    borderRadius(6.px)
                                                    padding(4.px, 10.px)
                                                    cursor("pointer")
                                                    fontSize(12.px)
                                                    fontWeight("600")
                                                }
                                                onClick { confirmDeleteId = post.id }
                                            }) { Text("Delete") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Pagination
            Div(attrs = {
                style {
                    display(DisplayStyle.Flex)
                    justifyContent(JustifyContent.FlexEnd)
                    alignItems(AlignItems.Center)
                    gap(8.px)
                    marginTop(20.px)
                }
            }) {
                PageButton("←", currentPage > 1) { if (currentPage > 1) currentPage-- }
                P(attrs = {
                    style {
                        fontSize(14.px)
                        color(Color(Colors.TEXT_BLACK))
                        padding(0.px, 8.px)
                    }
                }) { Text("Trang $currentPage / $totalPages") }
                PageButton("→", currentPage < totalPages) { if (currentPage < totalPages) currentPage++ }
            }
        }
    }

    // ── Edit Post Dialog ─────────────────────────────────────────────────────
    editingPost?.let { post ->
        EditPostDialog(
            post = post,
            onConfirm = { request ->
                editingPost = null
                scope.launch {
                    updatePost(post.id, request)
                        .onSuccess {
                            toastMessage = "Cập nhật bài post thành công"
                            refreshKey++
                        }
                        .onFailure { error = "Lỗi cập nhật post: ${it.message}" }
                }
            },
            onDismiss = { editingPost = null }
        )
    }

    // ── Create Post Dialog ───────────────────────────────────────────────────
    if (showCreateDialog) {
        CreatePostDialog(
            onSubmit = { userId, caption, type, musicName, file ->
                showCreateDialog = false
                scope.launch {
                    uploadPostFile(
                        file = file,
                        userId = userId,
                        caption = caption,
                        musicName = musicName,
                        isVideo = type == "VIDEO"
                    ).onSuccess {
                        toastMessage = "Tạo bài post thành công"
                        refreshKey++
                    }.onFailure { e ->
                        error = when {
                            e.message?.contains("404") == true -> "Lỗi: User không tồn tại"
                            e.message?.contains("422") == true -> "Lỗi: File không đúng định dạng"
                            else -> "Lỗi tạo post: ${e.message}"
                        }
                    }
                }
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    // ── Confirm delete dialog ────────────────────────────────────────────────
    confirmDeleteId?.let { postId ->
        ContentConfirmDeleteDialog(
            message = "Bạn có chắc muốn xóa bài post #$postId? Hành động này không thể hoàn tác.",
            onConfirm = {
                confirmDeleteId = null
                scope.launch {
                    deletePost(postId)
                        .onSuccess {
                            toastMessage = "Đã xóa bài post thành công"
                            refreshKey++
                        }
                        .onFailure { error = "Lỗi xóa post: ${it.message}" }
                }
            },
            onDismiss = { confirmDeleteId = null }
        )
    }

    // Toast notification
    toastMessage?.let { msg ->
        ToastNotification(msg) { toastMessage = null }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// ── Edit Post Dialog ──────────────────────────────────────────────────────────
// Dialog cho phép admin chỉnh sửa caption, status, music_name của bài post
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun EditPostDialog(
    post: AdminPostItem,
    onConfirm: (AdminUpdatePostRequest) -> Unit,
    onDismiss: () -> Unit
) {
    var caption by remember { mutableStateOf(post.caption) }
    var statusValue by remember { mutableStateOf(post.status) }
    var musicName by remember { mutableStateOf("") }
    var mediaUrl by remember { mutableStateOf(post.media_url) }
    var thumbnailUrl by remember { mutableStateOf(post.thumbnail_url) }

    ContentModalOverlay(onDismiss) {
        // Header
        Div(attrs = {
            style {
                display(DisplayStyle.Flex)
                justifyContent(JustifyContent.SpaceBetween)
                alignItems(AlignItems.Center)
                marginBottom(20.px)
            }
        }) {
            Div {
                H2(attrs = {
                    style {
                        fontSize(20.px)
                        fontWeight("700")
                        color(Color(Colors.TEXT_BLACK))
                    }
                }) { Text("Chỉnh sửa Post") }
                P(attrs = {
                    style { fontSize(13.px); color(Color(Colors.TEXT_GRAY)); marginTop(2.px) }
                }) { Text("ID: ${post.id} · ${post.username}") }
            }
            Button(attrs = {
                style {
                    property("background", "none")
                    property("border", "none")
                    fontSize(20.px)
                    cursor("pointer")
                    color(Color(Colors.TEXT_GRAY))
                }
                onClick { onDismiss() }
            }) { Text("✕") }
        }

        // Caption
        FormField("Caption") {
            Input(InputType.Text) {
                value(caption)
                onInput { caption = it.value }
                style { contentInputStyle(false) }
                attr("placeholder", "Nội dung mô tả bài post")
            }
        }

        // Status dropdown
        FormField("Status") {
            Select(attrs = {
                style { contentInputStyle(false) }
                onChange { event -> statusValue = event.value ?: "READY" }
            }) {
                listOf("READY" to "✅ READY", "PROCESSING" to "⏳ PROCESSING", "FAILED" to "❌ FAILED").forEach { (v, label) ->
                    Option(v, attrs = { if (v == statusValue) attr("selected", "") }) { Text(label) }
                }
            }
        }

        // Music Name
        FormField("Music Name (để trống = giữ nguyên)") {
            Input(InputType.Text) {
                value(musicName)
                onInput { musicName = it.value }
                style { contentInputStyle(false) }
                attr("placeholder", "Original Sound")
            }
        }

        // Media URL
        FormField("Media URL (để trống = giữ nguyên)") {
            Input(InputType.Text) {
                value(mediaUrl)
                onInput { mediaUrl = it.value }
                style { contentInputStyle(false) }
                attr("placeholder", "https://...")
            }
        }

        // Thumbnail URL
        FormField("Thumbnail URL (để trống = giữ nguyên)") {
            Input(InputType.Text) {
                value(thumbnailUrl)
                onInput { thumbnailUrl = it.value }
                style { contentInputStyle(false) }
                attr("placeholder", "https://...")
            }
        }

        // Buttons
        ContentDialogActions(
            onDismiss = onDismiss,
            onConfirm = {
                onConfirm(AdminUpdatePostRequest(
                    caption = caption.ifBlank { null },
                    status = statusValue,
                    music_name = musicName.ifBlank { null },
                    media_url = mediaUrl.ifBlank { null },
                    thumbnail_url = thumbnailUrl.ifBlank { null }
                ))
            },
            confirmLabel = "Lưu thay đổi",
            confirmColor = Colors.BLUE
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// ── Create Post Dialog ────────────────────────────────────────────────────────
// Dialog cho phép admin tạo bài post mới:
//   - Chọn user từ dropdown (tải từ API)
//   - Chọn loại post: Video / Image
//   - Chọn file từ máy để upload
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun CreatePostDialog(
    onSubmit: (userId: String, caption: String, type: String, musicName: String, file: org.w3c.files.File) -> Unit,
    onDismiss: () -> Unit
) {
    // Form state
    var selectedUserId by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var typeValue by remember { mutableStateOf("VIDEO") }
    var musicName by remember { mutableStateOf("Original Sound") }
    var selectedFile by remember { mutableStateOf<org.w3c.files.File?>(null) }
    var selectedFileName by remember { mutableStateOf("") }

    // User list state
    var users by remember { mutableStateOf<List<AdminUserItem>>(emptyList()) }
    var usersLoading by remember { mutableStateOf(true) }
    var usersError by remember { mutableStateOf("") }

    var submitted by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val userError = submitted && selectedUserId.isBlank()
    val fileError = submitted && selectedFile == null

    // Tải danh sách users khi dialog mở
    LaunchedEffect(Unit) {
        usersLoading = true
        loadAllUsersForSelect()
            .onSuccess { list ->
                users = list
                if (list.isNotEmpty()) selectedUserId = list.first().id
            }
            .onFailure { usersError = "Không tải được danh sách user" }
        usersLoading = false
    }

    // Reset file khi đổi loại post
    LaunchedEffect(typeValue) {
        selectedFile = null
        selectedFileName = ""
    }

    ContentModalOverlay(onDismiss) {
        // Header
        Div(attrs = {
            style {
                display(DisplayStyle.Flex)
                justifyContent(JustifyContent.SpaceBetween)
                alignItems(AlignItems.Center)
                marginBottom(8.px)
            }
        }) {
            H2(attrs = {
                style {
                    fontSize(20.px)
                    fontWeight("700")
                    color(Color(Colors.TEXT_BLACK))
                }
            }) { Text("Tạo Post Mới") }
            Button(attrs = {
                style {
                    property("background", "none")
                    property("border", "none")
                    fontSize(20.px)
                    cursor("pointer")
                    color(Color(Colors.TEXT_GRAY))
                }
                onClick { onDismiss() }
            }) { Text("✕") }
        }

        P(attrs = {
            style {
                fontSize(13.px)
                color(Color(Colors.TEXT_GRAY))
                marginBottom(24.px)
            }
        }) { Text("Upload video/ảnh từ máy của bạn để tạo bài post mới.") }

        // ── Chọn tác giả (dropdown) ───────────────────────────────────────────
        FormField("Tác giả *") {
            if (userError) ErrorHint("Vui lòng chọn tác giả")
            when {
                usersLoading -> P(attrs = {
                    style { fontSize(13.px); color(Color(Colors.TEXT_GRAY)); padding(10.px, 0.px) }
                }) { Text("⏳ Đang tải danh sách user...") }

                usersError.isNotBlank() -> P(attrs = {
                    style { fontSize(13.px); color(Color(Colors.RED)); padding(10.px, 0.px) }
                }) { Text(usersError) }

                else -> Select(attrs = {
                    style { contentInputStyle(userError) }
                    onChange { event -> selectedUserId = event.value ?: "" }
                }) {
                    users.forEach { user ->
                        Option(user.id, attrs = {
                            if (user.id == selectedUserId) attr("selected", "")
                        }) { Text("${user.name}  (${user.handle})") }
                    }
                }
            }
        }

        // ── Caption ───────────────────────────────────────────────────────────
        FormField("Caption") {
            Input(InputType.Text) {
                value(caption)
                onInput { caption = it.value }
                style { contentInputStyle(false) }
                attr("placeholder", "Nội dung mô tả bài post")
            }
        }

        // ── Loại post (không có emoji) ────────────────────────────────────────
        FormField("Loại Post") {
            Select(attrs = {
                style { contentInputStyle(false) }
                onChange { event -> typeValue = event.value ?: "VIDEO" }
            }) {
                listOf("VIDEO" to "Video", "IMAGE" to "Image").forEach { (v, label) ->
                    Option(v, attrs = { if (v == typeValue) attr("selected", "") }) { Text(label) }
                }
            }
        }

        // ── Chọn file từ máy ─────────────────────────────────────────────────
        FormField(if (typeValue == "VIDEO") "File Video *" else "File Ảnh *") {
            if (fileError) ErrorHint("Vui lòng chọn file")

            // Hiển thị tên file đã chọn
            if (selectedFileName.isNotBlank()) {
                Div(attrs = {
                    style {
                        display(DisplayStyle.Flex)
                        alignItems(AlignItems.Center)
                        gap(8.px)
                        padding(8.px, 12.px)
                        backgroundColor(Color(Colors.BLUE_LIGHT))
                        borderRadius(6.px)
                        marginBottom(8.px)
                        border(1.px, LineStyle.Solid, Color(Colors.BLUE))
                    }
                }) {
                    Span(attrs = { style { fontSize(16.px) } }) {
                        Text(if (typeValue == "VIDEO") "🎬" else "🖼️")
                    }
                    Span(attrs = {
                        style {
                            fontSize(13.px)
                            color(Color(Colors.BLUE))
                            fontWeight("500")
                            property("flex", "1")
                            property("overflow", "hidden")
                            property("white-space", "nowrap")
                            property("text-overflow", "ellipsis")
                        }
                    }) { Text(selectedFileName) }
                    Button(attrs = {
                        style {
                            property("background", "none")
                            property("border", "none")
                            color(Color(Colors.TEXT_GRAY))
                            cursor("pointer")
                            fontSize(14.px)
                            padding(0.px)
                        }
                        onClick {
                            selectedFile = null
                            selectedFileName = ""
                        }
                    }) { Text("✕") }
                }
            }

            // File picker button (hidden native input + styled label)
            Div(attrs = {
                style {
                    position(Position.Relative)
                    display(DisplayStyle.InlineBlock)
                    width(100.percent)
                }
            }) {
                // Hidden file input
                Input(type = InputType.File, attrs = {
                    attr("accept", if (typeValue == "VIDEO") "video/*" else "image/*")
                    id("file-input-post")
                    style {
                        position(Position.Absolute)
                        property("opacity", "0")
                        width(100.percent)
                        height(100.percent)
                        top(0.px)
                        left(0.px)
                        property("cursor", "pointer")
                    }
                    onChange { event ->
                        val input = event.target.asDynamic()
                        val files = input.files
                        if (files != null && files.length.unsafeCast<Int>() > 0) {
                            val file = files.item(0).unsafeCast<org.w3c.files.File>()
                            selectedFile = file
                            selectedFileName = file.name
                        }
                    }
                })
                // Styled label acting as button
                Div(attrs = {
                    style {
                        width(100.percent)
                        padding(10.px, 14.px)
                        borderRadius(8.px)
                        border(1.px, LineStyle.Dashed, Color(if (fileError && selectedFile == null) Colors.RED else Colors.BLUE))
                        backgroundColor(Color(if (fileError && selectedFile == null) Colors.RED_LIGHT else Colors.BLUE_LIGHT))
                        color(Color(Colors.BLUE))
                        fontSize(14.px)
                        fontWeight("500")
                        textAlign("center")
                        cursor("pointer")
                        property("box-sizing", "border-box")
                        property("user-select", "none")
                    }
                }) {
                    Text(if (selectedFileName.isBlank()) "📁  Chọn ${if (typeValue == "VIDEO") "video" else "ảnh"} từ máy..." else "📁  Đổi file")
                }
            }
        }

        // ── Music Name ────────────────────────────────────────────────────────
        FormField("Music Name") {
            Input(InputType.Text) {
                value(musicName)
                onInput { musicName = it.value }
                style { contentInputStyle(false) }
                attr("placeholder", "Original Sound")
            }
        }

        // ── Buttons ───────────────────────────────────────────────────────────
        ContentDialogActions(
            onDismiss = onDismiss,
            onConfirm = {
                submitted = true
                val file = selectedFile
                if (selectedUserId.isBlank() || file == null) return@ContentDialogActions
                onSubmit(selectedUserId, caption, typeValue, musicName.ifBlank { "Original Sound" }, file)
            },
            confirmLabel = "Tạo Post",
            confirmColor = Colors.BLUE
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// ── Confirm Delete Dialog ─────────────────────────────────────────────────────
// Dùng prefix "Content" để tránh trùng với các dialog khác trong project
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun ContentConfirmDeleteDialog(message: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ContentModalOverlay(onDismiss) {
        H2(attrs = {
            style {
                fontSize(18.px)
                fontWeight("700")
                color(Color(Colors.TEXT_BLACK))
                marginBottom(12.px)
            }
        }) { Text("Xác nhận xóa") }
        P(attrs = {
            style {
                fontSize(14.px)
                color(Color(Colors.TEXT_GRAY))
                marginBottom(24.px)
                property("line-height", "1.6")
            }
        }) { Text(message) }
        ContentDialogActions(
            onDismiss = onDismiss,
            onConfirm = onConfirm,
            confirmLabel = "Xóa",
            confirmColor = Colors.RED
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// ── Local helper composables (content-specific, prefixed to avoid conflicts) ──
// ─────────────────────────────────────────────────────────────────────────────

// Modal overlay với nền tối và card trắng giữa màn hình
@Composable
fun ContentModalOverlay(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Div(attrs = {
        style {
            position(Position.Fixed)
            top(0.px); left(0.px)
            width(100.percent); height(100.vh)
            backgroundColor(Color("rgba(0,0,0,0.5)"))
            display(DisplayStyle.Flex)
            alignItems(AlignItems.Center)
            justifyContent(JustifyContent.Center)
            property("z-index", "1000")
        }
        onClick { onDismiss() }
    }) {
        Div(attrs = {
            style {
                backgroundColor(Color(Colors.WHITE))
                borderRadius(16.px)
                padding(36.px)
                width(520.px)
                property("max-width", "94vw")
                property("max-height", "90vh")
                property("overflow-y", "auto")
                property("box-shadow", "0 20px 60px rgba(0,0,0,0.3)")
            }
            onClick { it.stopPropagation() }
        }) {
            content()
        }
    }
}

// OK/Cancel row cho dialog
@Composable
fun ContentDialogActions(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmLabel: String = "Xác nhận",
    confirmColor: String = Colors.BLUE
) {
    Div(attrs = {
        style {
            display(DisplayStyle.Flex)
            justifyContent(JustifyContent.FlexEnd)
            gap(12.px)
            marginTop(8.px)
        }
    }) {
        Button(attrs = {
            style {
                padding(9.px, 22.px)
                borderRadius(8.px)
                border(1.px, LineStyle.Solid, Color(Colors.BORDER))
                backgroundColor(Color(Colors.WHITE))
                color(Color(Colors.TEXT_BLACK))
                fontSize(14.px)
                cursor("pointer")
            }
            onClick { onDismiss() }
        }) { Text("Hủy") }
        Button(attrs = {
            style {
                padding(9.px, 22.px)
                borderRadius(8.px)
                property("border", "none")
                backgroundColor(Color(confirmColor))
                color(Color(Colors.WHITE))
                fontSize(14.px)
                fontWeight("600")
                cursor("pointer")
            }
            onClick { onConfirm() }
        }) { Text(confirmLabel) }
    }
}

// Inline style cho input/select trong các dialog của ContentScreen
private fun StyleScope.contentInputStyle(hasError: Boolean) {
    width(100.percent)
    padding(10.px, 14.px)
    borderRadius(8.px)
    border(1.px, LineStyle.Solid, Color(if (hasError) Colors.RED else Colors.BORDER))
    fontSize(14.px)
    property("box-sizing", "border-box")
    property("outline", "none")
    property("font-family", "inherit")
}
