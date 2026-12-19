package com.example.game.ui

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.GameUiState
import com.example.game.model.TerrainType
import com.example.game.world.WorldMap
import com.example.ui.theme.CommandPanelGlass
import com.example.ui.theme.HUE_VALID
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.hueAccent

@Composable
fun MinimapAndSoldierControl(
  state: GameUiState,
  onJumpToTile: (Float, Float) -> Unit,
  onClearSoldiers: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val minimapBitmap =
    remember(state.worldMap.seed) {
      buildTerrainBitmap(state.worldMap).asImageBitmap()
    }

  Column(
    modifier =
      modifier
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(start = 10.dp, bottom = 10.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    if (state.selectedSoldierIds.isNotEmpty()) {
      val validHue = hueAccent(HUE_VALID)
      Surface(
        color = CommandPanelGlass,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, validHue),
      ) {
        Row(
          modifier = Modifier.padding(start = 10.dp, top = 2.dp, bottom = 2.dp, end = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Column {
            Text(
              text = "${state.selectedSoldierIds.size} Soldier(s) Selected",
              style = MaterialTheme.typography.titleSmall,
              color = validHue,
            )
            Text(
              text = "Tap map to move · Slide to pan",
              style = MaterialTheme.typography.labelSmall,
              color = TextPrimary,
            )
          }
          IconButton(onClick = onClearSoldiers) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = stringResource(R.string.cd_close_menu),
              tint = TextSecondary,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }

    Surface(
      color = CommandPanelGlass,
      shape = RoundedCornerShape(10.dp),
      border = BorderStroke(1.dp, SteelBorder),
      tonalElevation = 5.dp,
    ) {
      Column(modifier = Modifier.padding(6.dp)) {
        Text(
          text = "512-CHUNK RADAR",
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Canvas(
          modifier =
            Modifier
              .size(width = 140.dp, height = 70.dp)
              .pointerInput(state.worldMap.seed) {
                detectTapGestures { pos ->
                  val tx = (pos.x / size.width) * state.worldMap.width
                  val ty = (pos.y / size.height) * state.worldMap.height
                  onJumpToTile(tx, ty)
                }
              }
        ) {
          drawImage(
            image = minimapBitmap,
            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
          )
          val scaleX = size.width / state.worldMap.width
          val scaleY = size.height / state.worldMap.height

          state.buildings.forEach { b ->
            drawRect(
              color = state.playerColor.primary,
              topLeft = Offset(b.tileX * scaleX, b.tileY * scaleY),
              size = Size(
                (b.type.footprint * scaleX).coerceAtLeast(3f),
                (b.type.footprint * scaleY).coerceAtLeast(3f),
              ),
            )
          }

          val cx = state.camera.centerTileX * scaleX
          val cy = state.camera.centerTileY * scaleY
          val boxW = 24f * scaleX
          val boxH = 14f * scaleY
          drawRect(
            color = Color.White,
            topLeft = Offset(cx - boxW / 2f, cy - boxH / 2f),
            size = Size(boxW, boxH),
            style = Stroke(width = 1.5f),
          )
        }
      }
    }
  }
}

private fun buildTerrainBitmap(world: WorldMap): Bitmap {
  val w = world.width
  val h = world.height
  val pixels = IntArray(w * h)
  for (y in 0 until h) {
    for (x in 0 until w) {
      pixels[y * w + x] =
        when (world.terrainAt(x, y)) {
          TerrainType.GRASS -> AndroidColor.rgb(45, 74, 43)
          TerrainType.FOREST -> AndroidColor.rgb(24, 58, 28)
          TerrainType.ROCK -> AndroidColor.rgb(82, 88, 102)
          TerrainType.WATER -> AndroidColor.rgb(14, 83, 120)
        }
    }
  }
  return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
}
