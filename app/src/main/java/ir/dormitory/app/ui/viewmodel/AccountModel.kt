package ir.dormitory.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.dormitory.app.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

data class Session(val repository: DormRepository, val key: String = UUID.randomUUID().toString())
enum class LoginError { NUMBER, CONNECTION }
data class LoginState(
    val input: String = "", val busy: Boolean = false,
    val error: LoginError? = null, val session: Session? = null,
)

class AccountModel(private val accounts: AccountStore) : ViewModel() {
    private val current = MutableStateFlow(LoginState())
    val state = current.asStateFlow()

    fun edit(input: String) {
        if (!current.value.busy) current.value = LoginState(input)
    }

    fun login() = authenticate { accounts.login(current.value.input) }

    fun authenticate(open: suspend () -> DormRepository?) {
        val form = current.value
        if (form.busy || form.session != null) return
        current.value = form.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                val account = open()
                current.value = if (account == null) form.copy(error = LoginError.NUMBER)
                else LoginState(session = Session(account))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                current.value = form.copy(error = LoginError.CONNECTION)
            }
        }
    }

    fun logout() {
        current.value.session?.repository?.logout()
        current.value = LoginState()
    }

    override fun onCleared() = logout()
}
