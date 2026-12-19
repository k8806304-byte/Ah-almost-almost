package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hardware
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.GameUiState
import com.example.game.model.BuildingCategory
import com.example.game.model.BuildingType
import com.example.ui.theme.CommandPanelGlass
import com.example.ui.theme.CommandSurfaceElevated
import com.example.ui.theme.HUE_EMBER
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
import kotlinx.coroutines.delay

@Composable
fun BuildingCommandPanel(
  state: GameUiState,
  isBuildingUnlocked: (BuildingType) -> Boolean,
  canAffordAndStaff: (BuildingType) -> Boolean,
  onSelectCategory: (BuildingCategory) -> Unit,
  onInspectBuilding: (BuildingType) -> Unit,
  onCloseDetail: () -> Unit,
  onBuildClick: (BuildingType) -> Unit,
  modifier: Modifier = Modifier,
) {
  var revealedCategory by remember { mutableStateOf<BuildingCategory?>(null) }

  LaunchedEffect(state.categoryRevealCounter) {
    if (state.categoryRevealCounter > 0) {
      revealedCategory = state.selectedCategory
      delay(1500L)
      revealedCategory = null
    }
  }

  Surface(
    modifier =
      modifier
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(end = 10.dp, bottom = 10.dp)
        .width(296.dp),
    color = CommandPanelGlass,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, SteelBorder),
    tonalElevation = 6.dp,
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(7.dp)) {
      // Monochrome Black/Gray/White Category Tabs with Hue Accent on Active
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        BuildingCategory.entries.forEach { category ->
          val selected = state.selectedCategory == category
          val showLabel = revealedCategory == category
          val catIcon = categoryIcon(category)

          Surface(
            onClick = { onSelectCategory(category) },
            color =
              when {
                selected && category.unlocked -> TextPrimary
                selected && !category.unlocked -> CommandSurfaceElevated
                else -> ObsidianBg
              },
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(1.dp, if (selected) TextPrimary else SteelBorder),
            modifier = Modifier.heightIn(min = 48.dp).testTag("cat_${category.name.lowercase()}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = if (category.unlocked) catIcon else Icons.Filled.Lock,
                contentDescription = category.title,
                tint =
                  when {
                    selected && category.unlocked -> ObsidianBg
                    !category.unlocked -> TextMuted
                    else -> TextPrimary
                  },
                modifier = Modifier.size(18.dp),
              )
              AnimatedVisibility(
                visible = showLabel,
                enter = expandHorizontally() + fadeIn(),
                exit = shrinkHorizontally() + fadeOut(),
              ) {
                Text(
                  text = category.title,
                  style = MaterialTheme.typography.titleSmall,
                  color =
                    when {
                      selected && category.unlocked -> ObsidianBg
                      !category.unlocked -> TextMuted
                      else -> TextPrimary
                    },
                  maxLines = 1,
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      val inspected = state.inspectedBuilding
      if (inspected != null) {
        BuildingDetailContent(
          building = inspected,
          state = state,
          unlocked = isBuildingUnlocked(inspected),
          canBuild = canAffordAndStaff(inspected),
          onBack = onCloseDetail,
          onBuild = { onBuildClick(inspected) },
        )
      } else if (!state.selectedCategory.unlocked) {
        LockedCategoryContent(category = state.selectedCategory)
      } else {
        val buildingsInCat = BuildingType.entries.filter { it.category == state.selectedCategory }
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .heightIn(max = 132.dp)
              .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          buildingsInCat.forEach { building ->
            BuildingListRow(
              building = building,
              unlocked = isBuildingUnlocked(building),
              affordable = canAffordAndStaff(building),
              onClick = { onInspectBuilding(building) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun BuildingListRow(
  building: BuildingType,
  unlocked: Boolean,
  affordable: Boolean,
  onClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(7.dp))
        .background(CommandSurfaceElevated)
        .border(
          1.dp,
          if (unlocked && affordable) SteelBorderBright else SteelBorder,
          RoundedCornerShape(7.dp),
        )
        .clickable(onClick = onClick)
        .padding(horizontal = 8.dp, vertical = 5.dp)
        .testTag("building_row_${building.name.lowercase()}"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(7.dp),
      modifier = Modifier.weight(1f),
    ) {
      BuildingIconBadge(building = building, locked = !unlocked)
      Column {
        Text(
          text = building.displayName,
          style = MaterialTheme.typography.titleSmall,
          color = if (unlocked) TextPrimary else TextMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text =
            if (!unlocked) "Research: ${building.requiredTech?.title ?: "Tech"}"
            else buildingOutputLabel(building),
          style = MaterialTheme.typography.labelSmall,
          color = if (!unlocked) hueAccent(HUE_EMBER) else TextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Row(
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (building.cost.solid > 0) CostTag("${building.cost.solid}S", HUE_SOLID)
      if (building.cost.liquid > 0) CostTag("${building.cost.liquid}L", HUE_LIQUID)
      if (building.cost.gas > 0) CostTag("${building.cost.gas}G", HUE_GAS)
      if (building.peopleRequired > 0) CostTag("${building.peopleRequired}P", HUE_POP)
    }
  }
}

@Composable
private fun BuildingDetailContent(
  building: BuildingType,
  state: GameUiState,
  unlocked: Boolean,
  canBuild: Boolean,
  onBack: () -> Unit,
  onBuild: () -> Unit,
) {
  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(8.dp))
        .background(CommandSurfaceElevated)
        .border(1.dp, SteelBorderBright, RoundedCornerShape(8.dp))
        .padding(7.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier.testTag("btn_building_back"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = stringResource(R.string.cd_back_to_list),
          tint = TextPrimary,
          modifier = Modifier.size(18.dp),
        )
      }
      BuildingIconBadge(building = building, locked = !unlocked)
      Column {
        Text(text = building.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Text(text = buildingOutputLabel(building), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
      }
    }

    Row(
      horizontalArrangement = Arrangement.spacedBy(5.dp),
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    ) {
      if (!unlocked) {
        RequirementBadge("Tech: ${building.requiredTech?.title}", false)
      }
      if (building.cost.solid > 0) {
        RequirementBadge("${building.cost.solid} Solid", state.resources.solid >= building.cost.solid)
      }
      if (building.cost.liquid > 0) {
        RequirementBadge("${building.cost.liquid} Liquid", state.resources.liquid >= building.cost.liquid)
      }
      if (building.cost.gas > 0) {
        RequirementBadge("${building.cost.gas} Gas", state.resources.gas >= building.cost.gas)
      }
      if (building.peopleRequired > 0) {
        val freePop = state.maxPopulation - state.usedPopulation
        RequirementBadge("${building.peopleRequired} Civ", freePop >= building.peopleRequired)
      }
    }

    Button(
      onClick = onBuild,
      enabled = canBuild,
      modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_build"),
      colors =
        ButtonDefaults.buttonColors(
          containerColor = TextPrimary,
          contentColor = ObsidianBg,
          disabledContainerColor = SteelBorder,
          disabledContentColor = TextMuted,
        ),
      shape = RoundedCornerShape(8.dp),
    ) {
      Icon(imageVector = Icons.Filled.Construction, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text =
          if (unlocked) stringResource(R.string.action_build).uppercase()
          else stringResource(R.string.status_requires_research),
        style = MaterialTheme.typography.labelLarge,
      )
    }
  }
}

@Composable
private fun LockedCategoryContent(category: BuildingCategory) {
  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .height(104.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(CommandSurfaceElevated)
        .border(1.dp, SteelBorder, RoundedCornerShape(8.dp))
        .padding(10.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(
      imageVector = Icons.Filled.Lock,
      contentDescription = stringResource(R.string.cd_locked_category),
      tint = TextSecondary,
      modifier = Modifier.size(20.dp),
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = "${category.title.uppercase()} · ${stringResource(R.string.status_locked_upcoming)}",
      style = MaterialTheme.typography.labelMedium,
      color = TextPrimary,
    )
    Text(text = category.upcomingNote, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
  }
}

@Composable
private fun BuildingIconBadge(building: BuildingType, locked: Boolean = false) {
  val (icon: ImageVector, hue: Float) =
    when (building) {
      BuildingType.HOUSE -> Icons.Filled.Apartment to HUE_POP
      BuildingType.LUMBERWOOD -> Icons.Filled.Forest to HUE_SOLID
      BuildingType.PUMPER -> Icons.Filled.WaterDrop to HUE_LIQUID
      BuildingType.MINER -> Icons.Filled.Hardware to HUE_SOLID
      BuildingType.OXYGENATOR -> Icons.Filled.Cloud to HUE_GAS
      BuildingType.RESEARCHER_T1 -> Icons.Filled.Biotech to HUE_POP
      BuildingType.BARRACKS -> Icons.Filled.MilitaryTech to HUE_SOLDIER
      BuildingType.HEADQUARTER -> Icons.Filled.Groups to HUE_EMBER
    }
  val accent = hueAccent(hue)
  Box(
    modifier =
      Modifier
        .size(28.dp)
        .clip(RoundedCornerShape(6.dp))
        .background(if (locked) ObsidianBg else hueTint(hue, 0.2f))
        .border(1.dp, if (locked) SteelBorder else accent.copy(alpha = 0.5f), RoundedCornerShape(6.dp)),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = if (locked) Icons.Filled.Lock else icon,
      contentDescription = building.displayName,
      tint = if (locked) TextMuted else accent,
      modifier = Modifier.size(16.dp),
    )
  }
}

@Composable
private fun CostTag(text: String, hue: Float) {
  Box(
    modifier =
      Modifier
        .clip(RoundedCornerShape(4.dp))
        .background(hueTint(hue, 0.18f))
        .padding(horizontal = 4.dp, vertical = 2.dp),
  ) {
    Text(text = text, style = MaterialTheme.typography.labelSmall, color = hueAccent(hue))
  }
}

@Composable
private fun RequirementBadge(text: String, met: Boolean) {
  val hue = if (met) HUE_VALID else HUE_SOLDIER
  val tint = hueAccent(hue)
  Box(
    modifier =
      Modifier
        .clip(RoundedCornerShape(4.dp))
        .background(hueTint(hue, 0.18f))
        .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
        .padding(horizontal = 6.dp, vertical = 2.dp),
  ) {
    Text(text = text, style = MaterialTheme.typography.labelSmall, color = tint)
  }
}

private fun categoryIcon(category: BuildingCategory): ImageVector =
  when (category) {
    BuildingCategory.SOCIETY -> Icons.Filled.Apartment
    BuildingCategory.RESOURCES -> Icons.Filled.Inventory2
    BuildingCategory.TECHNOLOGY -> Icons.Filled.Biotech
    BuildingCategory.WARFARE -> Icons.Filled.MilitaryTech
    BuildingCategory.DEFENSES -> Icons.Filled.Shield
    BuildingCategory.OFFENSES -> Icons.Filled.Bolt
  }

private fun buildingOutputLabel(building: BuildingType): String =
  when {
    building.maxPopBonus > 0 -> "+${building.maxPopBonus} Pop Max"
    building.solidPerSec > 0 -> "+${building.solidPerSec.toInt()} Solid/s"
    building.liquidPerSec > 0 -> "+${building.liquidPerSec.toInt()} Liquid/s"
    building.gasPerSec > 0 -> "+${building.gasPerSec.toInt()} Gas/s"
    else -> building.summary
  }
