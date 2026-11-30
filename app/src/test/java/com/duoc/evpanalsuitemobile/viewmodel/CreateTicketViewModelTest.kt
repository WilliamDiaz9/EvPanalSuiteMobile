package com.duoc.evpanalsuitemobile.viewmodel

import com.duoc.evpanalsuitemobile.MainDispatcherRule
import com.duoc.evpanalsuitemobile.data.remote.TicketsApiService
import com.duoc.evpanalsuitemobile.fakeTicket
import com.duoc.evpanalsuitemobile.fakeUser
import com.duoc.evpanalsuitemobile.httpError
import com.duoc.evpanalsuitemobile.model.Priority
import com.duoc.evpanalsuitemobile.model.Role
import com.duoc.evpanalsuitemobile.repository.TicketRepository
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import org.junit.Rule
import org.junit.Test

class CreateTicketViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val api = mockk<TicketsApiService>()
    // by lazy: el ViewModel se crea dentro de cada test, cuando la regla ya preparo el hilo de prueba
    private val viewModel by lazy { CreateTicketViewModel(TicketRepository(api)) }
    private val requester = fakeUser(1, Role.REQUESTER)

    // Llena el formulario con datos validos
    private fun llenarFormulario() {
        viewModel.onTitleChange("Caja sin conexion")
        viewModel.onDescriptionChange("La caja 3 no abre el sistema de ventas")
        viewModel.onCategoryChange("Infraestructura")
        viewModel.onBranchChange("Tienda Centro")
        viewModel.onPriorityChange(Priority.HIGH)
    }

    @Test
    fun hayCategoriasYSucursalesParaElegir() {
        viewModel.categories.shouldNotBeEmpty()
        viewModel.branches.shouldNotBeEmpty()
    }

    @Test
    fun loscamposGuardanLoQueSeEscribe() {
        llenarFormulario()

        val state = viewModel.uiState.value
        state.title shouldBe "Caja sin conexion"
        state.category shouldBe "Infraestructura"
        state.branch shouldBe "Tienda Centro"
        state.priority shouldBe Priority.HIGH
    }

    @Test
    fun formularioVacioMuestraTodosLosErrores() {
        viewModel.submit(requester) { }

        val state = viewModel.uiState.value
        state.titleError.shouldNotBeNull()
        state.descriptionError.shouldNotBeNull()
        state.categoryError.shouldNotBeNull()
        state.branchError.shouldNotBeNull()
        coVerify(exactly = 0) { api.createTicket(any()) }
    }

    @Test
    fun tituloMuyCortoEsInvalido() {
        llenarFormulario()
        viewModel.onTitleChange("Hola")

        viewModel.submit(requester) { }

        viewModel.uiState.value.titleError shouldBe "El título debe tener al menos 5 caracteres"
        coVerify(exactly = 0) { api.createTicket(any()) }
    }

    @Test
    fun descripcionMuyCortaEsInvalida() {
        llenarFormulario()
        viewModel.onDescriptionChange("corta")

        viewModel.submit(requester) { }

        viewModel.uiState.value.descriptionError shouldBe "La descripción debe tener al menos 10 caracteres"
    }

    @Test
    fun escribirEnUnCampoLimpiaSuError() {
        viewModel.submit(requester) { }

        viewModel.onTitleChange("Nuevo titulo")
        viewModel.onDescriptionChange("Nueva descripcion larga")
        viewModel.onCategoryChange("Software")
        viewModel.onBranchChange("Tienda Sur")

        val state = viewModel.uiState.value
        state.titleError.shouldBeNull()
        state.descriptionError.shouldBeNull()
        state.categoryError.shouldBeNull()
        state.branchError.shouldBeNull()
    }

    @Test
    fun ticketValidoSeCreaYAvisaConSuId() {
        coEvery { api.createTicket(any()) } returns fakeTicket(300)
        llenarFormulario()
        var idCreado = -1

        viewModel.submit(requester) { idCreado = it }

        idCreado shouldBe 300
        // El formulario queda vacio para el siguiente ticket
        viewModel.uiState.value.title shouldBe ""
        viewModel.uiState.value.isSubmitting shouldBe false
    }

    @Test
    fun siElServidorRechazaSeMuestraElError() {
        coEvery { api.createTicket(any()) } throws httpError(400, """{"message":"Datos invalidos"}""")
        llenarFormulario()
        var idCreado = -1

        viewModel.submit(requester) { idCreado = it }

        idCreado shouldBe -1
        viewModel.uiState.value.submitError shouldBe "Datos invalidos"
        viewModel.uiState.value.isSubmitting shouldBe false
    }

    @Test
    fun resetVaciaElFormulario() {
        llenarFormulario()

        viewModel.reset()

        viewModel.uiState.value.title shouldBe ""
        viewModel.uiState.value.category shouldBe ""
    }
}
