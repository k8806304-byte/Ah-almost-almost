package com.example.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import com.example.game.GameUiState
import com.example.game.model.BuildingInstance
import com.example.game.model.BuildingType
import com.example.game.model.PlayerColor
import com.example.game.model.TerrainType
import com.example.game.model.UnitEntity
import com.example.game.model.UnitPhase
import com.example.game.model.UnitState
import com.example.game.world.WorldMap
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.ForestCanopyDark
import com.example.ui.theme.ForestCanopyLight
import com.example.ui.theme.ForestCanopyMid
import com.example.ui.theme.GasEmerald
import com.example.ui.theme.GrassAlt
import com.example.ui.theme.GrassBase
import com.example.ui.theme.GrassHighlight
import com.example.ui.theme.InvalidRed
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PopulationViolet
import com.example.ui.theme.RockBase
import com.example.ui.theme.RockHighlight
import com.example.ui.theme.RockShadow
import com.example.ui.theme.SolidAmber
import com.example.ui.theme.ValidGreen
import com.example.ui.theme.WaterClear
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

@Composable
fun BattlefieldCanvas(
  state: GameUiState,
  onPan: (Float, Float) -> Unit,
  onPinchZoomAndPan: (zoomFactor: Float, panDx: Float, panDy: Float, centroidOffsetX: Float, centroidOffsetY: Float) -> Unit,
  onMapTap: (tileX: Int, tileY: Int, worldX: Float, worldY: Float) -> Unit,
  onZoneSelectSoldiers: (minWorldX: Float, minWorldY: Float, maxWorldX: Float, maxWorldY: Float) -> Unit,
  canPlaceAt: (BuildingType, Int, Int) -> Boolean,
  modifier: Modifier = Modifier,
) {
  val latestState by rememberUpdatedState(state)
  var zoneBoxStart by remember { mutableStateOf<Offset?>(null) }
  var zoneBoxEnd by remember { mutableStateOf<Offset?>(null) }

  Canvas(
    modifier =
      modifier
        .fillMaxSize()
        .background(ObsidianBg)
        .pointerInput(Unit) {
          val touchSlop = viewConfiguration.touchSlop
          val longPressTimeoutMs = 340L
          awaitEachGesture {
            val firstDown = awaitFirstDown(requireUnconsumed = false)
            val downPos = firstDown.position
            val downTime = firstDown.uptimeMillis
            var isPanning = false
            var isZoneSelecting = false
            var wasMultiTouch = false
            var lastSinglePos = downPos

            while (true) {
              val event = awaitPointerEvent()
              val pressedChanges = event.changes.filter { it.pressed }
              if (pressedChanges.isEmpty()) {
                if (isZoneSelecting) {
                  val s = zoneBoxStart
                  val e = zoneBoxEnd
                  if (s != null && e != null) {
                    val cam = latestState.camera
                    val tileSize = cam.tileSizePx
                    val minSx = min(s.x, e.x)
                    val maxSx = max(s.x, e.x)
                    val minSy = min(s.y, e.y)
                    val maxSy = max(s.y, e.y)
                    val minWx = cam.centerTileX + (minSx - size.width / 2f) / tileSize
                    val maxWx = cam.centerTileX + (maxSx - size.width / 2f) / tileSize
                    val minWy = cam.centerTileY + (minSy - size.height / 2f) / tileSize
                    val maxWy = cam.centerTileY + (maxSy - size.height / 2f) / tileSize
                    onZoneSelectSoldiers(minWx, minWy, maxWx, maxWy)
                  }
                  zoneBoxStart = null
                  zoneBoxEnd = null
                } else if (!isPanning && !wasMultiTouch) {
                  val cam = latestState.camera
                  val tileSize = cam.tileSizePx
                  val worldX = cam.centerTileX + (downPos.x - size.width / 2f) / tileSize
                  val worldY = cam.centerTileY + (downPos.y - size.height / 2f) / tileSize
                  val tx = floor(worldX).toInt()
                  val ty = floor(worldY).toInt()
                  onMapTap(tx, ty, worldX, worldY)
                }
                break
              }

              if (pressedChanges.size >= 2) {
                // Pinch and zoom anchored at the two-finger centroid + multi-touch pan
                wasMultiTouch = true
                isPanning = true
                isZoneSelecting = false
                zoneBoxStart = null
                zoneBoxEnd = null
                val zoom = event.calculateZoom()
                val pan = event.calculatePan()
                val centroid = event.calculateCentroid(useCurrent = true)
                if (zoom != 1f || pan != Offset.Zero) {
                  val cx = if (centroid != Offset.Unspecified) centroid.x - size.width / 2f else 0f
                  val cy = if (centroid != Offset.Unspecified) centroid.y - size.height / 2f else 0f
                  onPinchZoomAndPan(zoom, pan.x, pan.y, cx, cy)
                }
                event.changes.forEach { if (it.positionChanged()) it.consume() }
              } else {
                val ptr = pressedChanges.first()
                val curPos = ptr.position
                if (wasMultiTouch) {
                  // Reset baseline when transitioning from 2 fingers back to 1 finger
                  wasMultiTouch = false
                  lastSinglePos = curPos
                } else {
                  val elapsed = ptr.uptimeMillis - downTime
                  val movedFromStart = hypot(curPos.x - downPos.x, curPos.y - downPos.y)

                  if (!isPanning && !isZoneSelecting) {
                    if (movedFromStart > touchSlop) {
                      isPanning = true
                      val delta = curPos - lastSinglePos
                      onPan(delta.x, delta.y)
                    } else if (elapsed >= longPressTimeoutMs) {
                      isZoneSelecting = true
                      zoneBoxStart = downPos
                      zoneBoxEnd = curPos
                    }
                  } else if (isZoneSelecting) {
                    zoneBoxEnd = curPos
                  } else if (isPanning) {
                    val delta = curPos - lastSinglePos
                    if (delta != Offset.Zero) onPan(delta.x, delta.y)
                  }
                  lastSinglePos = curPos
                }
                if (ptr.positionChanged()) ptr.consume()
              }
            }
          }
        }
  ) {
    val world = state.worldMap
    val cam = state.camera
    val tilePx = cam.tileSizePx
    val halfW = size.width / 2f
    val halfH = size.height / 2f

    val minTx = floor(cam.centerTileX - halfW / tilePx).toInt().coerceAtLeast(0)
    val maxTx = (floor(cam.centerTileX + halfW / tilePx).toInt() + 1).coerceAtMost(world.width - 1)
    val minTy = floor(cam.centerTileY - halfH / tilePx).toInt().coerceAtLeast(0)
    val maxTy = (floor(cam.centerTileY + halfH / tilePx).toInt() + 1).coerceAtMost(world.height - 1)

    fun worldToScreenX(wx: Float): Float = halfW + (wx - cam.centerTileX) * tilePx
    fun worldToScreenY(wy: Float): Float = halfH + (wy - cam.centerTileY) * tilePx

    val time = state.simTimeSec.toFloat()

    // 1. Render visible terrain tiles:
    //    - Connected gapless Rocks & Forests
    //    - Stationary clear Water with no highlight border
    for (ty in minTy..maxTy) {
      val sy = worldToScreenY(ty.toFloat())
      for (tx in minTx..maxTx) {
        val sx = worldToScreenX(tx.toFloat())
        val terrain = world.terrainAt(tx, ty)
        val variant = world.variantAt(tx, ty)
        drawTerrainTile(world, sx, sy, tilePx, terrain, variant, tx, ty)
      }
    }

    // 2. Subtle chunk boundary grid (every 8 tiles = 1 chunk of 512)
    val startChunkX = (minTx / WorldMap.CHUNK_SIZE) * WorldMap.CHUNK_SIZE
    val startChunkY = (minTy / WorldMap.CHUNK_SIZE) * WorldMap.CHUNK_SIZE
    for (cx in startChunkX..maxTx step WorldMap.CHUNK_SIZE) {
      val sx = worldToScreenX(cx.toFloat())
      drawLine(
        color = Color.Black.copy(alpha = 0.2f),
        start = Offset(sx, 0f),
        end = Offset(sx, size.height),
        strokeWidth = 1f,
      )
    }
    for (cy in startChunkY..maxTy step WorldMap.CHUNK_SIZE) {
      val sy = worldToScreenY(cy.toFloat())
      drawLine(
        color = Color.Black.copy(alpha = 0.2f),
        start = Offset(0f, sy),
        end = Offset(size.width, sy),
        strokeWidth = 1f,
      )
    }

    // 3. Move order waypoint ping for Soldiers
    state.moveOrderPing?.let { ping ->
      val px = worldToScreenX(ping.x)
      val py = worldToScreenY(ping.y)
      val alpha = (ping.remainingSec / 1.1f).coerceIn(0f, 1f)
      val radius = tilePx * (0.25f + (1f - alpha) * 0.55f)
      drawCircle(
        color = ValidGreen.copy(alpha = alpha),
        radius = radius,
        center = Offset(px, py),
        style = Stroke(width = 3f),
      )
    }

    // 4. Render visible buildings
    for (b in state.buildings) {
      val bxEnd = b.tileX + b.type.footprint
      val byEnd = b.tileY + b.type.footprint
      if (bxEnd < minTx || b.tileX > maxTx || byEnd < minTy || b.tileY > maxTy) continue
      val sx = worldToScreenX(b.tileX.toFloat())
      val sy = worldToScreenY(b.tileY.toFloat())
      drawTopDownBuilding(
        building = b,
        topLeft = Offset(sx, sy),
        tilePx = tilePx,
        faction = state.playerColor,
        time = time,
      )
    }

    // 5. Render visible units
    for (u in state.units) {
      if (u.x < minTx - 1 || u.x > maxTx + 1 || u.y < minTy - 1 || u.y > maxTy + 1) continue
      val cx = worldToScreenX(u.x)
      val cy = worldToScreenY(u.y)
      val isSelected = u.id in state.selectedSoldierIds
      drawTopDownUnit(
        unit = u,
        center = Offset(cx, cy),
        tilePx = tilePx,
        faction = state.playerColor,
        time = time,
        isSelected = isSelected,
      )
    }

    // 6. Placement mode ghost footprint preview
    val placing = state.placingBuilding
    if (placing != null) {
      val fp = placing.footprint
      val anchorX = floor(cam.centerTileX - fp / 2f).toInt()
      val anchorY = floor(cam.centerTileY - fp / 2f).toInt()
      val valid = canPlaceAt(placing, anchorX, anchorY)
      val color = if (valid) ValidGreen else InvalidRed
      val sx = worldToScreenX(anchorX.toFloat())
      val sy = worldToScreenY(anchorY.toFloat())
      val boxSize = fp * tilePx

      drawRect(
        color = color.copy(alpha = 0.28f),
        topLeft = Offset(sx, sy),
        size = Size(boxSize, boxSize),
      )
      drawRect(
        color = color,
        topLeft = Offset(sx, sy),
        size = Size(boxSize, boxSize),
        style = Stroke(width = 3f),
      )
    }

    // 7. Hold-to-zone-out multi-soldier selection rectangle
    val zs = zoneBoxStart
    val ze = zoneBoxEnd
    if (zs != null && ze != null) {
      val topLeft = Offset(min(zs.x, ze.x), min(zs.y, ze.y))
      val rectSize = Size(abs(ze.x - zs.x), abs(ze.y - zs.y))
      drawRect(
        color = ValidGreen.copy(alpha = 0.18f),
        topLeft = topLeft,
        size = rectSize,
      )
      drawRect(
        color = ValidGreen,
        topLeft = topLeft,
        size = rectSize,
        style = Stroke(width = 2.5f),
      )
    }
  }
}

