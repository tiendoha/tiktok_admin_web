import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.*

@Composable
fun DashboardScreen(onUserClick: (AdminUserItem) -> Unit) {
    var stats by remember { mutableStateOf<AdminDashboardStats?>(null) }
    var users by remember { mutableStateOf<List<AdminUserItem>>(emptyList()) }
    var currentPage by remember { mutableStateOf(1) }
    var totalPages by remember { mutableStateOf(1) }
    var totalUsers by remember { mutableStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<AdminUserItem?>(null) }
    var toastMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    // Load stats khi refreshKey thay đổi (sau khi thêm user mới)
    LaunchedEffect(refreshKey) {
        loadStats()
            .onSuccess { stats = it }
            .onFailure { error = "Không tải được thống kê: ${it.message}" }
    }

    // Reload users when page or refreshKey changes
    LaunchedEffect(currentPage, refreshKey) {
        isLoading = true
        error = null
        loadUsers(currentPage)
            .onSuccess {
                users = it.items
                totalPages = it.total_pages
                totalUsers = it.total
            }
            .onFailure { error = "Không tải được danh sách người dùng: ${it.message}" }
        isLoading = false
    }

    Div(attrs = {
        style {
            padding(40.px)
        }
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
                }) { Text("Dashboard Overview") }
                P(attrs = {
                    style {
                        fontSize(14.px)
                        color(Color(Colors.TEXT_GRAY))
                        marginTop(4.px)
                    }
                }) { Text("Welcome back, Admin") }
            }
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
            StatCard(
                value = stats?.total_users?.toString() ?: "…",
                label = "Total Users",
                dotColor = Colors.BLUE,
                bgColor = Colors.BLUE_LIGHT
            )
            StatCard(
                value = stats?.new_users?.toString() ?: "…",
                label = "New Users (30 ngày)",
                dotColor = Colors.RED,
                bgColor = Colors.RED_LIGHT
            )
            StatCard(
                value = stats?.active_users?.toString() ?: "…",
                label = "Active Users",
                dotColor = Colors.GREEN,
                bgColor = Colors.GREEN_LIGHT
            )
        }

        // ── User table card ──────────────────────────────────────────────
        Div(attrs = {
            style {
                backgroundColor(Color(Colors.WHITE))
                borderRadius(12.px)
                border(1.px, LineStyle.Solid, Color(Colors.BORDER))
                padding(24.px)
            }
        }) {
            // Table header row
            Div(attrs = {
                style {
                    display(DisplayStyle.Flex)
                    justifyContent(JustifyContent.SpaceBetween)
                    alignItems(AlignItems.Center)
                    marginBottom(24.px)
                }
            }) {
                H2(attrs = {
                    style {
                        fontSize(20.px)
                        fontWeight("700")
                        color(Color(Colors.TEXT_BLACK))
                    }
                }) { Text("Recent Registered Users") }

                Div(attrs = {
                    style {
                        display(DisplayStyle.Flex)
                        alignItems(AlignItems.Center)
                        gap(12.px)
                    }
                }) {
                    P(attrs = {
                        style {
                            fontSize(13.px)
                            color(Color(Colors.TEXT_GRAY))
                        }
                    }) { Text("Total: $totalUsers users") }
                    Button(attrs = {
                        style {
                            backgroundColor(Color(Colors.BLUE))
                            color(Color(Colors.WHITE))
                            property("border", "none")
                            borderRadius(8.px)
                            padding(8.px, 16.px)
                            fontSize(13.px)
                            fontWeight("600")
                            cursor("pointer")
                        }
                        onClick { showAddDialog = true }
                    }) { Text("+ Add User") }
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
                            listOf("STT", "User Name", "Handle", "Email", "Ngày tạo", "Trạng thái", "Thao tác")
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
                                    attr("colspan", "7")
                                    style {
                                        padding(40.px)
                                        textAlign("center")
                                        color(Color(Colors.TEXT_GRAY))
                                        fontSize(14.px)
                                    }
                                }) { Text("⏳ Đang tải...") }
                            }
                        } else if (users.isEmpty()) {
                            Tr {
                                Td(attrs = {
                                    attr("colspan", "7")
                                    style {
                                        padding(40.px)
                                        textAlign("center")
                                        color(Color(Colors.TEXT_GRAY))
                                        fontSize(14.px)
                                    }
                                }) { Text("Không có người dùng nào.") }
                            }
                        } else {
                            users.forEach { user ->
                                Tr(attrs = {
                                    style {
                                        cursor("pointer")
                                    }
                                    onClick { onUserClick(user) }
                                    onMouseOver {
                                        (it.target as? org.w3c.dom.HTMLElement)
                                            ?.parentElement
                                            ?.let { row ->
                                                (row as? org.w3c.dom.HTMLElement)?.style
                                                    ?.setProperty("background", "#F9FAFB")
                                            }
                                    }
                                    onMouseOut {
                                        (it.target as? org.w3c.dom.HTMLElement)
                                            ?.parentElement
                                            ?.let { row ->
                                                (row as? org.w3c.dom.HTMLElement)?.style
                                                    ?.setProperty("background", "white")
                                            }
                                    }
                                }) {
                                    // STT
                                    TableCell(user.stt)
                                    // Name + verified
                                    Td(attrs = {
                                        style {
                                            padding(14.px, 16.px)
                                            property("border-bottom", "1px solid ${Colors.BORDER}")
                                            fontSize(14.px)
                                            color(Color(Colors.TEXT_BLACK))
                                        }
                                    }) {
                                        Div(attrs = {
                                            style {
                                                display(DisplayStyle.Flex)
                                                alignItems(AlignItems.Center)
                                                gap(6.px)
                                            }
                                        }) {
                                            Span(attrs = { style { fontWeight("600") } }) { Text(user.name) }
                                            if (user.isVerified) {
                                                Span(attrs = {
                                                    style {
                                                        color(Color(Colors.BLUE))
                                                        fontSize(12.px)
                                                    }
                                                }) { Text("✓") }
                                            }
                                        }
                                    }
                                    TableCell(user.handle)
                                    TableCell(user.email)
                                    TableCell(user.date)
                                    // Status badge
                                    Td(attrs = {
                                        style {
                                            padding(14.px, 16.px)
                                            property("border-bottom", "1px solid ${Colors.BORDER}")
                                        }
                                    }) {
                                        StatusBadgeSmall(if (user.isBanned) "Banned" else "Active", user.isBanned)
                                    }
                                    // Actions
                                    Td(attrs = {
                                        style {
                                            padding(10.px, 16.px)
                                            property("border-bottom", "1px solid ${Colors.BORDER}")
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
                                            onClick {
                                                it.stopPropagation()
                                                editingUser = user
                                            }
                                        }) { Text("Edit") }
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
                PageButton("←", currentPage > 1) {
                    if (currentPage > 1) currentPage--
                }
                P(attrs = {
                    style {
                        fontSize(14.px)
                        color(Color(Colors.TEXT_BLACK))
                        padding(0.px, 8.px)
                    }
                }) { Text("Trang $currentPage / $totalPages") }
                PageButton("→", currentPage < totalPages) {
                    if (currentPage < totalPages) currentPage++
                }
            }
        }
    }

    // ── Dialogs ────────────────────────────────────────────────────────────────
    if (showAddDialog) {
        UserFormDialog(
            existingUser = null,
            onDismiss = { showAddDialog = false },
            onSubmit = { name, username, email, bio, avatarUrl ->
                scope.launch {
                    createUser(AdminCreateUserRequest(
                        full_name = name,
                        username = username,
                        email = email,
                        bio = bio,
                        avatar_url = avatarUrl
                    )).onSuccess {
                        showAddDialog = false
                        refreshKey++
                        toastMessage = "Add User Successfully!"
                    }.onFailure {
                        error = "Lỗi thêm user: ${it.message}"
                        showAddDialog = false
                    }
                }
            }
        )
    }
    editingUser?.let { user ->
        UserFormDialog(
            existingUser = user,
            onDismiss = { editingUser = null },
            onSubmit = { name, username, email, bio, avatarUrl ->
                scope.launch {
                    updateUserProfile(user.id, AdminUpdateUserRequest(
                        full_name = name,
                        username = username,
                        email = email,
                        bio = bio,
                        avatar_url = avatarUrl
                    )).onSuccess {
                        editingUser = null
                        refreshKey++
                    }.onFailure {
                        error = "Lỗi cập nhật user: ${it.message}"
                        editingUser = null
                    }
                }
            }
        )
    }
    // Toast notification sau khi thêm user thành công
    toastMessage?.let { msg ->
        ToastNotification(msg) { toastMessage = null }
    }}

