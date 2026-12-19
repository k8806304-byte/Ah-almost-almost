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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import com.example.game.GameUiState
import com.example.game.model.BuildingInstance
import com.example.game.model.BuildingType
import com.example.game.model.PlayerColor
import com.example.game.model.TerrainType
import com.example.game.model.UnitEntity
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

    // 1. Render visible terrain tiles
    for (ty in minTy..maxTy) {
      val sy = worldToScreenY(ty.toFloat())
      for (tx in minTx..maxTx) {
        val sx = worldToScreenX(tx.toFloat())
        val terrain = world.terrainAt(tx, ty)
        val variant = world.variantAt(tx, ty)
        drawTerrainTile(world, sx, sy, tilePx, terrain, variant, tx, ty)
      }
    }

    // 2. Subtle chunk boundary grid (512 chunks)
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

    // 4. Render modernized top-down buildings
    for (b in state.buildings) {
      val bxEnd = b.tileX + b.type.footprint
      val byEnd = b.tileY + b.type.footprint
      if (bxEnd < minTx || b.tileX > maxTx || byEnd < minTy || b.tileY > maxTy) continue
      val sx = worldToScreenX(b.tileX.toFloat())
      val sy = worldToScreenY(b.tileY.toFloat())
      drawModernBuilding(
        building = b,
        topLeft = Offset(sx, sy),
        tilePx = tilePx,
        faction = state.playerColor,
      )
    }

    // 5. Render compact static-role units (no job animations)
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
        isSelected = isSelected,
      )
    }

    // 6. Click-to-position building ghost preview (Accept/Cancel controls in HUD)
    val placing = state.placingBuilding
    val anchor = state.placementTile
    if (placing != null && anchor != null) {
      val fp = placing.footprint
      val color = if (state.placementValid) ValidGreen else InvalidRed
      val sx = worldToScreenX(anchor.first.toFloat())
      val sy = worldToScreenY(anchor.second.toFloat())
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
      drawRect(color = WaterClear, topLeft = Offset(sx, sy), size = sizeRect)
    }

    TerrainType.ROCK -> {
      val connTop = world.terrainAt(tx, ty - 1) == TerrainType.ROCK
      val connRight = world.terrainAt(tx + 1, ty) == TerrainType.ROCK
      val connBottom = world.terrainAt(tx, ty + 1) == TerrainType.ROCK
      val connLeft = world.terrainAt(tx - 1, ty) == TerrainType.ROCK

      if (!connTop || !connRight || !connBottom || !connLeft) {
        drawRect(color = GrassBase, topLeft = Offset(sx, sy), size = sizeRect)
      }

      drawRect(
        color = RockShadow,
        topLeft = Offset(sx, sy),
        size = Size(tilePx + overlap, tilePx + overlap),
      )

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

      if ((!connTop || !connLeft) && tilePx >= 22f) {
        drawRect(
          color = RockHighlight.copy(alpha = 0.5f),
          topLeft = Offset(sx + leftIn + tilePx * 0.06f, sy + topIn + tilePx * 0.06f),
          size = Size(tilePx * 0.28f, tilePx * 0.28f),
        )
      }
    }

    TerrainType.FOREST -> {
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

/**
 * Modernized top-down architectural CAD models for every building in Hellhole v1.05.
 */
private fun DrawScope.drawModernBuilding(
  building: BuildingInstance,
  topLeft: Offset,
  tilePx: Float,
  faction: PlayerColor,
) {
  val fp = building.type.footprint
  val totalPx = fp * tilePx
  val pad = tilePx * 0.08f
  val basePos = Offset(topLeft.x + pad, topLeft.y + pad)
  val baseSize = Size(totalPx - pad * 2f, totalPx - pad * 2f)

  val gunmetalDeck = Color(0xFF1A1E26)
  val steelPanel = Color(0xFF282E3A)
  val alloyHighlight = Color(0xFF424B5E)
  val glassSkylight = Color(0xFF16324A)
  val glassGlint = Color(0xFF38BDF8).copy(alpha = 0.35f)

  // Ground shadow + dark composite concrete pad
  drawRoundRect(
    color = Color.Black.copy(alpha = 0.45f),
    topLeft = Offset(basePos.x + tilePx * 0.07f, basePos.y + tilePx * 0.09f),
    size = baseSize,
    cornerRadius = CornerRadius(tilePx * 0.1f),
  )
  drawRoundRect(
    color = gunmetalDeck,
    topLeft = basePos,
    size = baseSize,
    cornerRadius = CornerRadius(tilePx * 0.09f),
  )

  when (building.type) {
    BuildingType.HEADQUARTER -> {
      // Modernized 3x3 Tactical Command Citadel
      val cx = topLeft.x + totalPx * 0.5f
      val cy = topLeft.y + totalPx * 0.5f

      // Recessed outer structural perimeter
      drawRoundRect(
        color = steelPanel,
        topLeft = Offset(topLeft.x + totalPx * 0.12f, topLeft.y + totalPx * 0.12f),
        size = Size(totalPx * 0.76f, totalPx * 0.76f),
        cornerRadius = CornerRadius(tilePx * 0.12f),
      )
      // 4 sleek corner turret/comms pylons
      val pSize = Size(totalPx * 0.18f, totalPx * 0.18f)
      listOf(
        Offset(topLeft.x + totalPx * 0.09f, topLeft.y + totalPx * 0.09f),
        Offset(topLeft.x + totalPx * 0.73f, topLeft.y + totalPx * 0.09f),
        Offset(topLeft.x + totalPx * 0.09f, topLeft.y + totalPx * 0.73f),
        Offset(topLeft.x + totalPx * 0.73f, topLeft.y + totalPx * 0.73f),
      ).forEach { pos ->
        drawRoundRect(color = faction.darkTrim, topLeft = pos, size = pSize, cornerRadius = CornerRadius(tilePx * 0.05f))
        drawRoundRect(
          color = alloyHighlight,
          topLeft = Offset(pos.x + pSize.width * 0.25f, pos.y + pSize.height * 0.25f),
          size = Size(pSize.width * 0.5f, pSize.height * 0.5f),
          cornerRadius = CornerRadius(tilePx * 0.03f),
        )
      }
      // Architectural glass skylight wings
      drawRect(
        color = glassSkylight,
        topLeft = Offset(cx - totalPx * 0.28f, cy - totalPx * 0.07f),
        size = Size(totalPx * 0.56f, totalPx * 0.14f),
      )
      drawRect(
        color = glassSkylight,
        topLeft = Offset(cx - totalPx * 0.07f, cy - totalPx * 0.28f),
        size = Size(totalPx * 0.14f, totalPx * 0.56f),
      )
      // Central modern command dome + reactor core
      drawCircle(color = steelPanel, radius = totalPx * 0.21f, center = Offset(cx, cy))
      drawCircle(
        color = faction.primary,
        radius = totalPx * 0.17f,
        center = Offset(cx, cy),
        style = Stroke(width = tilePx * 0.08f),
      )
      drawCircle(color = Color(0xFF0E1117), radius = totalPx * 0.1f, center = Offset(cx, cy))
      drawCircle(color = EmberOrange, radius = totalPx * 0.055f, center = Offset(cx, cy))
    }

    BuildingType.HOUSE -> {
      // Modernized 2x2 Modular Smart Habitat
      // Dual sleek roof blocks
      drawRoundRect(
        color = steelPanel,
        topLeft = Offset(basePos.x + tilePx * 0.1f, basePos.y + tilePx * 0.12f),
        size = Size(baseSize.width - tilePx * 0.2f, baseSize.height * 0.36f),
        cornerRadius = CornerRadius(tilePx * 0.06f),
      )
      drawRoundRect(
        color = steelPanel,
        topLeft = Offset(basePos.x + tilePx * 0.1f, basePos.y + baseSize.height * 0.52f),
        size = Size(baseSize.width - tilePx * 0.2f, baseSize.height * 0.36f),
        cornerRadius = CornerRadius(tilePx * 0.06f),
      )
      // Panoramic glass skylight strip + faction band
      drawRect(
        color = glassSkylight,
        topLeft = Offset(basePos.x + tilePx * 0.16f, basePos.y + tilePx * 0.2f),
        size = Size(baseSize.width - tilePx * 0.32f, tilePx * 0.18f),
      )
      drawRect(
        color = glassGlint,
        topLeft = Offset(basePos.x + tilePx * 0.2f, basePos.y + tilePx * 0.22f),
        size = Size(baseSize.width * 0.45f, tilePx * 0.05f),
      )
      drawRect(
        color = faction.primary,
        topLeft = Offset(basePos.x + tilePx * 0.16f, topLeft.y + totalPx * 0.46f),
        size = Size(baseSize.width - tilePx * 0.32f, totalPx * 0.07f),
      )
      // Rooftop HVAC module
      drawRect(
        color = alloyHighlight,
        topLeft = Offset(topLeft.x + totalPx * 0.58f, topLeft.y + totalPx * 0.62f),
        size = Size(tilePx * 0.38f, tilePx * 0.26f),
      )
    }

    BuildingType.LUMBERWOOD -> {
      // Modernized 2x2 Automated Timber Fabrication Plant
      // Left clean steel processing bay
      drawRoundRect(
        color = steelPanel,
        topLeft = Offset(basePos.x + tilePx * 0.08f, basePos.y + tilePx * 0.1f),
        size = Size(baseSize.width * 0.48f, baseSize.height - tilePx * 0.2f),
        cornerRadius = CornerRadius(tilePx * 0.06f),
      )
      drawRect(
        color = faction.primary,
        topLeft = Offset(basePos.x + tilePx * 0.12f, basePos.y + tilePx * 0.14f),
        size = Size(baseSize.width * 0.4f, tilePx * 0.12f),
      )
      // Right laser-mill gantry tracks
      drawRect(
        color = Color(0xFF1F2937),
        topLeft = Offset(topLeft.x + totalPx * 0.56f, basePos.y + tilePx * 0.12f),
        size = Size(totalPx * 0.32f, baseSize.height - tilePx * 0.24f),
      )
      drawRect(
        color = SolidAmber,
        topLeft = Offset(topLeft.x + totalPx * 0.61f, topLeft.y + totalPx * 0.24f),
        size = Size(totalPx * 0.22f, tilePx * 0.14f),
      )
      drawRect(
        color = SolidAmber.copy(alpha = 0.7f),
        topLeft = Offset(topLeft.x + totalPx * 0.61f, topLeft.y + totalPx * 0.58f),
        size = Size(totalPx * 0.22f, tilePx * 0.14f),
      )
      // High-precision cutter rail
      drawLine(
        color = Color(0xFFE2E8F0),
        start = Offset(topLeft.x + totalPx * 0.56f, topLeft.y + totalPx * 0.48f),
        end = Offset(topLeft.x + totalPx * 0.88f, topLeft.y + totalPx * 0.48f),
        strokeWidth = (tilePx * 0.06f).coerceAtLeast(1.5f),
      )
    }

    BuildingType.PUMPER -> {
      // Modernized 2x2 Hydraulic Pressurized Extraction Station
      val cx = topLeft.x + totalPx * 0.5f
      val cy = topLeft.y + totalPx * 0.5f
      // Twin pressurized cylindrical tanks with alloy casing
      val rTank = tilePx * 0.26f
      listOf(
        Offset(topLeft.x + totalPx * 0.32f, topLeft.y + totalPx * 0.32f),
        Offset(topLeft.x + totalPx * 0.68f, topLeft.y + totalPx * 0.68f),
      ).forEach { c ->
        drawCircle(color = alloyHighlight, radius = rTank, center = c)
        drawCircle(color = LiquidCyan, radius = rTank * 0.68f, center = c)
        drawCircle(color = Color.White.copy(alpha = 0.35f), radius = rTank * 0.25f, center = c)
      }
      // Cross-manifold steel piping + faction collar
      drawLine(
        color = steelPanel,
        start = Offset(topLeft.x + totalPx * 0.32f, topLeft.y + totalPx * 0.32f),
        end = Offset(topLeft.x + totalPx * 0.68f, topLeft.y + totalPx * 0.68f),
        strokeWidth = (tilePx * 0.16f).coerceAtLeast(3f),
      )
      drawCircle(color = faction.primary, radius = tilePx * 0.22f, center = Offset(cx, cy))
      drawCircle(color = LiquidCyan, radius = tilePx * 0.1f, center = Offset(cx, cy))
    }

    BuildingType.MINER -> {
      // Modernized 2x2 Automated Bore-Shaft Quarry
      val cx = topLeft.x + totalPx * 0.5f
      val cy = topLeft.y + totalPx * 0.5f
      drawRect(
        color = steelPanel,
        topLeft = Offset(basePos.x + tilePx * 0.1f, basePos.y + tilePx * 0.1f),
        size = Size(baseSize.width - tilePx * 0.2f, baseSize.height - tilePx * 0.2f),
      )
      // Cross gantry arms
      drawLine(
        color = alloyHighlight,
        start = Offset(basePos.x + tilePx * 0.12f, basePos.y + tilePx * 0.12f),
        end = Offset(basePos.x + baseSize.width - tilePx * 0.12f, basePos.y + baseSize.height - tilePx * 0.12f),
        strokeWidth = (tilePx * 0.1f).coerceAtLeast(2f),
      )
      drawLine(
        color = alloyHighlight,
        start = Offset(basePos.x + baseSize.width - tilePx * 0.12f, basePos.y + tilePx * 0.12f),
        end = Offset(basePos.x + tilePx * 0.12f, basePos.y + baseSize.height - tilePx * 0.12f),
        strokeWidth = (tilePx * 0.1f).coerceAtLeast(2f),
      )
      // Recessed vertical bore ring + mineral core
      drawCircle(color = Color(0xFF0E1117), radius = tilePx * 0.34f, center = Offset(cx, cy))
      drawCircle(
        color = faction.primary,
        radius = tilePx * 0.34f,
        center = Offset(cx, cy),
        style = Stroke(width = (tilePx * 0.08f).coerceAtLeast(1.8f)),
      )
      drawCircle(color = SolidAmber, radius = tilePx * 0.14f, center = Offset(cx, cy))
    }

    BuildingType.OXYGENATOR -> {
      // Modernized 2x2 Atmospheric Synthesis Facility
      val cx = topLeft.x + totalPx * 0.5f
      val cy = topLeft.y + totalPx * 0.5f
      drawCircle(color = steelPanel, radius = tilePx * 0.72f, center = Offset(cx, cy))
      // 4 radial condenser cells
      val cell = Size(tilePx * 0.26f, tilePx * 0.26f)
      listOf(
        Offset(cx - cell.width / 2f, topLeft.y + totalPx * 0.14f),
        Offset(cx - cell.width / 2f, topLeft.y + totalPx * 0.86f - cell.height),
        Offset(topLeft.x + totalPx * 0.14f, cy - cell.height / 2f),
        Offset(topLeft.x + totalPx * 0.86f - cell.width, cy - cell.height / 2f),
      ).forEach { pos ->
        drawRoundRect(color = GasEmerald.copy(alpha = 0.85f), topLeft = pos, size = cell, cornerRadius = CornerRadius(tilePx * 0.04f))
      }
      drawCircle(color = faction.primary, radius = tilePx * 0.24f, center = Offset(cx, cy))
      drawCircle(color = Color(0xFF0E1117), radius = tilePx * 0.12f, center = Offset(cx, cy))
    }

    BuildingType.RESEARCHER_T1 -> {
      // Modernized 2x2 Architectural R&D Lab Complex
      val cx = topLeft.x + totalPx * 0.5f
      val cy = topLeft.y + totalPx * 0.5f
      drawRoundRect(
        color = steelPanel,
        topLeft = Offset(basePos.x + tilePx * 0.1f, basePos.y + tilePx * 0.1f),
        size = Size(baseSize.width - tilePx * 0.2f, baseSize.height - tilePx * 0.2f),
        cornerRadius = CornerRadius(tilePx * 0.16f),
      )
      // Dual cleanroom glass roofs
      drawRoundRect(
        color = glassSkylight,
        topLeft = Offset(basePos.x + tilePx * 0.18f, basePos.y + tilePx * 0.18f),
        size = Size(baseSize.width - tilePx * 0.36f, baseSize.height - tilePx * 0.36f),
        cornerRadius = CornerRadius(tilePx * 0.12f),
      )
      drawCircle(
        color = PopulationViolet,
        radius = tilePx * 0.34f,
        center = Offset(cx, cy),
        style = Stroke(width = (tilePx * 0.07f).coerceAtLeast(1.5f)),
      )
      drawCircle(color = faction.primary, radius = tilePx * 0.16f, center = Offset(cx, cy))
    }

    BuildingType.BARRACKS -> {
      // Modernized 2x2 Tactical Deployment Garrison
      val cx = topLeft.x + totalPx * 0.5f
      // Twin armored hangar bays
      drawRoundRect(
        color = steelPanel,
        topLeft = Offset(basePos.x + tilePx * 0.08f, basePos.y + tilePx * 0.1f),
        size = Size(baseSize.width * 0.4f, baseSize.height - tilePx * 0.2f),
        cornerRadius = CornerRadius(tilePx * 0.05f),
      )
      drawRoundRect(
        color = steelPanel,
        topLeft = Offset(topLeft.x + totalPx * 0.54f, basePos.y + tilePx * 0.1f),
        size = Size(baseSize.width * 0.4f, baseSize.height - tilePx * 0.2f),
        cornerRadius = CornerRadius(tilePx * 0.05f),
      )
      // Central tactical deployment stripe & faction roof plates
      drawRect(
        color = faction.primary,
        topLeft = Offset(basePos.x + tilePx * 0.12f, basePos.y + tilePx * 0.14f),
        size = Size(baseSize.width - tilePx * 0.24f, tilePx * 0.16f),
      )
      drawRect(
        color = InvalidRed,
        topLeft = Offset(cx - tilePx * 0.1f, basePos.y + tilePx * 0.38f),
        size = Size(tilePx * 0.2f, baseSize.height - tilePx * 0.48f),
      )
    }
  }

  // Crisp metallic perimeter bezel
  drawRoundRect(
    color = faction.primary.copy(alpha = 0.78f),
    topLeft = basePos,
    size = baseSize,
    cornerRadius = CornerRadius(tilePx * 0.09f),
    style = Stroke(width = 1.6f),
  )
}

/**
 * Compact static top-down unit models (no swinging/carrying job animations).
 */
private fun DrawScope.drawTopDownUnit(
  unit: UnitEntity,
  center: Offset,
  tilePx: Float,
  faction: PlayerColor,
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
  }
}
