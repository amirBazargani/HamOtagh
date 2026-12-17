package ir.dormitory.app.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource as tr
import androidx.compose.ui.unit.dp
import ir.dormitory.app.R
import ir.dormitory.app.domain.*
import ir.dormitory.app.ui.*
import ir.dormitory.app.ui.viewmodel.ReaderModel

@Composable
fun MineScreen(
    model: ReaderModel<List<RequestRow>>, back: () -> Unit, create: () -> Unit, open: (Long) -> Unit,
) {
    Screen(R.string.mine, back, model::refresh) {
        Content(model) { rows ->
            if (rows.isEmpty()) ScrollPage {
                Panel {
                    Heading(tr(R.string.empty_mine))
                    Action(R.string.new_request, onClick = create)
                }
            } else LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(rows, key = { it.id }) { row ->
                    Surface({ open(row.id) }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, Line), color = Color.White) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Heading(tr(R.string.request, row.id.fa()))
                            Hint(timestamp(row.createdAt))
                            Totals(row.counts)
                            Text(tr(R.string.details), color = Pine, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DetailsScreen(model: ReaderModel<DetailsResult>, back: () -> Unit) {
    Screen(R.string.details, back, model::refresh) {
        Content(model) { result ->
            when (result) {
                DetailsResult.Unavailable -> Panel { Problem(R.string.no_access) }
                is DetailsResult.Found -> DetailsBody(result.details)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailsBody(request: RequestDetails) {
    ScrollPage {
        Panel {
            Heading(tr(R.string.request, request.id.fa()))
            Hint(timestamp(request.createdAt))
            Hint(tr(R.string.group_size, (request.counts.guests + 1).fa()))
            Totals(request.counts)
        }
        Heading(tr(R.string.results))
        request.members.forEach { member ->
            Panel {
                FlowRow(
                    Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Identity(member.student)
                    val text = when (member.reply) {
                        Reply.PENDING -> R.string.pending
                        Reply.ACCEPTED -> R.string.accepted
                        Reply.REJECTED -> R.string.rejected
                    }
                    Status(text, member.reply)
                }
                member.answeredAt?.let { Hint(timestamp(it)) }
            }
        }
        Box(Modifier.padding(top = 8.dp)) { Hint(tr(R.string.scope_note)) }
    }
}
