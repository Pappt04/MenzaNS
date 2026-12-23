package com.pappt04.menzans.models

import com.google.gson.annotations.SerializedName

data class UserResponse(
    @SerializedName("userid") val userID: String = "",
    /** Proves to the server that this phone owns [userID]. Null from a server that does not issue tokens yet. */
    val token: String? = null,
)
