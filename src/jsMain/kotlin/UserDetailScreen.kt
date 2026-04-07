import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.*

@Composable
fun UserDetailScreen(user: AdminUserItem, onBack: () -> Unit) {
    var currentUser by remember { mutableStateOf(user) }
    var isUpdating by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var toastMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun doUpdate(isBanned: Boolean? = null, isVerified: Boolean? = null) {
        scope.launch {
            isUpdating = true
            feedback = null
            updateUserStatus(currentUser.id, isBanned, isVerified)
                .onSuccess {
                    isBanned?.let { banned ->
                        currentUser = currentUser.copy(isBanned = banned)
                        toastMessage = if (banned) "Banned successfully" else "Unbanned successfully"
                    }
                    isVerified?.let { verified ->
                        currentUser = currentUser.copy(isVerified = verified)
                        toastMessage = if (verified) "Grant tick successfully" else "Revoke tick successfully"
                    }
                }
                .onFailure { feedback = "❌ Lỗi: ${it.message}" }
            isUpdating = false
        }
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
                marginBottom(30.px)
            }
        }) {
            Button(attrs = {
                style {
                    display(DisplayStyle.Flex)
                    alignItems(AlignItems.Center)
                    gap(8.px)
                    padding(8.px, 16.px)
                    borderRadius(6.px)
                    border(1.px, LineStyle.Solid, Color(Colors.BORDER))
                    backgroundColor(Color(Colors.WHITE))
                    color(Color(Colors.TEXT_BLACK))
                    cursor("pointer")
                    fontSize(14.px)
                }
                onClick { onBack() }
            }) { Text("← Back to List") }

            // Status badge
            StatusBadge(if (currentUser.isBanned) "BANNED" else "ACTIVE", currentUser.isBanned)
        }

        // ── Feedback banner ──────────────────────────────────────────────
        feedback?.let { msg ->
            val isSuccess = msg.startsWith("✅")
            Div(attrs = {
                style {
                    backgroundColor(Color(if (isSuccess) Colors.GREEN_LIGHT else Colors.RED_LIGHT))
                    border(1.px, LineStyle.Solid, Color(if (isSuccess) Colors.GREEN else Colors.RED))
                    borderRadius(8.px)
                    padding(12.px, 16.px)
                    marginBottom(20.px)
                    color(Color(if (isSuccess) Colors.GREEN else Colors.RED))
                    fontSize(14.px)
                }
            }) { Text(msg) }
        }

        // ── Main card ────────────────────────────────────────────────────
        Div(attrs = {
            style {
                backgroundColor(Color(Colors.WHITE))
                borderRadius(12.px)
                border(1.px, LineStyle.Solid, Color(Colors.BORDER))
                padding(32.px)
                display(DisplayStyle.Flex)
                gap(40.px)
                marginBottom(32.px)
                property("box-shadow", "0 1px 4px rgba(0,0,0,0.06)")
            }
        }) {
            // ── Left col: avatar + info ──────────────────────────────────
            Div(attrs = {
                style {
                    display(DisplayStyle.Flex)
                    alignItems(AlignItems.FlexStart)
                    gap(24.px)
                    property("flex", "1.5")
                }
            }) {
                // Avatar circle
                Div(attrs = {
                    style {
                        width(100.px)
                        height(100.px)
                        borderRadius(50.percent)
                        backgroundColor(Color("#E0E0E0"))
                        display(DisplayStyle.Flex)
                        alignItems(AlignItems.Center)
                        justifyContent(JustifyContent.Center)
                        property("flex-shrink", "0")
                        fontSize(40.px)
                    }
                }) { Text("👤") }

                Div {
                    // Name + verified
                    Div(attrs = {
                        style {
                            display(DisplayStyle.Flex)
                            alignItems(AlignItems.Center)
                            gap(8.px)
                            marginBottom(4.px)
                        }
                    }) {
                        H2(attrs = {
                            style {
                                fontSize(24.px)
                                fontWeight("700")
                                color(Color(Colors.TEXT_BLACK))
                            }
                        }) { Text(currentUser.name) }
                        if (currentUser.isVerified) {
                            Span(attrs = {
                                style {
                                    color(Color(Colors.BLUE))
                                    fontSize(18.px)
                                    fontWeight("700")
                                }
                            }) { Text("✓") }
                        }
                    }

                    P(attrs = {
                        style {
                            color(Color(Colors.TEXT_GRAY))
                            fontSize(15.px)
                            marginBottom(16.px)
                        }
                    }) { Text(currentUser.handle) }

                    P(attrs = {
                        style {
                            fontSize(13.px)
                            color(Color(Colors.TEXT_GRAY))
                            fontWeight("600")
                            marginBottom(4.px)
                        }
                    }) { Text("Bio:") }

                    P(attrs = {
                        style {
                            fontSize(14.px)
                            color(Color(Colors.TEXT_BLACK))
                            property("line-height", "1.5")
                        }
                    }) { Text(currentUser.bio.ifBlank { "No bio provided." }) }
                }
            }

            // Vertical divider
            Div(attrs = {
                style {
                    width(1.px)
                    alignSelf(AlignSelf.Stretch)
                    backgroundColor(Color(Colors.BORDER))
                }
            }) {}

            // ── Right col: stats + actions ───────────────────────────────
            Div(attrs = {
                style {
                    property("flex", "1")
                    display(DisplayStyle.Flex)
                    flexDirection(FlexDirection.Column)
                    justifyContent(JustifyContent.SpaceBetween)
                    gap(24.px)
                }
            }) {
                // Stats row
                Div(attrs = {
                    style {
                        display(DisplayStyle.Flex)
                        gap(32.px)
                    }
                }) {
                    StatItem("Followers", currentUser.followers)
                    StatItem("Following", currentUser.following)
                    StatItem("Likes", currentUser.likes)
                }

                // Action buttons
                Div(attrs = {
                    style {
                        display(DisplayStyle.Flex)
                        gap(12.px)
                    }
                }) {
                    ActionButton(
                        label = if (currentUser.isVerified) "Revoke Tick" else "Grant Tick",
                        color = if (currentUser.isVerified) Colors.TEXT_GRAY else Colors.BLUE,
                        disabled = isUpdating
                    ) {
                        doUpdate(isVerified = !currentUser.isVerified)
                    }

                    ActionButton(
                        label = if (currentUser.isBanned) "Unban User" else "Ban User",
                        color = if (currentUser.isBanned) Colors.TEXT_GRAY else Colors.RED,
                        disabled = isUpdating
                    ) {
                        doUpdate(isBanned = !currentUser.isBanned)
                    }
                }
            }
        }

        // ── System info row ──────────────────────────────────────────────
        H3(attrs = {
            style {
                fontSize(18.px)
                fontWeight("700")
                color(Color(Colors.TEXT_BLACK))
                marginBottom(16.px)
            }
        }) { Text("System Information") }

        Div(attrs = {
            style {
                backgroundColor(Color(Colors.WHITE))
                borderRadius(12.px)
                border(1.px, LineStyle.Solid, Color(Colors.BORDER))
                display(DisplayStyle.Flex)
                property("box-shadow", "0 1px 4px rgba(0,0,0,0.06)")
            }
        }) {
            InfoCell("User ID", currentUser.id, isFirst = true)
            Div(attrs = {
                style {
                    width(1.px)
                    backgroundColor(Color(Colors.BORDER))
                    alignSelf(AlignSelf.Stretch)
                }
            }) {}
            InfoCell("Email Address", currentUser.email)
            Div(attrs = {
                style {
                    width(1.px)
                    backgroundColor(Color(Colors.BORDER))
                    alignSelf(AlignSelf.Stretch)
                }
            }) {}
            InfoCell("Joined Date", currentUser.date)
        }
    }
    // Toast notification sau khi thực hiện action ban/tick
    toastMessage?.let { msg ->
        ToastNotification(msg) { toastMessage = null }
    }}

