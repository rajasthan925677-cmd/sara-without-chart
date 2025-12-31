package screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.sara567.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import viewmodal.HomeTickerViewModel
import viewmodal.HomeViewModel
import java.text.ParseException
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomePage(
    navController: NavController,
    drawerState: DrawerState,
    scope: CoroutineScope,
    viewModel: HomeViewModel,
    tickerViewModel: HomeTickerViewModel = HomeTickerViewModel()
) {
    val context = LocalContext.current
    BackHandler { (context as? Activity)?.finish() }

    val homeState by viewModel.homeState.collectAsState()
    val tickerState by tickerViewModel.state.collectAsState()

    Scaffold(
        topBar = { TopBar(navController, drawerState, scope) },
        bottomBar = { BottomNavigationBar(navController) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            RedTicker(tickerState.adminMessage)
            FundCardsRow(navController)
            Spacer(modifier = Modifier.padding(vertical = 2.5.dp))
            WhatsAppRow(
                whatsapp1 = tickerState.whatsapp1,
                whatsapp2 = tickerState.whatsapp2
            )
            Spacer(modifier = Modifier.padding(vertical = 3.75.dp))

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                when {
                    homeState.isLoading -> CircularProgressIndicator(color = Color(0xFF5D75E7))
                    homeState.error != null -> Text(
                        text = homeState.error ?: "Something went wrong",
                        color = Color.Red,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    else -> GameCardsColumn(navController, homeState.games)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBar(navController: NavController, drawerState: DrawerState, scope: CoroutineScope) {
    val density = LocalDensity.current
    TopAppBar(
        title = {
            Text(
                text = "SARA 567",
                fontWeight = FontWeight.Bold,
                fontSize = with(density) { 30.sp * density.density / 2 },
                color = Color.White,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        },
        navigationIcon = {
            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                Icon(
                    modifier = Modifier.size(with(density) { 40.dp * density.density / 2 }),
                    painter = painterResource(id = R.drawable.menu),
                    contentDescription = "Menu",
                    tint = Color(0xFFDCDCDC)
                )
            }
        },
        actions = {
            IconButton(onClick = { navController.navigate("funds") }) {
                Icon(
                    modifier = Modifier.size(with(density) { 35.dp * density.density / 2 }),
                    painter = painterResource(id = R.drawable.account_balance_wallet),
                    contentDescription = "Wallet",
                    tint = Color(0xFFDCDCDC)
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF5D75E7))
    )
}

@Composable
fun RedTicker(adminMessage: String) {
    val message = adminMessage.ifEmpty {
        "🔥 Welcome to Sara 567 App 🔥 Latest Results Live Here 🔥 Keep Playing & Enjoy 🔥 Big Jackpots Everyday 🔥"
    }

    var textWidth by remember { mutableStateOf(0) }
    val density = LocalDensity.current

    val infiniteTransition = rememberInfiniteTransition(label = "tickerAnim")
    val offsetX by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -(textWidth + 50).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 15000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "tickerOffset"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.LightGray)
            .padding(vertical = 1.5.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier
                .wrapContentWidth(unbounded = true)
                .offset { IntOffset(offsetX.roundToInt(), 0) }
        ) {
            Text(
                text = message,
                color = Color.Red,
                fontWeight = FontWeight.Bold,
                fontSize = with(density) { 14.sp * density.density / 2 },
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.onGloballyPositioned { coords ->
                    textWidth = coords.size.width
                }
            )
            Spacer(modifier = Modifier.width(with(density) { 50.dp * density.density / 2 }))
            Text(
                text = message,
                color = Color.Red,
                fontWeight = FontWeight.Bold,
                fontSize = with(density) { 14.sp * density.density / 2 },
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun WhatsAppRow(whatsapp1: String, whatsapp2: String) {
    val density = LocalDensity.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = with(density) { 12.dp * density.density / 2 }, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(whatsapp1, whatsapp2).forEach { num ->
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.whatsapp),
                    contentDescription = "WhatsApp",
                    modifier = Modifier.size(with(density) { 22.dp * density.density / 2 })
                )
                Spacer(modifier = Modifier.width(with(density) { 6.dp * density.density / 2 }))
                Text(
                    text = if (num.isNotEmpty()) num else "+91",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    fontSize = with(density) { 14.sp * density.density / 2 }
                )
            }
        }
    }
}

@Composable
fun FundCardsRow(navController: NavController) {
    val density = LocalDensity.current
    val screenWidth = with(density) { density.density * 360.dp.value } // Approximate screen width in pixels
    var textScaleFactor by remember { mutableStateOf(1f) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = with(density) { 12.dp * density.density / 2 }),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Add Fund Card
        Card(
            modifier = Modifier
                .weight(1f)
                .height(with(density) { 60.dp * density.density / 2 })
                .padding(end = with(density) { 6.dp * density.density / 2 })
                .clickable { navController.navigate("add_fund") },
            shape = RoundedCornerShape(with(density) { 40.dp * density.density / 2 }),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF5D75E7)),
            elevation = CardDefaults.elevatedCardElevation(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(with(density) { 12.dp * density.density / 2 }),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rupee),
                    contentDescription = "Add Fund",
                    modifier = Modifier.size(with(density) { 24.dp * density.density / 2 }),
                    tint = Color.White
                )
                Spacer(modifier = Modifier.width(with(density) { 8.dp * density.density / 2 }))
                Text(
                    text = "Add Fund",
                    fontWeight = FontWeight.Bold,
                    fontSize = with(density) {
                        val scaledSize = 18f * density.density / 2 * textScaleFactor
                        scaledSize.coerceAtMost(18f).sp // Convert to sp after coerceAtMost
                    },
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier
                        .wrapContentWidth()
                        .onGloballyPositioned { coords ->
                            // Calculate scale factor based on text width and available space
                            val textWidth = coords.size.width.toFloat()
                            val availableWidth = screenWidth / 2 - with(density) { (24.dp + 8.dp + 12.dp).toPx() }
                            if (textWidth > availableWidth) {
                                textScaleFactor = (availableWidth / textWidth).coerceAtMost(1f)
                            }
                        }
                )
            }
        }

        // Withdraw Fund Card
        Card(
            modifier = Modifier
                .weight(1f)
                .height(with(density) { 60.dp * density.density / 2 })
                .padding(start = with(density) { 6.dp * density.density / 2 })
                .clickable { navController.navigate("withdraw_fund") },
            shape = RoundedCornerShape(with(density) { 40.dp * density.density / 2 }),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF5D75E7)),
            elevation = CardDefaults.elevatedCardElevation(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(with(density) { 12.dp * density.density / 2 }),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.account_balance_wallet),
                    contentDescription = "Withdraw Fund",
                    modifier = Modifier.size(with(density) { 24.dp * density.density / 2 }),
                    tint = Color.White
                )
                Spacer(modifier = Modifier.width(with(density) { 8.dp * density.density / 2 }))
                Text(
                    text = "Withdraw Fund",
                    fontWeight = FontWeight.Bold,
                    fontSize = with(density) {
                        val scaledSize = 18f * density.density / 2 * textScaleFactor
                        scaledSize.coerceAtMost(18f).sp // Convert to sp after coerceAtMost
                    },
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier
                        .wrapContentWidth()
                        .onGloballyPositioned { coords ->
                            // Calculate scale factor based on text width and available space
                            val textWidth = coords.size.width.toFloat()
                            val availableWidth = screenWidth / 2 - with(density) { (24.dp + 8.dp + 12.dp).toPx() }
                            if (textWidth > availableWidth) {
                                textScaleFactor = (availableWidth / textWidth).coerceAtMost(1f)
                            }
                        }
                )
            }
        }
    }
}

