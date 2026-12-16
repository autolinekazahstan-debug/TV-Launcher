package kz.cartuning.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { TvHome() }
    }
}

private val Gold = Color(0xFFD7A84B)
private val Background = Color(0xFF090D13)

@Composable
private fun TvHome() {
    MaterialTheme {
        Column(
            modifier = Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF182331), Background)))
                .padding(horizontal = 42.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("CAR TUNING KZ", color = Gold, fontSize = 22.sp)
                Spacer(Modifier.weight(1f))
                Text("Главная   Поиск   Настройки", color = Color.LightGray, fontSize = 14.sp)
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(190.dp)
                    .background(Color(0xFF202B38), RoundedCornerShape(20.dp))
                    .padding(26.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("ВАШ МЕДИА-ЦЕНТР", color = Gold, fontSize = 13.sp)
                    Text("Всё, что вы смотрите.", color = Color.White, fontSize = 30.sp)
                    Text("Приложения, фильмы и музыка в одном месте.", color = Color.LightGray, fontSize = 15.sp)
                }
                Text("▶", color = Gold, fontSize = 54.sp, modifier = Modifier.padding(horizontal = 36.dp))
            }
            ContentRow("Избранные приложения", listOf("YouTube", "Кинотеатр", "Музыка", "2GIS", "Все приложения"))
            ContentRow("Продолжить просмотр", listOf("Здесь появится ваша история", "Подключаем источники контента"))
            ContentRow("Рекомендации", listOf("Подборки появятся после настройки"))
        }
    }
}

@Composable
private fun ContentRow(title: String, entries: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text(title, color = Color.White, fontSize = 18.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(entries) { entry ->
                Box(
                    modifier = Modifier.width(176.dp).height(68.dp)
                        .background(Color(0xFF202A36), RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFF354252), RoundedCornerShape(12.dp))
                        .focusable()
                        .padding(12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(entry, color = Color.White, fontSize = 13.sp)
                }
            }
        }
    }
}
