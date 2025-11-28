package com.focuslock2

import android.content.Intent
import android.provider.Settings
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import com.focuslock2.ui.theme.FocusLock2Theme

class ParentDashboardActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FocusLock2Theme {
                ParentDashboardScreen()
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun ParentDashboardScreen() {
        var selectedTab by remember { mutableIntStateOf(0) }
        val tabs = listOf("Set Apps", "Set Tasks")
        val ctx = LocalContext.current
        var requirePin by remember { mutableStateOf(Storage.getRequirePin(ctx)) }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)) {

                Text(
                    "Parent Dashboard",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { ctx.startActivity(Intent(ctx, CompletionLogsActivity::class.java)) },
                        modifier = Modifier.weight(1f)
                    ) { Text("View Logs") }
                    FilledTonalButton(
                        onClick = { ctx.startActivity(Intent(ctx, OptionsActivity::class.java)) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Options") }
                }
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Enable Lock", fontSize = 12.sp) }
                    OutlinedButton(
                        onClick = { ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Enable Overlay", fontSize = 12.sp) }
                }
                Spacer(modifier = Modifier.height(12.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Require PIN to complete tasks",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Switch(
                            checked = requirePin,
                            onCheckedChange = {
                                requirePin = it
                                Storage.setRequirePin(ctx, it)
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(text = title) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                when (selectedTab) {
                    0 -> AppTimeoutManager()
                    1 -> TaskManagerUI()
                }
            }
        }
    }

    @Composable
    fun AppTimeoutManager() {
        val context = LocalContext.current
        val pm = context.packageManager
        val apps = remember {
            val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(launcherIntent, 0)
                .sortedBy { it.loadLabel(pm).toString() }
        }

        var selectedApps by remember { mutableStateOf(Storage.getLockedApps(context)) }
        var blockedUntil by remember { mutableStateOf(Storage.getBlockedUntil(context)) }
        var query by remember { mutableStateOf("") }
        var manualPkg by remember { mutableStateOf("") }
        var showLockedDialog by remember { mutableStateOf(false) }

        Column(modifier = Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search apps") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = manualPkg,
                    onValueChange = { manualPkg = it },
                    label = { Text("Package name") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Button(onClick = {
                    if (manualPkg.isNotBlank()) {
                        selectedApps = selectedApps + manualPkg
                        Storage.setLockedApps(context, selectedApps)
                        context.sendBroadcast(Intent(MainActivity.ACTION_TASKS_UPDATED).setPackage(context.packageName))
                        manualPkg = ""
                    }
                    showLockedDialog = true
                }) { Text("Lock") }
            }

            if (showLockedDialog) {
                AlertDialog(
                    onDismissRequest = { showLockedDialog = false },
                    confirmButton = {
                        Button(onClick = { showLockedDialog = false }) { Text(stringResource(R.string.done)) }
                    },
                    title = { Text(stringResource(R.string.apps_locked_title)) },
                    text = {
                        val appNames = selectedApps.sorted().map { pkg ->
                            try {
                                val appInfo = pm.getApplicationInfo(pkg, 0)
                                pm.getApplicationLabel(appInfo).toString()
                            } catch (e: Exception) {
                                pkg
                            }
                        }
                        Text(appNames.joinToString("\n"))
                    }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(modifier = Modifier.weight(1f)) {
                items(apps) { app ->
                    val appName = app.loadLabel(pm).toString()
                    val pkgName = app.activityInfo.packageName
                    val checked = selectedApps.contains(pkgName)
                    val matches = query.isBlank() || appName.contains(
                        query,
                        ignoreCase = true
                    ) || pkgName.contains(query, ignoreCase = true)
                    if (!matches) return@items

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        selectedApps = if (isChecked) selectedApps + pkgName else selectedApps - pkgName
                                        Storage.setLockedApps(context, selectedApps)
                                        context.sendBroadcast(Intent(MainActivity.ACTION_TASKS_UPDATED).setPackage(context.packageName))
                                    }
                                )
                                Text(
                                    text = appName,
                                    fontSize = 16.sp,
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                            if (checked) {
                                var hours by remember { mutableIntStateOf(0) }
                                var minutes by remember { mutableIntStateOf(0) }
                                var seconds by remember { mutableIntStateOf(0) }
                                var showConfirm by remember { mutableStateOf(false) }

                                Row(
                                    modifier = Modifier
                                        .padding(start = 32.dp)
                                        .fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    ScrollNumberPicker(
                                        value = hours,
                                        range = 0..23,
                                        label = "H",
                                        onValueChange = { hours = it },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ScrollNumberPicker(
                                        value = minutes,
                                        range = 0..59,
                                        label = "M",
                                        onValueChange = { minutes = it },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ScrollNumberPicker(
                                        value = seconds,
                                        range = 0..59,
                                        label = "S",
                                        onValueChange = { seconds = it },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .padding(start = 32.dp, top = 8.dp)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(onClick = { showConfirm = true }) { Text("Set Timeout") }
                                    OutlinedButton(onClick = {
                                        Storage.clearBlock(context, pkgName)
                                        blockedUntil = Storage.getBlockedUntil(context)
                                    }) { Text("Clear") }
                                }

                                if (showConfirm) {
                                    AlertDialog(
                                        onDismissRequest = { showConfirm = false },
                                        confirmButton = {
                                            Button(onClick = {
                                                showConfirm = false
                                                val totalMs = ((hours * 3600) + (minutes * 60) + seconds) * 1000L
                                                if (totalMs > 0L) {
                                                    val until = System.currentTimeMillis() + totalMs
                                                    Storage.setBlockUntil(context, pkgName, until)
                                                    blockedUntil = Storage.getBlockedUntil(context)
                                                }
                                            }) { Text("Confirm") }
                                        },
                                        dismissButton = {
                                            OutlinedButton(onClick = { showConfirm = false }) { Text("Cancel") }
                                        },
                                        title = { Text("Confirm Timeout") },
                                        text = { Text("Apply timeout ${hours}h ${minutes}m ${seconds}s to $appName?") }
                                    )
                                }
                            }
                            val until = blockedUntil[pkgName]
                            if (until != null) {
                                val remaining = until - System.currentTimeMillis()
                                if (remaining > 0) {
                                    val h = (remaining / 3600000)
                                    val m = ((remaining % 3600000) / 60000)
                                    val s = ((remaining % 60000) / 1000)
                                    Text(
                                        "Remaining: ${h}h ${m}m ${s}s",
                                        modifier = Modifier.padding(start = 32.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun ScrollNumberPicker(
        value: Int,
        range: IntRange,
        label: String,
        onValueChange: (Int) -> Unit,
        modifier: Modifier = Modifier
    ) {
        Column(
            modifier = modifier.padding(end = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                items(range.count()) { idx ->
                    val num = range.first + idx
                    Box(
                        modifier = Modifier
                            .padding(2.dp)
                            .width(36.dp)
                            .height(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (num == value) {
                            FilledTonalButton(
                                onClick = { onValueChange(num) },
                                contentPadding = PaddingValues(0.dp)
                            ) { Text("$num") }
                        } else {
                            TextButton(
                                onClick = { onValueChange(num) },
                                contentPadding = PaddingValues(0.dp)
                            ) { Text("$num") }
                        }
                    }
                }
            }
            Text("$value", fontWeight = FontWeight.Bold)
        }
    }

    @Composable
    fun TaskManagerUI() {
        val context = LocalContext.current
        val tasks = remember { mutableStateListOf<String>().apply { addAll(Storage.getTasks(context)) } }
        var newTask by remember { mutableStateOf("") }

        Column(modifier = Modifier.fillMaxSize()) {
            if (tasks.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Text(
                        "No tasks created yet",
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            LazyColumn(modifier = Modifier.weight(1f)) {
                items(tasks) { task ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            Text(task, fontSize = 16.sp, modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = {
                                tasks.remove(task)
                                Storage.setTasks(context, tasks.toList())
                                context.sendBroadcast(Intent(MainActivity.ACTION_TASKS_UPDATED).setPackage(context.packageName))
                            }) { Text("Remove") }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newTask,
                    onValueChange = { newTask = it },
                    label = { Text("New Task") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Button(onClick = {
                    if (newTask.isNotBlank()) {
                        tasks.add(newTask)
                        Storage.setTasks(context, tasks.toList())
                        context.sendBroadcast(Intent(MainActivity.ACTION_TASKS_UPDATED).setPackage(context.packageName))
                        newTask = ""
                    }
                }) {
                    Text("Add")
                }
            }
        }
    }
}
