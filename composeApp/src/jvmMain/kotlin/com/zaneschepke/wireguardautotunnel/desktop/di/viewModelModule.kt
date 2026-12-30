package com.zaneschepke.wireguardautotunnel.desktop.di

import com.zaneschepke.wireguardautotunnel.desktop.service.DaemonRestarter
import com.zaneschepke.wireguardautotunnel.desktop.update.AppUpdater
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.AppListTarget
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.AppSplitViewModel
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.AppViewModel
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.AutoTunnelViewModel
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.BackupViewModel
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.DnsViewModel
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.GlobalAmneziaViewModel
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.LoggerViewModel
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.MonitoringViewModel
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.ProxyViewModel
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.SettingsViewModel
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.SupportViewModel
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.TunnelPickerViewModel
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.TunnelViewModel
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.TunnelsViewModel
import com.zaneschepke.wireguardautotunnel.desktop.wifi.MacWifiNameCoordinator
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val viewModelModule = module {
    single { AppUpdater() }
    singleOf(::DaemonRestarter)
    // Created at startup so the permission card follows the helper while the window is hidden.
    single(createdAtStart = true) { MacWifiNameCoordinator(scope = get(), daemonService = get()) }
    viewModelOf(::AppViewModel)
    viewModelOf(::TunnelsViewModel)
    viewModelOf(::TunnelPickerViewModel)
    viewModel { [id: Long] -> TunnelViewModel(get(), get(), get(), get(), get(), get(), get(), id) }
    viewModelOf(::GlobalAmneziaViewModel)
    viewModel { [target: AppListTarget] -> AppSplitViewModel(get(), get(), get(), target) }
    viewModelOf(::SettingsViewModel)
    viewModelOf(::BackupViewModel)
    viewModelOf(::DnsViewModel)
    viewModelOf(::ProxyViewModel)
    viewModelOf(::MonitoringViewModel)
    viewModelOf(::SupportViewModel)
    viewModelOf(::AutoTunnelViewModel)
    viewModelOf(::LoggerViewModel)
}
