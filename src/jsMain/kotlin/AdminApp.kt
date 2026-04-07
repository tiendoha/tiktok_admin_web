import androidx.compose.runtime.*
import kotlinx.browser.localStorage
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.*

// ── Root App ───────────────────────────────────────────────────────────────

@Composable
fun AdminApp() {
    // Khôi phục trạng thái đăng nhập từ localStorage khi tải lại trang
    var screen by remember {
        mutableStateOf(
            if (localStorage.getItem("admin_logged_in") == "true") Screen.DASHBOARD
            else Screen.LOGIN
        )
    }
    var selectedUser by remember { mutableStateOf<AdminUserItem?>(null) }

    when (screen) {
        Screen.LOGIN -> LoginScreen(onLoginSuccess = {
            localStorage.setItem("admin_logged_in", "true")
            screen = Screen.DASHBOARD
        })
        else -> Div(attrs = {
            style {
                display(DisplayStyle.Flex)
                height(100.vh)
                backgroundColor(Color(Colors.BG))
                overflow("hidden")
            }
        }) {
            AdminSidebar(
                currentScreen = screen,
                onDashboardClick = { screen = Screen.DASHBOARD },
                onContentClick = { screen = Screen.CONTENT },
                onLogout = {
                    localStorage.removeItem("admin_logged_in")
                    screen = Screen.LOGIN
                }
            )

            Div(attrs = {
                style {
                    property("flex", "1")
                    property("overflow-y", "auto")
                    height(100.vh)
                }
            }) {
                when (screen) {
                    Screen.DASHBOARD -> DashboardScreen(
                        onUserClick = {
                            selectedUser = it
                            screen = Screen.USER_DETAIL
                        }
                    )
                    Screen.USER_DETAIL -> {
                        selectedUser?.let { user ->
                            UserDetailScreen(
                                user = user,
                                onBack = { screen = Screen.DASHBOARD }
                            )
                        }
                    }
                    Screen.CONTENT -> ContentScreen()
                    else -> {}
                }
            }
        }
    }
}

// ── Sidebar ────────────────────────────────────────────────────────────────

@Composable
fun AdminSidebar(currentScreen: Screen, onDashboardClick: () -> Unit, onContentClick: () -> Unit, onLogout: () -> Unit) {
    Div(attrs = {
        style {
            width(260.px)
            height(100.vh)
            backgroundColor(Color(Colors.SIDEBAR_BG))
            display(DisplayStyle.Flex)
            flexDirection(FlexDirection.Column)
            position(Position.Sticky)
            top(0.px)
            property("flex-shrink", "0")
        }
    }) {
        // Logo area
        Div(attrs = {
            style {
                padding(24.px)
                property("border-bottom", "1px solid rgba(255,255,255,0.1)")
                display(DisplayStyle.Flex)
                alignItems(AlignItems.Center)
                gap(12.px)
            }
        }) {
            Div(attrs = {
                style {
                    width(38.px)
                    height(38.px)
                    backgroundColor(Color(Colors.BLUE))
                    borderRadius(10.px)
                    display(DisplayStyle.Flex)
                    alignItems(AlignItems.Center)
                    justifyContent(JustifyContent.Center)
                    property("flex-shrink", "0")
                }
            }) {
                Span(attrs = {
                    style {
                        color(Color(Colors.WHITE))
                        fontSize(20.px)
                        fontWeight("bold")
                    }
                }) { Text("A") }
            }
            Div {
                P(attrs = {
                    style {
                        color(Color(Colors.WHITE))
                        fontWeight("700")
                        fontSize(15.px)
                    }
                }) { Text("TikTok Admin") }
                P(attrs = {
                    style {
                        color(Color(Colors.SIDEBAR_TEXT))
                        fontSize(12.px)
                        marginTop(2.px)
                    }
                }) { Text("Management Panel") }
            }
        }

        // Nav
        Div(attrs = {
            style {
                padding(16.px)
                property("flex", "1")
            }
        }) {
            SidebarItem(
                label = "User Management",
                isSelected = currentScreen == Screen.DASHBOARD || currentScreen == Screen.USER_DETAIL,
                onClick = onDashboardClick
            )
            SidebarItem(
                label = "Content Management",
                isSelected = currentScreen == Screen.CONTENT,
                onClick = onContentClick
            )
        }

        // Logout + footer
        Div(attrs = {
            style {
                padding(16.px)
                property("border-top", "1px solid rgba(255,255,255,0.1)")
            }
        }) {
            Div(attrs = {
                style {
                    display(DisplayStyle.Flex)
                    alignItems(AlignItems.Center)
                    gap(8.px)
                    padding(10.px, 12.px)
                    borderRadius(8.px)
                    cursor("pointer")
                    property("background", "rgba(239,68,68,0.15)")
                }
                onClick { onLogout() }
            }) {
                Span(attrs = {
                    style {
                        color(Color(Colors.RED))
                        fontSize(14.px)
                        fontWeight("600")
                    }
                }) { Text("Logout") }
            }
            P(attrs = {
                style {
                    color(Color(Colors.SIDEBAR_TEXT))
                    fontSize(11.px)
                    textAlign("center")
                    marginTop(12.px)
                }
            }) { Text("TikTok Clone Admin v1.0") }
        }
    }
}

@Composable
fun SidebarItem(label: String, isSelected: Boolean, onClick: () -> Unit) {
    Div(attrs = {
        style {
            display(DisplayStyle.Flex)
            alignItems(AlignItems.Center)
            padding(12.px)
            borderRadius(8.px)
            cursor("pointer")
            if (isSelected) backgroundColor(Color(Colors.SIDEBAR_ACTIVE))
            else property("background", "transparent")
        }
        onClick { onClick() }
    }) {
        Span(attrs = {
            style {
                fontSize(14.px)
                color(Color(if (isSelected) Colors.SIDEBAR_TEXT_ACTIVE else Colors.SIDEBAR_TEXT))
                fontWeight(if (isSelected) "600" else "400")
            }
        }) { Text(label) }
    }
}

