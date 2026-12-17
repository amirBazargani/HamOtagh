package ir.dormitory.app.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource as tr
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.dormitory.app.R
import ir.dormitory.app.domain.*
import ir.dormitory.app.ui.viewmodel.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

fun Number.fa() = toString().persian()
private fun String.persian() = map { if (it in '0'..'9') '۰' + (it - '0') else it }.joinToString("")
fun String.ltr() = "\u2066$this\u2069"
fun timestamp(ms: Long): String = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
    .format(DateTimeFormatter.ofPattern("yyyy/MM/dd  •  HH:mm", Locale.ROOT)).persian().ltr()

@Composable
fun Screen(
    @StringRes title: Int, back: () -> Unit, refresh: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, tr(R.string.back)) }
            Text(tr(title), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            if (refresh != null) IconButton(refresh) { Icon(Icons.Default.Refresh, tr(R.string.refresh)) }
        }
        content()
    }
}

@Composable
fun ScrollPage(
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(10.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
        verticalArrangement = verticalArrangement, content = content,
    )
}

@Composable
fun Panel(color: Color = Color.White, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(), color = color, shape = RoundedCornerShape(20.dp),
        border = if (color == Color.White) BorderStroke(1.dp, Line) else null,
    ) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
fun Heading(text: String) = Text(text, style = MaterialTheme.typography.titleMedium)

@Composable
fun Hint(text: String) = Text(text, color = Quiet, style = MaterialTheme.typography.bodyMedium)

@Composable
fun Problem(@StringRes message: Int) =
    Text(tr(message), color = Berry, style = MaterialTheme.typography.bodyMedium)

@Composable
fun Action(@StringRes label: Int, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 54.dp), enabled = enabled,
        shape = RoundedCornerShape(16.dp)) { Text(tr(label)) }
}

@Composable
fun NumberField(
    value: String, onChange: (String) -> Unit, label: String, tag: String,
    modifier: Modifier = Modifier, error: Boolean = false, enabled: Boolean = true,
) {
    OutlinedTextField(
        value, onChange, modifier.testTag(tag), enabled = enabled, label = { Text(label) },
        isError = error, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        textStyle = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Ltr),
        shape = RoundedCornerShape(15.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = Color.White, focusedContainerColor = Color.White,
            unfocusedBorderColor = Color(0xFF92AFA6),
        ),
    )
}

@Composable
fun Identity(person: Student) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(44.dp).background(Mint, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            Text(person.name.take(1), style = MaterialTheme.typography.titleLarge, color = Pine)
        }
        Column {
            Heading(person.name)
            Hint(tr(R.string.student_id, person.studentId.ltr()))
        }
    }
}

@Composable
fun Status(@StringRes text: Int, tone: Reply) {
    val (bg, fg) = when (tone) {
        Reply.PENDING -> Sand to Ochre
        Reply.REJECTED -> Rose to Berry
        Reply.ACCEPTED -> Mint to Pine
    }
    Surface(shape = RoundedCornerShape(12.dp), color = bg) {
        Text(tr(text), Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            color = fg, style = MaterialTheme.typography.labelMedium)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Totals(counts: Counts) {
    when (counts.summary) {
        Summary.ALL_ACCEPTED -> Status(R.string.all_accepted, Reply.ACCEPTED)
        Summary.WAITING -> Status(R.string.waiting, Reply.PENDING)
        Summary.HAS_REJECTION -> Status(R.string.has_rejection, Reply.REJECTED)
    }
    LinearProgressIndicator(
        progress = { counts.answered.toFloat() / counts.guests },
        modifier = Modifier.fillMaxWidth().height(7.dp), color = Pine, trackColor = Line,
    )
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Hint(tr(R.string.answered, counts.answered.fa(), counts.guests.fa()))
        Hint(tr(R.string.count_accepted, counts.accepted.fa(), counts.guests.fa()))
    }
}

@Composable
fun <T> Content(model: ReaderModel<T>, render: @Composable (T) -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    when (val result = state) {
        Load.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        Load.Failed -> Panel {
            Problem(R.string.load_failed)
            Action(R.string.retry, onClick = model::refresh)
        }
        is Load.Data -> render(result.value)
    }
}
