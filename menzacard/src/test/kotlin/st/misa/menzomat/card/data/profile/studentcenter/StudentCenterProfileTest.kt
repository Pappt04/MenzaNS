package st.misa.menzomat.card.data.profile.studentcenter

import st.misa.menzomat.card.domain.model.DecodeWarning
import st.misa.menzomat.card.domain.model.ExtraValue
import st.misa.menzomat.card.domain.model.Faculty
import st.misa.menzomat.card.domain.model.MealBalance
import st.misa.menzomat.card.domain.model.ProfileSelection
import st.misa.menzomat.card.domain.model.StudyLevel
import st.misa.menzomat.card.domain.model.Validity
import st.misa.menzomat.card.domain.model.WarningReason
import st.misa.menzomat.card.domain.profile.ProfileRegistry
import st.misa.menzomat.card.domain.profile.ProfileResolver
import st.misa.menzomat.card.domain.profile.Resolution
import st.misa.menzomat.core.domain.desfire.Aid
import st.misa.menzomat.core.domain.desfire.AppDump
import st.misa.menzomat.core.domain.desfire.CardDump
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StudentCenterProfileTest {
    private val profile = StudentCenterProfile(StudentCenters.NoviSad)
    private val belgrade = StudentCenterProfile(StudentCenters.Belgrade)

    private fun decode(files: Map<Int, String?> = currentCard, readOn: LocalDate = LocalDate(2026, 10, 13)) =
        profile.decode(cardDump(files, readOn))

    @Test
    fun `decodes a complete current card`() {
        val card = decode()

        assertEquals("ANA", card.holder?.firstName)
        assertEquals("ANIC", card.holder?.lastName)
        assertEquals("212503034", card.cardNumber)

        assertEquals("Novi Sad", card.institution?.name)
        assertEquals(4, card.institution?.studyYear, "renewed card: one more than the 3 written in file 0x07")
        assertEquals("209/22", card.institution?.studentId)

        assertEquals(LocalDate(2024, 10, 22), card.validity?.issuedOn)
        assertEquals(LocalDate(2026, 10, 31), card.validity?.validUntil, "renewed until the card itself expires")

        assertEquals(YearMonth(2026, 10), card.balanceMonth)
        assertEquals(MealBalance(1, 0, 0), card.meals)
        assertEquals(MealBalance(30, 31, 29), card.mealsLeftToBuy)
        assertEquals(MealBalance(0, 0, 0), card.nextMonthMeals)
        assertEquals(48, card.cashBalanceRsd)

        assertEquals(LocalDate(2026, 10, 1), card.lastTransaction?.date)
        assertEquals(MealBalance(0, 0, 2), card.lastTransaction?.mealsEaten)

        assertEquals(ExtraValue.Date(LocalDate(2025, 12, 22)), card.extras.single { it.key == "medical-check" }.value)
        assertEquals(ExtraValue.Text("991"), card.extras.single { it.key == "transaction-counter" }.value)
        assertEquals(emptyList(), card.warnings)
    }

    @Test
    fun `months written one based are read as is`() {
        val card = decode(
            currentCard.with(
                2 to "1a09010000 1c1510 000000".replace(" ", ""),
                4 to "1d091a000100",
            ),
        )
        assertEquals(LocalDate(2026, 9, 29), card.lastTransaction?.date)
        assertEquals(MealBalance(0, 1, 0), card.lastTransaction?.mealsEaten)
    }

    @Test
    fun `months written zero based by older terminals are corrected`() {
        // 12 Jan 2026: balance month 01, transaction month stored as 00.
        val card = decode(
            currentCard.with(2 to "1a01000000 1f1b1f 000000".replace(" ", ""), 4 to "09001a000100"),
            readOn = LocalDate(2026, 1, 12),
        )
        assertEquals(LocalDate(2026, 1, 9), card.lastTransaction?.date)
    }

    @Test
    fun `december first written zero based stays in december`() {
        val card = decode(
            currentCard.with(2 to "190c000000 1e1f1f 000000".replace(" ", ""), 4 to "010b19010000"),
            readOn = LocalDate(2025, 12, 1),
        )
        assertEquals(LocalDate(2025, 12, 1), card.lastTransaction?.date)
        assertEquals(MealBalance(1, 0, 0), card.lastTransaction?.mealsEaten)
    }

    @Test
    fun `an ambiguous date that would lie in the future is read the other way`() {
        // Balance month 10, transaction month 09: zero based would be 30 Oct, after the read date.
        val card = decode(currentCard.with(4 to "1e091a000100"))
        assertEquals(LocalDate(2026, 9, 30), card.lastTransaction?.date)
    }

    @Test
    fun `a card that was not renewed shows the year written on it`() {
        val card = decode(currentCard.with(6 to padded("160a18 160a18 00 010100", 24)))
        assertEquals(3, card.institution?.studyYear)
    }

    @Test
    fun `a first year master student is stored as year 10`() {
        val card = decode(currentCard.with(6 to padded("160a18 160a18 00 010100", 24), 7 to padded("040a06 3230392f3232", 22)))
        assertEquals(1, card.institution?.studyYear)
        assertEquals(StudyLevel.Master, card.institution?.studyLevel)
    }

    @Test
    fun `a renewed first year master card is in the second year of master studies`() {
        val card = decode(currentCard.with(7 to padded("040a06 3230392f3232", 22)))
        assertEquals(2, card.institution?.studyYear)
        assertEquals(StudyLevel.Master, card.institution?.studyLevel)
    }

    @Test
    fun `a year below 10 is undergraduate`() {
        assertEquals(StudyLevel.Undergraduate, decode().institution?.studyLevel)
    }

    @Test
    fun `a card whose renewal file cannot be read shows the year written on it`() {
        val card = decode(currentCard.with(6 to null))
        assertEquals(3, card.institution?.studyYear)
    }

    @Test
    fun `a novi sad card not yet renewed is valid until a year before the card expires`() {
        val card = decode(currentCard.with(6 to padded("160a18 160a18 00 010100", 24)))
        assertEquals(LocalDate(2024, 10, 22), card.validity?.issuedOn)
        assertEquals(LocalDate(2025, 10, 31), card.validity?.validUntil, "file 0x01 holds the card's expiry, 2026")
    }

    @Test
    fun `a novi sad card whose renewal file cannot be read is valid until a year before the card expires`() {
        assertEquals(LocalDate(2025, 10, 31), decode(currentCard.with(6 to null)).validity?.validUntil)
    }

    @Test
    fun `a renewal date earlier than the one in the card number file does not shorten the card`() {
        val card = decode(currentCard.with(6 to padded("160a18 160a18 00 1e0919", 24)))
        assertEquals(LocalDate(2025, 10, 31), card.validity?.validUntil, "a year before the expiry in file 0x01 beats 30 September 2025")
    }

    @Test
    fun `a renewed card whose card number file cannot be read is valid until its renewal date`() {
        assertEquals(LocalDate(2026, 10, 31), decode(currentCard.with(1 to null)).validity?.validUntil)
    }

    /** The validity of a Belgrade card with [cardDate] in file 0x01 and [issued] in file 0x06, both `DD MM YY` in hex. */
    private fun belgradeValidity(cardDate: String, issued: String): Validity? {
        val files = currentCard.with(
            1 to "0101${cardDate}01313532373031323334",
            6 to padded("$issued $issued 00 010100", 24),
        )
        return belgrade.decode(cardDump(files)).validity
    }

    @Test
    fun `a belgrade card is renewed until the same day two years after its issue year`() {
        val autumn = belgradeValidity(cardDate = "010a1b", issued = "020b1a")
        assertEquals(LocalDate(2027, 11, 1), autumn?.validUntil)
        assertEquals(LocalDate(2028, 11, 1), autumn?.renewedUntil)
        val spring = belgradeValidity(cardDate = "010a1a", issued = "1b031a")
        assertEquals(LocalDate(2026, 11, 1), spring?.validUntil)
        assertEquals(LocalDate(2028, 11, 1), spring?.renewedUntil)
    }

    @Test
    fun `no renewal is assumed for a belgrade card without an issue date`() {
        val validity = belgradeValidity(cardDate = "010a1b", issued = "000000")
        assertEquals(LocalDate(2027, 11, 1), validity?.validUntil)
        assertNull(validity?.renewedUntil)
    }

    @Test
    fun `no renewal is assumed for a novi sad card which has it written`() {
        assertNull(decode().validity?.renewedUntil)
    }

    @Test
    fun `no renewal is assumed for a belgrade card which has one written`() {
        val files = currentCard.with(
            1 to "0101010a1a01313432363031323334",
            6 to padded("1b031a 1b031a 00 010b1b", 24),
        )
        val validity = belgrade.decode(cardDump(files)).validity
        assertEquals(LocalDate(2027, 11, 1), validity?.validUntil)
        assertNull(validity?.renewedUntil)
    }

    @Test
    fun `an impossible date in the card number file is reported as invalid`() {
        val card = belgrade.decode(cardDump(currentCard.with(1 to "01011f0a1b01313532373031323334")))
        assertEquals(listOf(DecodeWarning("0x01", WarningReason.Invalid("31.10.27"))), card.warnings)
        assertEquals("152701234", card.cardNumber)
    }

    @Test
    fun `an unset date in the card number file is left out without a warning`() {
        for (unset in listOf("000000", "010000", "010100")) {
            val card = decode(currentCard.with(1 to "0201${unset}02323132353033303334", 6 to null))
            assertNull(card.validity?.validUntil, unset)
            assertTrue(card.warnings.none { it.field == "0x01" }, unset)
        }
    }

    @Test
    fun `a card that was never used has no last transaction and no balance month`() {
        for (unset in listOf("000000", "010000", "010100")) {
            val card = decode(currentCard.with(2 to "0001" + "00".repeat(9), 4 to unset + "000000"))
            assertNull(card.lastTransaction, unset)
            assertNull(card.balanceMonth, unset)
            assertTrue(card.isBalanceMonthUnset, unset)
            assertEquals(MealBalance.NONE, card.meals)
            assertTrue(card.warnings.isEmpty(), unset)
        }
    }

    @Test
    fun `meals left to buy are only known once the card has a balance month`() {
        assertNull(decode(currentCard.with(2 to "0001" + "00".repeat(9))).mealsLeftToBuy)
        val unusedInBelgrade = currentCard.with(2 to "1a0c000000151515000000", 4 to "010100000000").withCity(0x01)
        assertEquals(MealBalance(21, 21, 21), belgrade.decode(cardDump(unusedInBelgrade)).mealsLeftToBuy)
        assertEquals(MealBalance.NONE, decode(currentCard.with(2 to "1a0c" + "00".repeat(9))).mealsLeftToBuy, "everything bought")
    }

    @Test
    fun `an unreadable transaction counter is left out without a warning`() {
        val card = decode(cardWithUnreadableCounter)
        assertTrue(card.extras.none { it.key == "transaction-counter" })
        assertEquals(emptyList(), card.warnings)
    }

    @Test
    fun `names in windows 1250 are recovered`() {
        val first = "8a" // Š in windows-1250, invalid as utf-8
        val file = padded("01$first 02" + "4141", 256)
        val card = decode(currentCard.with(0 to file))
        assertEquals("Š", card.holder?.firstName)
        assertEquals("AA", card.holder?.lastName)
    }

    @Test
    fun `the known faculties are named by key`() {
        fun facultyOf(id: String) = decode(currentCard.with(7 to padded("${id} 03 06 323039 2f3232", 22))).institution?.faculty
        assertEquals(Faculty(1, "ns-ftn"), facultyOf("01"))
        assertEquals(Faculty(2, "ns-ff"), facultyOf("02"))
        assertEquals(Faculty(3, "ns-mf"), facultyOf("03"))
        assertEquals(Faculty(4, "ns-pmf"), facultyOf("04"))
        assertEquals(Faculty(5, "ns-pf"), facultyOf("05"))
        assertEquals(Faculty(6, "ns-polj"), facultyOf("06"))
        assertEquals(Faculty(8, "ns-tf"), facultyOf("08"))
        assertEquals(Faculty(9, "ns-auns"), facultyOf("09"))
        assertEquals(Faculty(15, "ns-ef"), facultyOf("0F"))
        assertEquals(Faculty(21, "ns-vts"), facultyOf("15"))
        assertEquals(Faculty(24, "ns-fsfv"), facultyOf("18"))
    }

    @Test
    fun `an unknown faculty keeps its id and has no key`() {
        val card = decode(currentCard.with(7 to padded("0A 03 06 323039 2f3232", 22)))
        assertEquals(Faculty(id = 10, key = null), card.institution?.faculty)
    }

    @Test
    fun `faculty and index of a three letter index`() {
        val card = decode(currentCard.with(7 to padded("010308 53562031392f3233", 22)))
        assertEquals("SV 19/23", card.institution?.studentId)
        assertEquals(Faculty(id = 1, key = "ns-ftn"), card.institution?.faculty)
    }

    @Test
    fun `a truncated file degrades to a warning and leaves the rest intact`() {
        val card = decode(currentCard.with(2 to "1a0a01"))
        assertNull(card.meals)
        assertNull(card.mealsLeftToBuy)
        assertTrue(card.warnings.any { it.field == "0x02" && it.reason == WarningReason.Truncated })
        assertEquals("ANA", card.holder?.firstName)
        assertEquals(48, card.cashBalanceRsd)
    }

    @Test
    fun `a missing file is a warning not a crash`() {
        val card = profile.decode(cardDump(currentCard - 8))
        assertNull(card.cashBalanceRsd)
        assertTrue(card.warnings.any { it.field == "0x08" && it.reason == WarningReason.Missing })
    }

    @Test
    fun `a file the card refused to read carries the reason the card gave`() {
        val card = decode(currentCard.with(8 to null))
        assertEquals(
            listOf(DecodeWarning("0x08", WarningReason.Unreadable("Permission denied (0x9D)"))),
            card.warnings,
        )
    }

    @Test
    fun `an impossible balance month is reported as invalid`() {
        val card = decode(currentCard.with(2 to padded("1a 0d 01 01 02 1e 17 16 00 00 00", 11)))
        assertTrue(card.warnings.any { it.field == "0x02" && it.reason == WarningReason.Invalid("13/26") })
        assertFalse(card.isBalanceMonthUnset)
    }

    @Test
    fun `a card without the application decodes to an empty card`() {
        val card = profile.decode(CardDump("00", 0, emptyList()))
        assertNull(card.holder)
        assertNull(card.meals)
    }

    @Test
    fun `scores a complete card at 100`() {
        assertEquals(100, profile.score(cardDump(currentCard)))
    }

    @Test
    fun `scores zero without the application`() {
        assertEquals(0, profile.score(CardDump("00", 0, listOf(AppDump(Aid(0x123456))))))
    }

    @Test
    fun `scores a card that has the application but a different layout lower`() {
        val score = profile.score(cardDump(mapOf(0 to padded("00", 64), 1 to padded("00", 4))))
        assertTrue(score in 1..99, "score was $score")
    }

    @Test
    fun `accepts the application id in either byte order`() {
        assertEquals(100, profile.score(cardDump(currentCard, aid = Aid(0x0D0000))))
        assertNotNull(profile.decode(cardDump(currentCard, aid = Aid(0x0D0000))).holder)
    }

    @Test
    fun `a novi sad card scores in full only as novi sad`() {
        assertEquals(100, profile.score(cardDump(currentCard)))
        assertEquals(50, belgrade.score(cardDump(currentCard)))
    }

    @Test
    fun `a belgrade card scores in full only as belgrade`() {
        val dump = cardDump(currentCard.withCity(0x01))
        assertEquals(100, belgrade.score(dump))
        assertEquals(50, profile.score(dump))
    }

    @Test
    fun `a city no center knows scores every center lower`() {
        val dump = cardDump(currentCard.withCity(0x03))
        assertEquals(50, profile.score(dump))
        assertEquals(50, belgrade.score(dump))
    }

    @Test
    fun `an unreadable card number file scores every center lower`() {
        val dump = cardDump(currentCard.with(1 to null))
        assertEquals(profile.score(dump), belgrade.score(dump))
        assertTrue(profile.score(dump) in 1..50, "score was ${profile.score(dump)}")
    }

    @Test
    fun `detection picks the city written on the card`() {
        val resolver = ProfileResolver(ProfileRegistry(StudentCenters.all.map(::StudentCenterProfile)))
        fun detected(files: Map<Int, String?>) =
            assertIs<Resolution.Resolved>(resolver.resolve(cardDump(files), ProfileSelection.Auto)).profile.id
        assertEquals("ns", detected(currentCard))
        assertEquals("bg", detected(currentCard.withCity(0x01)))
    }

    @Test
    fun `forcing the other city is not flagged as a card that does not match`() {
        val resolver = ProfileResolver(ProfileRegistry(StudentCenters.all.map(::StudentCenterProfile)))
        val result = resolver.resolve(cardDump(currentCard.withCity(0x01)), ProfileSelection.Manual("ns"))
        assertFalse(assertIs<Resolution.Resolved>(result).isLowConfidence)
    }

    @Test
    fun `a belgrade card decodes like a novi sad one under its own name`() {
        val card = belgrade.decode(cardDump(currentCard.withCity(0x01)))
        assertEquals("Beograd", card.institution?.name)
        assertEquals("212503034", card.cardNumber)
        assertEquals(LocalDate(2026, 10, 31), card.validity?.validUntil)
        assertEquals(MealBalance(1, 0, 0), card.meals)
        assertEquals(emptyList(), card.warnings)
    }

    @Test
    fun `a card without a medical check up date leaves the row out in every city`() {
        listOf("010100 000101", "000000 000000").forEach { empty ->
            val files = currentCard.with(9 to padded(empty, 128))
            assertTrue(decode(files).extras.none { it.key == "medical-check" }, "Novi Sad, $empty")
            assertTrue(belgrade.decode(cardDump(files.withCity(0x01))).extras.none { it.key == "medical-check" }, "Belgrade, $empty")
        }
    }

    @Test
    fun `a belgrade card that does carry a medical check up date shows it`() {
        val card = belgrade.decode(cardDump(currentCard.withCity(0x01)))
        assertEquals(ExtraValue.Date(LocalDate(2025, 12, 22)), card.extras.single { it.key == "medical-check" }.value)
    }

    @Test
    fun `the same faculty id is a different faculty in each city`() {
        val files = currentCard.with(7 to padded("06 03 06 323039 2f3232", 22))
        assertEquals(Faculty(6, "ns-polj"), profile.decode(cardDump(files)).institution?.faculty)
        assertEquals(Faculty(6, "bg-etf"), belgrade.decode(cardDump(files.withCity(0x01))).institution?.faculty)
    }

    @Test
    fun `the known belgrade faculties are named by key`() {
        fun facultyOf(id: String) =
            belgrade.decode(cardDump(currentCard.withCity(0x01).with(7 to padded("$id 03 06 323039 2f3232", 22)))).institution?.faculty
        assertEquals(Faculty(1, "bg-arh"), facultyOf("01"))
        assertEquals(Faculty(3, "bg-grf"), facultyOf("03"))
        assertEquals(Faculty(5, "bg-ekof"), facultyOf("05"))
        assertEquals(Faculty(6, "bg-etf"), facultyOf("06"))
        assertEquals(Faculty(7, "bg-mas"), facultyOf("07"))
        assertEquals(Faculty(8, "bg-mf"), facultyOf("08"))
        assertEquals(Faculty(9, "bg-polj"), facultyOf("09"))
        assertEquals(Faculty(12, "bg-sf"), facultyOf("0C"))
        assertEquals(Faculty(13, "bg-stom"), facultyOf("0D"))
        assertEquals(Faculty(14, "bg-tmf"), facultyOf("0E"))
        assertEquals(Faculty(16, "bg-fb"), facultyOf("10"))
        assertEquals(Faculty(17, "bg-fon"), facultyOf("11"))
        assertEquals(Faculty(19, "bg-farm"), facultyOf("13"))
        assertEquals(Faculty(23, "bg-sum"), facultyOf("17"))
        assertEquals(Faculty(32, "bg-matf"), facultyOf("20"))
        assertEquals(Faculty(42, "bg-viser"), facultyOf("2A"))
        assertEquals(Faculty(58, "bg-bio"), facultyOf("3A"))
    }

    @Test
    fun `every faculty key starts with the profile id of its center`() {
        StudentCenters.all.forEach { center ->
            center.facultyKeys.values.forEach { key ->
                assertTrue(key.startsWith("${center.profileId}-"), "$key in ${center.profileId}")
            }
        }
    }

    @Test
    fun `a faculty another city knows has no key here`() {
        val files = currentCard.withCity(0x01).with(7 to padded("02 03 06 323039 2f3232", 22))
        assertEquals(Faculty(id = 2, key = null), belgrade.decode(cardDump(files)).institution?.faculty)
    }

    @Test
    fun `two different city bytes are a warning and the card still decodes`() {
        val card = profile.decode(cardDump(currentCard.withCity(0x02, second = 0x01)))
        assertEquals(listOf(DecodeWarning("0x01", WarningReason.Invalid("02 01"))), card.warnings)
        assertEquals("212503034", card.cardNumber)
        assertEquals(LocalDate(2026, 10, 31), card.validity?.validUntil)
    }

    @Test
    fun `the first city byte decides the score`() {
        val dump = cardDump(currentCard.withCity(0x02, second = 0x01))
        assertEquals(100, profile.score(dump))
        assertEquals(50, belgrade.score(dump))
    }
}
