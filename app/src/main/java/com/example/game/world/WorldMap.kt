package com.example.game.world

import com.example.game.model.TerrainType

/**
 * Represents the 512-chunk Hellhole procedural battlefield.
 * Grid layout: 32 x 16 chunks = 512 chunks total.
 * Each chunk is 8 x 8 tiles -> 256 x 128 tiles (32,768 tiles).
 */
class WorldMap(
  val seed: Long,
  val chunkCols: Int = CHUNK_COLS,
  val chunkRows: Int = CHUNK_ROWS,
  val chunkSize: Int = CHUNK_SIZE,
  val tiles: ByteArray,
  val variants: ByteArray,
  val hqTileX: Int,
  val hqTileY: Int,
) {
  val width: Int = chunkCols * chunkSize
  val height: Int = chunkRows * chunkSize
  val totalChunks: Int = chunkCols * chunkRows

  fun inBounds(tx: Int, ty: Int): Boolean = tx in 0 until width && ty in 0 until height

  fun terrainAt(tx: Int, ty: Int): TerrainType {
    if (!inBounds(tx, ty)) return TerrainType.ROCK
    return TerrainType.fromId(tiles[ty * width + tx])
  }

  fun variantAt(tx: Int, ty: Int): Int {
    if (!inBounds(tx, ty)) return 0
    return variants[ty * width + tx].toInt() and 0xFF
  }

  fun chunkIndexForTile(tx: Int, ty: Int): Int {
    val cx = (tx / chunkSize).coerceIn(0, chunkCols - 1)
    val cy = (ty / chunkSize).coerceIn(0, chunkRows - 1)
    return cy * chunkCols + cx + 1
  }

  fun chunkCoordsForTile(tx: Int, ty: Int): Pair<Int, Int> {
    val cx = (tx / chunkSize).coerceIn(0, chunkCols - 1)
    val cy = (ty / chunkSize).coerceIn(0, chunkRows - 1)
    return cx to cy
  }

  /**
   * Finds the nearest walkable grass tile adjacent to a target terrain node (Forest, Rock, or Water),
   * searching outward in expanding rings up to [maxRadius].
   */
  fun findNearestResourceEdge(
    originX: Int,
    originY: Int,
    targetTypes: Set<TerrainType>,
    maxRadius: Int = 28,
  ): Pair<Pair<Int, Int>, Pair<Int, Int>>? {
    var bestScore = Int.MAX_VALUE
    var bestStand: Pair<Int, Int>? = null
    var bestNode: Pair<Int, Int>? = null

    val minX = (originX - maxRadius).coerceAtLeast(1)
    val maxX = (originX + maxRadius).coerceAtMost(width - 2)
    val minY = (originY - maxRadius).coerceAtLeast(1)
    val maxY = (originY + maxRadius).coerceAtMost(height - 2)

    for (y in minY..maxY) {
      for (x in minX..maxX) {
        val t = terrainAt(x, y)
        if (t !in targetTypes) continue
        // Check 4 cardinal neighbors for a walkable GRASS tile
        val dirs = arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        for ((dx, dy) in dirs) {
          val sx = x + dx
          val sy = y + dy
          if (terrainAt(sx, sy).walkable) {
            val distSq = (sx - originX) * (sx - originX) + (sy - originY) * (sy - originY)
            if (distSq < bestScore) {
              bestScore = distSq
              bestStand = sx to sy
              bestNode = x to y
            }
          }
        }
      }
    }

    return if (bestStand != null && bestNode != null) bestStand to bestNode else null
  }

  companion object {
    const val CHUNK_COLS = 32
    const val CHUNK_ROWS = 16
    const val CHUNK_SIZE = 8
    const val TOTAL_CHUNKS = CHUNK_COLS * CHUNK_ROWS // 512 chunks
  }
}
