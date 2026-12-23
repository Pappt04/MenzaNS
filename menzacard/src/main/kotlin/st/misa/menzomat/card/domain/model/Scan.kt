package st.misa.menzomat.card.domain.model

enum class NfcStatus { Unavailable, Disabled, Ready }

sealed interface CardReadError {
    data object TagLost : CardReadError
    data object NotDesfire : CardReadError
    data object NoApplications : CardReadError

    /** A DESFire card, but not a canteen card any profile knows, such as a bus pass. */
    data object NotStudentCard : CardReadError
    data class Communication(val detail: String?) : CardReadError
}
