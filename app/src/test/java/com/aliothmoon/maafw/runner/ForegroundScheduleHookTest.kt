package com.aliothmoon.maafw.runner

import com.aliothmoon.maafw.MaaDispatchers
import com.aliothmoon.maafw.domain.ControllerDefinition
import com.aliothmoon.maafw.domain.ResourceDefinition
import com.aliothmoon.maafw.domain.RunConfigurationId
import com.aliothmoon.maafw.domain.RunMode
import com.aliothmoon.maafw.privileged.FakePrivilegedService
import com.aliothmoon.maafw.privileged.FakePrivilegedServicePort
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.*
import org.junit.Test
import org.junit.Before
import org.junit.After

class ForegroundScheduleHookTest {
    @Before fun setUp() {
        mockkObject(MaaDispatchers)
        every { MaaDispatchers.IO } returns Dispatchers.Unconfined
    }
    @After fun tearDown() { unmockkObject(MaaDispatchers) }
    private val game = "com.fzlbd.xzalg"
    private fun context(target: String? = game, mode: RunMode = RunMode.FOREGROUND,
                        trigger: RunTrigger = RunTrigger.Schedule("daily")) = RunContext(
        trigger, mode, RunPlan("demo", "1",
            ControllerDefinition(raw = buildJsonObject { target?.let { put("foreground_start_app", it) } }),
            ResourceDefinition("base", emptyList()), RunConfigurationId("daily"), emptyList()),
        journal = DiscardingRunJournal,
    )

    @Test fun `declared foreground schedule passes the precheck`() = runTest {
        assertEquals(Verdict.Pass, ForegroundModePrecheck.evaluate(context()))
        assertTrue(ForegroundModePrecheck.evaluate(context(null)) is Verdict.Block)
        assertTrue(ForegroundModePrecheck.evaluate(context("not a package")) is Verdict.Block)
    }

    @Test fun `opens declared game then confirms primary screen`() = runTest {
        val calls = mutableListOf<String>()
        val service = object : FakePrivilegedService() {
            override fun launchForegroundApp(packageName: String): Boolean {
                calls += "launch:$packageName"
                return true
            }
            override fun getVisiblePackages(displayId: Int): List<String> {
                calls += "visible:$displayId"
                return listOf(game)
            }
        }
        assertTrue(ForegroundScheduleHook(FakePrivilegedServicePort(service)).engage(context()) is EngageResult.Skipped)
        assertEquals(listOf("launch:$game", "visible:0"), calls)
    }

    @Test fun `retries a missed launch once`() = runTest {
        var attempts = 0
        val service = object : FakePrivilegedService() {
            override fun launchForegroundApp(packageName: String): Boolean = ++attempts == 2
            override fun getVisiblePackages(displayId: Int) = listOf(game)
        }
        assertTrue(ForegroundScheduleHook(FakePrivilegedServicePort(service)).engage(context()) is EngageResult.Skipped)
        assertEquals(2, attempts)
    }

    @Test fun `successful command without visible game fails after bounded retries`() = runTest {
        var attempts = 0
        val service = object : FakePrivilegedService() {
            override fun launchForegroundApp(packageName: String): Boolean { attempts++; return true }
            override fun getVisiblePackages(displayId: Int) = listOf("com.android.launcher")
        }
        assertTrue(ForegroundScheduleHook(FakePrivilegedServicePort(service)).engage(context()) is EngageResult.Failed)
        assertEquals(2, attempts)
    }

    @Test fun `manual and background starts do not launch a foreground game`() = runTest {
        var attempts = 0
        val service = object : FakePrivilegedService() {
            override fun launchForegroundApp(packageName: String): Boolean { attempts++; return true }
        }
        val hook = ForegroundScheduleHook(FakePrivilegedServicePort(service))
        assertTrue(hook.engage(context(trigger = RunTrigger.Manual)) is EngageResult.Skipped)
        assertTrue(hook.engage(context(mode = RunMode.BACKGROUND)) is EngageResult.Skipped)
        assertEquals(0, attempts)
    }

    @Test fun `scheduled overlay is released even if a later launch fails`() = runTest {
        var suppressed = false
        val hook = OverlayClearHook(
            hideForSchedule = { suppressed = true; Release { suppressed = false } },
            awaitCleared = { fail("scheduled runs hide all overlays") },
        )
        val outcome = hook.engage(context()) as EngageResult.Skipped
        assertTrue(suppressed)
        outcome.release!!.invoke(RunEndReason.NotRun(NotRunCause.HookFailed))
        assertFalse(suppressed)
    }
}
