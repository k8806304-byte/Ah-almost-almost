package com.example

import com.example.game.ActiveBuildingMenu
import com.example.game.GameViewModel
import com.example.game.model.BuildingType
import com.example.game.model.SoldierType
import com.example.game.model.TechNodeId
import com.example.game.model.TerrainType
import com.example.game.model.UnitPhase
import com.example.game.model.UnitState
import com.example.game.world.WorldGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HellholeSimulationTest {

  private lateinit var scheduler: TestCoroutineScheduler

  @Before
  fun setUp() {
    scheduler = TestCoroutineScheduler()
    Dispatchers.setMain(StandardTestDispatcher(scheduler))
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun worldGeneratorCreates512ChunksWithAllFourTerrains() {
    val world = WorldGenerator.generate(seed = 42L)
    assertEquals(512, world.totalChunks)

    val found = mutableSetOf<TerrainType>()
    for (y in 0 until world.height) {
      for (x in 0 until world.width) {
        found.add(world.terrainAt(x, y))
      }
    }
    assertTrue(found.contains(TerrainType.GRASS))
    assertTrue(found.contains(TerrainType.FOREST))
    assertTrue(found.contains(TerrainType.ROCK))
    assertTrue(found.contains(TerrainType.WATER))
  }

  @Test
  fun minerTechTreeBarracksAndScoutTrainingWorkEndToEnd() {
    val vm = GameViewModel()
    try {
      val initial = vm.uiState.value
      val hq = initial.buildings.first()

      // Click-to-position preview + Cancel should not place or spend resources
      vm.enterPlacementMode(BuildingType.HOUSE)
      vm.onMapTapped(hq.tileX - 2, hq.tileY, (hq.tileX - 2).toFloat(), hq.tileY.toFloat())
      assertEquals(1, vm.uiState.value.buildings.size)
      assertEquals(50, vm.uiState.value.resources.solid)
      assertEquals((hq.tileX - 3) to (hq.tileY - 1), vm.uiState.value.placementTile)
      vm.cancelPlacementMode()
      assertNull(vm.uiState.value.placingBuilding)
      assertNull(vm.uiState.value.placementTile)
      assertEquals(1, vm.uiState.value.buildings.size)

      // Build 2 Houses (+10 Max Pop -> 0/15, costs 10 Solid -> 40 Solid) using Accept
      vm.enterPlacementMode(BuildingType.HOUSE)
      vm.onMapTapped(hq.tileX - 2, hq.tileY, (hq.tileX - 2).toFloat(), hq.tileY.toFloat())
      vm.confirmPlacement()
      vm.enterPlacementMode(BuildingType.HOUSE)
      vm.onMapTapped(hq.tileX - 2, hq.tileY + 2, (hq.tileX - 2).toFloat(), (hq.tileY + 2).toFloat())
      vm.confirmPlacement()
      assertEquals(15, vm.uiState.value.maxPopulation)

      // Build Miner (3 Civilian, 10 Solid, 5 Liquid, +10 Solid/s)
      vm.enterPlacementMode(BuildingType.MINER)
      vm.onMapTapped(hq.tileX + 5, hq.tileY, (hq.tileX + 5).toFloat(), hq.tileY.toFloat())
      vm.confirmPlacement()
      val afterMiner = vm.uiState.value
      assertEquals(3, afterMiner.usedPopulation)
      assertEquals(10.0, afterMiner.solidRatePerSec, 0.01)
      assertEquals(3, afterMiner.units.count { it.state == UnitState.ROCK_MINER })

      // Oxygenator & Barracks require research initially
      assertFalse(vm.isBuildingUnlocked(afterMiner, BuildingType.OXYGENATOR))
      assertFalse(vm.isBuildingUnlocked(afterMiner, BuildingType.BARRACKS))

      // Build Researcher T1 (5 Civilian, 15 Solid)
      vm.enterPlacementMode(BuildingType.RESEARCHER_T1)
      vm.onMapTapped(hq.tileX, hq.tileY + 5, hq.tileX.toFloat(), (hq.tileY + 5).toFloat())
      vm.confirmPlacement()
      assertEquals(8, vm.uiState.value.usedPopulation)

      // Tap Researcher T1 to open Tech Tree menu
      vm.onMapTapped(hq.tileX, hq.tileY + 5, hq.tileX + 0.5f, hq.tileY + 5.5f)
      assertTrue(vm.uiState.value.activeMenu is ActiveBuildingMenu.TechTree)

      // Accumulate resources via simulation ticks (advance 5.1s -> +50 Solid)
      scheduler.advanceTimeBy(5100)
      scheduler.runCurrent()
      vm.researchTech(TechNodeId.ROOT_FOUNDATIONS)
      vm.researchTech(TechNodeId.BARRACKS_DOCTRINE)
      vm.researchTech(TechNodeId.ATMOSPHERIC_OXYGENATION)
      assertTrue(vm.isBuildingUnlocked(vm.uiState.value, BuildingType.BARRACKS))
      assertTrue(vm.isBuildingUnlocked(vm.uiState.value, BuildingType.OXYGENATOR))

      // Build House + Pumper (+5 Liquid/s)
      vm.enterPlacementMode(BuildingType.HOUSE)
      vm.onMapTapped(hq.tileX - 4, hq.tileY, (hq.tileX - 4).toFloat(), hq.tileY.toFloat())
      vm.confirmPlacement()
      vm.enterPlacementMode(BuildingType.PUMPER)
      vm.onMapTapped(hq.tileX - 4, hq.tileY + 3, (hq.tileX - 4).toFloat(), (hq.tileY + 3).toFloat())
      vm.confirmPlacement()
      scheduler.advanceTimeBy(2000)
      scheduler.runCurrent()

      // Build Oxygenator (+10 Gas/s)
      vm.enterPlacementMode(BuildingType.OXYGENATOR)
      vm.onMapTapped(hq.tileX + 5, hq.tileY + 3, (hq.tileX + 5).toFloat(), (hq.tileY + 3).toFloat())
      vm.confirmPlacement()
      assertEquals(10.0, vm.uiState.value.gasRatePerSec, 0.01)

      // Advance 10 seconds so workers arrive at their job stations and settle cleanly
      scheduler.advanceTimeBy(10000)
      scheduler.runCurrent()

      val stationedMiners = vm.uiState.value.units.filter { it.state == UnitState.ROCK_MINER }
      assertTrue(stationedMiners.all { it.phase == UnitPhase.HARVESTING })
      val snapshotCoords = stationedMiners.map { it.x to it.y }

      // Advance another 3 seconds and verify job units remain stationary (no back-and-forth loops)
      scheduler.advanceTimeBy(3000)
      scheduler.runCurrent()
      val minersAfterWait = vm.uiState.value.units.filter { it.state == UnitState.ROCK_MINER }
      assertTrue(minersAfterWait.all { it.phase == UnitPhase.HARVESTING })
      assertEquals(snapshotCoords, minersAfterWait.map { it.x to it.y })

      // Build Barracks (25 Solid, 10 Liquid, 5 Gas)
      vm.enterPlacementMode(BuildingType.BARRACKS)
      vm.onMapTapped(hq.tileX + 3, hq.tileY - 3, (hq.tileX + 3).toFloat(), (hq.tileY - 3).toFloat())
      vm.confirmPlacement()
      val barracks = vm.uiState.value.buildings.first { it.type == BuildingType.BARRACKS }

      // Tap Barracks -> opens Barracks Menu
      vm.onMapTapped(barracks.tileX, barracks.tileY, barracks.centerX, barracks.centerY)
      assertTrue(vm.uiState.value.activeMenu is ActiveBuildingMenu.Barracks)

      // Build one more House (+5 Pop Max -> 20/25) so Scout can consume 1 Pop Max
      vm.enterPlacementMode(BuildingType.HOUSE)
      vm.onMapTapped(hq.tileX - 4, hq.tileY - 3, (hq.tileX - 4).toFloat(), (hq.tileY - 3).toFloat())
      vm.confirmPlacement()

      // Train Scout -> decreases Max Pop by 1 and after 2.5s increments Soldiers count
      val popBefore = vm.uiState.value.maxPopulation
      vm.trainSoldier(barracks.id, SoldierType.SCOUT)
      assertEquals(popBefore - 1, vm.uiState.value.maxPopulation)

      scheduler.advanceTimeBy(2700)
      scheduler.runCurrent()
      assertEquals(1, vm.uiState.value.soldiersCount)
      val scout = vm.uiState.value.units.first { it.state == UnitState.SOLDIER_SCOUT }
      assertEquals(75, scout.hp)
      assertEquals(25, scout.damage)
      assertEquals(1.0f, scout.speed, 0.01f)

      // Verify pinchZoomAndPan updates tileSizePx smoothly
      val beforeZoom = vm.uiState.value.camera.tileSizePx
      vm.pinchZoomAndPan(1.25f, 0f, 0f, 0f, 0f)
      assertTrue(vm.uiState.value.camera.tileSizePx > beforeZoom)
    } finally {
      vm.stopSimulation()
    }
  }
}
