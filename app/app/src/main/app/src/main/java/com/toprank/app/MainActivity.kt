package com.toprank.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

private val Navy = Color(0xFF0B1020)
private val Panel = Color(0xFF161D36)
private val PanelLight = Color(0xFF1F2745)
private val Purple = Color(0xFF9B7BFF)
private val White = Color(0xFFF7F5FF)
private val Muted = Color(0xFF9AA3C7)
private val Success = Color(0xFF4ADE80)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(11, 16, 32)
        window.navigationBarColor = android.graphics.Color.rgb(11, 16, 32)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Purple,
                    onPrimary = White,
                    background = Navy,
                    surface = Panel,
                    onSurface = White
                )
            ) {
                TopRankApp()
            }
        }
    }
}

data class Task(val text: String, val done: Boolean)

@Composable
fun TopRankApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("toprank_v2", Context.MODE_PRIVATE) }

    var tab by remember { mutableStateOf("خانه") }
    var seconds by remember { mutableIntStateOf(25 * 60) }
    var running by remember { mutableStateOf(false) }
    var studied by remember { mutableIntStateOf(prefs.getInt("studied", 0)) }
    var tests by remember { mutableIntStateOf(prefs.getInt("tests", 0)) }
    var correct by remember { mutableIntStateOf(prefs.getInt("correct", 0)) }
    var newTask by remember { mutableStateOf("") }
    var tasks by remember {
        mutableStateOf(
            loadTasks(prefs).ifEmpty {
                listOf(
                    Task("فلسفه: مرور درس اول", false),
                    Task("عربی: حل ۲۰ تست", false),
                    Task("تاریخ: مطالعه فصل دوم", false)
                )
            }
        )
    }
    var pdfNames by remember { mutableStateOf(loadPdfs(prefs)) }

    fun saveStats() {
        prefs.edit().putInt("studied", studied).putInt("tests", tests).putInt("correct", correct).apply()
    }
    fun saveTasks() {
        val arr = JSONArray()
        tasks.forEach { t -> arr.put(JSONObject().put("text", t.text).put("done", t.done)) }
        prefs.edit().putString("tasks", arr.toString()).apply()
    }
    fun savePdfs() {
        prefs.edit().putString("pdfs", JSONArray(pdfNames).toString()).apply()
    }

    LaunchedEffect(running) {
        while (running && seconds > 0) {
            delay(1000)
            seconds--
        }
        if (seconds == 0) running = false
    }

    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Navy, Color(0xFF0F1528))))
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("TOP RANK", color = White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
                Text("مسیر موفقیت تو", color = Muted, fontSize = 12.sp)
            }
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(PanelLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.School, null, tint = Purple, modifier = Modifier.size(26.dp))
            }
        }

        Box(Modifier.weight(1f)) {
            when (tab) {
                "خانه" -> HomeScreen(studied, tests, correct, tasks) { tab = it }
                "برنامه" -> PlannerScreen(tasks, newTask, { newTask = it }, {
                    if (newTask.isNotBlank()) {
                        tasks = tasks + Task(newTask.trim(), false)
                        newTask = ""
                        saveTasks()
                    }
                }, { i ->
                    tasks = tasks.mapIndexed { idx, t -> if (idx == i) t.copy(done = !t.done) else t }
                    saveTasks()
                }, { i ->
                    tasks = tasks.filterIndexed { idx, _ -> idx != i }
                    saveTasks()
                })
                "مطالعه" -> TimerScreen(seconds, running, { running = !running }, {
                    running = false
                    seconds = 25 * 60
                }, {
                    studied += 25
                    saveStats()
                    running = false
                    seconds = 25 * 60
                })
                "کتابخانه" -> LibraryScreen(pdfNames, {
                    pdfNames = pdfNames + it
                    savePdfs()
                }, { i ->
                    pdfNames = pdfNames.filterIndexed { idx, _ -> idx != i }
                    savePdfs()
                })
                "آمار" -> StatsScreen(studied, tests, correct, {
                    tests++
                    saveStats()
                }, {
                    correct++
                    saveStats()
                })
            }
        }

        NavigationBar(containerColor = Panel, tonalElevation = 0.dp) {
            listOf(
                Triple("خانه", Icons.Default.Home, Icons.Outlined.Home),
                Triple("برنامه", Icons.Default.CalendarMonth, Icons.Outlined.CalendarMonth),
                Triple("مطالعه", Icons.Default.Timer, Icons.Outlined.Timer),
                Triple("کتابخانه", Icons.Default.MenuBook, Icons.Outlined.MenuBook),
                Triple("آمار", Icons.Default.Insights, Icons.Outlined.Insights)
            ).forEach { (label, sel, unsel) ->
                NavigationBarItem(
                    selected = tab == label,
                    onClick = { tab = label },
                    icon = { Icon(if (tab == label) sel else unsel, label) },
                    label = { Text(label, fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Purple,
                        selectedTextColor = Purple,
                        indicatorColor = Navy,
                        unselectedIconColor = Muted,
                        unselectedTextColor = Muted
                    )
                )
            }
        }
    }
}

