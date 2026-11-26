package com.dealer.stockhouse.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dealer.stockhouse.data.StockMovement
import com.dealer.stockhouse.ui.ProductViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockHistoryScreen(viewModel: ProductViewModel, onBack: () -> Unit) {
    val movements by viewModel.allMovements.collectAsState()
    var filter by remember { mutableStateOf("ALL") } // ALL / IN / OUT

    val filtered = when (filter) {
        "IN" -> movements.filter { it.isIn }
        "OUT" -> movements.filter { !it.isIn }
        else -> movements
    }
    val totalIn = movements.filter { it.isIn }.sumOf { it.qty }
    val totalOut = movements.filter { !it.isIn }.sumOf { it.qty }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("স্টক ইন/আউট হিস্ট্রি") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") } })
        }
    ) { pad ->
        Column(Modifier.padding(pad).padding(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("মোট IN", "$totalIn পিস", Modifier.weight(1f))
                StatCard("মোট OUT", "$totalOut পিস", Modifier.weight(1f))
                StatCard("রেকর্ড", "${movements.size}টি", Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ALL" to "সব", "IN" to "শুধু IN", "OUT" to "শুধু OUT").forEach { (v, label) ->
                    FilterChip(selected = filter == v, onClick = { filter = v }, label = { Text(label) })
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(filtered, key = { it.id }) { m ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(m.productName, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text(
                                    if (m.isIn) "IN +${m.qty}" else "OUT -${m.qty}",
                                    color = if (m.isIn) Color(0xFF00A651) else Color.Red,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text("${m.previousQty} → ${m.newQty} পিস", color = Color.Gray)
                            if (m.note.isNotEmpty()) Text(m.note, color = Color.Gray)
                            Text(
                                SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(m.createdAt)),
                                style = MaterialTheme.typography.bodySmall, color = Color.Gray
                            )
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item { Text("এখনো কোনো স্টক মুভমেন্ট নেই। লিস্ট থেকে + / - করলে, বা নতুন প্রোডাক্ট যোগ করলে এখানে রেকর্ড হবে।", modifier = Modifier.padding(16.dp)) }
                }
            }
        }
    }
}
