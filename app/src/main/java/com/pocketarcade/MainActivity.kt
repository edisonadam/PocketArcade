package com.pocketarcade

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

private val Ink = Color(0xFF080808)
private val Paper = Color(0xFFF7F7F7)
private val Muted = Color(0xFFBDBDBD)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PocketArcadeApp() }
    }
}

@Composable
fun PocketArcadeApp() {
    var tab by remember { mutableStateOf("Home") }
    var selectedGame by remember { mutableStateOf<String?>(null) }

    MaterialTheme(
        colorScheme = lightColorScheme(
            background = Paper,
            surface = Paper,
            primary = Ink,
            onPrimary = Paper,
            onBackground = Ink,
            onSurface = Ink
        )
    ) {
        Surface(Modifier.fillMaxSize(), color = Paper) {
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(26.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("POCKET", fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    Spacer(Modifier.width(7.dp))
                    Text("ARCADE", fontSize = 13.sp, letterSpacing = 3.sp)
                    Spacer(Modifier.weight(1f))
                    Text("0.1", fontSize = 11.sp, color = Color.Gray)
                }
                Spacer(Modifier.height(30.dp))

                if (selectedGame != null) {
                    GameScreen(name = selectedGame!!, onBack = { selectedGame = null })
                } else {
                    when (tab) {
                        "Home" -> HomeScreen(onPlay = { selectedGame = it })
                        "Games" -> GamesScreen(onPlay = { selectedGame = it })
                        "IRL" -> SimplePage("IRL GAMES", "Pass-the-phone party games are coming next.")
                        "Create" -> SimplePage("GAME CREATOR", "Build a game from reusable templates.")
                        else -> SimplePage("YOUR PROFILE", "Your scores and creations will live here.")
                    }
                }

                Spacer(Modifier.weight(1f))
                if (selectedGame == null) {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf("Home", "Games", "IRL", "Create", "Profile").forEach { item ->
                            Column(
                                Modifier.clickable { tab = item }.padding(5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    Modifier.size(width = 27.dp, height = 3.dp)
                                        .background(if (tab == item) Ink else Muted)
                                )
                                Spacer(Modifier.height(7.dp))
                                Text(
                                    item,
                                    fontSize = 10.sp,
                                    fontWeight = if (tab == item) FontWeight.Bold else FontWeight.Normal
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
private fun HomeScreen(onPlay: (String) -> Unit) {
    Text(
        "SMALL GAMES.\nBIG ENERGY.",
        fontSize = 34.sp,
        lineHeight = 37.sp,
        fontWeight = FontWeight.Black
    )
    Spacer(Modifier.height(12.dp))
    Text("A tiny offline arcade. No downloads required to play.", color = Color.DarkGray, fontSize = 13.sp)
    Spacer(Modifier.height(28.dp))
    Text("START PLAYING", fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(12.dp))
    GameTile("Snake", "ARCADE · CLASSIC") { onPlay("Snake") }
    Spacer(Modifier.height(10.dp))
    GameTile("Reaction Test", "REACTION · QUICK PLAY") { onPlay("Reaction Test") }
    Spacer(Modifier.height(10.dp))
    GameTile("Pong", "ARCADE · TWO PLAYER") { onPlay("Pong") }
    Spacer(Modifier.height(25.dp))
    Text("BUILT TO WORK OFFLINE", fontSize = 10.sp, letterSpacing = 2.sp, color = Color.Gray)
}

@Composable
private fun GamesScreen(onPlay: (String) -> Unit) {
    Text("GAME LIBRARY", fontSize = 29.sp, fontWeight = FontWeight.Black)
    Spacer(Modifier.height(8.dp))
    Text("The first collection. More games will share the same engine.", fontSize = 12.sp, color = Color.DarkGray)
    Spacer(Modifier.height(18.dp))
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(listOf("Snake", "Pong", "Reaction Test", "Memory Grid", "Maze", "Brick Breaker")) { game ->
            GameTile(game, "PLAY") { onPlay(game) }
        }
    }
}

@Composable
private fun GameTile(title: String, subtitle: String, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .background(Ink, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Text(title, color = Paper, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text(subtitle, color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
    }
}

@Composable
private fun SimplePage(title: String, description: String) {
    Text(title, fontSize = 29.sp, fontWeight = FontWeight.Black)
    Spacer(Modifier.height(12.dp))
    Text(description, color = Color.DarkGray, fontSize = 13.sp)
}

@Composable
private fun GameScreen(name: String, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Text(
            "‹ BACK",
            Modifier.clickable { onBack() },
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(25.dp))
        Text(name.uppercase(), fontSize = 30.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(12.dp))
        when (name) {
            "Reaction Test" -> ReactionTest()
            else -> ComingSoonGame(name)
        }
    }
}

@Composable
private fun ReactionTest() {
    var state by remember { mutableStateOf("READY") }
    var startedAt by remember { mutableLongStateOf(0L) }
    var result by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state) {
        if (state == "WAITING") {
            delay(Random.nextLong(1500L, 4500L))
            if (state == "WAITING") {
                startedAt = System.currentTimeMillis()
                state = "GO"
            }
        }
    }

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(50.dp))
        Text(
            result ?: when (state) {
                "WAITING" -> "Wait for GO..."
                "GO" -> "Tap now!"
                else -> "Test your reaction time"
            },
            fontSize = 17.sp
        )
        Spacer(Modifier.height(25.dp))
        Button(
            onClick = {
                when (state) {
                    "READY" -> {
                        result = null
                        state = "WAITING"
                    }
                    "WAITING" -> {
                        result = "Too early! Try again."
                        state = "READY"
                    }
                    "GO" -> {
                        result = "Your time: ${System.currentTimeMillis() - startedAt} ms"
                        state = "READY"
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper)
        ) {
            Text(if (state == "READY") "START TEST" else if (state == "WAITING") "WAIT..." else "GO! TAP NOW")
        }
        if (result != null) {
            Spacer(Modifier.height(15.dp))
            Text("Tap start to try again.", fontSize = 12.sp, color = Color.Gray)
        }
    }
}

@Composable
private fun ComingSoonGame(name: String) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(60.dp))
        Text(name, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text("This game is queued for the shared game engine.", color = Color.Gray, fontSize = 12.sp)
    }
}
