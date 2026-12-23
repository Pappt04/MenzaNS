package com.pappt04.menzans.models

import com.google.gson.annotations.SerializedName

data class WaitTime(
    var linelength: String?,
    var waittime: String?,
    var density: String?,
    var validtime: String?,
    var trajectory: String?,
    /** Where the forecast comes from. Null when the server has none. */
    var forecast: ForecastInfo? = null,
)

data class ForecastInfo(
    @SerializedName("updated_on") val updatedOn: String? = null,
)
