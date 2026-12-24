package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.local.CategoryTag
import com.example.data.preferences.UserSettings
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CategoryColors
import com.example.ui.theme.JetBrainsMono
import com.example.util.DndHelper

@Composable
fun SettingsScreen(
    settings: UserSettings,
    categories: List<CategoryTag>,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onDailyGoalChange: (Int) -> Unit,
    onAutoStartBreakChange: (Boolean) -> Unit,
    onAutoStartNextFocusChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onStrictAlertChange: (Boolean) -> Unit,
    onHideSecondsChange: (Boolean) -> Unit,
    onAutoDndChange: (Boolean) -> Unit,
    onFlowDivisorChange: (Int) -> Unit,
    onAddCategory: (String, Long) -> Unit,
    onDeleteCategory: (CategoryTag) -> Unit,
    onExportCsv: () -> Unit,
    onClearSessions: () -> Unit,
    onResetAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    text = "الإعدادات",
                    style = MaterialTheme.typography.headlineLarge,
                )
                Text(
                    text = "خصّص تجربتك لتناسب أسلوب دراستك وعملك.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Appearance Section
            item {
                SettingsSectionCard(title = "المظهر والشاشة") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(bottom = 8.dp),
                    ) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("سمة التطبيق", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                label = { Text(mode.labelAr, maxLines = 1) },
                                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    SettingsToggleRow(
                        icon = Icons.Rounded.ScreenLockPortrait,
                        title = "إبقاء الشاشة مضاءة",
                        subtitle = "منع إطفاء الشاشة أثناء تشغيل المؤقت",
                        checked = settings.keepScreenOn,
                        onCheckedChange = onKeepScreenOnChange,
                    )
                    SettingsToggleRow(
                        icon = Icons.Rounded.TimerOff,
                        title = "إخفاء الثواني أثناء التركيز",
                        subtitle = "عرض الدقائق فقط في وضع التركيز لتقليل التشتت",
                        checked = settings.hideSecondsInFocus,
                        onCheckedChange = onHideSecondsChange,
                    )
                }
            }

            // Timer & Focus Behavior
            item {
                SettingsSectionCard(title = "سلوك المؤقت والتركيز") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("الهدف اليومي", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "عدد دقائق التركيز المستهدفة يومياً",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { onDailyGoalChange((settings.dailyGoalMinutes - 15).coerceAtLeast(15)) }) {
                                Text("-15", fontFamily = JetBrainsMono)
                            }
                            Text(
                                text = "${settings.dailyGoalMinutes} د",
                                fontFamily = JetBrainsMono,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            TextButton(onClick = { onDailyGoalChange((settings.dailyGoalMinutes + 15).coerceAtMost(720)) }) {
                                Text("+15", fontFamily = JetBrainsMono)
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Text("نسبة استراحة وضع التدفق", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "مدة الاستراحة = وقت التركيز مقسوماً على الرقم المختار.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 4, 5, 6).forEach { div ->
                            FilterChip(
                                selected = settings.flowBreakDivisor == div,
                                onClick = { onFlowDivisorChange(div) },
                                label = { Text("÷$div", fontFamily = JetBrainsMono) },
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    SettingsToggleRow(
                        icon = Icons.Rounded.PlayCircleOutline,
                        title = "بدء الاستراحة تلقائياً",
                        subtitle = "الانتقال المباشر للراحة عند انتهاء التركيز",
                        checked = settings.autoStartBreak,
                        onCheckedChange = onAutoStartBreakChange,
                    )
                    SettingsToggleRow(
                        icon = Icons.Rounded.PlayCircleOutline,
                        title = "بدء الجولة التالية تلقائياً",
                        subtitle = "استئناف التركيز تلقائياً بعد انتهاء الاستراحة",
                        checked = settings.autoStartNextFocus,
                        onCheckedChange = onAutoStartNextFocusChange,
                    )
                    SettingsToggleRow(
                        icon = Icons.Rounded.Shield,
                        title = "تنبيه الوضع الصارم",
                        subtitle = "ينبّهك عند العودة إذا غادرت التطبيق أثناء الجلسة",
                        checked = settings.strictFocusAlert,
                        onCheckedChange = onStrictAlertChange,
                    )
                    SettingsToggleRow(
                        icon = Icons.Rounded.DoNotDisturbOn,
                        title = "وضع عدم الإزعاج التلقائي (DND)",
                        subtitle = "كتم التنبيهات تلقائياً أثناء جلسة التركيز واستعادتها بعدها",
                        checked = settings.autoDndEnabled,
                        onCheckedChange = { enable ->
                            if (enable && !DndHelper.hasPolicyAccess(context)) {
                                Toast.makeText(context, "يرجى منح إذن عدم الإزعاج لتطبيق Student Hub.", Toast.LENGTH_LONG).show()
                                DndHelper.openPolicySettings(context)
                            }
                            onAutoDndChange(enable)
                        },
                    )
                }
            }

            // Background Reliability & Quick Access Info Card
            item {
                SettingsSectionCard(title = "الكفاءة والوصول السريع") {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Widgets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "خدمة خلفية + ودجت + زر سريع",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "يستمر المؤقت في شريط الإشعارات مع أزرار تحكم حية ويُستعاد تلقائياً عند إعادة فتح التطبيق. يمكنك أيضاً إضافة ودجت Student Hub للشاشة الرئيسية أو زر التركيز السريع في لوحة الإعدادات السريعة.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Sound & Alerts
            item {
                SettingsSectionCard(title = "الصوت والتنبيهات") {
                    SettingsToggleRow(
                        icon = Icons.Rounded.VolumeUp,
                        title = "صوت اكتمال الجلسة",
                        subtitle = "تشغيل نغمة هادئة عند انتهاء الوقت",
                        checked = settings.soundEnabled,
                        onCheckedChange = onSoundChange,
                    )
                    SettingsToggleRow(
                        icon = Icons.Rounded.Vibration,
                        title = "الاهتزاز التفاعلي",
                        subtitle = "اهتزاز خفيف عند البدء والتوقف والاكتمال",
                        checked = settings.hapticEnabled,
                        onCheckedChange = onHapticChange,
                    )
                    SettingsToggleRow(
                        icon = Icons.Rounded.Notifications,
                        title = "إشعارات النظام",
                        subtitle = "إرسال إشعار عند انتهاء الجلسة في الخلفية",
                        checked = settings.notificationsEnabled,
                        onCheckedChange = onNotificationsChange,
                    )
                }
            }

            // Categories Manager
            item {
                SettingsSectionCard(title = "التصنيفات") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "نظّم جلساتك ومهامك حسب مجالك.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = { showAddCategoryDialog = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("إضافة")
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        categories.forEach { cat ->
                            val c = Color(cat.colorHex)
                            Surface(
                                shape = CircleShape,
                                color = c.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, c.copy(alpha = 0.4f)),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 12.dp, end = if (cat.isBuiltIn) 12.dp else 4.dp, top = 6.dp, bottom = 6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(c),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(cat.name, style = MaterialTheme.typography.labelLarge, color = c)
                                    if (!cat.isBuiltIn) {
                                        IconButton(
                                            onClick = { onDeleteCategory(cat) },
                                            modifier = Modifier.size(48.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "حذف التصنيف",
                                                tint = c,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Data Management
            item {
                SettingsSectionCard(title = "إدارة البيانات") {
                    SettingsActionRow(
                        icon = Icons.Rounded.FileDownload,
                        title = "تصدير سجل الجلسات (CSV)",
                        subtitle = "حفظ أو مشاركة كافة بياناتك كجدول بيانات",
                        onClick = onExportCsv,
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    SettingsActionRow(
                        icon = Icons.Rounded.DeleteSweep,
                        title = "مسح سجل الجلسات",
                        subtitle = "حذف كافة الجلسات المسجلة والإبقاء على المهام",
                        tint = MaterialTheme.colorScheme.tertiary,
                        onClick = { showClearConfirm = true },
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    SettingsActionRow(
                        icon = Icons.Rounded.Restore,
                        title = "إعادة ضبط التطبيق بالكامل",
                        subtitle = "حذف جميع الجلسات والمهام وإعادة الإعدادات الافتراضية",
                        tint = MaterialTheme.colorScheme.error,
                        onClick = { showResetConfirm = true },
                    )
                }
            }

            // Mandatory About the App Section
            item {
                AboutAppSection(
                    versionName = BuildConfig.VERSION_NAME,
                    onOpenTikTok = {
                        val url = context.getString(R.string.developer_tiktok_url)
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                        try {
                            context.startActivity(intent)
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(context, "تعذر فتح الرابط: $url", Toast.LENGTH_SHORT).show()
                        }
                    },
                )
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showAddCategoryDialog) {
        AddCategoryDialog(
            onDismiss = { showAddCategoryDialog = false },
            onAdd = { name, color ->
                onAddCategory(name, color)
                showAddCategoryDialog = false
            },
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("مسح سجل الجلسات؟") },
            text = { Text("سيتم حذف جميع الجلسات والإحصاءات المسجلة نهائياً ولا يمكن التراجع عن ذلك.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearSessions()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("حذف السجل") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("إلغاء") }
            },
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("إعادة ضبط التطبيق؟") },
            text = { Text("سيتم مسح جميع الجلسات والمهام والإعدادات المخصصة وإعادة Student Hub إلى حالته الأولى النظيفة.") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAll()
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("تأكيد الضبط") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("إلغاء") }
            },
        )
    }
}

@Composable
private fun AboutAppSection(
    versionName: String,
    onOpenTikTok: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hub_banner_1798107389560)
    } else {
        null
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("about_app_section"),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7.5f),
            ) {
                AsyncImage(
                    model = R.drawable.img_hub_banner_1798107389560,
                    contentDescription = "شعار تطبيق Student Hub",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                            )
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        text = "الإصدار $versionName",
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
            }

            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.about_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Text(
                    text = stringResource(R.string.about_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                HorizontalDivider()

                // Developer Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "المطور",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = stringResource(R.string.developer_name),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Text(
                            text = "v$versionName",
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                // Tappable TikTok Link Card
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onOpenTikTok() }
                        .testTag("developer_tiktok_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Code,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تابع المطور على تيك توك",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = stringResource(R.string.developer_tiktok_label),
                                fontFamily = JetBrainsMono,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "فتح حساب المطور على تيك توك",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = tint)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AddCategoryDialog(
    onDismiss: () -> Unit,
    onAdd: (String, Long) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var selectedColorIdx by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة تصنيف جديد") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم التصنيف") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CategoryColors.forEachIndexed { idx, hex ->
                        val isSelected = idx == selectedColorIdx
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { selectedColorIdx = idx },
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(hex),
                                border = if (isSelected) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else null,
                                modifier = Modifier.size(32.dp),
                            ) {}
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(name, CategoryColors[selectedColorIdx]) },
                enabled = name.isNotBlank(),
            ) { Text("إضافة") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        },
    )
}
