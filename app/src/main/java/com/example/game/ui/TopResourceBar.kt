package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.GameUiState
import com.example.ui.theme.CommandPanelGlass
import com.example.ui.theme.CommandSurfaceElevated
import com.example.ui.theme.HUE_GAS
import com.example.ui.theme.HUE_LIQUID
import com.example.ui.theme.HUE_POP
import com.example.ui.theme.HUE_SOLDIER
import com.example.ui.theme.HUE_SOLID
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.hueAccent
import com.example.ui.theme.hueTint

@Composable
fun TopResourceBar(
  state: GameUiState,
  onCenterHq: () -> Unit,
  onTogglePause: () -> Unit,
  onNewMatch: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 10.dp, vertical = 6.dp),
    color = CommandPanelGlass,
    shape = RoundedCornerShape(10.dp),
    border = BorderStroke(1.dp, SteelBorder),
    tonalElevation = 4.dp,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        ResourceStatChip(
          icon = Icons.Filled.Terrain,
          hue = HUE_SOLID,
          label = stringResource(R.string.res_solid),
          amount = state.resources.solid,
          ratePerSec = state.solidRatePerSec,
          contentDesc = stringResource(R.string.cd_solid_icon),
          modifier = Modifier.testTag("stat_solid"),
        )
        ResourceStatChip(
          icon = Icons.Filled.WaterDrop,
          hue = HUE_LIQUID,
          label = stringResource(R.string.res_liquid),
          amount = state.resources.liquid,
          ratePerSec = state.liquidRatePerSec,
          contentDesc = stringResource(R.string.cd_liquid_icon),
          modifier = Modifier.testTag("stat_liquid"),
        )
        ResourceStatChip(
          icon = Icons.Filled.Cloud,
          hue = HUE_GAS,
          label = stringResource(R.string.res_gas),
          amount = state.resources.gas,
          ratePerSec = state.gasRatePerSec,
          contentDesc = stringResource(R.string.cd_gas_icon),
          modifier = Modifier.testTag("stat_gas"),
        )

        Box(modifier = Modifier.size(width = 1.dp, height = 26.dp).background(SteelBorder))

        CompactStatChip(
          icon = Icons.Filled.Groups,
          hue = HUE_POP,
          valueText = "${state.usedPopulation}/${state.maxPopulation}",
          label = stringResource(R.string.label_population),
          contentDesc = stringResource(R.string.cd_population_icon),
          modifier = Modifier.testTag("stat_population"),
        )

        CompactStatChip(
          icon = Icons.Filled.Security,
          hue = HUE_SOLDIER,
          valueText = state.soldiersCount.toString(),
          label = stringResource(R.string.label_soldier),
          contentDesc = stringResource(R.string.cd_soldier_icon),
          modifier = Modifier.testTag("stat_soldier"),
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Row(
          modifier =
            Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(CommandSurfaceElevated)
              .border(1.dp, SteelBorder, RoundedCornerShape(6.dp))
              .padding(horizontal = 8.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Box(
            modifier =
              Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(state.playerColor.primary)
                .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
          )
          Text(
            text = stringResource(R.string.version_badge),
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
          )
        }

        IconButton(onClick = onCenterHq, modifier = Modifier.testTag("btn_center_hq")) {
          Icon(
            imageVector = Icons.Filled.Home,
            contentDescription = stringResource(R.string.cd_center_hq),
            tint = TextPrimary,
            modifier = Modifier.size(20.dp),
          )
        }

        IconButton(onClick = onTogglePause, modifier = Modifier.testTag("btn_toggle_pause")) {
          Icon(
            imageVector = if (state.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
            contentDescription = stringResource(R.string.cd_pause_sim),
            tint = if (state.isPaused) hueAccent(HUE_SOLID) else TextPrimary,
            modifier = Modifier.size(20.dp),
          )
        }

        IconButton(onClick = onNewMatch, modifier = Modifier.testTag("btn_new_match")) {
          Icon(
            imageVector = Icons.Filled.Refresh,
            contentDescription = stringResource(R.string.cd_new_match),
            tint = TextSecondary,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun ResourceStatChip(
  icon: ImageVector,
  hue: Float,
  label: String,
  amount: Int,
  ratePerSec: Double,
  contentDesc: String,
  modifier: Modifier = Modifier,
) {
  val accent = hueAccent(hue)
  Row(
    modifier =
      modifier
        .clip(RoundedCornerShape(6.dp))
        .background(CommandSurfaceElevated)
        .border(1.dp, SteelBorder, RoundedCornerShape(6.dp))
        .padding(horizontal = 7.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Box(
      modifier =
        Modifier
          .size(22.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(hueTint(hue, 0.22f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = contentDesc,
        tint = accent,
        modifier = Modifier.size(14.dp),
      )
    }
    Column {
      Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(text = amount.toString(), style = MaterialTheme.typography.labelMedium, color = TextPrimary)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
      }
      val rateText =
        if (ratePerSec > 0) {
          if (ratePerSec % 1.0 == 0.0) "+${ratePerSec.toInt()}/s" else "+${String.format("%.1f", ratePerSec)}/s"
        } else "+0/s"
      Text(
        text = rateText,
        style = MaterialTheme.typography.labelSmall,
        color = if (ratePerSec > 0) accent else TextMuted,
      )
    }
  }
}

@Composable
private fun CompactStatChip(
  icon: ImageVector,
  hue: Float,
  valueText: String,
  label: String,
  contentDesc: String,
  modifier: Modifier = Modifier,
) {
  val accent = hueAccent(hue)
  Row(
    modifier =
      modifier
        .clip(RoundedCornerShape(6.dp))
        .background(CommandSurfaceElevated)
        .border(1.dp, SteelBorder, RoundedCornerShape(6.dp))
        .padding(horizontal = 8.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDesc,
      tint = accent,
      modifier = Modifier.size(16.dp),
    )
    Text(text = valueText, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
    Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
  }
}
