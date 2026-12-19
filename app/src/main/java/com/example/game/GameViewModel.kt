package com.example.game

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.model.BuildingCategory
import com.example.game.model.BuildingInstance
import com.example.game.model.BuildingType
import com.example.game.model.PlayerColor
import com.example.game.model.ResourceAmount
import com.example.game.model.SoldierType
import com.example.game.model.TechNodeId
import com.example.game.model.TerrainType
import com.example.game.model.UnitEntity
import com.example.game.model.UnitPhase
import com.example.game.model.UnitState
import com.example.game.world.WorldGenerator
import com.example.game.world.WorldMap
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class CameraState(
  val centerTileX: Float = 128f,
  val centerTileY: Float = 64f,
  val tileSizePx: Float = 56f,
)

@Immutable
data class TrainingOrder(
  val id: Int,
  val barracksId: Int,
  val soldierType: SoldierType,
  val remainingSec: Float,
  val totalSec: Float,
)

sealed interface ActiveBuildingMenu {
  data class TechTree(val buildingId: Int) : ActiveBuildingMenu
  data class Barracks(val buildingId: Int) : ActiveBuildingMenu
}

@Immutable
data class MoveOrderPing(
  val x: Float,
  val y: Float,
  val remainingSec: Float = 1.1f,
)

@Immutable
data class GameUiState(
  val worldMap: WorldMap,
  val playerColor: PlayerColor,
  val resources: ResourceAmount = ResourceAmount(solid = 50, liquid = 50, gas = 0),
  val solidRatePerSec: Double = 0.0,
  val liquidRatePerSec: Double = 0.0,
  val gasRatePerSec: Double = 0.0,
  val usedPopulation: Int = 0,
  val maxPopulation: Int = 5,
  val popMaxSpentOnSoldiers: Int = 0,
  val soldiersCount: Int = 0,
  val buildings: List<BuildingInstance> = emptyList(),
  val units: List<UnitEntity> = emptyList(),
  val researchedTechs: Set<TechNodeId> = emptySet(),
  val trainingQueue: List<TrainingOrder> = emptyList(),
  val selectedCategory: BuildingCategory = BuildingCategory.SOCIETY,
  val categoryRevealCounter: Int = 0,
  val inspectedBuilding: BuildingType? = null,
  val placingBuilding: BuildingType? = null,
  val activeMenu: ActiveBuildingMenu? = null,
  val selectedSoldierIds: Set<Int> = emptySet(),
  val moveOrderPing: MoveOrderPing? = null,
  val camera: CameraState = CameraState(),
  val isPaused: Boolean = false,
  val statusBanner: String? = null,
  val simTimeSec: Double = 0.0,
)

class GameViewModel : ViewModel() {

  private var nextEntityId = 100
  private var solidFraction = 0.0
  private var liquidFraction = 0.0
  private var gasFraction = 0.0
  private val unitPaths = mutableMapOf<Int, MutableList<Pair<Float, Float>>>()
  private var simJob: Job? = null

  private val _uiState = MutableStateFlow(createNewGameState())
  val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

  init {
    startSimulationLoop()
  }

  private fun createNewGameState(seed: Long = System.currentTimeMillis()): GameUiState {
    nextEntityId = 100
    solidFraction = 0.0
    liquidFraction = 0.0
    gasFraction = 0.0
    unitPaths.clear()

    val world = WorldGenerator.generate(seed)
    val rng = Random(seed)
    val color = PlayerColor.entries[rng.nextInt(PlayerColor.entries.size)]

    val hq =
      BuildingInstance(
        id = 1,
        type = BuildingType.HEADQUARTER,
        tileX = world.hqTileX,
        tileY = world.hqTileY,
      )

    val initialUnits =
      List(5) { idx ->
        val angle = (idx / 5f) * 6.283185f
        val sx = hq.centerX + cos(angle) * 2.2f
        val sy = hq.centerY + sin(angle) * 2.2f
        UnitEntity(
          id = nextEntityId++,
          state = UnitState.CIVILIAN,
          x = sx,
          y = sy,
          homeBuildingId = hq.id,
          targetX = sx,
          targetY = sy,
          phase = UnitPhase.IDLE_ROAM,
        )
      }

    return GameUiState(
      worldMap = world,
      playerColor = color,
      resources = ResourceAmount(solid = 50, liquid = 50, gas = 0),
      usedPopulation = 0,
      maxPopulation = BuildingType.HEADQUARTER.maxPopBonus,
      buildings = listOf(hq),
      units = initialUnits,
      camera = CameraState(centerTileX = hq.centerX, centerTileY = hq.centerY, tileSizePx = 56f),
      statusBanner = null,
    )
  }

  fun startNewMatch() {
    _uiState.value = createNewGameState(System.currentTimeMillis())
  }

  fun togglePause() {
    _uiState.update { it.copy(isPaused = !it.isPaused) }
  }