fun loadTasks(prefs: android.content.SharedPreferences): List<Task> {
    return try {
        val json = prefs.getString("tasks", null) ?: return emptyList()
        val arr = JSONArray(json)
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Task(o.getString("text"), o.getBoolean("done"))
        }
    } catch (e: Exception) { emptyList() }
}

fun loadPdfs(prefs: android.content.SharedPreferences): List<String> {
    return try {
        val json = prefs.getString("pdfs", null) ?: return emptyList()
        val arr = JSONArray(json)
        (0 until arr.length()).map { arr.getString(it) }
    } catch (e: Exception) { emptyList() }
}

@Composable
private fun HomeScreen(studied: Int, tests: Int, correct: Int, tasks: List<Task>, onTab: (String) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("سلام، آماده‌ای بدرخشی؟ ✨", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth())
        }
        item {
            Surface(color = Purple.copy(alpha = 0.15f), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text("هر قدم کوچک، تو را به هدفت نزدیک‌تر می‌کند.", color = White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("امروز با تمرکز شروع کن. موفقیت از استمرار ساخته می‌شود.", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("دقایق مطالعه", "$studied", Icons.Default.MenuBook, Modifier.weight(1f))
                StatCard("آزمون‌ها", "$tests", Icons.Default.Quiz, Modifier.weight(1f))
                StatCard("پاسخ درست", "$correct", Icons.Default.CheckCircle, Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("برنامه امروز", color = White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("مشاهده همه", color = Purple, fontSize = 13.sp, modifier = Modifier.clickable { onTab("برنامه") })
            }
        }
        items(minOf(tasks.size, 4)) { i ->
            val task = tasks[i]
            Surface(color = Panel, shape = RoundedCornerShape(14.dp)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (task.done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked, null, tint = if (task.done) Success else Muted, modifier = Modifier.size(22.dp))
                    Text(task.text, color = if (task.done) Muted else White, fontSize = 13.sp, textDecoration = if (task.done) TextDecoration.LineThrough else null, modifier = Modifier.padding(start = 12.dp))
                }
            }
        }
        item {
            Button(onClick = { onTab("مطالعه") }, modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Purple), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Default.PlayArrow, null)
                Spacer(Modifier.width(8.dp))
                Text("شروع جلسه مطالعه", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PlannerScreen(tasks: List<Task>, newTask: String, onNew: (String) -> Unit, onAdd: () -> Unit, onToggle: (Int) -> Unit, onDelete: (Int) -> Unit) {
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Text("برنامه‌ریزی روزانه", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("کارهای امروزت را ثبت و پیگیری کن.", color = Muted, modifier = Modifier.padding(top = 4.dp, bottom = 16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newTask, onValueChange = onNew, modifier = Modifier.weight(1f),
                placeholder = { Text("مثلاً مرور جامعه‌شناسی", color = Muted) }, singleLine = true, shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Purple, unfocusedBorderColor = PanelLight, focusedTextColor = White, unfocusedTextColor = White, cursorColor = Purple)
            )
            IconButton(onClick = onAdd) { Icon(Icons.Default.AddCircle, null, tint = Purple, modifier = Modifier.size(36.dp)) }
        }
        Spacer(Modifier.height(16.dp))
        if (tasks.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("هنوز کاری اضافه نکرده‌ای", color = Muted) }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(tasks) { index, task ->
                    Surface(color = Panel, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(task.done, { onToggle(index) }, colors = CheckboxDefaults.colors(checkedColor = Purple, uncheckedColor = Muted))
                            Text(task.text, color = if (task.done) Muted else White, textDecoration = if (task.done) TextDecoration.LineThrough else null, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDelete(index) }) { Icon(Icons.Default.Delete, null, tint = Muted.copy(alpha = 0.7f), modifier = Modifier.size(20.dp)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerScreen(seconds: Int, running: Boolean, onToggle: () -> Unit, onReset: () -> Unit, onSave: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("تایمر تمرکز", color = White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text("۲۵ دقیقه تمرکز  •  ۵ دقیقه استراحت", color = Muted, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(36.dp))
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(240.dp).clip(CircleShape).background(Panel)) {
            Text(String.format("%02d:%02d", seconds / 60, seconds % 60), color = White, fontSize = 52.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(32.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onToggle, colors = ButtonDefaults.buttonColors(containerColor = Purple), shape = RoundedCornerShape(14.dp), modifier = Modifier.height(50.dp)) {
                Icon(if (running) Icons.Default.Pause else Icons.Default.PlayArrow, null)
                Spacer(Modifier.width(6.dp))
                Text(if (running) "توقف" else "شروع", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = onReset, shape = RoundedCornerShape(14.dp), modifier = Modifier.height(50.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = White)) {
                Text("بازنشانی")
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = onSave, colors = ButtonDefaults.buttonColors(containerColor = Success.copy(alpha = 0.9f)), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth(0.75f).height(48.dp)) {
            Icon(Icons.Default.Check, null)
            Spacer(Modifier.width(6.dp))
            Text("ثبت جلسه (+۲۵ دقیقه)")
        }
        Text("با پایان هر جلسه، زمان مطالعه‌ات را ثبت کن.", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 20.dp))
    }
}

@Composable
private fun LibraryScreen(files: List<String>, onAdd: (String) -> Unit, onRemove: (Int) -> Unit) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { onAdd(it.lastPathSegment?.substringAfterLast('/') ?: "فایل PDF") }
    }
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Text("کتابخانه PDF", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("جزوه‌ها و کتاب‌هایت را یک‌جا نگه دار.", color = Muted, modifier = Modifier.padding(top = 4.dp, bottom = 18.dp))
        Button(onClick = { picker.launch(arrayOf("application/pdf")) }, colors = ButtonDefaults.buttonColors(containerColor = Purple), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Icon(Icons.Default.UploadFile, null)
            Spacer(Modifier.width(8.dp))
            Text("افزودن فایل PDF", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(18.dp))
        if (files.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.PictureAsPdf, null, tint = Muted, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("هنوز فایلی اضافه نکرده‌ای", color = Muted)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(files) { index, name ->
                    Surface(color = Panel, shape = RoundedCornerShape(14.dp)) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PictureAsPdf, null, tint = Purple)
                            Text(name, color = White, modifier = Modifier.weight(1f).padding(start = 12.dp), fontSize = 14.sp)
                            IconButton(onClick = { onRemove(index) }) { Icon(Icons.Default.Close, null, tint = Muted, modifier = Modifier.size(18.dp)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsScreen(studied: Int, tests: Int, correct: Int, onAddTest: () -> Unit, onAddCorrect: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("گزارش عملکرد", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        StatCard("دقایق ثبت‌شده مطالعه", "$studied", Icons.Default.Schedule, Modifier.fillMaxWidth())
        StatCard("تعداد آزمون‌های ثبت‌شده", "$tests", Icons.Default.Quiz, Modifier.fillMaxWidth())
        StatCard("پاسخ‌های درست ثبت‌شده", "$correct", Icons.Default.CheckCircle, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Button(onClick = onAddTest, colors = ButtonDefaults.buttonColors(containerColor = Purple), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Text("ثبت یک آزمون", fontWeight = FontWeight.Bold)
        }
        OutlinedButton(onClick = onAddCorrect, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(50.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = White)) {
            Text("ثبت یک پاسخ درست")
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = modifier) {
        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = Purple, modifier = Modifier.size(22.dp))
            Text(value, color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
            Text(title, color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center)
        }
    }
}
