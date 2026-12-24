package com.pappt04.menzans.repository

import com.pappt04.menzans.data.local.datastore.SettingsDataStoreManager
import com.pappt04.menzans.models.SavedUser
import com.pappt04.menzans.models.UserResponse
import com.pappt04.menzans.service.MenzaApiService
import com.pappt04.menzans.service.RetrofitClient
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.verifyNoMoreInteractions
import org.mockito.Mockito.`when`
import retrofit2.Response

class UserRepositoryTest {
    private fun load(saved: SavedUser, answer: Response<UserResponse>, check: suspend (UserRepository, SettingsDataStoreManager, MenzaApiService) -> Unit) =
        runTest {
            RetrofitClient.userToken = ""
            val store = mock(SettingsDataStoreManager::class.java)
            val api = mock(MenzaApiService::class.java)
            `when`(store.getUser()).thenReturn(flowOf(saved))
            `when`(api.registerUser()).thenReturn(answer)
            val repository = UserRepository(store, api)
            repository.loadOrRegisterUser()
            check(repository, store, api)
        }

    private val new = Response.success(UserResponse("new", "new.sig"))

    private fun verifyNothingSaved(store: SettingsDataStoreManager) {
        verify(store).getUser()
        verifyNoMoreInteractions(store)
    }

    @Test
    fun firstStartRegisters() = load(SavedUser(), new) { repository, store, _ ->
        verify(store).saveUser(SavedUser("new", "new.sig"))
        assertEquals("new", repository.getUserId())
        assertEquals("new.sig", RetrofitClient.userToken)
        assertEquals("new", repository.getContactId())
    }

    @Test
    fun savedUserIsKept() = load(SavedUser("me", "me.sig", "old"), new) { repository, store, api ->
        verifyNoInteractions(api)
        verifyNothingSaved(store)
        assertEquals("me", repository.getUserId())
        assertEquals("me.sig", RetrofitClient.userToken)
        assertEquals("me / old", repository.getContactId())
    }

    @Test
    fun userWithoutTokenGetsANewIdAndKeepsTheOldOne() = load(SavedUser("old"), new) { repository, store, _ ->
        verify(store).saveUser(SavedUser("new", "new.sig", "old"))
        assertEquals("new", repository.getUserId())
    }

    @Test
    fun oldServerDoesNotReplaceTheId() = load(SavedUser("old"), Response.success(UserResponse("new"))) { repository, store, _ ->
        verifyNothingSaved(store)
        assertEquals("old", repository.getUserId())
        assertEquals("", RetrofitClient.userToken)
    }

    @Test
    fun failedRegistrationKeepsTheId() = load(SavedUser("old"), Response.error(500, "".toResponseBody())) { repository, store, _ ->
        verifyNothingSaved(store)
        assertEquals("old", repository.getUserId())
    }

    @Test
    fun deletedUserIsForgottenButTheOldIdIsKept() = load(SavedUser("me", "me.sig", "old"), new) { repository, store, api ->
        `when`(api.deleteUser("me")).thenReturn(Response.success(null))
        assertTrue(repository.deleteUser())
        verify(store).saveUser(SavedUser(previousId = "old"))
        assertEquals("", RetrofitClient.userToken)
        assertEquals("old", repository.getContactId())
    }

    @Test
    fun failedDeletionKeepsTheUser() = load(SavedUser("me", "me.sig"), new) { repository, store, api ->
        `when`(api.deleteUser("me")).thenReturn(Response.error(500, "".toResponseBody()))
        assertFalse(repository.deleteUser())
        verifyNothingSaved(store)
        assertEquals("me", repository.getContactId())
    }

    @Test
    fun newUserAfterDeletionKeepsTheOldId() = load(SavedUser(previousId = "old"), new) { _, store, _ ->
        verify(store).saveUser(SavedUser("new", "new.sig", "old"))
    }
}
