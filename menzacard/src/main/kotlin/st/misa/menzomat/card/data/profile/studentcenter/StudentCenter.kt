package st.misa.menzomat.card.data.profile.studentcenter

import kotlinx.datetime.LocalTime
import st.misa.menzomat.card.domain.model.MealSchedule
import st.misa.menzomat.card.domain.model.ServingWindow
import st.misa.menzomat.card.domain.model.WEEKDAYS

/**
 * One city's student center. The card is the same everywhere; only these values differ, so each city is
 * one [StudentCenterProfile] built from one of these.
 */
internal class StudentCenter(
    /** Written in bytes 0 and 5 of file 0x01. */
    val cityCode: Int,
    /** The profile id, persisted in settings: renaming one needs an entry in `RENAMED_PROFILE_IDS`. */
    val profileId: String,
    val displayName: String,
    val shortName: String,
    /**
     * Faculty id (first byte of file 0x07) to the key the app words in each language. The ids are per city:
     * 6 is Agriculture in Novi Sad and Electrical Engineering in Belgrade, so every key starts with [profileId]
     * and a dash (`bg-etf`). Other ids show as "Faculty N".
     * Add the name in both string files and in `knownFacultyName` when adding one here.
     */
    val facultyKeys: Map<Int, String>,
    val mealSchedule: MealSchedule,
    /** Whether meals left at the end of a month still count through the next one. */
    val carriesMealsOver: Boolean,
    /**
     * Whether file 0x01 holds the day the card itself expires, two years after it is issued, instead of the day
     * it must next be renewed. Cards are renewed yearly, so the renewal is a year before that expiry until the
     * renewal date (file 0x06) is written. Where this is false the renewal is never written on the card, so it
     * is assumed every year until the card is replaced, on the same day two years after the year it was issued in.
     */
    val writesCardExpiry: Boolean,
)

internal object StudentCenters {
    val NoviSad = StudentCenter(
        cityCode = 0x02,
        profileId = "ns",
        displayName = "Novi Sad",
        shortName = "NS",
        facultyKeys = mapOf(
            1 to "ns-ftn", // Faculty of Technical Sciences
            2 to "ns-ff", // Faculty of Philosophy
            3 to "ns-mf", // Faculty of Medicine
            4 to "ns-pmf", // Faculty of Sciences
            5 to "ns-pf", // Faculty of Law, Novi Sad
            6 to "ns-polj", // Faculty of Agriculture
            8 to "ns-tf", // Faculty of Technology, Novi Sad
            9 to "ns-auns", // Academy of Arts, Novi Sad
            15 to "ns-ef", // Faculty of Economics, Novi Sad
            21 to "ns-vts", // Higher Education Technical School of Professional Studies, Novi Sad (not part of the university)
            24 to "ns-fsfv", // Faculty of Sport and Physical Education, Novi Sad
        ),
        mealSchedule = MealSchedule(
            breakfast = ServingWindow(LocalTime(7, 0), LocalTime(9, 0)),
            lunch = ServingWindow(LocalTime(11, 0), LocalTime(15, 0)),
            dinner = ServingWindow(LocalTime(17, 0), LocalTime(20, 0), WEEKDAYS),
        ),
        carriesMealsOver = true,
        writesCardExpiry = true,
    )

    val Belgrade = StudentCenter(
        cityCode = 0x01,
        profileId = "bg",
        displayName = "Beograd",
        shortName = "BG",
        facultyKeys = mapOf(
            1 to "bg-arh", // Faculty of Architecture
            3 to "bg-grf", // Faculty of Civil Engineering
            5 to "bg-ekof", // Faculty of Economics and Business
            6 to "bg-etf", // School of Electrical Engineering
            7 to "bg-mas", // Faculty of Mechanical Engineering
            8 to "bg-mf", // Faculty of Medicine
            9 to "bg-polj", // Faculty of Agriculture
            12 to "bg-sf", // Faculty of Transport and Traffic Engineering
            13 to "bg-stom", // School of Dental Medicine
            14 to "bg-tmf", // Faculty of Technology and Metallurgy
            16 to "bg-fb", // Faculty of Security Studies
            17 to "bg-fon", // Faculty of Organizational Sciences
            19 to "bg-farm", // Faculty of Pharmacy
            23 to "bg-sum", // Faculty of Forestry
            32 to "bg-matf", // Faculty of Mathematics
            42 to "bg-viser", // VIŠER, a department of the Academy of Technical and Art Applied Studies (not part of the university)
            58 to "bg-bio", // Faculty of Biology
        ),
        // From an old University of Belgrade page. On weekends dinner is handed out at lunch.
        mealSchedule = MealSchedule(
            breakfast = ServingWindow(LocalTime(7, 0), LocalTime(9, 30)),
            lunch = ServingWindow(LocalTime(11, 0), LocalTime(15, 0)),
            dinner = ServingWindow(LocalTime(17, 0), LocalTime(20, 30), WEEKDAYS),
        ),
        // Belgrade does not carry meals over: they expire with their month.
        carriesMealsOver = false,
        // Belgrade writes the first renewal date into file 0x01 and nothing when the card is renewed.
        writesCardExpiry = false,
    )

    val all = listOf(NoviSad, Belgrade)
}
