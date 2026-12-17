package ir.dormitory.app.ui.screens

import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.res.stringResource as tr
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.dormitory.app.R
import ir.dormitory.app.domain.Issue
import ir.dormitory.app.ui.*
import ir.dormitory.app.ui.viewmodel.CreateModel

private val Issue.message get() = when (this) {
    Issue.EMPTY -> R.string.empty
    Issue.NOT_NUMERIC -> R.string.not_numeric
    Issue.UNKNOWN -> R.string.unknown
    Issue.SELF -> R.string.self
    Issue.DUPLICATE -> R.string.duplicate
    Issue.TOO_FEW -> R.string.too_few
    Issue.TOO_MANY -> R.string.too_many
}

@Composable
fun CreateScreen(model: CreateModel, back: () -> Unit, saved: (Long) -> Unit) {
    val form by model.state.collectAsStateWithLifecycle()
    val check = model.validate(form)
    val context = LocalContext.current
    LaunchedEffect(form.savedId) {
        form.savedId?.let {
            Toast.makeText(context, R.string.saved, Toast.LENGTH_SHORT).show()
            saved(it)
        }
    }
    BackHandler(form.busy) { }
    Screen(R.string.new_request, { if (!form.busy) back() }) {
        ScrollPage {
            Panel {
                Hint(tr(R.string.owner))
                Identity(model.owner)
            }
            Heading(tr(R.string.guests))
            form.fields.forEachIndexed { index, input ->
                val error = check.errors[index]?.takeIf { form.attempted || input.isNotEmpty() }
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NumberField(
                            input, { model.edit(index, it) }, tr(R.string.guest_number, (index + 1).fa()),
                            "guest-$index", Modifier.weight(1f), error != null,
                        )
                        IconButton({ model.remove(index) }) {
                            Icon(Icons.Default.Delete, tr(R.string.remove, (index + 1).fa()), tint = Berry)
                        }
                    }
                    if (error != null) Problem(error.message)
                    else model.repository.lookup(input)?.let {
                        Text(it.name, color = Pine, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
            check.groupError?.let { Problem(it.message) }
            OutlinedButton(model::add, Modifier.fillMaxWidth().heightIn(min = 50.dp),
                enabled = form.fields.size < model.capacity) { Text(tr(R.string.add)) }
            if (form.failed) Problem(R.string.failed)
            Action(R.string.review, form.fields.isNotEmpty() && !form.busy, model::review)
        }
    }
    if (form.review) {
        AlertDialog(
            onDismissRequest = model::cancelReview,
            title = { Heading(tr(R.string.review)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Hint(tr(R.string.group_size, (check.ids.size + 1).fa()))
                    Identity(model.owner)
                    HorizontalDivider(color = Line)
                    check.ids.forEach { id -> model.repository.lookup(id)?.let { Identity(it) } }
                    Hint(tr(R.string.review_hint))
                }
            },
            confirmButton = {
                Button(model::submit, enabled = !form.busy) {
                    Text(tr(if (form.busy) R.string.saving else R.string.submit))
                }
            },
            dismissButton = {
                TextButton(model::cancelReview, enabled = !form.busy) { Text(tr(R.string.edit)) }
            },
        )
    }
}