// ── User Form Dialog ──────────────────────────────────────────────────────
// Dialog dùng chung cho cả Thêm user mới và Chỉnh sửa user.
// Validation: highlight viền đỏ khi bỏ trống, kiểm tra định dạng email.

@Composable
fun UserFormDialog(
    existingUser: AdminUserItem?,
    onDismiss: () -> Unit,
    onSubmit: (name: String, username: String, email: String, bio: String, avatarUrl: String) -> Unit
) {
    var name by remember { mutableStateOf(existingUser?.name ?: "") }
    var username by remember { mutableStateOf(existingUser?.handle?.removePrefix("@") ?: "") }
    var email by remember { mutableStateOf(existingUser?.email ?: "") }
    var bio by remember { mutableStateOf(existingUser?.bio ?: "") }
    var avatarUrl by remember { mutableStateOf(existingUser?.avatarUrl ?: "") }
    var submitted by remember { mutableStateOf(false) }

    val isEditMode = existingUser != null
    val title = if (isEditMode) "Chỉnh sửa người dùng" else "Thêm người dùng mới"

    // Kiểm tra định dạng email đơn giản
    fun isValidEmail(e: String) = e.contains("@") && e.contains(".")

    val nameError = submitted && name.isBlank()
    val usernameError = submitted && username.isBlank()
    val emailEmptyError = submitted && email.isBlank()
    val emailFormatError = submitted && email.isNotBlank() && !isValidEmail(email)

    val inputStyle: org.jetbrains.compose.web.css.StyleScope.(hasError: Boolean) -> Unit = { hasError ->
        width(100.percent)
        padding(8.px, 12.px)
        borderRadius(6.px)
        border(1.px, LineStyle.Solid, Color(if (hasError) Colors.RED else Colors.BORDER))
        fontSize(14.px)
        property("box-sizing", "border-box")
        property("outline", "none")
    }

    // Backdrop
    Div(attrs = {
        style {
            position(Position.Fixed)
            top(0.px)
            left(0.px)
            width(100.percent)
            height(100.vh)
            backgroundColor(Color("rgba(0,0,0,0.5)"))
            display(DisplayStyle.Flex)
            alignItems(AlignItems.Center)
            justifyContent(JustifyContent.Center)
            property("z-index", "1000")
        }
        onClick { onDismiss() }
    }) {
        // Dialog card
        Div(attrs = {
            style {
                backgroundColor(Color(Colors.WHITE))
                borderRadius(12.px)
                padding(32.px)
                width(480.px)
                property("max-width", "90vw")
                property("box-shadow", "0 20px 60px rgba(0,0,0,0.3)")
                property("max-height", "90vh")
                property("overflow-y", "auto")
            }
            onClick { it.stopPropagation() }
        }) {
            // Header
            Div(attrs = {
                style {
                    display(DisplayStyle.Flex)
                    justifyContent(JustifyContent.SpaceBetween)
                    alignItems(AlignItems.Center)
                    marginBottom(24.px)
                }
            }) {
                H2(attrs = {
                    style {
                        fontSize(18.px)
                        fontWeight("700")
                        color(Color(Colors.TEXT_BLACK))
                    }
                }) { Text(title) }
                Button(attrs = {
                    style {
                        property("background", "none")
                        property("border", "none")
                        fontSize(20.px)
                        cursor("pointer")
                        color(Color(Colors.TEXT_GRAY))
                        padding(0.px)
                    }
                    onClick { onDismiss() }
                }) { Text("✕") }
            }

            // ── Fields ───────────────────────────────────────────────────
            FormField("Họ và tên *") {
                if (nameError) ErrorHint("Vui lòng nhập họ và tên")
                Input(InputType.Text) {
                    value(name)
                    onInput { name = it.value }
                    style { inputStyle(nameError) }
                }
            }
            FormField("Username *") {
                if (usernameError) ErrorHint("Vui lòng nhập username")
                Input(InputType.Text) {
                    value(username)
                    onInput { username = it.value }
                    style { inputStyle(usernameError) }
                }
            }
            FormField("Email *") {
                if (emailEmptyError) ErrorHint("Vui lòng nhập email")
                if (emailFormatError) ErrorHint("Email không đúng định dạng")
                Input(InputType.Email) {
                    value(email)
                    onInput { email = it.value }
                    style { inputStyle(emailEmptyError || emailFormatError) }
                }
            }
            FormField("Bio") {
                TextArea(
                    value = bio,
                    attrs = {
                        onInput { bio = it.value }
                        style {
                            width(100.percent)
                            padding(8.px, 12.px)
                            borderRadius(6.px)
                            border(1.px, LineStyle.Solid, Color(Colors.BORDER))
                            fontSize(14.px)
                            property("box-sizing", "border-box")
                            height(80.px)
                            property("resize", "vertical")
                            property("outline", "none")
                        }
                    }
                )
            }
            FormField("Avatar URL") {
                Input(InputType.Text) {
                    value(avatarUrl)
                    onInput { avatarUrl = it.value }
                    style { inputStyle(false) }
                }
            }

            // Action buttons
            Div(attrs = {
                style {
                    display(DisplayStyle.Flex)
                    justifyContent(JustifyContent.FlexEnd)
                    gap(12.px)
                    marginTop(24.px)
                }
            }) {
                Button(attrs = {
                    style {
                        padding(8.px, 20.px)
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
                        padding(8.px, 20.px)
                        borderRadius(8.px)
                        property("border", "none")
                        backgroundColor(Color(Colors.BLUE))
                        color(Color(Colors.WHITE))
                        fontSize(14.px)
                        fontWeight("600")
                        cursor("pointer")
                    }
                    onClick {
                        submitted = true
                        val emailOk = email.isNotBlank() && isValidEmail(email)
                        if (name.isNotBlank() && username.isNotBlank() && emailOk) {
                            onSubmit(name.trim(), username.trim(), email.trim(), bio.trim(), avatarUrl.trim())
                        }
                    }
                }) { Text(if (isEditMode) "Lưu thay đổi" else "+ Add User") }
            }
        }
    }
}

