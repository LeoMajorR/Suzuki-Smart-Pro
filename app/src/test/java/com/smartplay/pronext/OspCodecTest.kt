package com.smartplay.pronext

import com.smartplay.pronext.data.CarSnapshot
import com.smartplay.pronext.data.DeviceInfoState
import com.smartplay.pronext.data.DiagnosticExporter
import com.smartplay.pronext.data.MarutiCatalog
import com.smartplay.pronext.data.SavedSyncProfile
import com.smartplay.pronext.data.TelemetryJsonParser
import com.smartplay.pronext.data.activeDoorLocations
import com.smartplay.pronext.data.hasSeatbeltAlert
import com.smartplay.pronext.protocol.JsonRpcEngine
import com.smartplay.pronext.protocol.OspCodec
import com.smartplay.pronext.protocol.OspDeframer
import com.smartplay.pronext.protocol.WireLogEntry
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OspCodecTest {

    @Test
    fun encodeAndDeframeRoundTripMatchesHeaderLayout() {
        val json = """{"jsonrpc":"2.0","id":1,"method":"common.requestVolume"}"""
        val frame = OspCodec.encodeFrame(json)

        // Magic header DE CA FF CE
        assertArrayEquals(
            byteArrayOf(0xDE.toByte(), 0xCA.toByte(), 0xFF.toByte(), 0xCE.toByte()),
            frame.copyOfRange(0, 4)
        )

        val unpaddedLen = json.toByteArray().size
        val paddedLen = (unpaddedLen + 3) and 3.inv()
        assertEquals(12 + paddedLen, frame.size)
        assertTrue(OspCodec.verifyFrameChecksum(frame, 0, paddedLen))

        // Feed fragmented byte slices with leading noise to test resync
        val noisy = byteArrayOf(0x01, 0x02, 0xDE.toByte(), 0x00) + frame
        val deframer = OspDeframer()
        val results = mutableListOf<String>()
        for (i in noisy.indices step 5) {
            val end = minOf(i + 5, noisy.size)
            val chunk = noisy.copyOfRange(i, end)
            deframer.feed(chunk).forEach { results += it.json }
        }
        assertEquals(listOf(json), results)
    }

    @Test
    fun wireLogEntrySerializesAndJsonRpcIncludesParamsAndOptionalId() = runBlocking {
        val sentFrames = mutableListOf<ByteArray>()
        val rpc = JsonRpcEngine { frame ->
            sentFrames += frame
            true
        }
        assertTrue(rpc.notify("vehicleinfo.startUpdatingDrivingRange", includeId = true))
        val decoded = OspDeframer().feed(sentFrames.single()).single().json
        assertTrue(decoded.contains(""""id":1"""))
        assertTrue(decoded.contains(""""params":{}"""))

        val entry = WireLogEntry(123456L, "TX", "test", decoded)
        val roundTrip = Json.decodeFromString<WireLogEntry>(Json.encodeToString(entry))
        assertEquals(entry, roundTrip)
    }

    @Test
    fun telemetryParserDecodesNormalizedValueTpmsAndDrivingTime() {
        val avgEffObj = Json.parseToJsonElement(
            """{"value":{"normalizedvalue":184,"decimalplaces":1},"unit":"km/l"}"""
        ).jsonObject
        val rangeObj = Json.parseToJsonElement(
            """{"value":{"normalizedvalue":412,"decimalplaces":0},"unit":"km"}"""
        ).jsonObject
        val tpmsObj = Json.parseToJsonElement(
            """{
                "unit":"kpa",
                "cartype":"hatchback",
                "carcolor":"black",
                "frontleftwheel":{"value":{"normalizedvalue":228,"decimalplaces":0},"low":false},
                "frontrightwheel":{"value":{"normalizedvalue":231,"decimalplaces":0},"low":false},
                "rearleftwheel":{"value":{"normalizedvalue":220,"decimalplaces":0},"low":false},
                "rearrightwheel":{"value":{"normalizedvalue":221,"decimalplaces":0},"low":true}
            }"""
        ).jsonObject
        val timeObj = Json.parseToJsonElement(
            """{"hour":1,"min":24,"sec":9}"""
        ).jsonObject
        val acObj = Json.parseToJsonElement(
            """{"temperature":{"normalizedvalue":235,"decimalplaces":1},"fanvalue":4,"switchstatus":true}"""
        ).jsonObject

        var snap = CarSnapshot()
        snap = TelemetryJsonParser.applyIncomingRpc(snap, "vehicleinfo.onAverageEnergyEfficiency", avgEffObj, 100L)
        snap = TelemetryJsonParser.applyIncomingRpc(snap, "vehicleinfo.onDrivingRange", rangeObj, 101L)
        snap = TelemetryJsonParser.applyIncomingRpc(snap, "vehicleinfo.onTPMSInformation", tpmsObj, 102L)
        snap = TelemetryJsonParser.applyIncomingRpc(snap, "vehicleinfo.onDrivingTime", timeObj, 103L)
        snap = TelemetryJsonParser.applyIncomingRpc(snap, "vehicleinfo.onACPAGEInformation", acObj, 104L)

        assertEquals("18.4", snap.telemetry.avgEfficiency)
        assertEquals("km/l", snap.telemetry.efficiencyUnit)
        assertEquals("412", snap.telemetry.drivingRange)
        assertEquals("228", snap.telemetry.tpms.frontLeft)
        assertEquals("231", snap.telemetry.tpms.frontRight)
        assertEquals("220", snap.telemetry.tpms.rearLeft)
        assertEquals("221", snap.telemetry.tpms.rearRight)
        assertEquals("01:24:09", snap.telemetry.drivingTime)
        assertEquals("23.5", snap.climate.temperature)
        assertEquals(4, snap.climate.fanSpeed)
        assertTrue(snap.climate.acSwitch)
    }

    @Test
    fun telemetryParserHandlesRealYtaBHeadUnitFrames() {
        val volObj = Json.parseToJsonElement(
            """{"volume":0,"config":{"min":0,"max":40,"step":1},"available":true}"""
        ).jsonObject
        val srcObj = Json.parseToJsonElement(
            """{"list":[{"source":"fm","available":true},{"source":"am","available":true},{"source":"drm","available":true},{"source":"avoff","available":true},{"source":"usb","available":false},{"source":"bluetooth","available":false},{"source":"connect","available":true}]}"""
        ).jsonObject
        val statusObj = Json.parseToJsonElement(
            """{"power":{"status":true,"available":true},"display":{"status":true,"available":true}}"""
        ).jsonObject
        val infoObj = Json.parseToJsonElement(
            """{"partno":"55T0","serialno":"0000000","audioserialno":"","softwareversion":"0750","colortheme":"black","audiorange":"separate","soundsystem":"non","acavailable":false,"cartype":"hatch","model":"YTA\/B","seatlayout":"2\/3","premiumsoundavailable":false}"""
        ).jsonObject

        var snap = CarSnapshot()
        snap = TelemetryJsonParser.applyIncomingRpc(snap, "common.onVolume", volObj, 200L)
        snap = TelemetryJsonParser.applyIncomingRpc(snap, "common.onAudioSourceList", srcObj, 201L)
        snap = TelemetryJsonParser.applyIncomingRpc(snap, "common.onDeviceStatus", statusObj, 202L)
        snap = TelemetryJsonParser.applyIncomingRpc(snap, "vehicleinfo.onDeviceInfo", infoObj, 203L)

        assertEquals(0, snap.audio.volume)
        assertEquals(40, snap.audio.maxVolume)
        assertEquals(listOf("fm", "am", "drm", "avoff", "usb", "bluetooth", "connect"), snap.audio.availableSources)
        assertEquals("Power ON • Display ON", snap.deviceStatus)
        assertEquals("YTA/B", snap.deviceInfo.model)
        assertEquals("55T0", snap.deviceInfo.partNo)
        assertEquals("0750", snap.deviceInfo.softwareVersion)
        assertEquals("hatch", snap.deviceInfo.carType)
        assertEquals("black", snap.deviceInfo.colorTheme)
        assertEquals("hatch", snap.telemetry.tpms.carType)
        assertEquals("black", snap.telemetry.tpms.carColor)
    }

    @Test
    fun marutiCatalogCoversSmartPlayProModelsAndPromptsWhenUndetectedOrAmbiguous() {
        assertEquals(9, MarutiCatalog.allModels.size)

        // Unknown / not connected yet -> asks user to pick
        val unknown = MarutiCatalog.resolve(CarSnapshot(), SavedSyncProfile())
        assertTrue(unknown.needsUserSelection)

        // Ambiguous YTA/B hatch -> suggests hatchback match and asks user to confirm
        val ytaSnap = CarSnapshot(deviceInfo = DeviceInfoState(model = "YTA/B", carType = "hatch", colorTheme = "black"))
        val ytaRes = MarutiCatalog.resolve(ytaSnap, SavedSyncProfile())
        assertTrue(ytaRes.needsUserSelection)
        assertTrue(ytaRes.suggestedModels.any { it.id == "baleno" })

        // Unique code YSD sedan -> auto-detects Dzire without prompting
        val dzireSnap = CarSnapshot(deviceInfo = DeviceInfoState(model = "YSD", carType = "sedan"))
        val dzireRes = MarutiCatalog.resolve(dzireSnap, SavedSyncProfile())
        assertEquals("dzire", dzireRes.model?.id)
        assertTrue(dzireRes.autoDetected)
        assertTrue(!dzireRes.needsUserSelection)

        // Explicit user pick -> clears prompt and uses chosen Maruti avatar
        val manual = MarutiCatalog.resolve(ytaSnap, SavedSyncProfile(selectedMarutiModelId = "fronx", hasConfirmedCarAvatar = true))
        assertEquals("fronx", manual.model?.id)
        assertTrue(!manual.needsUserSelection)
        assertTrue(manual.model?.exactRender == true)
        assertTrue(MarutiCatalog.findById("baleno")?.exactRender == true)
        assertTrue(MarutiCatalog.findById("grand_vitara")?.exactRender == true)
        assertTrue(!SavedSyncProfile().hasCompletedTutorial)
        assertEquals("auto", SavedSyncProfile().tpmsDisplayMode)
    }

    @Test
    fun telemetryParserRejectsInvalidTpmsSentinelsAndParsesDashboardList() {
        val bogusTpms = Json.parseToJsonElement(
            """{
                "unit":"kpa",
                "frontleftwheel":{"value":{"normalizedvalue":65535,"decimalplaces":0},"low":false},
                "frontrightwheel":{"value":{"normalizedvalue":0,"decimalplaces":0},"low":false},
                "rearleftwheel":{"value":{"normalizedvalue":-1,"decimalplaces":0},"low":false},
                "rearrightwheel":{"value":{"normalizedvalue":230,"decimalplaces":0},"low":false}
            }"""
        ).jsonObject
        val dashObj = Json.parseToJsonElement(
            """{"list":[{"type":"energyefficiency"},{"type":"ecoscore"}]}"""
        ).jsonObject

        var snap = CarSnapshot()
        snap = TelemetryJsonParser.applyIncomingRpc(snap, "vehicleinfo.onTPMSInformation", bogusTpms, 300L)
        snap = TelemetryJsonParser.applyIncomingRpc(snap, "vehicleinfo.onDashboardList", dashObj, 301L)

        assertEquals("--", snap.telemetry.tpms.frontLeft)
        assertEquals("--", snap.telemetry.tpms.frontRight)
        assertEquals("--", snap.telemetry.tpms.rearLeft)
        assertEquals("230", snap.telemetry.tpms.rearRight)
        assertEquals(listOf("energyefficiency", "ecoscore"), snap.deviceInfo.supportedWidgets)
    }

    @Test
    fun telemetryParserHandlesEnergyFlowHistoryDspSpeedLimitCanAndDoorAlerts() {
        var snap = CarSnapshot()
        snap = TelemetryJsonParser.applyIncomingRpc(
            snap,
            "vehicleinfo.onEnergyFlow",
            Json.parseToJsonElement("""{"enginetowheels":true,"batterytomotor":true,"batterylevel":65,"mode":"EV Assist"}""").jsonObject,
            400L
        )
        snap = TelemetryJsonParser.applyIncomingRpc(
            snap,
            "vehicleinfo.onEnergyEfficiencyHistoryPerTrip",
            Json.parseToJsonElement("""{"unit":"km/L","list":[{"label":"T1","normalizedvalue":215,"decimalplaces":1},{"label":"T2","normalizedvalue":65535,"decimalplaces":0}]}""").jsonObject,
            401L
        )
        snap = TelemetryJsonParser.applyIncomingRpc(
            snap,
            "audiosettings.onCustomEqualizer",
            Json.parseToJsonElement("""{"band":"1k","step":4}""").jsonObject,
            402L
        )
        snap = TelemetryJsonParser.applyIncomingRpc(
            snap,
            "audiosettings.onSurroundSense",
            Json.parseToJsonElement("""{"status":true}""").jsonObject,
            403L
        )
        snap = TelemetryJsonParser.applyIncomingRpc(
            snap,
            "vehicleinfo.onSpeedLimitAlertStatus",
            Json.parseToJsonElement("""{"status":true,"value":85,"type":"Voice"}""").jsonObject,
            404L
        )
        snap = TelemetryJsonParser.applyIncomingRpc(
            snap,
            "vehicleinfo.onCANData",
            Json.parseToJsonElement("""{"canid":"0x3B1","startbyte":2,"startbit":4,"data":"A1B2"}""").jsonObject,
            405L
        )
        snap = TelemetryJsonParser.applyIncomingRpc(
            snap,
            "vehicleinfo.onAlertList",
            Json.parseToJsonElement("""{"list":[{"type":"doorajar","active":true,"detail":"Front Left Door"},{"type":"seatbelt","active":true,"detail":"Driver"}]}""").jsonObject,
            406L
        )

        assertTrue(snap.energyFlow.available)
        assertTrue(snap.energyFlow.engineToWheels)
        assertEquals(65, snap.energyFlow.batteryLevel)
        assertEquals(1, snap.history.efficiencyPerTrip.size)
        assertEquals(21.5, snap.history.efficiencyPerTrip[0].value, 0.01)
        assertEquals(4, snap.proDsp.customEqBands[6]) // 1k band
        assertTrue(snap.proDsp.surroundSense)
        assertTrue(snap.vehicleSettings.speedLimitEnabled)
        assertEquals(85, snap.vehicleSettings.speedLimitValue)
        assertEquals("0x3B1", snap.canSamples[0].canId)
        assertTrue(snap.activeDoorLocations().contains("FL"))
        assertTrue(snap.hasSeatbeltAlert())

        val csv = DiagnosticExporter.buildHistoryCsv(snap)
        assertTrue(csv.contains("Trip Efficiency,\"T1\",21.5,km/L"))
    }
}