  fun selectCategory(category: BuildingCategory) {
    _uiState.update {
      it.copy(
        selectedCategory = category,
        categoryRevealCounter = it.categoryRevealCounter + 1,
        inspectedBuilding = null,
        placingBuilding = null,
      )
    }
  }

  fun inspectBuilding(type: BuildingType) {
    _uiState.update { it.copy(inspectedBuilding = type) }
  }

  fun closeBuildingDetail() {
    _uiState.update { it.copy(inspectedBuilding = null, placingBuilding = null) }
  }

  fun closeActiveMenu() {
    _uiState.update { it.copy(activeMenu = null) }
  }

  fun enterPlacementMode(type: BuildingType) {
    val state = _uiState.value
    if (!isBuildingUnlocked(state, type)) {
      _uiState.update {
        it.copy(statusBanner = "Research ${type.requiredTech?.title ?: "tech"} in Researcher T1 first")
      }
      return
    }
    if (!canAffordAndStaff(state, type)) {
      _uiState.update { it.copy(statusBanner = missingRequirementMessage(state, type)) }
      return
    }
    _uiState.update {
      it.copy(
        placingBuilding = type,
        activeMenu = null,
        selectedSoldierIds = emptySet(),
        statusBanner = null,
      )
    }
  }

  fun cancelPlacementMode() {
    _uiState.update { it.copy(placingBuilding = null, statusBanner = null) }
  }

  fun clearSoldierSelection() {
    _uiState.update { it.copy(selectedSoldierIds = emptySet()) }
  }

  fun centerOnHq() {
    _uiState.update { state ->
      val hq = state.buildings.firstOrNull { it.type == BuildingType.HEADQUARTER }
      if (hq != null) {
        state.copy(camera = state.camera.copy(centerTileX = hq.centerX, centerTileY = hq.centerY))
      } else state
    }
  }

  fun panCameraByPixels(dxPx: Float, dyPx: Float) {
    _uiState.update { state ->
      val tileSize = state.camera.tileSizePx.coerceAtLeast(12f)
      val nextX = (state.camera.centerTileX - dxPx / tileSize).coerceIn(2f, state.worldMap.width - 2f)
      val nextY = (state.camera.centerTileY - dyPx / tileSize).coerceIn(2f, state.worldMap.height - 2f)
      state.copy(camera = state.camera.copy(centerTileX = nextX, centerTileY = nextY))
    }
  }

  fun zoomCamera(zoomFactor: Float) {
    _uiState.update { state ->
      val nextSize = (state.camera.tileSizePx * zoomFactor).coerceIn(16f, 120f)
      state.copy(camera = state.camera.copy(tileSizePx = nextSize))
    }
  }

  fun pinchZoomAndPan(
    zoomFactor: Float,
    panDxPx: Float,
    panDyPx: Float,
    centroidFromCenterX: Float,
    centroidFromCenterY: Float,
  ) {
    _uiState.update { state ->
      val oldSize = state.camera.tileSizePx.coerceAtLeast(12f)
      val newSize = (oldSize * zoomFactor).coerceIn(16f, 120f)
      // Keep the world coordinate under the pinch centroid anchored while panning
      val worldUnderCentroidX = state.camera.centerTileX + centroidFromCenterX / oldSize
      val worldUnderCentroidY = state.camera.centerTileY + centroidFromCenterY / oldSize
      val nextCenterX =
        (worldUnderCentroidX - (centroidFromCenterX + panDxPx) / newSize)
          .coerceIn(2f, state.worldMap.width - 2f)
      val nextCenterY =
        (worldUnderCentroidY - (centroidFromCenterY + panDyPx) / newSize)
          .coerceIn(2f, state.worldMap.height - 2f)
      state.copy(
        camera =
          state.camera.copy(
            centerTileX = nextCenterX,
            centerTileY = nextCenterY,
            tileSizePx = newSize,
          )
      )
    }
  }

  fun jumpCameraToTile(tx: Float, ty: Float) {
    _uiState.update { state ->
      state.copy(
        camera =
          state.camera.copy(
            centerTileX = tx.coerceIn(2f, state.worldMap.width - 2f),
            centerTileY = ty.coerceIn(2f, state.worldMap.height - 2f),
          )
      )
    }
  }

  fun selectSoldiersInWorldRect(minX: Float, minY: Float, maxX: Float, maxY: Float) {
    _uiState.update { state ->
      val hits =
        state.units
          .filter {
            it.state == UnitState.SOLDIER_SCOUT &&
              it.x in minX..maxX &&
              it.y in minY..maxY
          }
          .map { it.id }
          .toSet()
      state.copy(selectedSoldierIds = hits, activeMenu = null)
    }
  }

