package com.example.game.world

import com.example.game.model.TerrainType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Generates a 512-chunk top-down RTS map containing:
 * - Grass (walkable & buildable base terrain)
 * - Forest (patches & veins; impassable solid wall, cut for Solid)
 * - Rock (patches & veins; impassable solid wall, mined for Solid)
 * - Water (rivers in veins & pools; impassable liquid obstacle)
 *
 * Guarantees a clear buildable plateau around the central 3x3 Headquarter
 * with nearby Forest, Rock, and Water nodes immediately accessible.
 */
object WorldGenerator {

  fun generate(seed: Long = System.currentTimeMillis()): WorldMap {
    val width = WorldMap.CHUNK_COLS * WorldMap.CHUNK_SIZE // 256
    val height = WorldMap.CHUNK_ROWS * WorldMap.CHUNK_SIZE // 128
    val tiles = ByteArray(width * height) { TerrainType.GRASS.id }
    val variants = ByteArray(width * height)
    val rng = Random(seed)

    for (i in variants.indices) {
      variants[i] = rng.nextInt(0, 256).toByte()
    }

    fun setTile(x: Int, y: Int, type: TerrainType) {
      if (x in 0 until width && y in 0 until height) {
        tiles[y * width + x] = type.id
      }
    }

    fun paintBlob(cx: Int, cy: Int, radius: Double, type: TerrainType, jaggedness: Double = 0.35) {
      val rCeil = radius.toInt() + 2
      for (dy in -rCeil..rCeil) {
        for (dx in -rCeil..rCeil) {
          val nx = cx + dx
          val ny = cy + dy
          if (nx !in 0 until width || ny !in 0 until height) continue
          val dist = sqrt((dx * dx + dy * dy).toDouble())
          val threshold = radius * (1.0 - jaggedness * 0.5 + rng.nextDouble() * jaggedness)
          if (dist <= threshold) {
            setTile(nx, ny, type)
          }
        }
      }
    }

    fun carveVein(
      startX: Double,
      startY: Double,
      initialAngle: Double,
      steps: Int,
      baseRadius: Double,
      type: TerrainType,
      turnVolatility: Double,
    ) {
      var x = startX
      var y = startY
      var angle = initialAngle
      for (step in 0 until steps) {
        angle += (rng.nextDouble() - 0.5) * turnVolatility
        x += cos(angle) * 1.15
        y += sin(angle) * 1.15
        val ix = x.toInt()
        val iy = y.toInt()
        if (ix !in 1 until (width - 1) || iy !in 1 until (height - 1)) break
        val r = (baseRadius + (rng.nextDouble() - 0.5) * 0.7).coerceAtLeast(0.9)
        paintBlob(ix, iy, r, type, jaggedness = 0.25)
      }
    }

    // 1. Forest patches (dense groves) and forest veins (treeline belts)
    repeat(68) {
      val cx = rng.nextInt(4, width - 4)
      val cy = rng.nextInt(4, height - 4)
      val radius = rng.nextDouble(2.4, 5.6)
      paintBlob(cx, cy, radius, TerrainType.FOREST, jaggedness = 0.45)
    }
    repeat(28) {
      carveVein(
        startX = rng.nextDouble(8.0, (width - 8).toDouble()),
        startY = rng.nextDouble(8.0, (height - 8).toDouble()),
        initialAngle = rng.nextDouble(0.0, 2.0 * PI),
        steps = rng.nextInt(14, 34),
        baseRadius = rng.nextDouble(1.3, 2.4),
        type = TerrainType.FOREST,
        turnVolatility = 0.55,
      )
    }

    // 2. Rock veins (mineral ridges) and rock patches (boulder clusters)
    repeat(36) {
      carveVein(
        startX = rng.nextDouble(6.0, (width - 6).toDouble()),
        startY = rng.nextDouble(6.0, (height - 6).toDouble()),
        initialAngle = rng.nextDouble(0.0, 2.0 * PI),
        steps = rng.nextInt(10, 26),
        baseRadius = rng.nextDouble(1.1, 2.1),
        type = TerrainType.ROCK,
        turnVolatility = 0.65,
      )
    }
    repeat(44) {
      val cx = rng.nextInt(4, width - 4)
      val cy = rng.nextInt(4, height - 4)
      val radius = rng.nextDouble(1.8, 3.8)
      paintBlob(cx, cy, radius, TerrainType.ROCK, jaggedness = 0.4)
    }

    // 3. Water rivers (veins carving across terrain) & water pools (lakes/ponds)
    repeat(10) { idx ->
      val horizontal = idx % 2 == 0
      val startX = if (horizontal) 2.0 else rng.nextDouble(16.0, (width - 16).toDouble())
      val startY = if (horizontal) rng.nextDouble(10.0, (height - 10).toDouble()) else 2.0
      val baseAngle = if (horizontal) rng.nextDouble(-0.35, 0.35) else (PI / 2.0 + rng.nextDouble(-0.35, 0.35))
      carveVein(
        startX = startX,
        startY = startY,
        initialAngle = baseAngle,
        steps = if (horizontal) width else height,
        baseRadius = rng.nextDouble(1.4, 2.3),
        type = TerrainType.WATER,
        turnVolatility = 0.35,
      )
    }
    repeat(26) {
      val cx = rng.nextInt(6, width - 6)
      val cy = rng.nextInt(6, height - 6)
      val radius = rng.nextDouble(2.2, 4.8)
      paintBlob(cx, cy, radius, TerrainType.WATER, jaggedness = 0.3)
    }

    // 4. Carve central Start Point plateau around HQ (3x3 at hqTileX, hqTileY)
    val hqTileX = width / 2 - 1 // 127 (occupies 127..129)
    val hqTileY = height / 2 - 1 // 63 (occupies 63..65)
    val centerX = hqTileX + 1
    val centerY = hqTileY + 1

    for (dy in -9..9) {
      for (dx in -11..11) {
        if (dx * dx / 1.3 + dy * dy <= 76) {
          setTile(centerX + dx, centerY + dy, TerrainType.GRASS)
        }
      }
    }

    // Guarantee rich nearby starter nodes just outside the HQ plateau so the player sees all 4 terrain models immediately
    paintBlob(centerX - 10, centerY - 6, 2.6, TerrainType.FOREST, jaggedness = 0.35)
    paintBlob(centerX + 10, centerY - 5, 2.2, TerrainType.ROCK, jaggedness = 0.3)
    paintBlob(centerX - 9, centerY + 7, 2.4, TerrainType.WATER, jaggedness = 0.25)
    paintBlob(centerX + 9, centerY + 6, 2.4, TerrainType.FOREST, jaggedness = 0.35)

    // Ensure the exact 3x3 HQ footprint + 1-tile perimeter is strictly GRASS
    for (dy in -1..3) {
      for (dx in -1..3) {
        setTile(hqTileX + dx, hqTileY + dy, TerrainType.GRASS)
      }
    }

    return WorldMap(
      seed = seed,
      tiles = tiles,
      variants = variants,
      hqTileX = hqTileX,
      hqTileY = hqTileY,
    )
  }
}
