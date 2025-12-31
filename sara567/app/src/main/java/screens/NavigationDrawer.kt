package screens

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DrawerState
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import firebase.SharedPrefHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

@Composable
fun NavigationDrawer(
    navController: NavController,
    shareLink: String,
    drawerState: DrawerState,
    scope: CoroutineScope,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    var showSettings by remember { mutableStateOf(false) }
    var mainNotification by remember { mutableStateOf(true) }
    var gameNotification by remember { mutableStateOf(true) }

    var mobNo by remember { mutableStateOf(SharedPrefHelper.getMobile(context) ?: "XXXXXXXXXX") }
    val userName = SharedPrefHelper.getUsername(context) ?: "User"
    val drawerWidth = with(density) { 250.dp * density.density / 2 }

    // Firestore se share link fetch karne ka state
    var dynamicShareLink by remember { mutableStateOf(shareLink) }

    // Firestore se data fetch karo in background thread
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            try {
                val db = FirebaseFirestore.getInstance()
                val document = db.collection("appInfo").document("share").get().await()
                withContext(Dispatchers.Main) {
                    if (document != null && document.exists()) {
                        dynamicShareLink = document.getString("link") ?: ""
                    }
                }
            } catch (e: Exception) {
                println("Error fetching share link: ${e.message}")
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(drawerWidth),
                drawerContainerColor = Color(0xFFFFFFFF)
            ) {
                LazyColumn {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(with(density) { 16.dp * density.density / 2 })
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "User",
                                tint = Color.Gray,
                                modifier = Modifier.size(with(density) { 40.dp * density.density / 2 })
                            )
                            Spacer(modifier = Modifier.width(with(density) { 8.dp * density.density / 2 }))
                            Column {
                                Text(
                                    userName,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                    fontSize = with(density) { 16.sp * density.density / 2 }
                                )
                                Text(
                                    mobNo,
                                    fontSize = with(density) { 12.sp * density.density / 2 },
                                    color = Color.Gray
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(with(density) { 10.dp * density.density / 2 }))
                    }

                    val drawerItems = listOf(
                        "Home" to Icons.Default.Home,
                        "Bid History" to Icons.Default.DateRange,
                        "Funds" to Icons.Default.Add,
                        "Game Rate" to Icons.Default.Star,
                        "Settings" to Icons.Default.Settings,
                        "Share App" to Icons.Default.Share,
                        "Logout" to Icons.AutoMirrored.Filled.ExitToApp
                    )

                    items(drawerItems) { (title, icon) ->
                        DrawerItem(title, icon) {
                            when (title) {
                                "Settings" -> showSettings = !showSettings // Toggle settings without closing drawer
                                else -> {
                                    scope.launch {
                                        drawerState.close() // Close drawer for other items
                                    }
                                    when (title) {
                                        "Home" -> navController.navigate("home")
                                        "Bid History" -> navController.navigate("bids")
                                        "Funds" -> navController.navigate("funds")
                                        "Game Rate" -> navController.navigate("game_rate")
                                        "Share App" -> {
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "Download our app via this link - safe, secure and trusted platform since 2007 \n : $dynamicShareLink"
                                                )
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Share via"))
                                        }
                                        "Logout" -> {
                                            SharedPrefHelper.logout(context)
                                            navController.navigate("signin") {
                                                popUpTo("home") { inclusive = true }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Render Settings toggles right after Settings item
                        if (title == "Settings" && showSettings) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = with(density) { 24.dp * density.density / 2 },
                                        top = with(density) { 8.dp * density.density / 2 },
                                        bottom = with(density) { 8.dp * density.density / 2 },
                                        end = with(density) { 16.dp * density.density / 2 }
                                    )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = with(density) { 6.dp * density.density / 2 }),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Main Notification",
                                        fontSize = with(density) { 14.sp * density.density / 2 },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = mainNotification,
                                        onCheckedChange = { checked ->
                                            mainNotification = checked
                                            CoroutineScope(Dispatchers.IO).launch {
                                                try {
                                                    if (checked) {
                                                        FirebaseMessaging.getInstance()
                                                            .subscribeToTopic("main_notifications")
                                                            .await()
                                                    } else {
                                                        FirebaseMessaging.getInstance()
                                                            .unsubscribeFromTopic("main_notifications")
                                                            .await()
                                                    }
                                                } catch (e: Exception) {
                                                    println("Error updating main notification subscription: ${e.message}")
                                                }
                                            }
                                        }
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = with(density) { 6.dp * density.density / 2 }),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Game Notification",
                                        fontSize = with(density) { 14.sp * density.density / 2 },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = gameNotification,
                                        onCheckedChange = { checked ->
                                            gameNotification = checked
                                            CoroutineScope(Dispatchers.IO).launch {
                                                try {
                                                    if (checked) {
                                                        FirebaseMessaging.getInstance()
                                                            .subscribeToTopic("game_notifications")
                                                            .await()
                                                    } else {
                                                        FirebaseMessaging.getInstance()
                                                            .unsubscribeFromTopic("game_notifications")
                                                            .await()
                                                    }
                                                } catch (e: Exception) {
                                                    println("Error updating game notification subscription: ${e.message}")
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) {
        content()
    }
}

@Composable
fun DrawerItem(title: String, icon: ImageVector, onClick: () -> Unit) {
    val density = LocalDensity.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(with(density) { 12.dp * density.density / 2 }),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = Color.Black,
            modifier = Modifier.size(with(density) { 24.dp * density.density / 2 })
        )
        Spacer(modifier = Modifier.width(with(density) { 16.dp * density.density / 2 }))
        Text(
            text = title,
            fontSize = with(density) { 16.sp * density.density / 2 }
        )
    }
}