  fun onMapTapped(tileX: Int, tileY: Int, worldX: Float, worldY: Float) {
    val state = _uiState.value

    // 1. Placement Mode
    val placing = state.placingBuilding
    if (placing != null) {
      val anchorX = tileX - placing.footprint / 2
      val anchorY = tileY - placing.footprint / 2
      if (canPlaceBuildingAt(state.worldMap, state.buildings, placing, anchorX, anchorY)) {
        placeBuilding(placing, anchorX, anchorY)
      } else {
        _uiState.update {
          it.copy(statusBanner = "Cannot build ${placing.displayName} there — needs clear Grass")
        }
      }
      return
    }

    // 2. Tap a specific Soldier to select it
    val hitSoldier =
      state.units
        .filter { it.state == UnitState.SOLDIER_SCOUT }
        .minByOrNull { hypot(it.x - worldX, it.y - worldY) }
        ?.takeIf { hypot(it.x - worldX, it.y - worldY) <= 0.9f }
    if (hitSoldier != null) {
      _uiState.update {
        it.copy(selectedSoldierIds = setOf(hitSoldier.id), activeMenu = null)
      }
      return
    }

    // 3. Tap functional building (Researcher T1 or Barracks) -> open its menu
    val hitBuilding = state.buildings.firstOrNull { it.occupiesTile(tileX, tileY) }
    if (hitBuilding != null) {
      when (hitBuilding.type) {
        BuildingType.RESEARCHER_T1 -> {
          _uiState.update {
            it.copy(activeMenu = ActiveBuildingMenu.TechTree(hitBuilding.id))
          }
          return
        }
        BuildingType.BARRACKS -> {
          _uiState.update {
            it.copy(activeMenu = ActiveBuildingMenu.Barracks(hitBuilding.id))
          }
          return
        }
        else -> Unit
      }
    }

    // 4. If Soldiers are currently selected, click position to move them!
    if (state.selectedSoldierIds.isNotEmpty()) {
      commandSoldiersTo(worldX, worldY)
      return
    }

    // Note: No grid/terrain viewer popup on tap (removed per v1.1 spec).
    if (state.activeMenu != null) {
      _uiState.update { it.copy(activeMenu = null) }
    }
  }

  private fun commandSoldiersTo(destX: Float, destY: Float) {
    _uiState.update { state ->
      val selected = state.units.filter { it.id in state.selectedSoldierIds }
      if (selected.isEmpty()) return@update state
      val safeCenter = findNearestWalkableCoord(state.worldMap, state.buildings, destX, destY)

      val updatedUnits =
        state.units.map { unit ->
          val idx = selected.indexOfFirst { it.id == unit.id }
          if (idx == -1) {
            unit
          } else {
            val offsetAngle = idx * 2.1f
            val offsetRadius = if (selected.size == 1) 0f else 0.55f + (idx / 4) * 0.45f
            val targetRawX = safeCenter.first + cos(offsetAngle) * offsetRadius
            val targetRawY = safeCenter.second + sin(offsetAngle) * offsetRadius
            val safeTarget =
              findNearestWalkableCoord(state.worldMap, state.buildings, targetRawX, targetRawY)

            unitPaths[unit.id] =
              findPath(
                state.worldMap,
                state.buildings,
                unit.x.toInt(),
                unit.y.toInt(),
                safeTarget.first.toInt(),
                safeTarget.second.toInt(),
              )

            unit.copy(
              targetX = safeTarget.first,
              targetY = safeTarget.second,
              phase = UnitPhase.MARCHING_TO_ORDER,
            )
          }
        }

      state.copy(
        units = updatedUnits,
        moveOrderPing = MoveOrderPing(safeCenter.first, safeCenter.second),
      )
    }
  }

  fun researchTech(node: TechNodeId) {
    _uiState.update { state ->
      if (node in state.researchedTechs) return@update state
      if (node.parent != null && node.parent !in state.researchedTechs) {
        return@update state.copy(statusBanner = "Research ${node.parent.title} first")
      }
      if (
        state.resources.solid < node.cost.solid ||
          state.resources.liquid < node.cost.liquid ||
          state.resources.gas < node.cost.gas
      ) {
        return@update state.copy(statusBanner = "Insufficient resources for ${node.title}")
      }

      val nextTechs = state.researchedTechs + node
      val nextResources =
        ResourceAmount(
          solid = state.resources.solid - node.cost.solid,
          liquid = state.resources.liquid - node.cost.liquid,
          gas = state.resources.gas - node.cost.gas,
        )

      val updatedUnits =
        if (node == TechNodeId.SCOUT_GEAR) {
          state.units.map { u ->
            if (u.state == UnitState.SOLDIER_SCOUT) {
              u.copy(hp = u.hp + 25, maxHp = u.maxHp + 25, damage = u.damage + 5)
            } else u
          }
        } else state.units

      val (sRate, lRate, gRate) = computeRates(state.buildings, nextTechs)

      state.copy(
        resources = nextResources,
        researchedTechs = nextTechs,
        units = updatedUnits,
        solidRatePerSec = sRate,
        liquidRatePerSec = lRate,
        gasRatePerSec = gRate,
        statusBanner = "Researched ${node.title}!",
      )
    }
  }

