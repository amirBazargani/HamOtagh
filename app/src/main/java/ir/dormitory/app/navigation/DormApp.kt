package ir.dormitory.app.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.*
import androidx.navigation.compose.*
import ir.dormitory.app.domain.*
import ir.dormitory.app.BuildConfig
import ir.dormitory.app.ui.Wash
import ir.dormitory.app.ui.screens.*
import ir.dormitory.app.ui.viewmodel.*

@Composable
fun DormApp(accounts: AccountStore, demo: List<Student>) {
    val model = viewModel { AccountModel(accounts) }
    val state by model.state.collectAsStateWithLifecycle()
    Surface(Modifier.fillMaxSize(), color = Wash) {
        Box(Modifier.safeDrawingPadding().imePadding(), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = 620.dp).fillMaxSize().padding(horizontal = 18.dp, vertical = 6.dp)) {
                val session = state.session
                if (session == null) {
                    if (BuildConfig.DORM_API.isBlank()) LoginScreen(state, demo, model)
                    else UniversityLogin(state, model)
                }
                else key(session.key) { SignedIn(session.repository, model::logout) }
            }
        }
    }
}

@Composable
private fun SignedIn(repo: DormRepository, logout: () -> Unit) {
    val navigation = rememberNavController()
    val back: () -> Unit = { navigation.navigateUp() }
    val create: () -> Unit = { navigation.navigate("create") { launchSingleTop = true } }
    NavHost(navigation, startDestination = "home") {
        composable("home") {
            HomeScreen(
                repo.user, create, { navigation.navigate("inbox") }, { navigation.navigate("mine") },
                logout = {
                    navigation.popBackStack("home", inclusive = true)
                    logout()
                },
            )
        }
        composable("create") {
            CreateScreen(viewModel { CreateModel(repo) }, back) { id ->
                navigation.navigate("details/$id") { popUpTo("create") { inclusive = true } }
            }
        }
        composable("inbox") { InboxScreen(viewModel { InboxModel(repo) }, back) }
        composable("mine") {
            MineScreen(viewModel { ReaderModel(repo::mine) }, back, create) { id ->
                navigation.navigate("details/$id")
            }
        }
        composable("details/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) {
            val id = it.arguments?.getLong("id") ?: -1
            DetailsScreen(viewModel { ReaderModel { repo.details(id) } }, back)
        }
    }
}
