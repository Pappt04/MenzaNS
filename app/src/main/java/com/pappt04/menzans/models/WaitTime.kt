package com.pappt04.menzans.models

import com.google.gson.annotations.SerializedName

data class WaitTime(
    var linelength: String?,
    var waittime: String?,
    var density: String?,
    var validtime: String?,
    var trajectory: String?,
    /** "forecast" when nobody reported lately and [waittime] is the usual one at this hour. */
    @SerializedName("wait_source") var waitSource: String? = null,
) {
    val isUsual get() = waitSource == "forecast"
}