  fun trainSoldier(barracksId: Int, soldierType: SoldierType) {
    _uiState.update { state ->
      val barracks = state.buildings.firstOrNull { it.id == barracksId } ?: return@update state
      val freePop = state.maxPopulation - state.usedPopulation
      if (freePop < soldierType.popMaxCost) {
        return@update state.copy(
          statusBanner = "Need ${soldierType.popMaxCost} free Max Pop (build a House)",
        )
      }
      if (
        state.resources.solid < soldierType.cost.solid ||
          state.resources.liquid < soldierType.cost.liquid ||
          state.resources.gas < soldierType.cost.gas
      ) {
        return@update state.copy(statusBanner = "Insufficient resources to train ${soldierType.displayName}")
      }

      // Deduct resources & decrease Population Max as specified ("Making a unit decreases Population max")
      val nextResources =
        ResourceAmount(
          solid = state.resources.solid - soldierType.cost.solid,
          liquid = state.resources.liquid - soldierType.cost.liquid,
          gas = state.resources.gas - soldierType.cost.gas,
        )

      val nextPopSpent = state.popMaxSpentOnSoldiers + soldierType.popMaxCost
      val nextMaxPop =
        (state.buildings.sumOf { it.type.maxPopBonus } - nextPopSpent).coerceAtLeast(state.usedPopulation)

      // Remove 1 idle civilian unit to reflect reduced population cap
      var removed = false
      val remainingUnits =
        state.units.filter { u ->
          if (!removed && u.state == UnitState.CIVILIAN) {
            removed = true
            false
          } else true
        }

      val order =
        TrainingOrder(
          id = nextEntityId++,
          barracksId = barracks.id,
          soldierType = soldierType,
          remainingSec = soldierType.trainingDurationSec,
          totalSec = soldierType.trainingDurationSec,
        )

      state.copy(
        resources = nextResources,
        popMaxSpentOnSoldiers = nextPopSpent,
        maxPopulation = nextMaxPop,
        units = remainingUnits,
        trainingQueue = state.trainingQueue + order,
        statusBanner = "Training ${soldierType.displayName} (2.5s) · Pop Max $nextMaxPop",
      )
    }
  }