// Hiển thị thông báo lỗi nhỏ màu đỏ dưới nhãn field
@Composable
fun ErrorHint(msg: String) {
    P(attrs = {
        style {
            fontSize(12.px)
            color(Color(Colors.RED))
            marginBottom(4.px)
            marginTop(0.px)
        }
    }) { Text(msg) }
}

// ── Form field helper ─────────────────────────────────────────────────────

@Composable
fun FormField(label: String, content: @Composable () -> Unit) {
    val hasRequired = label.contains("*")
    val cleanLabel = label.replace(" *", "").replace("*", "").trim()
    Div(attrs = { style { marginBottom(16.px) } }) {
        Div(attrs = {
            style {
                display(DisplayStyle.Flex)
                alignItems(AlignItems.Center)
                marginBottom(6.px)
            }
        }) {
            Span(attrs = {
                style {
                    fontSize(13.px)
                    fontWeight("600")
                    color(Color(Colors.TEXT_GRAY))
                }
            }) { Text(cleanLabel) }
            if (hasRequired) {
                Span(attrs = {
                    style {
                        fontSize(13.px)
                        fontWeight("600")
                        color(Color(Colors.RED))
                        marginLeft(2.px)
                    }
                }) { Text("*") }
            }
        }
        content()
    }
}

// ── Reusable components ────────────────────────────────────────────────────

