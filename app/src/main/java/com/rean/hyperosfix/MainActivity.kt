package com.rean.hyperosfix

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

data class Fix(val icon: String, val titleBn: String, val titleEn: String, val descBn: String, val descEn: String,
               val stepsBn: String, val stepsEn: String, val adb: String?, val adbUndo: String?, val settingsAction: String)

val FIXES = listOf(
    Fix("⌨️", "কিবোর্ডের নিচে কালো বার", "Keyboard black bar / gap",
        "HyperOS 3 update-এর পর কিবোর্ডের নিচে ফাঁকা কালো জায়গা থাকে।",
        "After the HyperOS 3 update a dead black strip sits under the keyboard.",
        "Settings → Home screen → System navigation → Gestures বেছে নিন, Hide full screen indicator চালু করুন। তবু থাকলে নিচের ADB command একবার চালান, তারপর আবার Gestures বেছে নিন।",
        "Settings → Home screen → System navigation → choose Gestures, turn on Hide full screen indicator. If it stays, run the ADB command once, then choose Gestures again.",
        "adb shell pm uninstall --user 0 com.android.systemui.gesture.line.overlay",
        "adb shell cmd package install-existing com.android.systemui.gesture.line.overlay",
        Settings.ACTION_HOME_SETTINGS),
    Fix("➖", "Gesture bar লুকানো", "Hide the gesture bar",
        "নিচের পাতলা সাদা লাইনটা লুকিয়ে পুরো স্ক্রিন ব্যবহার করুন।",
        "Hide the thin white line at the bottom for a true full screen.",
        "Settings → Home screen → System navigation → Hide full screen indicator চালু করুন। অপশন না থাকলে ADB command চালান (EEA firmware-এ কাজ নাও করতে পারে)।",
        "Settings → Home screen → System navigation → turn on Hide full screen indicator. If missing, run the ADB command (may not work on EEA firmware).",
        "adb shell settings put global hide_gesture_line 1",
        "adb shell settings put global hide_gesture_line 0",
        Settings.ACTION_HOME_SETTINGS),
    Fix("🔔", "পুরানো Control Center", "Old control center back",
        "iOS-স্টাইল control center বদলে পুরানো একসাথে notification + toggle ফিরিয়ে আনুন।",
        "Replace the iOS-style control center with the old combined notifications + toggles.",
        "Settings → Notifications & status bar → Control center style → Old version বেছে নিন। অপশন না থাকলে ADB command চেষ্টা করুন।",
        "Settings → Notifications & status bar → Control center style → choose Old version. If missing, try the ADB command.",
        "adb shell settings put system use_control_panel 0",
        "adb shell settings put system use_control_panel 1",
        Settings.ACTION_APP_NOTIFICATION_SETTINGS),
    Fix("🚫", "বিজ্ঞাপন ও Bloatware বন্ধ", "Ads & bloatware off",
        "Xiaomi-র বিজ্ঞাপন বন্ধ করুন, অপ্রয়োজনীয় pre-installed app disable করুন — root লাগবে না।",
        "Turn off Xiaomi ads and disable unneeded pre-installed apps — no root needed.",
        "Settings → Privacy → Ad services → Personalized ad recommendations বন্ধ করুন। তারপর Settings → Apps → অপ্রয়োজনীয় app → Disable। সিস্টেমের জরুরি app disable করবেন না।",
        "Settings → Privacy → Ad services → turn off Personalized ad recommendations. Then Settings → Apps → unneeded app → Disable. Never disable essential system apps.",
        null, null, Settings.ACTION_APPLICATION_SETTINGS),
    Fix("👖", "Pocket Mode চালু", "Pocket mode on",
        "পকেটে থাকলে ভুল touch বন্ধ হবে।",
        "Stops accidental touches while the phone is in your pocket.",
        "Settings → Lock screen → Pocket mode চালু করুন (সব মডেলে থাকে না)।",
        "Settings → Lock screen → turn on Pocket mode (not on every model).",
        null, null, Settings.ACTION_SECURITY_SETTINGS),
    Fix("💬", "Chat Bubbles বন্ধ", "Chat bubbles off",
        "WhatsApp/Messenger-এর গোল ভাসমান আইকন বন্ধ করুন।",
        "Turn off the round floating chat icons from WhatsApp/Messenger.",
        "Settings → Notifications → Bubbles → বন্ধ করুন, অথবা নির্দিষ্ট app-এর notification settings থেকে Bubbles বন্ধ করুন।",
        "Settings → Notifications → Bubbles → turn off, or per-app in its notification settings.",
        null, null, Settings.ACTION_APP_NOTIFICATION_SETTINGS),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { App() }
    }
}

