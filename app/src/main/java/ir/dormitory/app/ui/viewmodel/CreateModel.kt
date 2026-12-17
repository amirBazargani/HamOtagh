package ir.dormitory.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.dormitory.app.domain.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

data class Draft(
    val fields: List<String> = listOf(""),
    val review: Boolean = false,
    val busy: Boolean = false,
    val attempted: Boolean = false,
    val failed: Boolean = false,
    val savedId: Long? = null,
    val serverErrors: Validation? = null,
    val key: String = UUID.randomUUID().toString(),
)

class CreateModel(val repository: DormRepository) : ViewModel() {
    private val draft = MutableStateFlow(Draft())
    val state = draft.asStateFlow()
    val owner = repository.user
    val capacity = GroupRules.capacity(repository.directory, owner.studentId)

    fun validate(form: Draft) = form.serverErrors
        ?: GroupRules.validate(owner.studentId, form.fields, repository.directory)

    private fun change(block: MutableList<String>.() -> Unit) {
        val form = draft.value
        if (form.busy || form.review || form.savedId != null) return
        val updated = form.fields.toMutableList().apply(block)
        if (updated != form.fields) draft.value = Draft(fields = updated)
    }

    fun edit(index: Int, id: String) = change { if (index in indices) set(index, id) }
    fun add() = change { if (size < capacity) add("") }
    fun remove(index: Int) = change { if (index in indices) removeAt(index) }

    fun review() {
        val form = draft.value
        if (!form.busy) draft.value = form.copy(attempted = true, review = validate(form).valid)
    }
    fun cancelReview() {
        if (!draft.value.busy) draft.update { it.copy(review = false) }
    }

    fun submit() {
        val form = draft.value
        if (!form.review || form.busy || form.savedId != null || !validate(form).valid) return
        draft.value = form.copy(busy = true, failed = false)
        viewModelScope.launch {
            draft.value = when (val result = repository.create(form.fields, form.key)) {
                is CreateResult.Saved -> form.copy(savedId = result.id, review = false, failed = false)
                is CreateResult.Invalid -> form.copy(serverErrors = result.problems, review = false)
                CreateResult.Failed -> form.copy(failed = true, review = false)
            }
        }
    }
}
