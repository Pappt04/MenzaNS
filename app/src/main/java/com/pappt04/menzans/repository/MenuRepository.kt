package com.pappt04.menzans.repository

import com.pappt04.menzans.models.DayMenu
import com.pappt04.menzans.models.DishVote
import com.pappt04.menzans.models.Dishes
import com.pappt04.menzans.service.MenzaApiService
import com.pappt04.menzans.service.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

class MenuRepository(
    private val apiService: MenzaApiService,
    private val userRepository: UserRepository,
) {
    suspend fun getTodayMenu(): Result<DayMenu> =
        try {
            val response = withContext(Dispatchers.IO) { apiService.getTodayMenu() }
            // Capture body once to avoid the double-call (#8)
            val body = response.body()
            if (response.isSuccessful && body != null) {
                Result.success(body)
            } else {
                Result.failure(HttpException(response))
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(e)
        } catch (e: IOException) {
            Result.failure(e)
        } catch (e: HttpException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }

    suspend fun getWeekMenu(): Result<Map<String, DayMenu>> =
        try {
            val response = withContext(Dispatchers.IO) { apiService.getWeekMenu() }
            val body = response.body()
            if (response.isSuccessful && body != null) {
                Result.success(body)
            } else {
                Result.failure(HttpException(response))
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(e)
        } catch (e: IOException) {
            Result.failure(e)
        } catch (e: HttpException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }

    /** Null when they cannot be loaded. The menu works without them. */
    suspend fun getDishes(): Dishes? =
        try {
            withContext(Dispatchers.IO) { apiService.getDishes() }.takeIf { it.isSuccessful }?.body()
        } catch (_: Exception) {
            null
        }

    /** @param vote 1, -1 or 0 to take it back */
    suspend fun vote(dish: String, vote: Int): Boolean =
        try {
            // Missing after a first start without internet, or after deleting the data.
            if (RetrofitClient.userToken.isEmpty()) userRepository.loadOrRegisterUser()
            withContext(Dispatchers.IO) { apiService.voteForDish(DishVote(dish, vote)) }.isSuccessful
        } catch (_: Exception) {
            false
        }
}
