package com.fruitmatch.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val android.content.Context.dataStore by preferencesDataStore(name = "fruit_match")
private val LEVEL_KEY = intPreferencesKey("saved_level")
private val fruitList = listOf("🍎", "🍌", "🍇", "🍊", "🍓", "🍉", "🍍", "🥝", "🍒", "🥥", "🍐", "🫐", "🥭", "🍋", "🍑", "🍈", "🍏", "🍅")
private val pageColor = Color(0xFFF3F7EE)
private val leafColor = Color(0xFF57966E)
private val cardColor = Color(0xFFA8D5B2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val factory = FruitViewModel.Factory(application)
        setContent {
            MaterialTheme {
                val game: FruitViewModel = viewModel(factory = factory)
                FruitMatchScreen(game)
            }
        }
    }
}

data class FruitCard(val id: Int, val fruit: String, val faceUp: Boolean = false, val matched: Boolean = false)

class FruitViewModel(private val app: android.app.Application) : ViewModel() {
    private val savedLevel = app.dataStore.data.map { it[LEVEL_KEY] ?: 1 }
    val levelFlow = savedLevel
    var level = 1
        private set
    var cards = listOf<FruitCard>()
        private set
    var firstPick: Int? = null
        private set
    var locked = false
        private set
    var started = false
        private set
    var completed = false
        private set
    var matchedPairs = 0
        private set

    init {
        viewModelScope.launch {
            savedLevel.collect { level = it.coerceAtLeast(1) }
        }
    }

    fun start() {
        val count = minOf(4 + (level - 1) * 2, fruitList.size)
        val deck = (fruitList.take(count) + fruitList.take(count)).shuffled()
        cards = deck.mapIndexed { index, fruit -> FruitCard(index, fruit) }
        firstPick = null
        locked = false
        matchedPairs = 0
        completed = false
        started = true
    }

    fun flip(index: Int) {
        if (locked || index !in cards.indices || cards[index].faceUp || cards[index].matched) return
        cards = cards.toMutableList().also { it[index] = it[index].copy(faceUp = true) }
        val first = firstPick
        if (first == null) {
            firstPick = index
            return
        }
        if (cards[first].fruit == cards[index].fruit) {
            cards = cards.toMutableList().also {
                it[first] = it[first].copy(matched = true)
                it[index] = it[index].copy(matched = true)
            }
            matchedPairs++
            firstPick = null
            if (cards.all { it.matched }) completed = true
        } else {
            locked = true
            viewModelScope.launch {
                kotlinx.coroutines.delay(700)
                cards = cards.toMutableList().also {
                    it[first] = it[first].copy(faceUp = false)
                    it[index] = it[index].copy(faceUp = false)
                }
                firstPick = null
                locked = false
            }
        }
    }

    fun nextLevel() {
        level += 1
        viewModelScope.launch { app.dataStore.edit { it[LEVEL_KEY] = level } }
        start()
    }

    fun home() {
        started = false
        completed = false
    }

    class Factory(private val app: android.app.Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FruitViewModel(app) as T
        }
    }
}

@Composable
private fun FruitMatchScreen(game: FruitViewModel) {
    val savedLevel by game.levelFlow.collectAsState(initial = 1)
    // The ViewModel owns game state; this counter refreshes Compose after each user action.
    androidx.compose.runtime.key(savedLevel) {
        var refresh by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
        fun update(action: () -> Unit) { action(); refresh++ }
        Surface(modifier = Modifier.fillMaxSize(), color = pageColor) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("🍉  FRUIT MATCH", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF29443A))
                Spacer(Modifier.height(24.dp))
                when {
                    game.completed -> {
                        Text("🎉 🍍 🎉", fontSize = 42.sp)
                        Text("Great job!", fontSize = 25.sp, fontWeight = FontWeight.Bold)
                        Text("You found every fruit.")
                        Spacer(Modifier.height(18.dp))
                        Button(onClick = { update { game.nextLevel() } }, colors = ButtonDefaults.buttonColors(containerColor = leafColor)) { Text("Next level") }
                        TextButtonLabel("Home") { update { game.home() } }
                    }
                    !game.started -> {
                        Text("🍓  🍊  🍇", fontSize = 42.sp)
                        Spacer(Modifier.height(12.dp))
                        Text("Ready to play?", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text("Turn over cards and find matching fruits.", color = Color.Gray)
                        Spacer(Modifier.height(20.dp))
                        Button(onClick = { update { game.start() } }, colors = ButtonDefaults.buttonColors(containerColor = leafColor)) { Text("Start game") }
                        if (savedLevel > 1) Text("Saved progress: level $savedLevel", color = Color.Gray)
                    }
                    else -> {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Level $savedLevel", fontWeight = FontWeight.Bold)
                            Text("Pairs: ${game.matchedPairs} / ${game.cards.size / 2}")
                        }
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { if (game.cards.isEmpty()) 0f else game.matchedPairs.toFloat() / (game.cards.size / 2) },
                            modifier = Modifier.fillMaxWidth(),
                            color = leafColor
                        )
                        Spacer(Modifier.height(18.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(if (game.cards.size > 16) 5 else 4),
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            verticalArrangement = Arrangement.spacedBy(9.dp),
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            itemsIndexed(game.cards, key = { _, card -> card.id }) { index, card ->
                                Box(
                                    modifier = Modifier.aspectRatio(1f)
                                        .background(if (card.matched) Color(0xFFDCEFE0) else if (card.faceUp) Color.White else cardColor, RoundedCornerShape(14.dp))
                                        .clickable(enabled = !card.matched && !card.faceUp && !game.locked) { update { game.flip(index) } },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(if (card.faceUp || card.matched) card.fruit else "✿", fontSize = 30.sp)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(if (game.locked) "Try another pair…" else "Choose two cards")
                        TextButtonLabel("Back to home") { update { game.home() } }
                    }
                }
                // Read the local revision so state mutations trigger recomposition.
                if (refresh < 0) Text("")
            }
        }
    }
}

@Composable
private fun TextButtonLabel(label: String, onClick: () -> Unit) {
    Text(label, modifier = Modifier.clickable(onClick = onClick).padding(12.dp), color = leafColor, fontWeight = FontWeight.SemiBold)
}
