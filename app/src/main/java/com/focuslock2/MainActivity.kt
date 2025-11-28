package com.focuslock2

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.focuslock2.ui.theme.FocusLock2Theme
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    private var tasksUpdateReceiver: BroadcastReceiver? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FocusLock2Theme {
                ChildHome()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        setContent {
            FocusLock2Theme {
                ChildHome()
            }
        }
    }

    companion object {
        const val ACTION_TASKS_UPDATED = "com.focuslock2.TASKS_UPDATED"
    }
}

@Composable
fun ChildHome() {
    val context = LocalContext.current
    var tasksState by remember { mutableStateOf(Storage.getTasks(context)) }
    var lockedAppsState by remember { mutableStateOf(Storage.getLockedApps(context)) }
    var completedState by remember { mutableStateOf(Storage.getLogs(context)) }
    val requirePinState = remember { mutableStateOf(Storage.getRequirePin(context)) }

    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                tasksState = Storage.getTasks(context)
                lockedAppsState = Storage.getLockedApps(context)
                completedState = Storage.getLogs(context)
            }
        }
        val filter = IntentFilter(MainActivity.ACTION_TASKS_UPDATED)
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose {
            context.unregisterReceiver(receiver)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)) {

            Text(
                "My Tasks",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (tasksState.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Text(
                        "No tasks assigned",
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                    items(tasksState) { task ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(task, modifier = Modifier.weight(1f))
                                Button(onClick = {
                                    if (requirePinState.value) {
                                        val i = Intent(context, VerifyAccessActivity::class.java)
                                        i.putExtra("mode", "complete_task")
                                        i.putExtra("task_name", task)
                                        context.startActivity(i)
                                    } else {
                                        val updated = tasksState.toMutableList()
                                        updated.remove(task)
                                        tasksState = updated
                                        Storage.setTasks(context, updated)
                                        val dateFormat = SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault())
                                        val formattedDate = dateFormat.format(Date())
                                        Storage.addLog(context, "$task - Completed on $formattedDate")
                                        completedState = Storage.getLogs(context)
                                    }
                                }) {
                                    Text(if (requirePinState.value) "Complete (PIN)" else "Complete")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                "Locked Apps",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (lockedAppsState.isEmpty()) {
                Text(
                    "No apps locked",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 150.dp)) {
                    items(lockedAppsState.toList()) { pkg ->
                        val appName = try {
                            val appInfo = context.packageManager.getApplicationInfo(pkg, 0)
                            context.packageManager.getApplicationLabel(appInfo).toString()
                        } catch (e: PackageManager.NameNotFoundException) {
                            pkg
                        }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                            )
                        ) {
                            Text(
                                appName,
                                modifier = Modifier.padding(12.dp),
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                "Completed Tasks",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (completedState.isEmpty()) {
                Text(
                    "No completed tasks yet",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(completedState.reversed()) { log ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                            )
                        ) {
                            Text(
                                log,
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    context.startActivity(Intent(context, VerifyAccessActivity::class.java))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Settings")
            }
        }
    }
}
