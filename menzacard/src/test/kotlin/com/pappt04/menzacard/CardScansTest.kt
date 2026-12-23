package com.pappt04.menzacard

import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import st.misa.menzomat.card.data.profile.studentcenter.currentCard
import st.misa.menzomat.card.domain.model.CardReadError
import st.misa.menzomat.card.domain.model.MealBalance
import st.misa.menzomat.card.domain.nfc.NfcTag
import st.misa.menzomat.card.domain.nfc.TagLostException
import st.misa.menzomat.card.domain.nfc.UnsupportedTagException
import st.misa.menzomat.core.domain.desfire.Aid
import st.misa.menzomat.fake.FakeDesfireCard
import st.misa.menzomat.fake.FakeTag
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class CardScansTest {
    /** The October 2026 fixture (1 breakfast left, 48 RSD) behind a scripted card, so the whole path from APDU to result runs. */
    private val studentCard = FakeDesfireCard(
        mapOf(
            Aid(0x00000D) to currentCard.mapValues { (id, hex) ->
                if (id == 3) FakeDesfireCard.FakeFile.Value(991, readable = true)
                else FakeDesfireCard.FakeFile.Data(type = if (id == 0) 0 else 1, bytes = hex!!.hexToByteArray())
            },
        ),
    )

    private fun scan(tag: NfcTag, today: LocalDate = LocalDate(2026, 10, 13)): CardScan {
        lateinit var result: CardScan
        runTest {
            val events = cardScans(flowOf(tag), StandardTestDispatcher(testScheduler)) { today }.toList()
            assertEquals(CardScan.Reading, events.first())
            result = events.last()
        }
        return result
    }

    @Test
    fun `reads a student card end to end`() {
        val read = assertIs<CardScan.Read>(scan(FakeTag.withCard(studentCard)))
        assertEquals(MealBalance(1, 0, 0), read.usableMeals)
        assertEquals(48, read.card.cashBalanceRsd)
        assertEquals("ANA", read.card.holder?.firstName)
    }

    @Test
    fun `meals carry over one month in Novi Sad and then expire`() {
        val tag = FakeTag.withCard(studentCard)
        assertEquals(MealBalance(1, 0, 0), assertIs<CardScan.Read>(scan(tag, LocalDate(2026, 11, 30))).usableMeals)
        assertEquals(MealBalance.NONE, assertIs<CardScan.Read>(scan(tag, LocalDate(2026, 12, 1))).usableMeals)
    }

    @Test
    fun `another DESFire card is not a student card`() {
        val busPass = FakeDesfireCard(mapOf(Aid(0x123456) to emptyMap()))
        assertEquals(CardScan.Failed(CardReadError.NotStudentCard), scan(FakeTag.withCard(busPass)))
    }

    @Test
    fun `failures become errors, not crashes`() {
        assertEquals(CardScan.Failed(CardReadError.TagLost), scan(FakeTag.failing(TagLostException())))
        assertEquals(CardScan.Failed(CardReadError.NotDesfire), scan(FakeTag.failing(UnsupportedTagException())))
        assertEquals(CardScan.Failed(CardReadError.Communication("x")), scan(FakeTag.failing(IOException("x"))))
    }
}