@Composable
fun GameCardsColumn(navController: NavController, games: List<firebase.Game>) {
    val density = LocalDensity.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = with(density) { 12.dp * density.density / 2 })
    ) {
        if (games.isEmpty()) {
            Text(
                text = "Loading...",
                fontWeight = FontWeight.Bold,
                fontSize = with(density) { 16.sp * density.density / 2 },
                color = Color.Green,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        } else {
            games.forEach { game ->
                GameCard(navController, game)
                Spacer(modifier = Modifier.padding(vertical = 1.5.dp))
            }
        }
    }
}

@Composable
fun GameCard(navController: NavController, game: firebase.Game) {
    val sdf24 = java.text.SimpleDateFormat("HH:mm", Locale.getDefault())
    val sdf12 = java.text.SimpleDateFormat("hh:mm a", Locale.getDefault())
    val density = LocalDensity.current

    // Safe parsing for openTime (optimized - parse only once)
    val openFormatted = remember(game.openTime) {
        val openTimeStr = game.openTime.trim()
        if (openTimeStr.isNotEmpty()) {
            try {
                val parsed = sdf24.parse(openTimeStr)
                if (parsed != null) sdf12.format(parsed) else "N/A"
            } catch (e: ParseException) {
                "N/A" // Fallback display
            }
        } else {
            "N/A" // Fallback display
        }
    }

    // Safe parsing for closeTime (optimized - parse only once)
    val closeFormatted = remember(game.closeTime) {
        val closeTimeStr = game.closeTime.trim()
        if (closeTimeStr.isNotEmpty()) {
            try {
                val parsed = sdf24.parse(closeTimeStr)
                if (parsed != null) sdf12.format(parsed) else "N/A"
            } catch (e: ParseException) {
                "N/A" // Fallback display
            }
        } else {
            "N/A" // Fallback display
        }
    }

    val isCardActive = game.isCardActive // ViewModel calculates using server time

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = isCardActive) {
                val safeName = game.gameName.ifBlank { "Market" }
                navController.navigate(
                    "game_type/$safeName/${game.openTime}/${game.closeTime}"
                )
            },
        shape = RoundedCornerShape(with(density) { 34.dp * density.density / 2 }),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.elevatedCardElevation(16.dp)
    ) {
        Column(modifier = Modifier.padding(with(density) { 10.dp * density.density / 2 })) {
            Text(
                text = game.gameName,
                fontWeight = FontWeight.Bold,
                fontSize = with(density) { 20.sp * density.density / 2 },
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.padding(vertical = 2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Result: ${game.todayResult.ifEmpty { "*** ** ***" }}",
                    fontSize = with(density) { 12.sp * density.density / 2 },
                    fontWeight = FontWeight.Bold,
                    color = Color.Blue,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Start
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.play_circle),
                        contentDescription = "play button",
                        modifier = Modifier.size(with(density) { 50.dp * density.density / 2 }),
                        tint = if (isCardActive) Color(0xFF76FF03) else Color.Gray
                    )
                    Text(
                        text = if (!isCardActive) "Close for today" else "Play Game",
                        fontWeight = FontWeight.Bold,
                        fontSize = with(density) { 14.sp * density.density / 2 },
                        color = if (!isCardActive) Color.Red else Color.Black
                    )
                }
            }

            Spacer(modifier = Modifier.padding(vertical = 2.dp))
            Text(
                text = "Open Bids: $openFormatted",
                fontSize = with(density) { 12.sp * density.density / 2 },
                fontWeight = FontWeight.Bold,
                color = Color(0xFF36454F),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Start
            )
            Spacer(modifier = Modifier.padding(vertical = 1.dp))
            Text(
                text = "Close Bids: $closeFormatted",
                fontSize = with(density) { 12.sp * density.density / 2 },
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2F4F4F),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Start
            )
        }
    }
}

@Composable
fun BottomNavigationBar(navController: NavController) {
    val density = LocalDensity.current
    NavigationBar(containerColor = Color(0xFF5D75E7)) {
        listOf(
            Triple(R.drawable.bids1, "Bids", "bids"),
            Triple(R.drawable.rupee, "Rate", "game_rate"),
            Triple(R.drawable.home3, "Home", "home"),
            Triple(R.drawable.bank1, "Funds", "funds"),
            Triple(R.drawable.support1, "Support", "support")
        ).forEach { (icon, label, route) ->
            NavigationBarItem(
                icon = {
                    Icon(
                        painter = painterResource(id = icon),
                        contentDescription = label,
                        tint = Color.White,
                        modifier = Modifier.size(with(density) { 24.dp * density.density / 2 })
                    )
                },
                label = {
                    Text(
                        text = label,
                        fontSize = with(density) { 12.sp * density.density / 2 }
                    )
                },
                selected = false,
                onClick = { navController.navigate(route) }
            )
        }
    }
}