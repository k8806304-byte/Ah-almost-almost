package com.example.game.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.FactionBlue
import com.example.ui.theme.FactionGreen
import com.example.ui.theme.FactionRed
import com.example.ui.theme.FactionWhite
import com.example.ui.theme.FactionYellow

enum class TerrainType(val id: Byte, val label: String, val walkable: Boolean, val buildable: Boolean) {
  GRASS(0, "Grass", walkable = true, buildable = true),
  FOREST(1, "Forest", walkable = false, buildable = false),
  ROCK(2, "Rock", walkable = false, buildable = false),
  WATER(3, "Water", walkable = false, buildable = false);

  companion object {
    fun fromId(id: Byte): TerrainType = entries.getOrElse(id.toInt()) { GRASS }
  }
}

enum class PlayerColor(val displayName: String, val primary: Color, val darkTrim: Color) {
  RED("Red", FactionRed, Color(0xFF991B1B)),
  BLUE("Blue", FactionBlue, Color(0xFF1E40AF)),
  WHITE("White", FactionWhite, Color(0xFF94A3B8)),
  YELLOW("Yellow", FactionYellow, Color(0xFFA16207)),
  GREEN("Green", FactionGreen, Color(0xFF15803D)),
}

data class ResourceAmount(
  val solid: Int = 0,
  val liquid: Int = 0,
  val gas: Int = 0,
)

enum class BuildingCategory(val title: String, val unlocked: Boolean, val upcomingNote: String = "") {
  SOCIETY("Society", unlocked = true),
  RESOURCES("Resources", unlocked = true),
  TECHNOLOGY("Technology", unlocked = true),
  WARFARE("Warfare", unlocked = true),
  DEFENSES("Defenses", unlocked = false, upcomingNote = "Turrets & walls arrive in a future version."),
  OFFENSES("Offenses", unlocked = false, upcomingNote = "Siege platforms arrive in a future version."),
}

enum class TechNodeId(
  val title: String,
  val description: String,
  val cost: ResourceAmount,
  val parent: TechNodeId?,
  val unlocksBuilding: BuildingType? = null,
) {
  ROOT_FOUNDATIONS(
    title = "Industrial Core",
    description = "Root research unlocking extraction & military schematics.",
    cost = ResourceAmount(solid = 10, liquid = 5),
    parent = null,
  ),
  BARRACKS_DOCTRINE(
    title = "Barracks Doctrine",
    description = "Unlocks Barracks in Warfare to train Scouts.",
    cost = ResourceAmount(solid = 15, liquid = 10),
    parent = ROOT_FOUNDATIONS,
    unlocksBuilding = BuildingType.BARRACKS,
  ),
  ATMOSPHERIC_OXYGENATION(
    title = "Oxygenation",
    description = "Unlocks Oxygenator in Resources (+10 Gas/s).",
    cost = ResourceAmount(solid = 15, liquid = 10),
    parent = ROOT_FOUNDATIONS,
    unlocksBuilding = BuildingType.OXYGENATOR,
  ),
  REINFORCED_DRILLS(
    title = "Reinforced Tools",
    description = "+25% Solid & Liquid extraction output.",
    cost = ResourceAmount(solid = 20, gas = 5),
    parent = ATMOSPHERIC_OXYGENATION,
  ),
  SCOUT_GEAR(
    title = "Scout Plating",
    description = "+25 HP & +5 DMG for all Scouts.",
    cost = ResourceAmount(solid = 20, gas = 5),
    parent = BARRACKS_DOCTRINE,
  ),
}

