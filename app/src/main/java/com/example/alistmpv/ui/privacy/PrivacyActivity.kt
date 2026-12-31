package com.example.alistmpv.ui.privacy

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.example.alistmpv.prefs.AppLocale
import com.example.alistmpv.prefs.UiPreferences
import com.example.alistmpv.ui.neoplayer.NeoColors
import com.example.alistmpv.ui.neoplayer.NeoFolder
import com.example.alistmpv.ui.neoplayer.NeoVideo
import com.example.alistmpv.ui.neoplayer.formatDurationShort
import com.example.alistmpv.ui.neoplayer.groupNeoVideos
import com.example.alistmpv.ui.neoplayer.queryNeoVideos
import com.example.alistmpv.ui.neoplayer.L
import com.example.alistmpv.ui.neoplayer.NeoL10n
import com.example.alistmpv.ui.player.PlayerActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext

/**
 * 隐私文件夹（对应原版主界面右上盾牌图标 / 我的 → 隐私文件夹）：
 * 设置 PIN 后进入；开启文件夹开关后该文件夹的视频从首页隐藏，仅在此页（解锁后）可见并可播放。
 */
class PrivacyActivity : com.example.alistmpv.ui.neoplayer.NeoSubActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase, AppLocale.savedTag(newBase)))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true
        val prefs: UiPreferences = GlobalContext.get().get()
        setContent {
            NeoContent {
                PrivacyScreen(prefs = prefs, onExit = { finish() })
            }
        }
    }

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, PrivacyActivity::class.java))
        }
    }
}

@Composable
private fun PrivacyScreen(prefs: UiPreferences, onExit: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pinHash by remember { mutableStateOf<String?>(null) }
    var unlocked by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var confirmInput by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        pinHash = prefs.privacyPinHash.first()
    }

    Column(Modifier.fillMaxSize().background(NeoColors.bg)) {
        if (!unlocked) {
            val hash = pinHash
            if (hash == null) {
                Box(Modifier.fillMaxSize())
            } else {
                PinGate(
                    settingUp = hash.isEmpty(),
                    pinInput = pinInput,
                    confirmInput = confirmInput,
                    error = error,
                    onPinChange = { pinInput = it.filter { c -> c.isDigit() }.take(6); error = "" },
                    onConfirmChange = { confirmInput = it.filter { c -> c.isDigit() }.take(6); error = "" },
                    onBack = onExit,
                    onSubmit = {
                        if (hash.isEmpty()) {
                            if (pinInput.length !in 4..6) {
                                error = NeoL10n.t(context, "请输入 4-6 位数字 PIN", "Enter a 4-6 digit PIN")
                            } else if (pinInput != confirmInput) {
                                error = NeoL10n.t(context, "两次输入的 PIN 不一致", "PINs do not match")
                            } else {
                                scope.launch {
                                    prefs.setPrivacyPin(pinInput)
                                    pinHash = prefs.privacyPinHash.first()
                                    unlocked = true
                                    pinInput = ""
                                    confirmInput = ""
                                    error = ""
                                }
                            }
                        } else {
                            if (prefs.verifyPrivacyPin(pinInput, hash)) {
                                unlocked = true
                                pinInput = ""
                                error = ""
                            } else {
                                error = NeoL10n.t(context, "PIN 不正确", "Incorrect PIN")
                            }
                        }
                    }
                )
            }
        } else {
            PrivacyContent(
                prefs = prefs,
                onLock = {
                    unlocked = false
                    pinInput = ""
                    error = ""
                },
                onExit = onExit
            )
        }
    }
}

@Composable
private fun PinGate(
    settingUp: Boolean,
    pinInput: String,
    confirmInput: String,
    error: String,
    onPinChange: (String) -> Unit,
    onConfirmChange: (String) -> Unit,
    onBack: () -> Unit,
    onSubmit: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = L("返回", "Back"), tint = NeoColors.title)
            }
            Spacer(Modifier.width(6.dp))
            Text(L("隐私文件夹", "Private folders"), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = NeoColors.title)
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(96.dp).clip(CircleShape).background(NeoColors.tile),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = NeoColors.logo, modifier = Modifier.size(44.dp))
            }
            Spacer(Modifier.height(18.dp))
            Text(
                if (settingUp) L("设置隐私文件夹 PIN", "Set private-folder PIN") else L("输入 PIN 解锁", "Enter PIN to unlock"),
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
                color = NeoColors.textDark
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (settingUp) L("首次使用请设置 4-6 位数字 PIN；之后查看隐私文件夹需要输入该 PIN。", "On first use, set a 4-6 digit PIN; you will need it to view private folders.")
                else L("隐私文件夹中的视频不会显示在「视频」首页。", "Videos in private folders are hidden from the Videos home page."),
                fontSize = 14.sp,
                color = NeoColors.textSecondary
            )
            Spacer(Modifier.height(22.dp))
            OutlinedTextField(
                value = pinInput,
                onValueChange = onPinChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (settingUp) L("新 PIN", "New PIN") else "PIN") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                shape = RoundedCornerShape(16.dp)
            )
            if (settingUp) {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = confirmInput,
                    onValueChange = onConfirmChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(L("确认 PIN", "Confirm PIN")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(16.dp)
                )
            }
            if (error.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(error, color = Color(0xFFB3261E), fontSize = 14.sp)
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onSubmit,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeoColors.title, contentColor = Color.White)
            ) {
                Text(if (settingUp) L("设置并进入", "Set & enter") else L("解锁", "Unlock"), fontSize = 17.sp)
            }
        }
    }
}

