package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.game.ActiveBuildingMenu
import com.example.game.GameViewModel
import com.example.ui.theme.CommandPanelGlass
import com.example.ui.theme.HUE_SOLDIER
import com.example.ui.theme.HUE_VALID
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.SteelBorderBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.hueAccent

@Composable
fun HellholeGameScreen(
  viewModel: GameViewModel = viewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()

  BackHandler(enabled = state.activeMenu != null || state.placingBuilding != null) {
    when {
      state.activeMenu != null -> viewModel.closeActiveMenu()
      state.placingBuilding != null -> viewModel.cancelPlacementMode()
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    BattlefieldCanvas(
      state = state,
      onPan = viewModel::panCameraByPixels,
      onPinchZoomAndPan = viewModel::pinchZoomAndPan,
      onMapTap = viewModel::onMapTapped,
      onZoneSelectSoldiers = viewModel::selectSoldiersInWorldRect,
      modifier = Modifier.fillMaxSize(),
    )

    TopResourceBar(
      state = state,
      onCenterHq = viewModel::centerOnHq,
      onTogglePause = viewModel::togglePause,
      onNewMatch = viewModel::startNewMatch,
      modifier = Modifier.align(Alignment.TopCenter),
    )

    val placing = state.placingBuilding
    AnimatedVisibility(
      visible = placing != null || state.statusBanner != null,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.TopCenter).padding(top = 64.dp),
    ) {
      val validColor = hueAccent(HUE_VALID)
      val cancelColor = hueAccent(HUE_SOLDIER)
      Surface(
        color = CommandPanelGlass,
        shape = RoundedCornerShape(14.dp),
        border =
          BorderStroke(
            1.dp,
            when {
              placing != null && state.placementValid -> validColor
              placing != null -> cancelColor
              else -> SteelBorderBright
            },
          ),
      ) {
        if (placing != null) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "${placing.displayName} · ${stringResource(R.string.place_building_hint)}",
              style = MaterialTheme.typography.labelMedium,
              color = TextPrimary,
            )

            Button(
              onClick = viewModel::confirmPlacement,
              enabled = state.placementValid,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = validColor,
                  contentColor = ObsidianBg,
                  disabledContainerColor = SteelBorder,
                  disabledContentColor = TextMuted,
                ),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.heightIn(min = 48.dp).testTag("btn_accept_placement"),
            ) {
              Icon(imageVector = Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = stringResource(R.string.action_accept),
                style = MaterialTheme.typography.labelMedium,
              )
            }

            OutlinedButton(
              onClick = viewModel::cancelPlacementMode,
              border = BorderStroke(1.dp, cancelColor),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.heightIn(min = 48.dp).testTag("btn_cancel_placement"),
            ) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = null,
                tint = cancelColor,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = stringResource(R.string.action_cancel),
                style = MaterialTheme.typography.labelMedium,
                color = cancelColor,
              )
            }
          }
        } else {
          Text(
            text = state.statusBanner.orEmpty(),
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
          )
        }
      }
    }

    MinimapAndSoldierControl(
      state = state,
      onJumpToTile = viewModel::jumpCameraToTile,
      onClearSoldiers = viewModel::clearSoldierSelection,
      modifier = Modifier.align(Alignment.BottomStart),
    )

    BuildingCommandPanel(
      state = state,
      isBuildingUnlocked = { type -> viewModel.isBuildingUnlocked(state, type) },
      canAffordAndStaff = { type -> viewModel.canAffordAndStaff(state, type) },
      onSelectCategory = viewModel::selectCategory,
      onInspectBuilding = viewModel::inspectBuilding,
      onCloseDetail = viewModel::closeBuildingDetail,
      onBuildClick = viewModel::enterPlacementMode,
      modifier = Modifier.align(Alignment.BottomEnd),
    )

    when (val menu = state.activeMenu) {
      is ActiveBuildingMenu.TechTree -> {
        TechTreeMenuDialog(
          state = state,
          onResearch = viewModel::researchTech,
          onClose = viewModel::closeActiveMenu,
          modifier = Modifier.align(Alignment.Center),
        )
      }
      is ActiveBuildingMenu.Barracks -> {
        BarracksMenuDialog(
          barracksId = menu.buildingId,
          state = state,
          onTrainScout = viewModel::trainSoldier,
          onClose = viewModel::closeActiveMenu,
          modifier = Modifier.align(Alignment.Center),
        )
      }
      null -> Unit
    }
  }
}
