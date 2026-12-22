package com.lowkey.stickerstudio.ui.navigation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.room.Room
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.lowkey.stickerstudio.data.AppDatabase
import com.lowkey.stickerstudio.data.StickerRepository
import com.lowkey.stickerstudio.data.telegram.AndroidStickerDataLoader
import com.lowkey.stickerstudio.data.telegram.EncryptedTelegramTokenStore
import com.lowkey.stickerstudio.data.telegram.HttpTelegramBotApi
import com.lowkey.stickerstudio.data.telegram.TelegramPackPublisher
import com.lowkey.stickerstudio.ui.editor.EditorScreen
import com.lowkey.stickerstudio.ui.editor.EditorViewModel
import com.lowkey.stickerstudio.ui.editor.EditorViewModelFactory
import com.lowkey.stickerstudio.ui.home.HomeScreen
import com.lowkey.stickerstudio.ui.home.HomeViewModel
import com.lowkey.stickerstudio.ui.packs.PackDetailScreen
import com.lowkey.stickerstudio.ui.packs.PacksScreen
import com.lowkey.stickerstudio.ui.packs.PacksViewModel
import com.lowkey.stickerstudio.ui.packs.PacksViewModelFactory
import com.lowkey.stickerstudio.ui.packs.TelegramUploadViewModel
import com.lowkey.stickerstudio.ui.packs.TelegramUploadViewModelFactory
import com.lowkey.stickerstudio.ui.settings.SettingsScreen
import com.lowkey.stickerstudio.ui.settings.SettingsViewModel
import com.lowkey.stickerstudio.ui.settings.SettingsViewModelFactory

const val HOME_ROUTE = "home"
const val PACKS_ROUTE = "packs"
const val PACK_DETAIL_ROUTE = "packs/{packId}"
const val SETTINGS_ROUTE = "settings"
const val EDITOR_ROUTE = "editor/{stickerId}"

private data class BottomNavItem(
    val route: String,
    val icon: String,
    val label: String
)

private val BottomNavItems = listOf(
    BottomNavItem(HOME_ROUTE, "🏠", "Start"),
    BottomNavItem(PACKS_ROUTE, "📦", "Pakete"),
    BottomNavItem(SETTINGS_ROUTE, "⚙️", "Einst.")
)

fun editorRoute(stickerId: String): String = "editor/${Uri.encode(stickerId)}"
fun packDetailRoute(packId: String): String = "packs/${Uri.encode(packId)}"

internal fun pickedImageRoute(uri: Uri?): String? =
    uri?.let { editorRoute(it.toString()) }

@Composable
fun StickerStudioApp(
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    val packRepository = remember {
        val database = Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            "sticker-studio.db"
        ).build()
        StickerRepository(database.packDao(), database.stickerDao())
    }
    val packsViewModelFactory = remember { PacksViewModelFactory(packRepository, context) }
    val telegramTokenStore = remember { EncryptedTelegramTokenStore(context) }
    val telegramPublisher = remember {
        TelegramPackPublisher(
            api = HttpTelegramBotApi(),
            loader = AndroidStickerDataLoader(context)
        )
    }
    val settingsViewModelFactory = remember {
        SettingsViewModelFactory(telegramTokenStore)
    }
    val telegramUploadViewModelFactory = remember {
        TelegramUploadViewModelFactory(telegramPublisher, telegramTokenStore)
    }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                BottomNavItems.forEach { item ->
                    NavigationBarItem(
                        selected = currentRoute == item.route ||
                            (item.route == PACKS_ROUTE && currentRoute == PACK_DETAIL_ROUTE),
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Text(item.icon, fontSize = 20.sp) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = HOME_ROUTE,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(HOME_ROUTE) {
                val homeViewModel: HomeViewModel = viewModel()
                val photoPicker = rememberLauncherForActivityResult(
                    ActivityResultContracts.PickVisualMedia()
                ) { uri ->
                    pickedImageRoute(uri)?.let { route ->
                        navController.navigate(route)
                    }
                }
                HomeScreen(
                    onCreateSticker = {
                        photoPicker.launch(
                            PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageOnly
                            )
                        )
                    },
                    onNewPack = { navController.navigate(PACKS_ROUTE) },
                    recentStickers = homeViewModel.recentStickers,
                    onRecentStickerClick = { stickerId ->
                        navController.navigate(editorRoute(stickerId))
                    }
                )
            }
            composable(PACKS_ROUTE) {
                val packsViewModel: PacksViewModel = viewModel(
                    factory = packsViewModelFactory
                )
                PacksScreen(
                    viewModel = packsViewModel,
                    onPackClick = { pack ->
                        navController.navigate(packDetailRoute(pack.id))
                    }
                )
            }
            composable(PACK_DETAIL_ROUTE) { entry ->
                val packsViewModel: PacksViewModel = viewModel(
                    factory = packsViewModelFactory
                )
                val packId = entry.arguments?.getString("packId").orEmpty()
                val telegramUploadViewModel: TelegramUploadViewModel = viewModel(
                    key = "telegram-upload-$packId",
                    factory = telegramUploadViewModelFactory
                )
                PackDetailScreen(
                    viewModel = packsViewModel,
                    packId = packId,
                    onBack = { navController.popBackStack() },
                    telegramUploadViewModel = telegramUploadViewModel
                )
            }
            composable(SETTINGS_ROUTE) {
                val settingsViewModel: SettingsViewModel = viewModel(
                    factory = settingsViewModelFactory
                )
                SettingsScreen(settingsViewModel)
            }
            composable(EDITOR_ROUTE) { entry ->
                val stickerId = entry.arguments?.getString("stickerId").orEmpty()
                val editorViewModelFactory = remember(stickerId) {
                    EditorViewModelFactory(context, packRepository, stickerId)
                }
                val editorViewModel: EditorViewModel = viewModel(
                    key = "editor-$stickerId",
                    factory = editorViewModelFactory
                )
                val packsViewModel: PacksViewModel = viewModel(
                    factory = packsViewModelFactory
                )
                val packs by packsViewModel.packs.collectAsState(initial = emptyList())
                EditorScreen(
                    viewModel = editorViewModel,
                    packs = packs,
                    onAddToPack = { packId, emoji, uri ->
                        packsViewModel.addStickerToPack(
                            packId = packId,
                            filePath = uri.toString(),
                            emoji = emoji
                        )
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
fun PlaceholderScreen(
    title: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(title)
    }
}
