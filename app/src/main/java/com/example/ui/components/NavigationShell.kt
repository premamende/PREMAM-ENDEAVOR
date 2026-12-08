package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.BmsScreen
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySecondary
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TealBright

fun screenIcon(screen: BmsScreen, selected: Boolean): ImageVector {
    return when (screen) {
        BmsScreen.DASHBOARD -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
        BmsScreen.CLIENT_MASTER -> if (selected) Icons.Filled.Business else Icons.Outlined.Business
        BmsScreen.CLIENT_DOCUMENTS -> if (selected) Icons.Filled.FolderCopy else Icons.Outlined.FolderCopy
        BmsScreen.MONTHLY_WORK_TRACKER -> if (selected) Icons.Filled.Checklist else Icons.Outlined.Checklist
        BmsScreen.ACCOUNTING -> if (selected) Icons.Filled.AccountBalance else Icons.Outlined.AccountBalance
        BmsScreen.INVOICES -> if (selected) Icons.Filled.ReceiptLong else Icons.Outlined.ReceiptLong
        BmsScreen.PAYMENTS -> if (selected) Icons.Filled.Payments else Icons.Outlined.Payments
        BmsScreen.MONTHLY_BUDGET -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
        BmsScreen.ANNUAL_BUDGET -> if (selected) Icons.Filled.DateRange else Icons.Outlined.DateRange
        BmsScreen.INVESTMENTS -> if (selected) Icons.Filled.TrendingUp else Icons.Outlined.TrendingUp
        BmsScreen.MIS_REPORTS -> if (selected) Icons.Filled.Assessment else Icons.Outlined.Assessment
        BmsScreen.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
    }
}

@Composable
fun PremamSidebarContent(
    companyName: String,
    isDemoData: Boolean,
    currentScreen: BmsScreen,
    onSelectScreen: (BmsScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(276.dp)
            .background(NavyPrimary)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Brand Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.premam_launcher_icon_1796715729022),
                contentDescription = "Premam Endeavor Logo",
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = companyName.ifBlank { "PREMAM ENDEAVOR" },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "BUSINESS MANAGEMENT",
                    style = MaterialTheme.typography.labelSmall,
                    color = TealBright
                )
            }
        }

        // Prototype Badge
        Box(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(NavySecondary)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = if (isDemoData) "DEMO DATA • LOCAL PROTOTYPE" else "LOCAL STORAGE PROTOTYPE",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFCCFBF1)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val grouped = BmsScreen.entries.groupBy { it.group }
            grouped.forEach { (groupName, items) ->
                Text(
                    text = groupName,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 4.dp)
                )
                items.forEach { screen ->
                    val selected = screen == currentScreen
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) TealAccent else Color.Transparent)
                            .clickable { onSelectScreen(screen) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("nav_${screen.route}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = screenIcon(screen, selected),
                            contentDescription = screen.title,
                            tint = if (selected) Color.White else Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = screen.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
        Text(
            text = "Zero-Cost Offline Prototype v1.0",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.5f),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }
}