enum class BuildingType(
  val displayName: String,
  val category: BuildingCategory?,
  val footprint: Int,
  val cost: ResourceAmount,
  val peopleRequired: Int,
  val maxPopBonus: Int,
  val solidPerSec: Double,
  val liquidPerSec: Double,
  val gasPerSec: Double,
  val requiredTech: TechNodeId? = null,
  val summary: String,
) {
  HEADQUARTER(
    displayName = "Headquarter",
    category = null,
    footprint = 3,
    cost = ResourceAmount(),
    peopleRequired = 0,
    maxPopBonus = 5,
    solidPerSec = 0.0,
    liquidPerSec = 0.0,
    gasPerSec = 0.0,
    summary = "3x3 Command Citadel (+5 Max Pop).",
  ),
  HOUSE(
    displayName = "House",
    category = BuildingCategory.SOCIETY,
    footprint = 2,
    cost = ResourceAmount(solid = 5),
    peopleRequired = 0,
    maxPopBonus = 5,
    solidPerSec = 0.0,
    liquidPerSec = 0.0,
    gasPerSec = 0.0,
    summary = "+5 Max Pop.",
  ),
  LUMBERWOOD(
    displayName = "Lumberwood",
    category = BuildingCategory.RESOURCES,
    footprint = 2,
    cost = ResourceAmount(solid = 10),
    peopleRequired = 2,
    maxPopBonus = 0,
    solidPerSec = 5.0,
    liquidPerSec = 0.0,
    gasPerSec = 0.0,
    summary = "+5 Solid/s · 2 Cutters.",
  ),
  PUMPER(
    displayName = "Pumper",
    category = BuildingCategory.RESOURCES,
    footprint = 2,
    cost = ResourceAmount(solid = 5, liquid = 5),
    peopleRequired = 2,
    maxPopBonus = 0,
    solidPerSec = 0.0,
    liquidPerSec = 5.0,
    gasPerSec = 0.0,
    summary = "+5 Liquid/s · 2 Pumpers.",
  ),
  MINER(
    displayName = "Miner",
    category = BuildingCategory.RESOURCES,
    footprint = 2,
    cost = ResourceAmount(solid = 10, liquid = 5),
    peopleRequired = 3,
    maxPopBonus = 0,
    solidPerSec = 10.0,
    liquidPerSec = 0.0,
    gasPerSec = 0.0,
    summary = "+10 Solid/s · 3 Miners.",
  ),
  OXYGENATOR(
    displayName = "Oxygenator",
    category = BuildingCategory.RESOURCES,
    footprint = 2,
    cost = ResourceAmount(solid = 20, liquid = 10),
    peopleRequired = 10,
    maxPopBonus = 0,
    solidPerSec = 0.0,
    liquidPerSec = 0.0,
    gasPerSec = 10.0,
    requiredTech = TechNodeId.ATMOSPHERIC_OXYGENATION,
    summary = "+10 Gas/s · 10 Workers.",
  ),
  RESEARCHER_T1(
    displayName = "Researcher T1",
    category = BuildingCategory.TECHNOLOGY,
    footprint = 2,
    cost = ResourceAmount(solid = 15),
    peopleRequired = 5,
    maxPopBonus = 0,
    solidPerSec = 0.0,
    liquidPerSec = 0.0,
    gasPerSec = 0.0,
    summary = "Opens Tech Tree research menu.",
  ),
  BARRACKS(
    displayName = "Barracks",
    category = BuildingCategory.WARFARE,
    footprint = 2,
    cost = ResourceAmount(solid = 25, liquid = 10, gas = 5),
    peopleRequired = 0,
    maxPopBonus = 0,
    solidPerSec = 0.0,
    liquidPerSec = 0.0,
    gasPerSec = 0.0,
    requiredTech = TechNodeId.BARRACKS_DOCTRINE,
    summary = "Trains Soldiers (Scout units).",
  ),
}

data class BuildingInstance(
  val id: Int,
  val type: BuildingType,
  val tileX: Int,
  val tileY: Int,
) {
  val centerX: Float get() = tileX + type.footprint / 2f
  val centerY: Float get() = tileY + type.footprint / 2f

  fun occupiesTile(tx: Int, ty: Int): Boolean =
    tx in tileX until (tileX + type.footprint) && ty in tileY until (tileY + type.footprint)
}

enum class UnitState(val title: String) {
  CIVILIAN("Civilian"),
  LUMBER_CUTTER("Cutter"),
  PUMPER_PUMP("Pumper"),
  ROCK_MINER("Miner"),
  OXYGEN_TECH("Oxygenator"),
  SOLDIER_SCOUT("Scout"),
}

enum class UnitPhase {
  IDLE_ROAM,
  MOVING_TO_NODE,
  HARVESTING,
  RETURNING_HOME,
  MARCHING_TO_ORDER,
}

data class UnitEntity(
  val id: Int,
  val state: UnitState,
  val x: Float,
  val y: Float,
  val homeBuildingId: Int,
  val targetX: Float,
  val targetY: Float,
  val nodeTileX: Int? = null,
  val nodeTileY: Int? = null,
  val nodeTerrain: TerrainType? = null,
  val phase: UnitPhase = UnitPhase.IDLE_ROAM,
  val actionTimer: Float = 0f,
  val facingAngle: Float = 0f,
  val hp: Int = 0,
  val maxHp: Int = 0,
  val damage: Int = 0,
  val speed: Float = 1.4f,
)

enum class SoldierType(
  val displayName: String,
  val damage: Int,
  val hp: Int,
  val speed: Float,
  val trainingDurationSec: Float,
  val cost: ResourceAmount,
  val popMaxCost: Int,
) {
  SCOUT(
    displayName = "Scout",
    damage = 25,
    hp = 75,
    speed = 1.0f,
    trainingDurationSec = 2.5f,
    cost = ResourceAmount(solid = 10, liquid = 5),
    popMaxCost = 1,
  ),
}
