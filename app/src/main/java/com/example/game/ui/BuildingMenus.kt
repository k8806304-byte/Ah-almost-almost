package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.GameUiState
import com.example.game.model.SoldierType
import com.example.game.model.TechNodeId
import com.example.ui.theme.CommandPanelGlass
import com.example.ui.theme.CommandSurfaceElevated
import com.example.ui.theme.HUE_GAS
import com.example.ui.theme.HUE_LIQUID
import com.example.ui.theme.HUE_POP
import com.example.ui.theme.HUE_SOLDIER
import com.example.ui.theme.HUE_SOLID
import com.example.ui.theme.HUE_VALID
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.SteelBorderBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.hueAccent
import com.example.ui.theme.hueTint

@Composable
fun TechTreeMenuDialog(
  state: GameUiState,
  onResearch: (TechNodeId) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.width(460.dp),
    color = CommandPanelGlass,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.5.dp, SteelBorderBright),
    tonalElevation = 8.dp,
  ) {
    Column(
      modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(
            imageVector = Icons.Filled.Biotech,
            contentDescription = null,
            tint = hueAccent(HUE_POP),
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = "RESEARCHER T1 · TECH ROOTS",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )
        }
        IconButton(onClick = onClose, modifier = Modifier.testTag("btn_close_tech_menu")) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = stringResource(R.string.cd_close_menu),
            tint = TextSecondary,
          )
        }
      }

      TechNodeCard(
        node = TechNodeId.ROOT_FOUNDATIONS,
        state = state,
        onResearch = onResearch,
      )

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        Box(modifier = Modifier.size(width = 2.dp, height = 10.dp).background(SteelBorderBright))
        Box(modifier = Modifier.size(width = 2.dp, height = 10.dp).background(SteelBorderBright))
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          TechNodeCard(TechNodeId.BARRACKS_DOCTRINE, state, onResearch)
          Box(
            modifier =
              Modifier
                .align(Alignment.CenterHorizontally)
                .size(width = 2.dp, height = 8.dp)
                .background(SteelBorderBright)
          )
          TechNodeCard(TechNodeId.SCOUT_GEAR, state, onResearch)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          TechNodeCard(TechNodeId.ATMOSPHERIC_OXYGENATION, state, onResearch)
          Box(
            modifier =
              Modifier
                .align(Alignment.CenterHorizontally)
                .size(width = 2.dp, height = 8.dp)
                .background(SteelBorderBright)
          )
          TechNodeCard(TechNodeId.REINFORCED_DRILLS, state, onResearch)
        }
      }
    }
  }
}

@Composable
private fun TechNodeCard(
  node: TechNodeId,
  state: GameUiState,
  onResearch: (TechNodeId) -> Unit,
) {
  val researched = node in state.researchedTechs
  val parentDone = node.parent == null || node.parent in state.researchedTechs
  val canAfford =
    state.resources.solid >= node.cost.solid &&
      state.resources.liquid >= node.cost.liquid &&
      state.resources.gas >= node.cost.gas

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(8.dp))
        .background(CommandSurfaceElevated)
        .border(
          1.dp,
          when {
            researched -> hueAccent(HUE_VALID)
            parentDone && canAfford -> TextPrimary
            else -> SteelBorder
          },
          RoundedCornerShape(8.dp),
        )
        .padding(8.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(text = node.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
      if (researched) {
        Icon(
          imageVector = Icons.Filled.CheckCircle,
          contentDescription = null,
          tint = hueAccent(HUE_VALID),
          modifier = Modifier.size(16.dp),
        )
      }
    }
    Text(text = node.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)

    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
      if (node.cost.solid > 0) TechCostChip("${node.cost.solid}S", HUE_SOLID)
      if (node.cost.liquid > 0) TechCostChip("${node.cost.liquid}L", HUE_LIQUID)
      if (node.cost.gas > 0) TechCostChip("${node.cost.gas}G", HUE_GAS)
    }

    if (!researched) {
      Button(
        onClick = { onResearch(node) },
        enabled = parentDone && canAfford,
        modifier =
          Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("btn_research_${node.name.lowercase()}"),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = TextPrimary,
            contentColor = ObsidianBg,
            disabledContainerColor = SteelBorder,
            disabledContentColor = TextMuted,
          ),
        shape = RoundedCornerShape(6.dp),
      ) {
        Text(
          text = if (!parentDone) "Locked" else stringResource(R.string.action_research),
          style = MaterialTheme.typography.labelMedium,
        )
      }
    }
  }
}

@Composable
fun BarracksMenuDialog(
  barracksId: Int,
  state: GameUiState,
  onTrainScout: (Int, SoldierType) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scout = SoldierType.SCOUT
  val freePop = state.maxPopulation - state.usedPopulation
  val canTrain =
    freePop >= scout.popMaxCost &&
      state.resources.solid >= scout.cost.solid &&
      state.resources.liquid >= scout.cost.liquid
  val queueForBarracks = state.trainingQueue.filter { it.barracksId == barracksId }
  val activeOrder = queueForBarracks.firstOrNull()

  Surface(
    modifier = modifier.width(340.dp),
    color = CommandPanelGlass,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.5.dp, SteelBorderBright),
    tonalElevation = 8.dp,
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(
            imageVector = Icons.Filled.MilitaryTech,
            contentDescription = null,
            tint = hueAccent(HUE_SOLDIER),
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = "BARRACKS · TRAINING",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )
        }
        IconButton(onClick = onClose, modifier = Modifier.testTag("btn_close_barracks_menu")) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = stringResource(R.string.cd_close_menu),
            tint = TextSecondary,
          )
        }
      }

      if (activeOrder != null) {
        val progress =
          ((activeOrder.totalSec - activeOrder.remainingSec) / activeOrder.totalSec).coerceIn(0f, 1f)
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .background(CommandSurfaceElevated)
              .padding(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "Training ${activeOrder.soldierType.displayName} (${String.format("%.1f", activeOrder.remainingSec)}s) · Queue: ${queueForBarracks.size}",
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
          )
          LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            color = TextPrimary,
            trackColor = SteelBorder,
          )
        }
      }

      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(CommandSurfaceElevated)
            .border(1.dp, SteelBorderBright, RoundedCornerShape(8.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(text = scout.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
          Text(
            text = "${scout.trainingDurationSec}s training",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          TechCostChip("${scout.damage} DMG", HUE_SOLDIER)
          TechCostChip("${scout.hp} HP", HUE_VALID)
          TechCostChip("${scout.speed.toInt()} SPD", HUE_LIQUID)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          TechCostChip("${scout.cost.solid} Solid", HUE_SOLID)
          TechCostChip("${scout.cost.liquid} Liquid", HUE_LIQUID)
          TechCostChip("-${scout.popMaxCost} Pop Max", HUE_POP)
        }

        Button(
          onClick = { onTrainScout(barracksId, scout) },
          enabled = canTrain,
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_train_scout"),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = TextPrimary,
              contentColor = ObsidianBg,
              disabledContainerColor = SteelBorder,
              disabledContentColor = TextMuted,
            ),
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = "${stringResource(R.string.action_train).uppercase()} ${scout.displayName.uppercase()}",
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}

@Composable
private fun TechCostChip(text: String, hue: Float) {
  Box(
    modifier =
      Modifier
        .clip(RoundedCornerShape(4.dp))
        .background(hueTint(hue, 0.18f))
        .padding(horizontal = 6.dp, vertical = 2.dp),
  ) {
    Text(text = text, style = MaterialTheme.typography.labelSmall, color = hueAccent(hue))
  }
}