@Composable
fun App() {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("hft", Context.MODE_PRIVATE) }
    var bn by remember { mutableStateOf(prefs.getBoolean("bn", true)) }
    var updateMsg by remember { mutableStateOf("") }
    MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF176B87), secondary = Color(0xFF22B8A7))) {
        LazyColumn(Modifier.fillMaxSize().background(Color(0xFFF5F7FB)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                Box(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Color(0xFF102C43), Color(0xFF176B87))), RoundedCornerShape(24.dp)).padding(20.dp)) {
                    Column {
                        Text("🔧 HyperOS Fix Tools", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        Text(if (bn) "HyperOS-এর সাধারণ সমস্যার সহজ সমাধান — root ছাড়া, সব ফিরিয়ে আনা যায়" else "Easy fixes for common HyperOS problems — no root, fully reversible", color = Color(0xFFCFE8EF))
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { bn = true; prefs.edit().putBoolean("bn", true).apply() }) { Text("বাংলা") }
                            Button(onClick = { bn = false; prefs.edit().putBoolean("bn", false).apply() }) { Text("English") }
                            OutlinedButton(onClick = { checkUpdate(ctx, bn) { updateMsg = it } }) { Text(if (bn) "আপডেট চেক" else "Check update") }
                        }
                        if (updateMsg.isNotEmpty()) Text(updateMsg, color = Color.White)
                    }
                }
            }
            items(FIXES) { fix -> FixCard(fix, bn) }
            item {
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (bn) "তৈরি করেছেন" else "Developed by", fontWeight = FontWeight.Bold)
                        Text("Rean Islam", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { open(ctx, "https://wa.me/8801411109007") }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366))) { Text("WhatsApp") }
                            Button(onClick = { open(ctx, "tel:+8809649997742") }) { Text(if (bn) "কল +8809649997742" else "Call +8809649997742") }
                        }
                        Text("Version 1.0.0 • Free • No root", color = Color.Gray)
                    }
                }
            }
        }
    }
}

@Composable
fun FixCard(fix: Fix, bn: Boolean) {
    val ctx = LocalContext.current
    var open by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${fix.icon}  ${if (bn) fix.titleBn else fix.titleEn}", fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text(if (bn) fix.descBn else fix.descEn, color = Color.DarkGray)
            if (open) {
                Text(if (bn) fix.stepsBn else fix.stepsEn)
                if (fix.adb != null) {
                    Text(fix.adb, fontSize = 12.sp, color = Color(0xFF176B87))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { copy(ctx, fix.adb) }) { Text(if (bn) "ADB command কপি" else "Copy ADB command") }
                        if (fix.adbUndo != null) OutlinedButton(onClick = { copy(ctx, fix.adbUndo) }) { Text(if (bn) "ফিরিয়ে আনার command" else "Undo command") }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { open = !open }) { Text(if (open) (if (bn) "বন্ধ করুন" else "Close") else (if (bn) "সমাধান দেখুন" else "Show fix")) }
                OutlinedButton(onClick = {
                    try { ctx.startActivity(Intent(fix.settingsAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    catch (e: Exception) { ctx.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }) { Text(if (bn) "Settings খুলুন" else "Open Settings") }
            }
        }
    }
}

fun open(ctx: Context, url: String) {
    try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) { }
}
fun copy(ctx: Context, text: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("adb", text))
    Toast.makeText(ctx, "Copied ✓", Toast.LENGTH_SHORT).show()
}
fun checkUpdate(ctx: Context, bn: Boolean, done: (String) -> Unit) {
    thread {
        val msg = try {
            val c = URL("https://api.github.com/repos/mdreanislam01-ai/HyperOS-Fix-Tools/releases/latest").openConnection() as HttpURLConnection
            c.setRequestProperty("User-Agent", "HyperOSFixTools")
            val body = c.inputStream.bufferedReader().readText()
            val tag = Regex("\"tag_name\"\\s*:\\s*\"([^\"]+)\"").find(body)?.groupValues?.get(1) ?: ""
            if (tag.removePrefix("v") == "1.0.0") (if (bn) "✅ সর্বশেষ version-ই আছে" else "✅ You have the latest version")
            else (if (bn) "🆕 নতুন version $tag আছে — GitHub থেকে download করুন" else "🆕 New version $tag available on GitHub")
        } catch (e: Exception) { if (bn) "আপডেট চেক করা যায়নি" else "Update check failed" }
        android.os.Handler(android.os.Looper.getMainLooper()).post { done(msg) }
    }
}
