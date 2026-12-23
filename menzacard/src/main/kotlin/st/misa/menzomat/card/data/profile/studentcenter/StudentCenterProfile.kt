package st.misa.menzomat.card.data.profile.studentcenter

import st.misa.menzomat.card.domain.model.ExtraField
import st.misa.menzomat.card.domain.model.ExtraValue
import st.misa.menzomat.card.domain.model.Faculty
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant
import st.misa.menzomat.card.domain.model.Holder
import st.misa.menzomat.card.domain.model.Institution
import st.misa.menzomat.card.domain.model.MealBalance
import st.misa.menzomat.card.domain.model.StudentCard
import st.misa.menzomat.card.domain.model.StudyLevel
import st.misa.menzomat.card.domain.model.Transaction
import st.misa.menzomat.card.domain.model.Validity
import st.misa.menzomat.card.domain.model.WarningReason
import st.misa.menzomat.card.domain.profile.CardProfile
import st.misa.menzomat.card.domain.profile.DecodeScope
import st.misa.menzomat.core.domain.desfire.AppDump
import st.misa.menzomat.core.domain.desfire.CardDump
import st.misa.menzomat.core.domain.desfire.FileType
import st.misa.menzomat.core.domain.desfire.RawFile
import st.misa.menzomat.core.domain.util.ByteCursor
import st.misa.menzomat.core.domain.util.MonthBase
import st.misa.menzomat.core.domain.util.hex
import st.misa.menzomat.core.domain.util.dateOrNull
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.YearMonth

/**
 * Student canteen card of a Serbian student center (DESFire application 0x0D0000, free read). Every city
 * uses the same layout, so one class decodes them all; [center] supplies what differs.
 */
internal class StudentCenterProfile(private val center: StudentCenter) : CardProfile {
    override val id = center.profileId
    override val displayName = center.displayName
    override val shortName = center.shortName
    override val applicationIds = StudentCenterLayout.applicationIds
    override val mealSchedule = center.mealSchedule
    override val carriesMealsOver = center.carriesMealsOver

    /** The layout decides how much this is the card; the city code in file 0x01 decides whose. Another city keeps half. */
    override fun score(dump: CardDump): Int {
        val app = findApplication(dump) ?: return 0
        val sizedFiles = StudentCenterLayout.expectedSizes.count { (fileId, size) -> app.file(fileId)?.byteSize == size }
        val counter = if (app.file(StudentCenterLayout.TRANSACTION_COUNTER)?.type == FileType.Value) 1 else 0
        val layout = BASE_SCORE + (sizedFiles + counter) * PER_FILE_SCORE
        return if (cityCode(app) == center.cityCode) layout else layout / 2
    }