  private fun placeBuilding(type: BuildingType, anchorX: Int, anchorY: Int) {
    _uiState.update { state ->
      if (!isBuildingUnlocked(state, type)) return@update state
      if (!canAffordAndStaff(state, type)) return@update state
      if (!canPlaceBuildingAt(state.worldMap, state.buildings, type, anchorX, anchorY)) {
        return@update state
      }

      val newBuilding =
        BuildingInstance(
          id = nextEntityId++,
          type = type,
          tileX = anchorX,
          tileY = anchorY,
        )

      val newResources =
        ResourceAmount(
          solid = state.resources.solid - type.cost.solid,
          liquid = state.resources.liquid - type.cost.liquid,
          gas = state.resources.gas - type.cost.gas,
        )
      val newBuildings = state.buildings + newBuilding
      val newMaxPop =
        (newBuildings.sumOf { it.type.maxPopBonus } - state.popMaxSpentOnSoldiers).coerceAtLeast(0)
      val newUsedPop = newBuildings.sumOf { it.type.peopleRequired }

      val updatedUnits = state.units.toMutableList()

      // Spawn new Civilians up to available civilian capacity (visual cap 65)
      val currentCivAndWorkers = updatedUnits.count { it.state != UnitState.SOLDIER_SCOUT }
      val desiredCivAndWorkers = newMaxPop.coerceAtMost(65)
      val toAdd = (desiredCivAndWorkers - currentCivAndWorkers).coerceAtLeast(0)
      repeat(toAdd) { idx ->
        val angle = (idx / toAdd.coerceAtLeast(1).toFloat()) * 6.283185f
        val sx = newBuilding.centerX + cos(angle) * 1.4f
        val sy = newBuilding.centerY + sin(angle) * 1.4f
        val safe = findNearestWalkableCoord(state.worldMap, newBuildings, sx, sy)
        updatedUnits.add(
          UnitEntity(
            id = nextEntityId++,
            state = UnitState.CIVILIAN,
            x = safe.first,
            y = safe.second,
            homeBuildingId = newBuilding.id,
            targetX = safe.first,
            targetY = safe.second,
            phase = UnitPhase.IDLE_ROAM,
          )
        )
      }

      // Automatically fill Civilians into required building states!
      if (type.peopleRequired > 0) {
        val targetState =
          when (type) {
            BuildingType.LUMBERWOOD -> UnitState.LUMBER_CUTTER
            BuildingType.PUMPER -> UnitState.PUMPER_PUMP
            BuildingType.MINER -> UnitState.ROCK_MINER
            BuildingType.OXYGENATOR -> UnitState.OXYGEN_TECH
            else -> UnitState.CIVILIAN
          }
        val targetTerrains =
          when (type) {
            BuildingType.LUMBERWOOD -> setOf(TerrainType.FOREST)
            BuildingType.PUMPER -> setOf(TerrainType.WATER)
            BuildingType.MINER -> setOf(TerrainType.ROCK)
            else -> emptySet()
          }
        val nearestNode =
          if (targetTerrains.isNotEmpty()) {
            state.worldMap.findNearestResourceEdge(
              newBuilding.centerX.toInt(),
              newBuilding.centerY.toInt(),
              targetTerrains,
              maxRadius = 36,
            )
          } else null

        var assigned = 0
        if (type == BuildingType.RESEARCHER_T1) {
          // Researcher T1 staffs 5 civilians inside the lab
          val iter = updatedUnits.listIterator()
          while (iter.hasNext() && assigned < type.peopleRequired) {
            val u = iter.next()
            if (u.state == UnitState.CIVILIAN) {
              iter.remove()
              assigned++
            }
          }
        } else {
          for (i in updatedUnits.indices) {
            if (assigned >= type.peopleRequired) break
            if (updatedUnits[i].state == UnitState.CIVILIAN) {
              val u = updatedUnits[i]
              val stand = nearestNode?.first
              val node = nearestNode?.second
              val nodeTerrain = node?.let { state.worldMap.terrainAt(it.first, it.second) }
              val nextTargetX = (stand?.first ?: newBuilding.centerX.toInt()) + 0.5f
              val nextTargetY = (stand?.second ?: newBuilding.centerY.toInt()) + 0.5f
              val converted =
                u.copy(
                  state = targetState,
                  homeBuildingId = newBuilding.id,
                  targetX = nextTargetX,
                  targetY = nextTargetY,
                  nodeTileX = node?.first,
                  nodeTileY = node?.second,
                  nodeTerrain = nodeTerrain,
                  phase = if (stand != null) UnitPhase.MOVING_TO_NODE else UnitPhase.HARVESTING,
                  actionTimer = 0f,
                )
              unitPaths[u.id] =
                findPath(
                  state.worldMap,
                  newBuildings,
                  u.x.toInt(),
                  u.y.toInt(),
                  nextTargetX.toInt(),
                  nextTargetY.toInt(),
                )
              updatedUnits[i] = converted
              assigned++
            }
          }
        }
      }

      val (sRate, lRate, gRate) = computeRates(newBuildings, state.researchedTechs)

      state.copy(
        resources = newResources,
        solidRatePerSec = sRate,
        liquidRatePerSec = lRate,
        gasRatePerSec = gRate,
        usedPopulation = newUsedPop,
        maxPopulation = newMaxPop,
        buildings = newBuildings,
        units = updatedUnits,
        placingBuilding = null,
        inspectedBuilding = null,
        statusBanner = "${type.displayName} built · Pop $newUsedPop/$newMaxPop",
      )
    }
  }

  private fun computeRates(
    buildings: List<BuildingInstance>,
    techs: Set<TechNodeId>,
  ): Triple<Double, Double, Double> {
    val multiplier = if (TechNodeId.REINFORCED_DRILLS in techs) 1.25 else 1.0
    val solid = buildings.sumOf { it.type.solidPerSec } * multiplier
    val liquid = buildings.sumOf { it.type.liquidPerSec } * multiplier
    val gas = buildings.sumOf { it.type.gasPerSec }
    return Triple(solid, liquid, gas)
  }

  fun isBuildingUnlocked(state: GameUiState, type: BuildingType): Boolean {
    val req = type.requiredTech ?: return true
    return req in state.researchedTechs
  }

  fun canAffordAndStaff(state: GameUiState, type: BuildingType): Boolean {
    if (!isBuildingUnlocked(state, type)) return false
    val hasRes =
      state.resources.solid >= type.cost.solid &&
        state.resources.liquid >= type.cost.liquid &&
        state.resources.gas >= type.cost.gas
    val hasPop = state.usedPopulation + type.peopleRequired <= state.maxPopulation
    return hasRes && hasPop
  }

  private fun missingRequirementMessage(state: GameUiState, type: BuildingType): String {
    if (state.usedPopulation + type.peopleRequired > state.maxPopulation) {
      return "Need ${type.peopleRequired} available Pop (build House)"
    }
    if (state.resources.solid < type.cost.solid) return "Need ${type.cost.solid} Solid"
    if (state.resources.liquid < type.cost.liquid) return "Need ${type.cost.liquid} Liquid"
    if (state.resources.gas < type.cost.gas) return "Need ${type.cost.gas} Gas"
    return "Cannot build ${type.displayName}"
  }

