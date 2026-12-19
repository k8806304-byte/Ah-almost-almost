package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.ValidGreen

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
      canPlaceAt = { type, ax, ay ->
        viewModel.canPlaceBuildingAt(state.worldMap, state.buildings, type, ax, ay)
      },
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
      Surface(
        color = CommandPanelGlass,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, if (placing != null) ValidGreen else EmberOrange),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text =
              if (placing != null) {
                "Placing ${placing.displayName} · ${stringResource(R.string.place_building_hint)}"
              } else {
                state.statusBanner.orEmpty()
              },
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
          )
          if (placing != null) {
            TextButton(
              onClick = viewModel::cancelPlacementMode,
              modifier = Modifier.testTag("btn_cancel_placement"),
            ) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.action_cancel),
                tint = EmberOrange,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = stringResource(R.string.action_cancel),
                style = MaterialTheme.typography.labelMedium,
                color = EmberOrange,
              )
            }
          }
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

    // Functional Building Menus (Researcher T1 Tech Tree & Barracks Training)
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
