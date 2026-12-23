package com.pappt04.menzans.repository

import android.content.Context
import com.pappt04.menzacard.CardScan
import com.pappt04.menzans.data.local.datastore.CardDataStoreManager
import com.pappt04.menzans.models.CardPreferences
import com.pappt04.menzans.models.facultyNameRes
import com.pappt04.menzans.models.updatedFrom
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class CardRepository(
    private val cardDataStoreManager: CardDataStoreManager,
    private val context: Context,
) {
    fun getCardInfo(): Flow<CardPreferences> = cardDataStoreManager.getFromDataStore()

    suspend fun saveCardInfo(prefs: CardPreferences) {
        cardDataStoreManager.saveToDataStore(prefs)
    }

    suspend fun saveScan(scan: CardScan.Read) {
        val faculty = facultyNameRes(scan.card.institution?.faculty?.key)?.let(context::getString)
        saveCardInfo(getCardInfo().first().updatedFrom(scan, faculty).copy(lastread = System.currentTimeMillis()))
    }

    suspend fun clearCardInfo() {
        cardDataStoreManager.clearDataStore()
    }
}
