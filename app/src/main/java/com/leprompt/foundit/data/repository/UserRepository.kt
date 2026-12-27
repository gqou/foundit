package com.leprompt.foundit.data.repository

import com.leprompt.foundit.data.local.dao.UserDao
import com.leprompt.foundit.data.local.entity.UserEntity
import com.leprompt.foundit.data.model.User
import com.leprompt.foundit.data.prefs.SessionPreferences
import com.leprompt.foundit.domain.isCampusEmail
import com.leprompt.foundit.domain.nameFromEmail
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

sealed interface LoginResult {
    data class Success(val user: User) : LoginResult
    data object InvalidDomain : LoginResult
    data object Blocked : LoginResult
}

interface UserRepository {
    /** null = belum login. */
    val currentUser: Flow<User?>
    val notificationsEnabled: Flow<Boolean>
    fun observeUsers(): Flow<List<User>>
    suspend fun hasSession(): Boolean
    suspend fun login(email: String): LoginResult
    suspend fun switchTo(userId: Long): LoginResult
    suspend fun logout()
    suspend fun setBlocked(userId: Long, blocked: Boolean)
    suspend fun setNotificationsEnabled(enabled: Boolean)
}

class LocalUserRepository(
    private val dao: UserDao,
    private val session: SessionPreferences,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : UserRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override val currentUser: Flow<User?> = session.currentUserId
        .flatMapLatest { id -> id?.let { dao.observeById(it) } ?: flowOf(null) }
        .map { it?.toModel() }
        .flowOn(io)

    override val notificationsEnabled: Flow<Boolean> = session.notificationsEnabled

    override fun observeUsers(): Flow<List<User>> =
        dao.observeAll().map { list -> list.map { it.toModel() } }.flowOn(io)

    override suspend fun hasSession(): Boolean = session.currentUserIdOnce()
        ?.let { id -> withContext(io) { dao.getById(id) } }
        ?.let { !it.isBlocked } ?: false

    override suspend fun login(email: String): LoginResult = withContext(io) {
        val clean = email.trim().lowercase()
        if (!clean.isCampusEmail()) return@withContext LoginResult.InvalidDomain
        val user = dao.getByEmail(clean)
            ?: UserEntity(name = clean.nameFromEmail(), email = clean).let { it.copy(id = dao.insert(it)) }
        if (user.isBlocked) return@withContext LoginResult.Blocked
        session.setCurrentUser(user.id)
        LoginResult.Success(user.toModel())
    }

    override suspend fun switchTo(userId: Long): LoginResult = withContext(io) {
        val user = dao.getById(userId) ?: return@withContext LoginResult.InvalidDomain
        if (user.isBlocked) return@withContext LoginResult.Blocked
        session.setCurrentUser(user.id)
        LoginResult.Success(user.toModel())
    }

    override suspend fun logout() = session.setCurrentUser(null)

    override suspend fun setBlocked(userId: Long, blocked: Boolean) = withContext(io) {
        dao.setBlocked(userId, blocked)
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) =
        session.setNotificationsEnabled(enabled)
}