    override fun decode(dump: CardDump): StudentCard {
        val app = findApplication(dump)
        val scope = DecodeScope()
        val today = Instant.fromEpochMilliseconds(dump.readAtEpochMillis).toLocalDateTime(CARD_ZONE).date

        val holder = scope.readFile(app, StudentCenterLayout.HOLDER) { data ->
            val cursor = ByteCursor(data)
            Holder(cursor.lengthPrefixedText(), cursor.lengthPrefixedText())
        }

        val cardFile = scope.readFile(app, StudentCenterLayout.CARD_NUMBER) { data ->
            val cursor = ByteCursor(data)
            val city = cursor.u8()
            cursor.skip(1)
            val (day, month, year) = Triple(cursor.u8(), cursor.u8(), cursor.u8())
            val date = if (isUnset(day, month, year)) null else dateOrNull(day, month, year, MonthBase.ZeroBased)
            if (date == null && !isUnset(day, month, year)) {
                scope.warn(fileLabel(StudentCenterLayout.CARD_NUMBER), WarningReason.Invalid("$day.$month.$year"))
            }
            val cityAgain = cursor.u8()
            if (cityAgain != city) {
                scope.warn(fileLabel(StudentCenterLayout.CARD_NUMBER), WarningReason.Invalid("${city.hex(2)} ${cityAgain.hex(2)}"))
            }
            CardNumberFile(date, cursor.bytes(cursor.remaining).takeWhile { it != 0.toByte() }
                .joinToString("") { it.toInt().toChar().toString() })
        }

        val balances = scope.readFile(app, StudentCenterLayout.BALANCE) { data ->
            val cursor = ByteCursor(data)
            val year = cursor.u8()
            val month = cursor.u8()
            // A new card may hold January 2000 until its first use, and then its meals left to buy are not set either.
            val isUnset = year == 0 && month == 1
            val yearMonth = if (isUnset) null else runCatching { YearMonth(2000 + year, month) }.getOrNull()
            if (yearMonth == null && !isUnset) scope.warn(fileLabel(StudentCenterLayout.BALANCE), WarningReason.Invalid("$month/$year"))
            Balances(month, yearMonth, isUnset, cursor.meals(), cursor.meals().takeUnless { isUnset }, cursor.meals())
        }

        val transaction = scope.readFile(app, StudentCenterLayout.LAST_TRANSACTION) { data ->
            val cursor = ByteCursor(data)
            val day = cursor.u8()
            val month = cursor.u8()
            val year = cursor.u8()
            val meals = cursor.meals()
            if (isUnset(day, month, year)) return@readFile null
            val date = resolveTransactionDate(day, month, year, balances?.monthValue, today)
            if (date == null) scope.warn(fileLabel(StudentCenterLayout.LAST_TRANSACTION), WarningReason.Invalid("$day.$month.$year"))
            Transaction(date, meals)
        }

        val validityFile = scope.readFile(app, StudentCenterLayout.DATES) { data ->
            val cursor = ByteCursor(data)
            val issued = cursor.date(MonthBase.OneBased)
            cursor.skip(3)
            cursor.skip(1)
            val validated = cursor.date(MonthBase.OneBased)
            Pair(issued, validated)
        }

        val studentFile = scope.readFile(app, StudentCenterLayout.STUDY) { data ->
            val cursor = ByteCursor(data)
            val faculty = cursor.u8()
            val year = cursor.u8()
            StudentFile(faculty, year, cursor.lengthPrefixedText())
        }

        val cash = scope.readFile(app, StudentCenterLayout.CASH) { data -> ByteCursor(data).u24be() }

        val medical = scope.readFile(app, StudentCenterLayout.MEDICAL_CHECK) { data ->
            val cursor = ByteCursor(data)
            val date = cursor.date(MonthBase.OneBased)
            val done = cursor.u8() == 1
            if (done) date else null
        }

        val validatedUntil = validityFile?.second
        val validity = if (validityFile != null || cardFile != null) {
            val cardDate = cardFile?.date
            val issuedOn = validityFile?.first
            val renewalDue = if (center.writesCardExpiry) cardDate?.minus(DatePeriod(years = 1)) else cardDate
            Validity(
                issuedOn = issuedOn,
                // The later date, so a card that was renewed is never taken for one that was not.
                validUntil = listOfNotNull(renewalDue, validatedUntil).maxOrNull(),
                renewedUntil = if (center.writesCardExpiry || validatedUntil != null || cardDate == null || issuedOn == null) {
                    null
                } else {
                    cardDate.plus(DatePeriod(years = issuedOn.year + StudentCenterLayout.CARD_YEARS - cardDate.year))
                },
            )
        } else {
            null
        }

        val extras = buildList {
            if (medical != null) add(ExtraField("medical-check", "Last medical check-up", ExtraValue.Date(medical)))
            app?.file(StudentCenterLayout.TRANSACTION_COUNTER)?.data?.let { data ->
                runCatching { ByteCursor(data).u32le() }.getOrNull()?.let {
                    add(ExtraField("transaction-counter", "Menza XP", ExtraValue.Text(it.toString())))
                }
            }
        }

        // File 0x07 still holds the year from before the yearly renewal. The validated-until date in
        // 0x06 only exists once the card has been renewed, so its presence means one more year.
        val storedYear = studentFile?.studyYear?.let { if (validatedUntil != null) it + 1 else it }
        val isMaster = storedYear != null && storedYear >= StudentCenterLayout.FIRST_MASTER_YEAR

        return StudentCard(
            holder = holder,
            cardNumber = cardFile?.number?.takeIf { it.isNotEmpty() },
            institution = Institution(
                name = displayName,
                faculty = studentFile?.let { Faculty(it.facultyId, center.facultyKeys[it.facultyId]) },
                studyYear = if (isMaster) storedYear - StudentCenterLayout.FIRST_MASTER_YEAR + 1 else storedYear,
                studyLevel = if (isMaster) StudyLevel.Master else StudyLevel.Undergraduate,
                studentId = studentFile?.studentId?.takeIf { it.isNotEmpty() },
            ),
            validity = validity,
            balanceMonth = balances?.yearMonth,
            isBalanceMonthUnset = balances?.isUnset == true,
            meals = balances?.now,
            mealsLeftToBuy = balances?.leftToBuy,
            nextMonthMeals = balances?.nextMonth,
            cashBalanceRsd = cash,
            lastTransaction = transaction,
            extras = extras,
            warnings = scope.warnings,
        )
    }