private fun DrawScope.drawTerrainTile(
  world: WorldMap,
  sx: Float,
  sy: Float,
  tilePx: Float,
  terrain: TerrainType,
  variant: Int,
  tx: Int,
  ty: Int,
) {
  val overlap = 0.9f
  val sizeRect = Size(tilePx + overlap, tilePx + overlap)
  when (terrain) {
    TerrainType.GRASS -> {
      val base = if ((tx + ty + variant) % 3 == 0) GrassAlt else GrassBase
      drawRect(color = base, topLeft = Offset(sx, sy), size = sizeRect)
      if (variant > 185 && tilePx >= 24f) {
        val gx = sx + ((variant % 7) * 0.11f + 0.15f) * tilePx
        val gy = sy + ((variant % 5) * 0.13f + 0.2f) * tilePx
        drawRect(
          color = GrassHighlight,
          topLeft = Offset(gx, gy),
          size = Size(tilePx * 0.12f, tilePx * 0.12f),
        )
      }
    }

    TerrainType.WATER -> {
      // Stationary, clear Water with NO highlight border or animated ripples
      drawRect(color = WaterClear, topLeft = Offset(sx, sy), size = sizeRect)
    }

    TerrainType.ROCK -> {
      // Connected gapless Rock blocks: fill flush across any edge adjacent to Rock
      val connTop = world.terrainAt(tx, ty - 1) == TerrainType.ROCK
      val connRight = world.terrainAt(tx + 1, ty) == TerrainType.ROCK
      val connBottom = world.terrainAt(tx, ty + 1) == TerrainType.ROCK
      val connLeft = world.terrainAt(tx - 1, ty) == TerrainType.ROCK

      // Only draw Grass base if any edge is exposed
      if (!connTop || !connRight || !connBottom || !connLeft) {
        drawRect(color = GrassBase, topLeft = Offset(sx, sy), size = sizeRect)
      }

      val outerLeft = sx
      val outerTop = sy
      val outerW = tilePx + overlap
      val outerH = tilePx + overlap
      drawRect(
        color = RockShadow,
        topLeft = Offset(outerLeft, outerTop),
        size = Size(outerW, outerH),
      )

      // Inner stone body bridges seamlessly across connected Rock neighbors (zero gaps)
      val inset = tilePx * 0.11f
      val leftIn = if (connLeft) 0f else inset
      val topIn = if (connTop) 0f else inset
      val rightIn = if (connRight) 0f else inset
      val bottomIn = if (connBottom) 0f else inset
      drawRect(
        color = RockBase,
        topLeft = Offset(sx + leftIn, sy + topIn),
        size = Size(
          (tilePx + overlap - leftIn - rightIn).coerceAtLeast(1f),
          (tilePx + overlap - topIn - bottomIn).coerceAtLeast(1f),
        ),
      )

      // Subtle stone highlight on exposed top-left corners
      if ((!connTop || !connLeft) && tilePx >= 22f) {
        drawRect(
          color = RockHighlight.copy(alpha = 0.5f),
          topLeft = Offset(sx + leftIn + tilePx * 0.06f, sy + topIn + tilePx * 0.06f),
          size = Size(tilePx * 0.28f, tilePx * 0.28f),
        )
      }
    }

    TerrainType.FOREST -> {
      // Connected gapless Forest canopy: fill flush across any edge adjacent to Forest
      val connTop = world.terrainAt(tx, ty - 1) == TerrainType.FOREST
      val connRight = world.terrainAt(tx + 1, ty) == TerrainType.FOREST
      val connBottom = world.terrainAt(tx, ty + 1) == TerrainType.FOREST
      val connLeft = world.terrainAt(tx - 1, ty) == TerrainType.FOREST

      if (!connTop || !connRight || !connBottom || !connLeft) {
        drawRect(color = GrassBase, topLeft = Offset(sx, sy), size = sizeRect)
      }

      drawRect(
        color = ForestCanopyDark,
        topLeft = Offset(sx, sy),
        size = sizeRect,
      )

      val inset = tilePx * 0.11f
      val leftIn = if (connLeft) 0f else inset
      val topIn = if (connTop) 0f else inset
      val rightIn = if (connRight) 0f else inset
      val bottomIn = if (connBottom) 0f else inset
      drawRect(
        color = ForestCanopyMid,
        topLeft = Offset(sx + leftIn, sy + topIn),
        size = Size(
          (tilePx + overlap - leftIn - rightIn).coerceAtLeast(1f),
          (tilePx + overlap - topIn - bottomIn).coerceAtLeast(1f),
        ),
      )

      if (tilePx >= 22f && (variant % 3 != 0 || !connTop || !connLeft)) {
        drawRect(
          color = ForestCanopyLight,
          topLeft = Offset(sx + leftIn + tilePx * 0.1f, sy + topIn + tilePx * 0.1f),
          size = Size(tilePx * 0.34f, tilePx * 0.34f),
        )
      }
    }
  }
}