// ── Micro components ───────────────────────────────────────────────────────

@Composable
fun StatusBadge(text: String, isBanned: Boolean) {
    val fg = if (isBanned) Colors.RED else Colors.GREEN
    val bg = if (isBanned) Colors.RED_LIGHT else Colors.GREEN_LIGHT
    Span(attrs = {
        style {
            backgroundColor(Color(bg))
            color(Color(fg))
            border(1.px, LineStyle.Solid, Color(fg))
            borderRadius(4.px)
            fontSize(12.px)
            fontWeight("700")
            padding(6.px, 16.px)
            property("letter-spacing", "0.05em")
        }
    }) { Text(text) }
}

@Composable
fun StatItem(label: String, value: String) {
    Div {
        P(attrs = {
            style {
                fontWeight("700")
                fontSize(20.px)
                color(Color(Colors.TEXT_BLACK))
                marginBottom(2.px)
            }
        }) { Text(value) }
        P(attrs = {
            style {
                fontSize(13.px)
                color(Color(Colors.TEXT_GRAY))
            }
        }) { Text(label) }
    }
}

@Composable
fun ActionButton(label: String, color: String, disabled: Boolean, onClick: () -> Unit) {
    Button(attrs = {
        style {
            property("flex", "1")
            padding(10.px, 0.px)
            borderRadius(6.px)
            border(0.px, LineStyle.Solid, Color("transparent"))
            backgroundColor(Color(color))
            color(Color(Colors.WHITE))
            fontWeight("600")
            fontSize(14.px)
            cursor(if (disabled) "not-allowed" else "pointer")
            opacity(if (disabled) 0.6 else 1.0)
        }
        if (!disabled) onClick { onClick() }
    }) { Text(label) }
}

@Composable
fun InfoCell(label: String, value: String, isFirst: Boolean = false) {
    Div(attrs = {
        style {
            property("flex", "1")
            padding(20.px)
        }
    }) {
        P(attrs = {
            style {
                fontSize(12.px)
                color(Color(Colors.TEXT_GRAY))
                fontWeight("600")
                marginBottom(6.px)
                property("text-transform", "uppercase")
                property("letter-spacing", "0.05em")
            }
        }) { Text(label) }
        P(attrs = {
            style {
                fontSize(15.px)
                color(Color(Colors.TEXT_BLACK))
                fontWeight("500")
                property("word-break", "break-all")
            }
        }) { Text(value) }
    }
}
