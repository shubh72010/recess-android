package com.recess.app.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.recess.app.data.repo.AccountRepository
import com.recess.app.domain.Account
import com.recess.app.domain.CartStore
import com.recess.app.domain.Role
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AuthViewModel(
    private val accounts: AccountRepository,
    private val cartStore: CartStore,
) : ViewModel() {

    sealed interface SessionUi {
        data object Loading : SessionUi
        data object SignedOut : SessionUi
        data class SignedIn(val role: Role, val account: Account) : SessionUi
    }

    val session: StateFlow<SessionUi> = accounts.observeSession()
        .map { stored ->
            if (stored == null) SessionUi.SignedOut
            else accounts.account(stored.role, stored.accountId)
                ?.let { SessionUi.SignedIn(stored.role, it) }
                ?: SessionUi.SignedOut
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionUi.Loading)

    private val _accounts = MutableStateFlow<List<Account>>(emptyList())
    val accountList: StateFlow<List<Account>> = _accounts.asStateFlow()

    init {
        viewModelScope.launch { _accounts.value = accounts.accounts() }
    }

    fun signIn(account: Account) {
        viewModelScope.launch {
            cartStore.clear()
            accounts.signIn(account.id, account.role)
        }
    }

    fun signOut() {
        viewModelScope.launch {
            cartStore.clear()
            accounts.signOut()
        }
    }
}