private fun DrawScope.drawTopDownBuilding(
  building: BuildingInstance,
  topLeft: Offset,
  tilePx: Float,
  faction: PlayerColor,
  time: Float,
) {
  val fp = building.type.footprint
  val totalPx = fp * tilePx
  val pad = tilePx * 0.09f
  val innerTopLeft = Offset(topLeft.x + pad, topLeft.y + pad)
  val innerSize = Size(totalPx - pad * 2f, totalPx - pad * 2f)

  drawRoundRect(
    color = Color.Black.copy(alpha = 0.45f),
    topLeft = Offset(innerTopLeft.x + tilePx * 0.08f, innerTopLeft.y + tilePx * 0.1f),
    size = innerSize,
    cornerRadius = CornerRadius(tilePx * 0.14f),
  )

  drawRoundRect(
    color = Color(0xFF262D3B),
    topLeft = innerTopLeft,
    size = innerSize,
    cornerRadius = CornerRadius(tilePx * 0.12f),
  )

  when (building.type) {
    BuildingType.HEADQUARTER -> {
      val cx = topLeft.x + totalPx / 2f
      val cy = topLeft.y + totalPx / 2f
      val cornerSize = Size(totalPx * 0.24f, totalPx * 0.24f)
      val corners =
        listOf(
          Offset(innerTopLeft.x + totalPx * 0.04f, innerTopLeft.y + totalPx * 0.04f),
          Offset(innerTopLeft.x + innerSize.width - cornerSize.width - totalPx * 0.04f, innerTopLeft.y + totalPx * 0.04f),
          Offset(innerTopLeft.x + totalPx * 0.04f, innerTopLeft.y + innerSize.height - cornerSize.height - totalPx * 0.04f),
          Offset(
            innerTopLeft.x + innerSize.width - cornerSize.width - totalPx * 0.04f,
            innerTopLeft.y + innerSize.height - cornerSize.height - totalPx * 0.04f,
          ),
        )
      corners.forEach { cOff ->
        drawRoundRect(
          color = faction.darkTrim,
          topLeft = cOff,
          size = cornerSize,
          cornerRadius = CornerRadius(tilePx * 0.08f),
        )
      }
      drawRoundRect(
        color = Color(0xFF394457),
        topLeft = Offset(topLeft.x + totalPx * 0.18f, topLeft.y + totalPx * 0.18f),
        size = Size(totalPx * 0.64f, totalPx * 0.64f),
        cornerRadius = CornerRadius(tilePx * 0.18f),
      )
      drawCircle(color = faction.primary, radius = totalPx * 0.22f, center = Offset(cx, cy))
      val pulse = 0.78f + 0.22f * sin(time * 3.5f)
      drawCircle(color = Color(0xFF131820), radius = totalPx * 0.14f, center = Offset(cx, cy))
      drawCircle(color = EmberOrange.copy(alpha = pulse), radius = totalPx * 0.09f, center = Offset(cx, cy))
    }

    BuildingType.HOUSE -> {
      drawRoundRect(
        color = Color(0xFF3B4454),
        topLeft = Offset(innerTopLeft.x + tilePx * 0.12f, innerTopLeft.y + tilePx * 0.12f),
        size = Size(innerSize.width - tilePx * 0.24f, innerSize.height - tilePx * 0.24f),
        cornerRadius = CornerRadius(tilePx * 0.12f),
      )
      drawRect(
        color = faction.primary,
        topLeft = Offset(innerTopLeft.x + tilePx * 0.16f, topLeft.y + totalPx * 0.43f),
        size = Size(innerSize.width - tilePx * 0.32f, totalPx * 0.14f),
      )
    }

    BuildingType.LUMBERWOOD -> {
      drawRoundRect(
        color = Color(0xFF5D4037),
        topLeft = Offset(innerTopLeft.x + tilePx * 0.1f, innerTopLeft.y + tilePx * 0.1f),
        size = Size(innerSize.width * 0.55f, innerSize.height - tilePx * 0.2f),
        cornerRadius = CornerRadius(tilePx * 0.08f),
      )
      drawRect(
        color = faction.primary,
        topLeft = Offset(innerTopLeft.x + tilePx * 0.14f, innerTopLeft.y + tilePx * 0.14f),
        size = Size(innerSize.width * 0.47f, tilePx * 0.18f),
      )
      val sawCenter = Offset(topLeft.x + totalPx * 0.72f, topLeft.y + totalPx * 0.42f)
      rotate(degrees = (time * 180f) % 360f, pivot = sawCenter) {
        drawCircle(color = Color(0xFFCBD5E1), radius = tilePx * 0.22f, center = sawCenter)
        drawLine(
          color = SolidAmber,
          start = Offset(sawCenter.x - tilePx * 0.2f, sawCenter.y),
          end = Offset(sawCenter.x + tilePx * 0.2f, sawCenter.y),
          strokeWidth = 3f,
        )
      }
      drawRect(
        color = SolidAmber,
        topLeft = Offset(topLeft.x + totalPx * 0.58f, topLeft.y + totalPx * 0.68f),
        size = Size(tilePx * 0.48f, tilePx * 0.22f),
      )
    }

    BuildingType.PUMPER -> {
      val cx = topLeft.x + totalPx * 0.5f
      val cy = topLeft.y + totalPx * 0.5f
      drawCircle(
        color = LiquidCyan,
        radius = tilePx * 0.28f,
        center = Offset(topLeft.x + totalPx * 0.34f, topLeft.y + totalPx * 0.36f),
      )
      drawCircle(
        color = LiquidCyan,
        radius = tilePx * 0.28f,
        center = Offset(topLeft.x + totalPx * 0.66f, topLeft.y + totalPx * 0.64f),
      )
      drawCircle(
        color = faction.primary,
        radius = tilePx * 0.3f,
        center = Offset(cx, cy),
        style = Stroke(width = tilePx * 0.12f),
      )
      val pumpScale = 0.12f + 0.06f * (sin(time * 4.5f) * 0.5f + 0.5f)
      drawCircle(color = Color(0xFFE0F2FE), radius = tilePx * pumpScale, center = Offset(cx, cy))
    }

    BuildingType.MINER -> {
      val cx = topLeft.x + totalPx * 0.5f
      val cy = topLeft.y + totalPx * 0.5f
      drawRect(
        color = RockBase,
        topLeft = Offset(innerTopLeft.x + tilePx * 0.15f, innerTopLeft.y + tilePx * 0.15f),
        size = Size(innerSize.width - tilePx * 0.3f, innerSize.height - tilePx * 0.3f),
      )
      drawRect(
        color = faction.primary,
        topLeft = Offset(cx - tilePx * 0.35f, cy - tilePx * 0.35f),
        size = Size(tilePx * 0.7f, tilePx * 0.7f),
        style = Stroke(width = tilePx * 0.12f),
      )
      rotate(degrees = -(time * 210f) % 360f, pivot = Offset(cx, cy)) {
        drawRect(
          color = SolidAmber,
          topLeft = Offset(cx - tilePx * 0.16f, cy - tilePx * 0.16f),
          size = Size(tilePx * 0.32f, tilePx * 0.32f),
        )
      }
    }

    BuildingType.OXYGENATOR -> {
      val cx = topLeft.x + totalPx * 0.5f
      val cy = topLeft.y + totalPx * 0.5f
      drawCircle(color = GasEmerald.copy(alpha = 0.25f), radius = tilePx * 0.72f, center = Offset(cx, cy))
      drawCircle(color = faction.darkTrim, radius = tilePx * 0.56f, center = Offset(cx, cy))
      rotate(degrees = (time * 140f) % 360f, pivot = Offset(cx, cy)) {
        for (i in 0 until 3) {
          rotate(degrees = i * 120f, pivot = Offset(cx, cy)) {
            drawRect(
              color = GasEmerald,
              topLeft = Offset(cx - tilePx * 0.08f, cy - tilePx * 0.45f),
              size = Size(tilePx * 0.16f, tilePx * 0.42f),
            )
          }
        }
      }
      drawCircle(color = faction.primary, radius = tilePx * 0.18f, center = Offset(cx, cy))
    }

    BuildingType.RESEARCHER_T1 -> {
      val cx = topLeft.x + totalPx * 0.5f
      val cy = topLeft.y + totalPx * 0.5f
      drawRoundRect(
        color = Color(0xFF1E293B),
        topLeft = Offset(innerTopLeft.x + tilePx * 0.12f, innerTopLeft.y + tilePx * 0.12f),
        size = Size(innerSize.width - tilePx * 0.24f, innerSize.height - tilePx * 0.24f),
        cornerRadius = CornerRadius(tilePx * 0.18f),
      )
      drawCircle(
        color = PopulationViolet,
        radius = tilePx * 0.38f,
        center = Offset(cx, cy),
        style = Stroke(width = tilePx * 0.08f),
      )
      rotate(degrees = (time * 75f) % 360f, pivot = Offset(cx, cy)) {
        drawLine(
          color = LiquidCyan,
          start = Offset(cx, cy),
          end = Offset(cx + tilePx * 0.42f, cy),
          strokeWidth = 3f,
        )
      }
      drawCircle(color = faction.primary, radius = tilePx * 0.15f, center = Offset(cx, cy))
    }

    BuildingType.BARRACKS -> {
      val cx = topLeft.x + totalPx * 0.5f
      val cy = topLeft.y + totalPx * 0.5f
      drawRect(
        color = Color(0xFF334155),
        topLeft = Offset(innerTopLeft.x + tilePx * 0.12f, innerTopLeft.y + tilePx * 0.12f),
        size = Size(innerSize.width - tilePx * 0.24f, innerSize.height - tilePx * 0.24f),
      )
      drawRect(
        color = faction.primary,
        topLeft = Offset(innerTopLeft.x + tilePx * 0.14f, innerTopLeft.y + tilePx * 0.14f),
        size = Size(innerSize.width - tilePx * 0.28f, tilePx * 0.28f),
      )
      drawRect(
        color = InvalidRed,
        topLeft = Offset(cx - tilePx * 0.22f, cy + tilePx * 0.08f),
        size = Size(tilePx * 0.44f, tilePx * 0.22f),
      )
    }
  }

  drawRoundRect(
    color = faction.primary.copy(alpha = 0.8f),
    topLeft = innerTopLeft,
    size = innerSize,
    cornerRadius = CornerRadius(tilePx * 0.12f),
    style = Stroke(width = 1.8f),
  )
}

