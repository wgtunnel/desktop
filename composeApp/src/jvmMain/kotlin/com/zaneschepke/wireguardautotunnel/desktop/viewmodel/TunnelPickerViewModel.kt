package com.zaneschepke.wireguardautotunnel.desktop.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelConfig
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelGroup
import com.zaneschepke.wireguardautotunnel.client.domain.repository.TunnelGroupRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.TunnelRepository
import com.zaneschepke.wireguardautotunnel.desktop.ui.state.tunnelsInListOrder
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TunnelPickerViewModel(
    private val tunnelRepository: TunnelRepository,
    groupRepository: TunnelGroupRepository,
) : ViewModel() {

    data class Data(val tunnels: List<TunnelConfig>, val groups: List<TunnelGroup>)

    val data: StateFlow<Data?> =
        combine(tunnelRepository.userTunnelsFlow, groupRepository.flow) { tunnels, groups ->
                Data(tunnelsInListOrder(groups, tunnels), groups)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setEthernetTunnel(tunnel: TunnelConfig?) = viewModelScope.launch {
        tunnelRepository.updateEthernetTunnel(tunnel)
    }
}