// ── Login Screen ───────────────────────────────────────────────────────────

@Composable
fun LoginScreen(onLoginSuccess: () -> Unit) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var submitted by remember { mutableStateOf(false) }

    // Thông tin đăng nhập admin cố định — nên đổi sang gọi API thực trong môi trường production
    val ADMIN_USERNAME = "admin"
    val ADMIN_PASSWORD = "admin123"

    val nameBorderColor = if (submitted && username.isBlank()) Colors.RED else Colors.BORDER
    val passBorderColor = if (submitted && password.isBlank()) Colors.RED else Colors.BORDER

    Div(attrs = {
        style {
            width(100.percent)
            height(100.vh)
            backgroundColor(Color(Colors.SIDEBAR_BG))
            display(DisplayStyle.Flex)
            alignItems(AlignItems.Center)
            justifyContent(JustifyContent.Center)
        }
    }) {
        Div(attrs = {
            style {
                backgroundColor(Color(Colors.WHITE))
                borderRadius(16.px)
                padding(48.px)
                width(400.px)
                property("max-width", "90vw")
                property("box-shadow", "0 25px 60px rgba(0,0,0,0.4)")
            }
        }) {
            // Header
            Div(attrs = {
                style {
                    display(DisplayStyle.Flex)
                    alignItems(AlignItems.Center)
                    gap(12.px)
                    marginBottom(32.px)
                }
            }) {
                Div(attrs = {
                    style {
                        width(44.px)
                        height(44.px)
                        backgroundColor(Color(Colors.BLUE))
                        borderRadius(12.px)
                        display(DisplayStyle.Flex)
                        alignItems(AlignItems.Center)
                        justifyContent(JustifyContent.Center)
                    }
                }) {
                    Span(attrs = {
                        style { color(Color(Colors.WHITE)); fontSize(22.px); fontWeight("bold") }
                    }) { Text("A") }
                }
                Div {
                    H2(attrs = {
                        style {
                            fontSize(22.px)
                            fontWeight("700")
                            color(Color(Colors.TEXT_BLACK))
                        }
                    }) { Text("Admin Panel") }
                    P(attrs = {
                        style { fontSize(13.px); color(Color(Colors.TEXT_GRAY)) }
                    }) { Text("Đăng nhập để tiếp tục") }
                }
            }

            // Error banner
            errorMsg?.let {
                Div(attrs = {
                    style {
                        backgroundColor(Color(Colors.RED_LIGHT))
                        border(1.px, LineStyle.Solid, Color(Colors.RED))
                        borderRadius(8.px)
                        padding(10.px, 14.px)
                        marginBottom(16.px)
                        color(Color(Colors.RED))
                        fontSize(13.px)
                    }
                }) { Text(it) }
            }

            // Username
            Div(attrs = { style { marginBottom(16.px) } }) {
                Label(attrs = {
                    style {
                        display(DisplayStyle.Block)
                        fontSize(13.px)
                        fontWeight("600")
                        color(Color(Colors.TEXT_GRAY))
                        marginBottom(6.px)
                    }
                }) { Text("Tên đăng nhập") }
                if (submitted && username.isBlank()) {
                    P(attrs = {
                        style { fontSize(12.px); color(Color(Colors.RED)); marginBottom(4.px) }
                    }) { Text("Vui lòng nhập tên đăng nhập") }
                }
                Input(InputType.Text) {
                    value(username)
                    onInput { username = it.value }
                    style {
                        width(100.percent)
                        padding(10.px, 14.px)
                        borderRadius(8.px)
                        border(1.px, LineStyle.Solid, Color(nameBorderColor))
                        fontSize(14.px)
                        property("box-sizing", "border-box")
                        property("outline", "none")
                    }
                }
            }

            // Password
            Div(attrs = { style { marginBottom(24.px) } }) {
                Label(attrs = {
                    style {
                        display(DisplayStyle.Block)
                        fontSize(13.px)
                        fontWeight("600")
                        color(Color(Colors.TEXT_GRAY))
                        marginBottom(6.px)
                    }
                }) { Text("Mật khẩu") }
                if (submitted && password.isBlank()) {
                    P(attrs = {
                        style { fontSize(12.px); color(Color(Colors.RED)); marginBottom(4.px) }
                    }) { Text("Vui lòng nhập mật khẩu") }
                }
                Input(InputType.Password) {
                    value(password)
                    onInput { password = it.value }
                    style {
                        width(100.percent)
                        padding(10.px, 14.px)
                        borderRadius(8.px)
                        border(1.px, LineStyle.Solid, Color(passBorderColor))
                        fontSize(14.px)
                        property("box-sizing", "border-box")
                        property("outline", "none")
                    }
                }
            }

            // Button
            Button(attrs = {
                style {
                    width(100.percent)
                    padding(12.px)
                    backgroundColor(Color(Colors.BLUE))
                    color(Color(Colors.WHITE))
                    property("border", "none")
                    borderRadius(8.px)
                    fontSize(15.px)
                    fontWeight("600")
                    cursor("pointer")
                }
                onClick {
                    submitted = true
                    if (username.isBlank() || password.isBlank()) return@onClick
                    if (username.trim() == ADMIN_USERNAME && password == ADMIN_PASSWORD) {
                        errorMsg = null
                        onLoginSuccess()
                    } else {
                        errorMsg = "Tên đăng nhập hoặc mật khẩu không đúng"
                    }
                }
            }) { Text("Đăng nhập") }
        }
    }
}
