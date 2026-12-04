package ir.partshops.nativeapp.ui.screens.admin

import androidx.compose.foundation.layout.WindowInsets

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.partshops.nativeapp.data.remote.UserDto
import ir.partshops.nativeapp.ui.components.CardContainer
import ir.partshops.nativeapp.ui.components.ScreenTitleBar
import ir.partshops.nativeapp.ui.theme.PartshopOrange

@Composable
fun AdminScreen(user: UserDto) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScreenTitleBar(
                title = "پنل مدیریت",
                subtitle = user.name,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        ) {
            item {
                CardContainer {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Filled.AdminPanelSettings,
                            contentDescription = null,
                            tint = PartshopOrange,
                            modifier = Modifier.height(48.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "مدیریت پیشرفته در نسخه وب",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "تایید فروشندگان، مدیریت دسته‌بندی‌ها و گزارش‌های کامل از طریق پنل وب پارت‌شاپ انجام می‌شود. اعلان‌های مدیریتی را می‌توانید از تب اعلان‌ها ببینید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}
