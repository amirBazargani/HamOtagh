package ir.dormitory.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource as tr
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.dormitory.app.R
import ir.dormitory.app.domain.*
import ir.dormitory.app.ui.*
import ir.dormitory.app.ui.viewmodel.*

@Composable
fun InboxScreen(model: InboxModel, back: () -> Unit) {
    val actions by model.replies.collectAsStateWithLifecycle()
    Screen(R.string.inbox, back, model::refresh) {
        Content(model) { rows ->
            if (rows.isEmpty()) Panel { Heading(tr(R.string.empty_inbox)) }
            else LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(rows, key = { it.requestId }) { invite ->
                    InviteCard(invite, actions) { model.respond(invite.requestId, it) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InviteCard(invite: InviteRow, actions: ReplyState, reply: (Reply) -> Unit) {
    val busy = invite.requestId in actions.busy
    Panel {
        Heading(tr(R.string.from, invite.owner.name))
        Hint(tr(R.string.invite_info, invite.requestId.fa(), invite.guests.fa()))
        Hint(timestamp(invite.createdAt))
        when (invite.reply) {
            Reply.ACCEPTED -> Status(R.string.my_accepted, invite.reply)
            Reply.REJECTED -> Status(R.string.my_rejected, invite.reply)
            Reply.PENDING -> {
                Status(R.string.pending, invite.reply)
                Hint(tr(if (busy) R.string.saving else R.string.final_reply))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button({ reply(Reply.ACCEPTED) }, enabled = !busy) { Text(tr(R.string.accept)) }
                    OutlinedButton({ reply(Reply.REJECTED) }, enabled = !busy,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Berry)) {
                        Text(tr(R.string.reject))
                    }
                }
            }
        }
        actions.failure?.takeIf { it.first == invite.requestId }?.let {
            Problem(if (it.second == ReplyResult.FAILED) R.string.failed else R.string.unavailable)
        }
    }
}
