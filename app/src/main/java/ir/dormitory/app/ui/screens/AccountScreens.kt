package ir.dormitory.app.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.*
import androidx.compose.ui.res.stringResource as tr
import androidx.compose.ui.unit.dp
import ir.dormitory.app.R
import ir.dormitory.app.domain.Student
import ir.dormitory.app.ui.*
import ir.dormitory.app.ui.viewmodel.*

@Composable
fun LoginScreen(form: LoginState, model: AccountModel) {
    ScrollPage(verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
        Campus()
        Text(tr(R.string.login_title), style = MaterialTheme.typography.headlineMedium)
        Hint(tr(R.string.login_explain))
        NumberField(
            form.input, model::edit, tr(R.string.number), "login-id", Modifier.fillMaxWidth(),
            error = form.error != null, enabled = !form.busy,
        )
        when (form.error) {
            LoginError.NUMBER -> Problem(R.string.login_error)
            LoginError.CONNECTION -> Problem(R.string.load_failed)
            null -> Unit
        }
        Action(R.string.login, !form.busy, model::login)
        if (form.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}

@Composable
fun HomeScreen(user: Student, create: () -> Unit, inbox: () -> Unit, mine: () -> Unit, logout: () -> Unit) {
    ScrollPage {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.ic_home), null, Modifier.size(36.dp))
            Spacer(Modifier.width(10.dp))
            Text(tr(R.string.app_name), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            TextButton(logout) { Text(tr(R.string.logout), color = Berry) }
        }
        Panel(Pine) {
            Text(tr(R.string.welcome, user.name), color = Color.White, style = MaterialTheme.typography.headlineMedium)
            Text(tr(R.string.student_id, user.studentId.ltr()), color = Mint)
        }
        Destination(R.string.new_request, R.string.new_hint, Icons.Default.Add, Mint, Pine, create)
        Destination(R.string.inbox, R.string.inbox_hint, Icons.Default.Email, Sand, Ochre, inbox)
        Destination(R.string.mine, R.string.mine_hint, Icons.AutoMirrored.Filled.List,
            Color(0xFFE7EBFF), Color(0xFF404D90), mine)
        Hint(tr(R.string.scope_note))
    }
}

@Composable
private fun Destination(title: Int, hint: Int, icon: ImageVector, bg: Color, fg: Color, open: () -> Unit) {
    Surface(open, Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        color = Color.White, border = BorderStroke(1.dp, Line)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(48.dp).background(bg, RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = fg, modifier = Modifier.size(26.dp))
            }
            Column(Modifier.weight(1f)) {
                Heading(tr(title))
                Hint(tr(hint))
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Quiet)
        }
    }
}
