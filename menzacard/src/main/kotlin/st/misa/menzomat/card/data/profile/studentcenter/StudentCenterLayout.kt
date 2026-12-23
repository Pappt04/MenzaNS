package st.misa.menzomat.card.data.profile.studentcenter

import st.misa.menzomat.core.domain.desfire.Aid

/**
 * Where things live on a Serbian student center canteen card. Every city writes the same layout and
 * tells itself apart only by the city code in file 0x01 (see [StudentCenter]).
 * Reverse engineered: https://gist.github.com/MikMik1011/0a923f203c2ce98c4b5bf1537de42fe7
 */
internal object StudentCenterLayout {
    /**
     * TagInfo prints the application id in wire order (0D 00 00); the numeric id is 0x00000D.
     * Both are accepted so the profile matches whichever way the card reports it.
     */
    val applicationIds = setOf(Aid(0x00000D), Aid(0x0D0000))

    const val HOLDER = 0x00

    /** `CITY 01 DD MM YY CITY number…`: the city code twice, a byte of unknown meaning (01 on every card seen), a date (its month always zero based) and the card number. The date is the first renewal date in Belgrade and the card's own expiry in Novi Sad (`StudentCenter.writesCardExpiry`). */
    const val CARD_NUMBER = 0x01
    const val BALANCE = 0x02
    const val TRANSACTION_COUNTER = 0x03
    const val LAST_TRANSACTION = 0x04
    const val DATES = 0x06
    const val STUDY = 0x07
    const val CASH = 0x08
    const val MEDICAL_CHECK = 0x09

    /** File id to expected byte size, used to recognise the layout. File 0x03 is a value file and has no size. */
    val expectedSizes = mapOf(
        0x00 to 256, 0x01 to 15, 0x02 to 11, 0x04 to 6, 0x05 to 6,
        0x06 to 24, 0x07 to 22, 0x08 to 6, 0x09 to 128, 0x0A to 7,
    )

    /** A card is replaced this many years after the year it was issued in. */
    const val CARD_YEARS = 2

    /** The study year in file 0x07 counts master's years from 10, so the first year of a master's is stored as 10. */
    const val FIRST_MASTER_YEAR = 10
}
