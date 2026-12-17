package ir.dormitory.app.data.repository

import ir.dormitory.app.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

abstract class SessionRepository(
    final override val user: Student,
    final override val directory: List<Student>,
) : DormRepository {
    private val closed = MutableStateFlow(false)
    protected val active get() = !closed.value

    final override fun lookup(rawId: String): Student? {
        val id = GroupRules.normalize(rawId)
        return if (active && GroupRules.isNumber(id)) directory.find { it.studentId == id } else null
    }

    override fun logout() { closed.value = true }

    protected fun <T> scoped(source: Flow<T>): Flow<T> = channelFlow {
        if (!active) return@channelFlow
        val reader = launch { source.collect { if (active) send(it) } }
        val watcher = launch { closed.first { it }; reader.cancel() }
        reader.join()
        watcher.cancel()
    }.buffer(0).takeWhile { active }

    protected suspend fun <T> guarded(failure: T, block: suspend () -> T): T {
        if (!active) return failure
        return try {
            val result = block()
            if (active) result else failure
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failure
        }
    }
}