  fun canPlaceBuildingAt(
    world: WorldMap,
    buildings: List<BuildingInstance>,
    type: BuildingType,
    anchorX: Int,
    anchorY: Int,
  ): Boolean {
    val fp = type.footprint
    for (dy in 0 until fp) {
      for (dx in 0 until fp) {
        val tx = anchorX + dx
        val ty = anchorY + dy
        if (!world.inBounds(tx, ty)) return false
        if (!world.terrainAt(tx, ty).buildable) return false
        if (buildings.any { it.occupiesTile(tx, ty) }) return false
      }
    }
    return true
  }

  private fun startSimulationLoop() {
    simJob?.cancel()
    simJob =
      viewModelScope.launch {
        val dt = 0.05f
        while (true) {
          delay(50L)
          stepSimulation(dt)
        }
      }
  }

  internal fun stopSimulation() {
    simJob?.cancel()
    simJob = null
  }

  override fun onCleared() {
    super.onCleared()
    stopSimulation()
  }

  private fun stepSimulation(dt: Float) {
    val state = _uiState.value
    if (state.isPaused) return

    // 1. Accumulate resource yields
    solidFraction += state.solidRatePerSec * dt
    liquidFraction += state.liquidRatePerSec * dt
    gasFraction += state.gasRatePerSec * dt

    val solidGain = solidFraction.toInt()
    val liquidGain = liquidFraction.toInt()
    val gasGain = gasFraction.toInt()
    solidFraction -= solidGain
    liquidFraction -= liquidGain
    gasFraction -= gasGain

    val buildingsById = state.buildings.associateBy { it.id }

    // 2. Step Barracks Training Queue
    val nextQueue = mutableListOf<TrainingOrder>()
    val newlyTrainedSoldiers = mutableListOf<UnitEntity>()
    val completedByBarracks = state.trainingQueue.groupBy { it.barracksId }
    for ((_, orders) in completedByBarracks) {
      if (orders.isEmpty()) continue
      val active = orders.first()
      val nextRem = active.remainingSec - dt
      if (nextRem <= 0f) {
        val barracks = buildingsById[active.barracksId] ?: state.buildings.first()
        val spawn =
          findNearestWalkableCoord(
            state.worldMap,
            state.buildings,
            barracks.centerX + (Random.nextFloat() - 0.5f) * 1.4f,
            barracks.centerY + barracks.type.footprint / 2f + 0.8f,
          )
        val hasGear = TechNodeId.SCOUT_GEAR in state.researchedTechs
        val hpVal = active.soldierType.hp + if (hasGear) 25 else 0
        val dmgVal = active.soldierType.damage + if (hasGear) 5 else 0
        newlyTrainedSoldiers.add(
          UnitEntity(
            id = nextEntityId++,
            state = UnitState.SOLDIER_SCOUT,
            x = spawn.first,
            y = spawn.second,
            homeBuildingId = barracks.id,
            targetX = spawn.first,
            targetY = spawn.second,
            phase = UnitPhase.IDLE_ROAM,
            hp = hpVal,
            maxHp = hpVal,
            damage = dmgVal,
            speed = active.soldierType.speed,
          )
        )
        nextQueue.addAll(orders.drop(1))
      } else {
        nextQueue.add(active.copy(remainingSec = nextRem))
        nextQueue.addAll(orders.drop(1))
      }
    }

    // 3. Step all units (Civilians, Cutters, Pumpers, Miners, Oxygenators, Soldiers)
    val updatedUnits = ArrayList<UnitEntity>(state.units.size + newlyTrainedSoldiers.size)
    for (unit in state.units) {
      var u = unit
      val home = buildingsById[u.homeBuildingId] ?: state.buildings.firstOrNull()
      when (u.phase) {
        UnitPhase.IDLE_ROAM -> {
          if (u.state == UnitState.SOLDIER_SCOUT) {
            // Soldiers hold position until ordered
          } else {
            val dist = hypot(u.targetX - u.x, u.targetY - u.y)
            if (dist < 0.2f) {
              u = u.copy(actionTimer = u.actionTimer - dt)
              if (u.actionTimer <= 0f && home != null) {
                val angle = Random.nextFloat() * 6.283185f
                val radius = 1.6f + Random.nextFloat() * 2.2f
                val candX = home.centerX + cos(angle) * radius
                val candY = home.centerY + sin(angle) * radius
                val safe = findNearestWalkableCoord(state.worldMap, state.buildings, candX, candY)
                u =
                  u.copy(
                    targetX = safe.first,
                    targetY = safe.second,
                    actionTimer = 1.5f + Random.nextFloat() * 2.5f,
                  )
              }
            } else {
              u = moveUnitTowardTarget(u, dt, 1.4f, state.worldMap, state.buildings)
            }
          }
        }

        UnitPhase.MARCHING_TO_ORDER -> {
          // Soldier speed 1.0 = 2.6 tiles/sec baseline tactical march
          val marchSpeed = (u.speed * 2.6f).coerceAtLeast(1.8f)
          u = followPathOrDirect(u, dt, marchSpeed, state.worldMap, state.buildings)
          if (hypot(u.targetX - u.x, u.targetY - u.y) < 0.22f) {
            u = u.copy(phase = UnitPhase.IDLE_ROAM)
          }
        }

        UnitPhase.MOVING_TO_NODE -> {
          u = followPathOrDirect(u, dt, 2.3f, state.worldMap, state.buildings)
          if (hypot(u.targetX - u.x, u.targetY - u.y) < 0.22f) {
            u = u.copy(phase = UnitPhase.HARVESTING, actionTimer = 1.5f)
          }
        }

        UnitPhase.HARVESTING -> {
          val nextTimer = u.actionTimer - dt
          if (nextTimer <= 0f) {
            if (u.state == UnitState.OXYGEN_TECH && home != null) {
              val angle = Random.nextFloat() * 6.283185f
              val candX = home.centerX + cos(angle) * 1.45f
              val candY = home.centerY + sin(angle) * 1.45f
              val safe = findNearestWalkableCoord(state.worldMap, state.buildings, candX, candY)
              u = u.copy(targetX = safe.first, targetY = safe.second, actionTimer = 1.8f)
            } else if (home != null) {
              val dropSpot =
                findNearestWalkableCoord(
                  state.worldMap,
                  emptyList(),
                  home.centerX + 0.1f,
                  home.centerY + home.type.footprint / 2f + 0.45f,
                )
              unitPaths[u.id] =
                findPath(
                  state.worldMap,
                  state.buildings,
                  u.x.toInt(),
                  u.y.toInt(),
                  dropSpot.first.toInt(),
                  dropSpot.second.toInt(),
                )
              u =
                u.copy(
                  targetX = dropSpot.first,
                  targetY = dropSpot.second,
                  phase = UnitPhase.RETURNING_HOME,
                  actionTimer = 0f,
                )
            }
          } else {
            val nx = u.nodeTileX
            val ny = u.nodeTileY
            val angle =
              if (nx != null && ny != null) {
                atan2(ny + 0.5f - u.y, nx + 0.5f - u.x)
              } else u.facingAngle
            u = u.copy(actionTimer = nextTimer, facingAngle = angle)
          }
        }

        UnitPhase.RETURNING_HOME -> {
          u = followPathOrDirect(u, dt, 2.2f, state.worldMap, state.buildings)
          if (hypot(u.targetX - u.x, u.targetY - u.y) < 0.35f) {
            val nx = u.nodeTileX
            val ny = u.nodeTileY
            if (nx != null && ny != null) {
              val stand = findAdjacentWalkableTile(state.worldMap, state.buildings, nx, ny)
              if (stand != null) {
                unitPaths[u.id] =
                  findPath(
                    state.worldMap,
                    state.buildings,
                    u.x.toInt(),
                    u.y.toInt(),
                    stand.first,
                    stand.second,
                  )
                u =
                  u.copy(
                    targetX = stand.first + 0.5f,
                    targetY = stand.second + 0.5f,
                    phase = UnitPhase.MOVING_TO_NODE,
                  )
              } else {
                u = u.copy(phase = UnitPhase.HARVESTING, actionTimer = 1.5f)
              }
            } else {
              u = u.copy(phase = UnitPhase.HARVESTING, actionTimer = 1.5f)
            }
          }
        }
      }
      updatedUnits.add(u)
    }
    updatedUnits.addAll(newlyTrainedSoldiers)

    val nextPing =
      state.moveOrderPing?.let { ping ->
        val rem = ping.remainingSec - dt
        if (rem > 0f) ping.copy(remainingSec = rem) else null
      }

    _uiState.update { s ->
      s.copy(
        resources =
          ResourceAmount(
            solid = s.resources.solid + solidGain,
            liquid = s.resources.liquid + liquidGain,
            gas = s.resources.gas + gasGain,
          ),
        soldiersCount = s.soldiersCount + newlyTrainedSoldiers.size,
        units = updatedUnits,
        trainingQueue = nextQueue,
        moveOrderPing = nextPing,
        simTimeSec = s.simTimeSec + dt,
      )
    }
  }

