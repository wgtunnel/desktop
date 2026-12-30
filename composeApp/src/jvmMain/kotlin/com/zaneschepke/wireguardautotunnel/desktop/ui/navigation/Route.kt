package com.zaneschepke.wireguardautotunnel.desktop.ui.navigation

import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.*
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.picker.TunnelPickerKind
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import org.jetbrains.compose.resources.StringResource

@Keep
@Serializable
sealed class Route : NavKey {

    @Keep @Serializable data object Support : Route()

    @Keep @Serializable data object License : Route()

    @Keep @Serializable data object Logs : Route()

    @Keep @Serializable data object Appearance : Route()

    @Keep @Serializable data object Display : Route()

    @Keep @Serializable data object TunnelDetails : Route()

    @Keep @Serializable data object Language : Route()

    @Keep @Serializable data object Tunnels : Route()

    @Keep @Serializable data class Tunnel(val id: Long) : Route()

    @Keep @Serializable data class Config(val id: Long) : Route()

    @Keep @Serializable data class LiveConfig(val id: Long) : Route()

    @Keep @Serializable data class Failover(val id: Long) : Route()

    @Keep @Serializable data class AppSplit(val id: Long) : Route()

    @Keep @Serializable data object GlobalAppSplit : Route()

    @Keep @Serializable data object BlockedApps : Route()

    @Keep
    @Serializable
    data class TunnelPicker(val kind: TunnelPickerKind, val id: Long? = null) : Route()

    @Keep @Serializable data class WifiRules(val id: Long) : Route()

    @Keep @Serializable data object Settings : Route()

    @Keep @Serializable data object MonitoringAndRecovery : Route()

    @Keep @Serializable data object Dns : Route()

    @Keep @Serializable data object Advanced : Route()

    @Keep @Serializable data object GlobalAmnezia : Route()

    @Keep @Serializable data object ProxySettings : Route()

    @Keep @Serializable data object Startup : Route()

    @Keep @Serializable data object AutoTunnel : Route()

    @Keep @Serializable data object WifiPreferences : Route()

    @Keep @Serializable data object Donate : Route()

    @Keep @Serializable data object Addresses : Route()
}

enum class Tab(
    val startRoute: Route,
    val titleRes: StringResource,
    val activeIcon: ImageVector,
    val index: Int,
) {
    TUNNELS(Route.Tunnels, Res.string.tunnels, Icons.Filled.Home, 0),
    AUTOTUNNEL(Route.AutoTunnel, Res.string.auto_tunnel, Icons.Filled.Bolt, 1),
    SETTINGS(
        Route.Settings,
        Res.string.settings,
        Icons.Filled.Settings,
        2,
    ),
    SUPPORT(
        Route.Support,
        Res.string.support,
        Icons.Filled.QuestionMark,
        3,
    );

    companion object {
        fun fromRoute(route: Route): Tab =
            when (route) {
                is Route.Tunnels,
                is Route.Tunnel,
                is Route.Config,
                is Route.LiveConfig,
                is Route.Failover,
                is Route.AppSplit -> TUNNELS
                is Route.TunnelPicker -> if (route.kind.isAutoTunnel) AUTOTUNNEL else TUNNELS
                is Route.AutoTunnel,
                Route.WifiPreferences,
                is Route.WifiRules -> AUTOTUNNEL
                is Route.Settings,
                Route.MonitoringAndRecovery,
                Route.Dns,
                Route.Advanced,
                Route.GlobalAmnezia,
                Route.GlobalAppSplit,
                Route.BlockedApps,
                Route.ProxySettings,
                Route.Appearance,
                Route.Display,
                Route.TunnelDetails,
                Route.Language,
                Route.Logs,
                Route.Startup -> SETTINGS
                is Route.Support,
                Route.License,
                Route.Donate,
                Route.Addresses -> SUPPORT
            }
    }
}

fun routeSerializersModule(): SerializersModule = SerializersModule {
    polymorphic(NavKey::class) {
        subclass(Route.Support::class, Route.Support.serializer())
        subclass(Route.License::class, Route.License.serializer())
        subclass(Route.Logs::class, Route.Logs.serializer())
        subclass(Route.Appearance::class, Route.Appearance.serializer())
        subclass(Route.Display::class, Route.Display.serializer())
        subclass(Route.TunnelDetails::class, Route.TunnelDetails.serializer())
        subclass(Route.Language::class, Route.Language.serializer())
        subclass(Route.Tunnels::class, Route.Tunnels.serializer())
        subclass(Route.Tunnel::class, Route.Tunnel.serializer())
        subclass(Route.Config::class, Route.Config.serializer())
        subclass(Route.LiveConfig::class, Route.LiveConfig.serializer())
        subclass(Route.Failover::class, Route.Failover.serializer())
        subclass(Route.AppSplit::class, Route.AppSplit.serializer())
        subclass(Route.GlobalAppSplit::class, Route.GlobalAppSplit.serializer())
        subclass(Route.BlockedApps::class, Route.BlockedApps.serializer())
        subclass(Route.TunnelPicker::class, Route.TunnelPicker.serializer())
        subclass(Route.WifiRules::class, Route.WifiRules.serializer())
        subclass(Route.Settings::class, Route.Settings.serializer())
        subclass(Route.MonitoringAndRecovery::class, Route.MonitoringAndRecovery.serializer())
        subclass(Route.Dns::class, Route.Dns.serializer())
        subclass(Route.Advanced::class, Route.Advanced.serializer())
        subclass(Route.GlobalAmnezia::class, Route.GlobalAmnezia.serializer())
        subclass(Route.ProxySettings::class, Route.ProxySettings.serializer())
        subclass(Route.Startup::class, Route.Startup.serializer())
        subclass(Route.AutoTunnel::class, Route.AutoTunnel.serializer())
        subclass(Route.WifiPreferences::class, Route.WifiPreferences.serializer())
        subclass(Route.Donate::class, Route.Donate.serializer())
        subclass(Route.Addresses::class, Route.Addresses.serializer())
    }
}
