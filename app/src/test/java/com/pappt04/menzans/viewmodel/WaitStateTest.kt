package com.pappt04.menzans.viewmodel

import com.google.gson.Gson
import com.pappt04.menzans.models.WaitTime
import com.pappt04.menzans.viewmodels.WaitState
import com.pappt04.menzans.viewmodels.toWaitState
import org.junit.Assert.assertEquals
import org.junit.Test

class WaitStateTest {
    private fun parse(json: String) = Gson().fromJson(json, WaitTime::class.java).toWaitState()

    @Test
    fun readsTheServersAnswer() = assertEquals(
        WaitState(20, -1, false),
        parse(
            """{"linelength":27,"waittime":20,"density":0.5,"density_source":"forecast","validtime":"2026-12-23T22:57:59.64+01:00",
            "trajectory":-1,"forecast":{"provider":"besttime-demo","updated_on":"2026-08-09T08:51:41.640573Z","stale":true}}""",
        ),
    )

    @Test
    fun readsAnOlderServer() = assertEquals(
        WaitState(3, 0, false),
        parse("""{"linelength":4,"waittime":3,"density":-1,"validtime":"2026-12-23T22:57:59+01:00","trajectory":0}"""),
    )

    @Test
    fun marksTheUsualWait() = assertEquals(
        WaitState(24, 0, false, isUsual = true),
        parse("""{"linelength":0,"waittime":24,"wait_source":"forecast","trajectory":0}"""),
    )

    @Test
    fun failure() {
        assertEquals(WaitState(isLoading = false), null.toWaitState())
    }
}
