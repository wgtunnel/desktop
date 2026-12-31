package com.zaneschepke.wireguardautotunnel.desktop.screenshots

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.dokar.sonner.rememberToasterState
import com.zaneschepke.wireguardautotunnel.client.data.AppDatabase
import com.zaneschepke.wireguardautotunnel.client.di.databaseModule
import com.zaneschepke.wireguardautotunnel.client.di.serviceModule
import com.zaneschepke.wireguardautotunnel.client.domain.repository.TunnelRepository
import com.zaneschepke.wireguardautotunnel.client.service.BackendService
import com.zaneschepke.wireguardautotunnel.client.service.DaemonService
import com.zaneschepke.wireguardautotunnel.client.service.TunnelService
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.auto_tunnel
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.settings
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.tunnels
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.view_live_tunnel
import com.zaneschepke.wireguardautotunnel.core.crypto.Crypto
import com.zaneschepke.wireguardautotunnel.core.helper.FileSecretStore
import com.zaneschepke.wireguardautotunnel.core.profile.AppVariant
import com.zaneschepke.wireguardautotunnel.desktop.App
import com.zaneschepke.wireguardautotunnel.desktop.di.viewModelModule
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.WGTunnelTheme
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.AppViewModel
import java.io.File
import kotlin.test.Test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.junit.Assume.assumeTrue
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.binds
import org.koin.dsl.module
import org.orbitmvi.orbit.compose.collectAsState

/**
 * Renders the README and website screenshots from the app's real screens, with [DemoData] and a
 * [ScreenshotDaemon] in place of the daemon. Run with `./gradlew :composeApp:screenshots`, which
 * keeps the app's data in build/screenshots. Skipped by the normal test run.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class ScreenshotTest {

    @Test
    fun capture() {
        val outDir = System.getProperty("screenshots.out")?.let(::File)
        assumeTrue(outDir != null)
        // Only Linux honors the data directory the task sets, elsewhere this would use a real
        // install
        assumeTrue(System.getProperty("os.name").startsWith("Linux"))
        outDir!!

        val shots = mutableMapOf<String, ByteArray>()
        // The app reads the file store first, so it never asks the keyring for this key
        FileSecretStore.put(
            AppVariant.current.keyringService,
            AppDatabase.DB_SECRET_KEY,
            Crypto.generateRandomBase64EncodedAesKey(),
        )
        val daemon = ScreenshotDaemon()
        // There is no Swing event thread here, and lifecycles insist on running on the main one
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val koin = startKoin {
            modules(
                databaseModule,
                serviceModule("screenshots"),
                viewModelModule,
                module {
                    single { daemon } binds
                        arrayOf(
                            DaemonService::class,
                            BackendService::class,
                            TunnelService::class,
                        )
                },
            )
        }
            .koin
        try {
            val home = runBlocking {
                DemoData.seed(koin)
                koin.get<TunnelRepository>().getTunnelByName(DemoData.CONNECTED_TUNNEL)!!
            }

            runSkikoComposeUiTest(
                size = Size(WIDTH * SCALE, HEIGHT * SCALE),
                density = Density(SCALE),
            ) {
                setContent {
                    val owner =
                        object : ViewModelStoreOwner {
                            override val viewModelStore = ViewModelStore()
                        }
                    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                        val viewModel: AppViewModel = koinViewModel()
                        val uiState by viewModel.collectAsState()
                        WGTunnelTheme(uiState.themeConfig) {
                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                color = MaterialTheme.colorScheme.background,
                            ) {
                                if (uiState.isLoaded)
                                    App(uiState, viewModel, rememberToasterState())
                            }
                        }
                    }
                }

                fun capture(name: String) {
                    settle()
                    shots[name] = png()
                }

                waitUntil(timeoutMillis = 30_000) {
                    onAllNodesWithText(DemoData.CONNECTED_TUNNEL).fetchSemanticsNodes().isNotEmpty()
                }
                // Sent once the list is up, like the daemon's regular stats updates, as the list
                // only
                // takes statuses that arrive after its tunnels have loaded
                daemon.status.value = DemoData.connected(home)
                capture("1_tunnels")

                clickText(DemoData.CONNECTED_TUNNEL)
                capture("2_tunnel_settings")

                clickText(string(Res.string.view_live_tunnel))
                capture("3_live_tunnel")

                clickText(string(Res.string.tunnels))
                clickText(string(Res.string.auto_tunnel))
                capture("4_auto_tunnel")

                clickText(string(Res.string.settings))
                capture("5_settings")
            }
        } finally {
            stopKoin()
            Dispatchers.resetMain()
        }

        outDir.mkdirs()
        outDir.listFiles { f -> f.extension == "png" }?.forEach { it.delete() }
        shots.forEach { (name, png) -> File(outDir, "$name.png").writeBytes(png) }
    }

    private fun SkikoComposeUiTest.clickText(text: String) {
        waitUntil(timeoutMillis = 10_000) {
            onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
        onAllNodesWithText(text).onFirst().performClick()
        // Out of the way, so the captures don't show hover highlights
        onRoot().performMouseInput { moveTo(Offset(1f, 1f)) }
        settle()
    }

    // Screens load from the database and animate in, so give them real time to finish
    private fun SkikoComposeUiTest.settle() {
        repeat(SETTLE_FRAMES) {
            Thread.sleep(FRAME_MILLIS)
            mainClock.advanceTimeBy(FRAME_MILLIS)
        }
        waitForIdle()
    }

    private fun SkikoComposeUiTest.png(): ByteArray {
        val bitmap = onRoot().captureToImage().asSkiaBitmap()
        return Image.makeFromBitmap(bitmap).encodeToData(EncodedImageFormat.PNG)!!.bytes
    }

    private fun string(res: StringResource) = runBlocking { getString(res) }

    private companion object {
        const val WIDTH = 1100f
        const val HEIGHT = 720f
        const val SCALE = 2f
        const val FRAME_MILLIS = 16L
        const val SETTLE_FRAMES = 90
    }
}
