package com.everythinghumsafar.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF0A1020)
private val Panel = Color(0xFF151F33)
private val Accent = Color(0xFF8B7CFF)
private val Muted = Color(0xFF9EABC2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HumsafarHome() }
    }
}

@Composable
private fun HumsafarHome() {
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Accent, background = Ink, surface = Panel,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(containerColor = Ink, bottomBar = { BottomNavigationBar() }) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(46.dp).background(Brush.linearGradient(listOf(Accent, Color(0xFF35C9D0))), CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.AutoAwesome, null, tint = Color.White)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("EVERYTHING HUMSAFAR", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("Your AI companion for getting things done", fontSize = 11.sp, color = Muted)
                        }
                        Icon(Icons.Default.Settings, "Settings", tint = Muted)
                    }
                }
                item {
                    Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF25204A), Color(0xFF142C3B))), RoundedCornerShape(24.dp)).padding(22.dp)) {
                        Text("HELLO! I'M HUMSAFAR AI", color = Color(0xFFBDB4FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text("What can I help\\nyou create today?", color = Color.White, fontSize = 27.sp, lineHeight = 33.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text("Ask, plan, learn, build — one step at a time.", color = Muted, fontSize = 13.sp)
                        Spacer(Modifier.height(18.dp))
                        Button(onClick = { }, shape = RoundedCornerShape(14.dp)) {
                            Icon(Icons.Default.Mic, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Start a conversation")
                        }
                    }
                }
                item { Text("YOUR AI WORKSPACE", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                item { FeatureCard(Icons.Default.AutoAwesome, "Main AI Agent", "Your central assistant for questions, plans and tasks.", "Core system — in development") }
                item { FeatureCard(Icons.Default.Code, "Coding Agent", "Plan projects, create files and help debug code.", "Planned module") }
                item { FeatureCard(Icons.Default.Explore, "Research Agent", "Explore topics and compare information carefully.", "Planned module") }
                item { FeatureCard(Icons.Default.VideoLibrary, "AI Creative Studio", "Future tools for video, images and audio.", "Planned module") }
                item {
                    Text("Built step by step. Actions that affect your device or accounts will always require clear permission.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun FeatureCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, description: String, status: String) {
    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).background(Color(0xFF292B4B), RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color(0xFFBDB4FF))
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Spacer(Modifier.height(3.dp))
            Text(description, color = Muted, fontSize = 11.sp, lineHeight = 15.sp)
            Spacer(Modifier.height(5.dp))
            Text(status, color = Color(0xFF9C91FF), fontSize = 10.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun BottomNavigationBar() {
    NavigationBar(containerColor = Color(0xFF10192A)) {
        NavigationBarItem(selected = true, onClick = { }, icon = { Icon(Icons.Default.AutoAwesome, null) }, label = { Text("Home") })
        NavigationBarItem(selected = false, onClick = { }, icon = { Icon(Icons.Default.Explore, null) }, label = { Text("Agents") })
        NavigationBarItem(selected = false, onClick = { }, icon = { Icon(Icons.Default.Code, null) }, label = { Text("Projects") })
        NavigationBarItem(selected = false, onClick = { }, icon = { Icon(Icons.Default.Settings, null) }, label = { Text("Settings") })
    }
}