  private fun followPathOrDirect(
    u: UnitEntity,
    dt: Float,
    speed: Float,
    world: WorldMap,
    buildings: List<BuildingInstance>,
  ): UnitEntity {
    val path = unitPaths[u.id]
    if (path != null && path.isNotEmpty()) {
      val wp = path.first()
      val dist = hypot(wp.first - u.x, wp.second - u.y)
      if (dist < 0.22f) {
        path.removeAt(0)
        if (path.isEmpty()) return moveUnitTowardTarget(u, dt, speed, world, buildings)
      }
      val nextWp = path.first()
      return moveUnitTowardPoint(u, nextWp.first, nextWp.second, dt, speed, world, buildings)
    }
    return moveUnitTowardTarget(u, dt, speed, world, buildings)
  }

  private fun moveUnitTowardTarget(
    u: UnitEntity,
    dt: Float,
    speed: Float,
    world: WorldMap,
    buildings: List<BuildingInstance>,
  ): UnitEntity = moveUnitTowardPoint(u, u.targetX, u.targetY, dt, speed, world, buildings)

  private fun moveUnitTowardPoint(
    u: UnitEntity,
    tx: Float,
    ty: Float,
    dt: Float,
    speed: Float,
    world: WorldMap,
    buildings: List<BuildingInstance>,
  ): UnitEntity {
    val dx = tx - u.x
    val dy = ty - u.y
    val dist = hypot(dx, dy)
    if (dist < 0.001f) return u
    val step = (speed * dt).coerceAtMost(dist)
    val nx = u.x + (dx / dist) * step
    val ny = u.y + (dy / dist) * step
    val angle = atan2(dy, dx)

    if (isCoordWalkable(world, buildings, nx, ny)) {
      return u.copy(x = nx, y = ny, facingAngle = angle)
    }
    if (isCoordWalkable(world, buildings, nx, u.y)) {
      return u.copy(x = nx, facingAngle = angle)
    }
    if (isCoordWalkable(world, buildings, u.x, ny)) {
      return u.copy(y = ny, facingAngle = angle)
    }
    return u.copy(targetX = u.x, targetY = u.y, facingAngle = angle)
  }