@Composable
private fun PrivacyContent(prefs: UiPreferences, onLock: () -> Unit, onExit: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val perm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_EXTERNAL_STORAGE
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> granted = ok }
    LaunchedEffect(Unit) {
        if (!granted) runCatching { launcher.launch(perm) }
    }
    var videos by remember { mutableStateOf<List<NeoVideo>>(emptyList()) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(granted, reload) {
        if (granted) videos = withContext(Dispatchers.IO) { queryNeoVideos(context) }
    }
    val hidden by prefs.privacyHiddenBuckets.collectAsState(initial = emptySet())
    val folders = remember(videos) { groupNeoVideos(videos) }
    var expanded by remember { mutableStateOf<Long?>(null) }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onExit) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = L("返回", "Back"), tint = NeoColors.title)
            }
            Spacer(Modifier.width(6.dp))
            Text(L("隐私文件夹", "Private folders"), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = NeoColors.title)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onLock) { Text(L("锁定", "Lock"), color = NeoColors.title) }
        }
        if (!granted) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(L("需要「视频」读取权限才能管理隐私文件夹", "Videos read permission is required to manage private folders"), color = NeoColors.textSecondary, fontSize = 15.sp)
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { runCatching { launcher.launch(perm) } },
                    colors = ButtonDefaults.buttonColors(containerColor = NeoColors.title, contentColor = Color.White)
                ) { Text(L("授予权限", "Grant permission")) }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 18.dp, end = 16.dp, top = 8.dp, bottom = 40.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.padding(bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.VisibilityOff, contentDescription = null, tint = NeoColors.textMuted, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            L("开启开关后，该文件夹会从「视频」首页隐藏，仅在此页可见。", "When enabled, this folder is hidden from the Videos home page and only visible here."),
                            fontSize = 13.sp,
                            color = NeoColors.textSecondary
                        )
                    }
                }
                if (folders.isEmpty()) {
                    item {
                        Text(L("未发现本地视频文件夹", "No local video folders found"), color = NeoColors.textMuted, fontSize = 15.sp, modifier = Modifier.padding(top = 30.dp))
                    }
                }
                items(folders, key = { it.bucketId }) { folder ->
                    FolderPrivacyRow(
                        folder = folder,
                        hidden = folder.bucketId in hidden,
                        expanded = expanded == folder.bucketId,
                        onToggle = { checked ->
                            scope.launch {
                                prefs.setPrivacyHiddenBuckets(
                                    if (checked) hidden + folder.bucketId else hidden - folder.bucketId
                                )
                            }
                        },
                        onExpand = { expanded = if (expanded == folder.bucketId) null else folder.bucketId },
                        onPlay = { index ->
                            PlayerActivity.startPlaylist(
                                context,
                                ArrayList(folder.videos.map { it.path }),
                                index
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderPrivacyRow(
    folder: NeoFolder,
    hidden: Boolean,
    expanded: Boolean,
    onToggle: (Boolean) -> Unit,
    onExpand: () -> Unit,
    onPlay: (Int) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable(onClick = onExpand).padding(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.Folder,
                    contentDescription = null,
                    tint = if (hidden) NeoColors.logo else NeoColors.folder,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(folder.name, fontSize = 18.sp, color = NeoColors.textDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        L("${folder.videos.size} 个视频 · ${folder.path}", "${folder.videos.size} videos · ${folder.path}"),
                        fontSize = 12.sp,
                        color = NeoColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Switch(
                checked = hidden,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(checkedTrackColor = NeoColors.title, checkedThumbColor = Color.White)
            )
        }
        if (expanded) {
            folder.videos.forEachIndexed { idx, video ->
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .padding(start = 20.dp, top = 2.dp, bottom = 2.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onPlay(idx) }
                        .padding(vertical = 8.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(30.dp).clip(CircleShape).background(NeoColors.navSelected),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = NeoColors.logo, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        video.name,
                        fontSize = 15.sp,
                        color = NeoColors.textDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(formatDurationShort(video.durationMs), fontSize = 13.sp, color = NeoColors.textMuted)
                }
            }
        }
    }
}
