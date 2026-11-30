package com.duoc.evpanalsuitemobile.viewmodel

import com.duoc.evpanalsuitemobile.MainDispatcherRule
import com.duoc.evpanalsuitemobile.data.remote.ProviderStatusApiService
import com.duoc.evpanalsuitemobile.data.remote.StatusInfo
import com.duoc.evpanalsuitemobile.data.remote.StatusResponse
import com.duoc.evpanalsuitemobile.model.Indicator
import com.duoc.evpanalsuitemobile.repository.ProviderStatusRepository
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import org.junit.Rule
import org.junit.Test

class ProviderStatusViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val api = mockk<ProviderStatusApiService>()

    @Test
    fun alCrearseCargaElEstadoDeLosProveedores() {
        coEvery { api.getStatus(any()) } returns StatusResponse(StatusInfo("none", "All Systems Operational"))

        val viewModel = ProviderStatusViewModel(ProviderStatusRepository(api))

        val state = viewModel.uiState.value
        state.isLoading shouldBe false
        state.items shouldHaveSize 3
        state.items.all { it.indicator == Indicator.GREEN } shouldBe true
    }

    @Test
    fun loadVuelveAConsultarYActualizaLosColores() {
        coEvery { api.getStatus(any()) } returns StatusResponse(StatusInfo("none", "All Systems Operational"))
        val viewModel = ProviderStatusViewModel(ProviderStatusRepository(api))

        coEvery { api.getStatus(any()) } returns StatusResponse(StatusInfo("major", "Major outage"))
        viewModel.load()

        viewModel.uiState.value.items.all { it.indicator == Indicator.RED } shouldBe true
    }
}