  private fun isCoordWalkable(
    world: WorldMap,
    buildings: List<BuildingInstance>,
    x: Float,
    y: Float,
  ): Boolean {
    val tx = x.toInt()
    val ty = y.toInt()
    if (!world.inBounds(tx, ty)) return false
    if (!world.terrainAt(tx, ty).walkable) return false
    if (buildings.any { it.occupiesTile(tx, ty) }) return false
    return true
  }

  private fun findNearestWalkableCoord(
    world: WorldMap,
    buildings: List<BuildingInstance>,
    x: Float,
    y: Float,
  ): Pair<Float, Float> {
    if (isCoordWalkable(world, buildings, x, y)) return x to y
    val cx = x.toInt()
    val cy = y.toInt()
    for (r in 1..6) {
      for (dy in -r..r) {
        for (dx in -r..r) {
          val tx = cx + dx
          val ty = cy + dy
          if (isCoordWalkable(world, buildings, tx + 0.5f, ty + 0.5f)) {
            return (tx + 0.5f) to (ty + 0.5f)
          }
        }
      }
    }
    return (world.hqTileX + 1.5f) to (world.hqTileY + 3.5f)
  }

  private fun findAdjacentWalkableTile(
    world: WorldMap,
    buildings: List<BuildingInstance>,
    tx: Int,
    ty: Int,
  ): Pair<Int, Int>? {
    val dirs = arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
    for ((dx, dy) in dirs) {
      val nx = tx + dx
      val ny = ty + dy
      if (isCoordWalkable(world, buildings, nx + 0.5f, ny + 0.5f)) {
        return nx to ny
      }
    }
    return null
  }

  private fun findPath(
    world: WorldMap,
    buildings: List<BuildingInstance>,
    startX: Int,
    startY: Int,
    goalX: Int,
    goalY: Int,
  ): MutableList<Pair<Float, Float>> {
    if (startX == goalX && startY == goalY) return mutableListOf()
    val maxVisited = 450
    val queue = ArrayDeque<Pair<Int, Int>>()
    val cameFrom = HashMap<Long, Long>()
    fun key(x: Int, y: Int): Long = (x.toLong() shl 16) or (y.toLong() and 0xFFFFL)

    val startKey = key(startX, startY)
    queue.addLast(startX to startY)
    cameFrom[startKey] = startKey

    var found = false
    val dirs = arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)

    while (queue.isNotEmpty() && cameFrom.size < maxVisited) {
      val (cx, cy) = queue.removeFirst()
      if (cx == goalX && cy == goalY) {
        found = true
        break
      }
      for ((dx, dy) in dirs) {
        val nx = cx + dx
        val ny = cy + dy
        val nKey = key(nx, ny)
        if (cameFrom.containsKey(nKey)) continue
        if (!isCoordWalkable(world, buildings, nx + 0.5f, ny + 0.5f) && !(nx == goalX && ny == goalY)) {
          continue
        }
        cameFrom[nKey] = key(cx, cy)
        queue.addLast(nx to ny)
      }
    }

    if (!found) return mutableListOf()
    val result = mutableListOf<Pair<Float, Float>>()
    var cur = key(goalX, goalY)
    while (cur != startKey) {
      val x = (cur shr 16).toInt()
      val y = (cur and 0xFFFFL).toInt()
      result.add(0, (x + 0.5f) to (y + 0.5f))
      cur = cameFrom[cur] ?: break
    }
    return result
  }
}