@Composable
fun StatCard(value: String, label: String, dotColor: String, bgColor: String) {
    Div(attrs = {
        style {
            backgroundColor(Color(Colors.WHITE))
            borderRadius(12.px)
            border(1.px, LineStyle.Solid, Color(Colors.BORDER))
            padding(24.px)
            property("box-shadow", "0 1px 3px rgba(0,0,0,0.05)")
        }
    }) {
        Div(attrs = {
            style {
                display(DisplayStyle.Flex)
                alignItems(AlignItems.Center)
                gap(8.px)
                marginBottom(12.px)
            }
        }) {
            Div(attrs = {
                style {
                    width(8.px)
                    height(8.px)
                    borderRadius(50.percent)
                    backgroundColor(Color(dotColor))
                }
            }) {}
            P(attrs = {
                style {
                    fontSize(13.px)
                    color(Color(Colors.TEXT_GRAY))
                    fontWeight("600")
                }
            }) { Text(label) }
        }
        P(attrs = {
            style {
                fontSize(32.px)
                fontWeight("700")
                color(Color(dotColor))
            }
        }) { Text(value) }
    }
}

@Composable
fun TableCell(text: String) {
    Td(attrs = {
        style {
            padding(14.px, 16.px)
            property("border-bottom", "1px solid ${Colors.BORDER}")
            fontSize(14.px)
            color(Color(Colors.TEXT_BLACK))
        }
    }) { Text(text) }
}