    private fun findApplication(dump: CardDump): AppDump? =
        StudentCenterLayout.applicationIds.firstNotNullOfOrNull { dump.app(it) }

    private val RawFile.byteSize: Int? get() = size ?: data?.size

    private fun cityCode(app: AppDump): Int? =
        app.file(StudentCenterLayout.CARD_NUMBER)?.data?.firstOrNull()?.toInt()?.and(0xFF)

    private fun <T> DecodeScope.readFile(app: AppDump?, fileId: Int, block: (ByteArray) -> T?): T? {
        val label = fileLabel(fileId)
        val file = app?.file(fileId)
        val data = file?.data
        if (data == null) {
            if (app != null) warn(label, file?.error?.let(WarningReason::Unreadable) ?: WarningReason.Missing)
            return null
        }
        return field(label) { block(data) }
    }

    private fun ByteCursor.meals() = MealBalance(breakfast = u8(), lunch = u8(), dinner = u8())

    /** A date that was never written: all zero, or the first of January 2000 with its month zero or one based. */
    private fun isUnset(day: Int, month: Int, year: Int) = year == 0 && day <= 1 && month <= 1

    /** `DD MM YY`, null when it is not set. */
    private fun ByteCursor.date(base: MonthBase): LocalDate? {
        val day = u8()
        val month = u8()
        val year = u8()
        return if (isUnset(day, month, year)) null else dateOrNull(day, month, year, base)
    }

    /**
     * Terminals before 2026 stored the month of the last transaction zero based, newer ones one based.
     * Both rewrite the balance record (always one based) in the same step, so it disambiguates; a date
     * that would lie after the read time is never the right reading.
     */
    private fun resolveTransactionDate(day: Int, month: Int, year: Int, balanceMonth: Int?, today: LocalDate): LocalDate? {
        val oneBased = dateOrNull(day, month, year, MonthBase.OneBased)
        val zeroBased = dateOrNull(day, month, year, MonthBase.ZeroBased)
        val preferZeroBased = balanceMonth != null && month == balanceMonth - 1
        val ordered = if (preferZeroBased) listOf(zeroBased, oneBased) else listOf(oneBased, zeroBased)
        return ordered.firstOrNull { it != null && it <= today } ?: ordered.firstOrNull { it != null }
    }

    private fun fileLabel(fileId: Int): String = "0x${fileId.hex(2)}"

    private class CardNumberFile(val date: LocalDate?, val number: String)

    private class Balances(
        val monthValue: Int,
        val yearMonth: YearMonth?,
        val isUnset: Boolean,
        val now: MealBalance,
        val leftToBuy: MealBalance?,
        val nextMonth: MealBalance,
    )

    private class StudentFile(val facultyId: Int, val studyYear: Int, val studentId: String)

    private companion object {
        const val BASE_SCORE = 45
        const val PER_FILE_SCORE = 5

        val CARD_ZONE: TimeZone = TimeZone.of("Europe/Belgrade")
    }
}
