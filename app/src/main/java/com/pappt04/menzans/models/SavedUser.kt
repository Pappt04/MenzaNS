package com.pappt04.menzans.models

/** [previousId] is the ID from before the user tokens. Data deletion requests still need it. */
data class SavedUser(val id: String = "", val token: String = "", val previousId: String = "")
