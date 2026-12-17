package ir.dormitory.app

import android.app.Application
import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.setContent
import androidx.room.Room
import ir.dormitory.app.data.local.*
import ir.dormitory.app.data.repository.LocalAccounts
import ir.dormitory.app.navigation.DormApp
import ir.dormitory.app.ui.DormTheme

class DormApplication : Application() {
    val accounts by lazy {
        LocalAccounts(Room.databaseBuilder(this, DormDatabase::class.java, "dormitory.db").build())
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val accounts = (application as DormApplication).accounts
        setContent { DormTheme { DormApp(accounts, demoStudents) } }
    }
}