private fun DrawScope.drawTopDownUnit(
  unit: UnitEntity,
  center: Offset,
  tilePx: Float,
  faction: PlayerColor,
  time: Float,
  isSelected: Boolean,
) {
  val isSoldier = unit.state == UnitState.SOLDIER_SCOUT
  val r = (tilePx * if (isSoldier) 0.15f else 0.12f).coerceAtLeast(2.6f)

  if (isSelected) {
    drawCircle(
      color = ValidGreen,
      radius = r * 1.7f,
      center = center,
      style = Stroke(width = 2f),
    )
  }

  drawCircle(
    color = Color.Black.copy(alpha = 0.4f),
    radius = r,
    center = Offset(center.x + r * 0.2f, center.y + r * 0.22f),
  )

  if (isSoldier) {
    drawRect(
      color = faction.primary,
      topLeft = Offset(center.x - r, center.y - r),
      size = Size(r * 2f, r * 2f),
    )
    drawRect(
      color = faction.darkTrim,
      topLeft = Offset(center.x - r, center.y - r),
      size = Size(r * 2f, r * 2f),
      style = Stroke(width = 1.3f),
    )
    val dirX = cos(unit.facingAngle)
    val dirY = sin(unit.facingAngle)
    drawLine(
      color = Color(0xFFE2E8F0),
      start = center,
      end = Offset(center.x + dirX * r * 1.6f, center.y + dirY * r * 1.6f),
      strokeWidth = (r * 0.35f).coerceAtLeast(1.4f),
    )
    drawCircle(color = InvalidRed, radius = r * 0.42f, center = center)
  } else {
    drawCircle(color = faction.primary, radius = r, center = center)
    drawCircle(color = faction.darkTrim, radius = r, center = center, style = Stroke(width = 1.2f))

    val roleColor =
      when (unit.state) {
        UnitState.CIVILIAN -> Color(0xFFE2E8F0)
        UnitState.LUMBER_CUTTER -> SolidAmber
        UnitState.PUMPER_PUMP -> LiquidCyan
        UnitState.ROCK_MINER -> RockHighlight
        UnitState.OXYGEN_TECH -> GasEmerald
        UnitState.SOLDIER_SCOUT -> InvalidRed
      }
    drawCircle(color = roleColor, radius = r * 0.52f, center = center)

    val dirX = cos(unit.facingAngle)
    val dirY = sin(unit.facingAngle)
    if (unit.phase == UnitPhase.HARVESTING) {
      val swing = sin(time * 12f) * r * 0.45f
      drawLine(
        color = roleColor,
        start = center,
        end = Offset(center.x + dirX * r * 1.55f + swing, center.y + dirY * r * 1.55f),
        strokeWidth = (r * 0.35f).coerceAtLeast(1.4f),
      )
    } else if (unit.phase == UnitPhase.RETURNING_HOME) {
      val carryColor =
        when (unit.state) {
          UnitState.PUMPER_PUMP -> LiquidCyan
          UnitState.ROCK_MINER -> RockHighlight
          else -> SolidAmber
        }
      drawRect(
        color = carryColor,
        topLeft = Offset(center.x + dirX * r * 0.6f - r * 0.32f, center.y + dirY * r * 0.6f - r * 0.32f),
        size = Size(r * 0.64f, r * 0.64f),
      )
    }
  }
}
