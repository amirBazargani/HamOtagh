package ir.dormitory.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.dormitory.app.domain.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data object Failed : Load<Nothing>
    data class Data<T>(val value: T) : Load<T>
}

@OptIn(ExperimentalCoroutinesApi::class)
open class ReaderModel<T>(source: () -> Flow<T>) : ViewModel() {
    private val attempts = MutableStateFlow(0)
    val state = attempts.flatMapLatest {
        source().map<T, Load<T>> { Load.Data(it) }
            .onStart { emit(Load.Loading) }
            .catch { emit(Load.Failed) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Load.Loading)

    fun refresh() = attempts.update { it + 1 }
}

data class ReplyState(val busy: Set<Long> = emptySet(), val failure: Pair<Long, ReplyResult>? = null)

class InboxModel(private val repo: DormRepository) : ReaderModel<List<InviteRow>>(repo::inbox) {
    private val pending = MutableStateFlow(ReplyState())
    val replies = pending.asStateFlow()

    fun respond(id: Long, decision: Reply) {
        if (id in pending.value.busy) return
        pending.update { it.copy(busy = it.busy + id, failure = null) }
        viewModelScope.launch {
            val result = repo.respond(id, decision)
            if (result == ReplyResult.UNAVAILABLE) refresh()
            pending.update {
                it.copy(busy = it.busy - id, failure = if (result == ReplyResult.SAVED) null else id to result)
            }
        }
    }
}