@Composable
fun StatusBadgeSmall(text: String, isBanned: Boolean) {
    val bg = if (isBanned) Colors.RED_LIGHT else Colors.GREEN_LIGHT
    val fg = if (isBanned) Colors.RED else Colors.GREEN
    Span(attrs = {
        style {
            backgroundColor(Color(bg))
            color(Color(fg))
            fontSize(12.px)
            fontWeight("600")
            padding(4.px, 10.px)
            borderRadius(100.px)
        }
    }) { Text(text) }
}

@Composable
fun PageButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Button(attrs = {
        style {
            padding(6.px, 14.px)
            borderRadius(6.px)
            border(1.px, LineStyle.Solid, Color(if (enabled) Colors.BLUE else Colors.BORDER))
            backgroundColor(Color(if (enabled) Colors.BLUE_LIGHT else Colors.WHITE))
            color(Color(if (enabled) Colors.BLUE else Colors.TEXT_GRAY))
            cursor(if (enabled) "pointer" else "default")
            fontSize(14.px)
            fontWeight("600")
        }
        if (enabled) onClick { onClick() }
    }) { Text(label) }
}

// Toast notification hiển thị dưới cùng bên phải, tự động ẩn sau 3 giây
@Composable
fun ToastNotification(message: String, onDismiss: () -> Unit) {
    LaunchedEffect(message) {
        delay(3000)
        onDismiss()
    }
    Div(attrs = {
        style {
            position(Position.Fixed)
            bottom(24.px)
            right(24.px)
            backgroundColor(Color(Colors.GREEN))
            color(Color(Colors.WHITE))
            padding(14.px, 20.px)
            borderRadius(10.px)
            fontSize(14.px)
            fontWeight("600")
            property("box-shadow", "0 4px 16px rgba(0,0,0,0.18)")
            property("z-index", "9999")
        }
    }) { Text("\u2713  $message") }
}
