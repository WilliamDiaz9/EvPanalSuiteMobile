package com.duoc.evpanalsuitemobile.viewmodel

import com.duoc.evpanalsuitemobile.MainDispatcherRule
import com.duoc.evpanalsuitemobile.data.remote.TicketsApiService
import com.duoc.evpanalsuitemobile.data.remote.UsersApiService
import com.duoc.evpanalsuitemobile.failedResponse
import com.duoc.evpanalsuitemobile.fakeTicket
import com.duoc.evpanalsuitemobile.fakeUser
import com.duoc.evpanalsuitemobile.model.Role
import com.duoc.evpanalsuitemobile.model.TicketComment
import com.duoc.evpanalsuitemobile.model.TicketStatus
import com.duoc.evpanalsuitemobile.repository.AuthRepository
import com.duoc.evpanalsuitemobile.repository.TicketRepository
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.mockk.coEvery
import io.mockk.mockk
import java.io.IOException
import org.junit.Rule
import org.junit.Test
import retrofit2.Response

// Se usan los repositorios reales, pero con los servicios de internet falsos
class TicketViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val ticketsApi = mockk<TicketsApiService>()
    private val usersApi = mockk<UsersApiService>()
    // by lazy: el ViewModel se crea dentro de cada test, cuando la regla ya preparo el hilo de prueba
    private val viewModel by lazy { TicketViewModel(TicketRepository(ticketsApi), AuthRepository(usersApi)) }

    private val requester = fakeUser(1, Role.REQUESTER, "Benjamin")
    private val resolver = fakeUser(2, Role.RESOLVER, "Joaquin")
    private val admin = fakeUser(4, Role.ADMIN, "Axel")

    // Deja listos los datos que devolveria el servidor
    private fun servidorConDatos() {
        coEvery { usersApi.getUsers() } returns listOf(requester, resolver, admin)
        coEvery { ticketsApi.getTickets() } returns listOf(fakeTicket(1), fakeTicket(2))
    }

    @Test
    fun refreshCargaUsuariosYTickets() {
        servidorConDatos()

        viewModel.refresh()

        viewModel.users.value shouldHaveSize 3
        viewModel.tickets.value shouldHaveSize 2
    }

    @Test
    fun resolversSoloTieneUsuariosResolutor() {
        servidorConDatos()

        viewModel.refresh()

        viewModel.resolvers.value shouldBe listOf(resolver)
    }

    @Test
    fun userNameDevuelveElNombreOSinAsignar() {
        servidorConDatos()
        viewModel.refresh()

        viewModel.userName(2) shouldBe "Joaquin"
        viewModel.userName(null) shouldBe "Sin asignar"
        viewModel.userName(99) shouldBe "Sin asignar"
    }

    @Test
    fun siElServidorFallaSeGuardaUnMensaje() {
        coEvery { usersApi.getUsers() } returns emptyList()
        coEvery { ticketsApi.getTickets() } throws IOException("sin red")

        viewModel.refresh()

        viewModel.message.value.shouldNotBeNull() shouldContain "No se pudo conectar"
    }

    @Test
    fun clearMessageBorraElMensaje() {
        coEvery { usersApi.getUsers() } returns emptyList()
        coEvery { ticketsApi.getTickets() } throws IOException("sin red")
        viewModel.refresh()

        viewModel.clearMessage()

        viewModel.message.value.shouldBeNull()
    }

    @Test
    fun updateStatusCambiaElEstadoDelTicket() {
        servidorConDatos()
        viewModel.refresh()
        coEvery { ticketsApi.changeStatus(1, any()) } returns fakeTicket(1, status = TicketStatus.IN_PROGRESS)

        viewModel.updateStatus(1, TicketStatus.IN_PROGRESS, admin)

        viewModel.tickets.value.first { it.id == 1 }.status shouldBe TicketStatus.IN_PROGRESS
    }

    @Test
    fun assignGuardaElResponsable() {
        servidorConDatos()
        viewModel.refresh()
        coEvery { ticketsApi.assign(1, any()) } returns fakeTicket(1, assigneeId = 2)

        viewModel.assign(1, resolver, admin)

        viewModel.tickets.value.first { it.id == 1 }.assigneeId shouldBe 2
    }

    @Test
    fun addCommentAgregaElComentario() {
        servidorConDatos()
        viewModel.refresh()
        val comment = TicketComment(authorId = 4, text = "Revisando", createdAt = "2026-11-01 11:00", id = 5)
        coEvery { ticketsApi.addComment(1, any()) } returns fakeTicket(1, comments = listOf(comment))

        viewModel.addComment(1, "Revisando", admin)

        viewModel.tickets.value.first { it.id == 1 }.comments shouldHaveSize 1
    }

    @Test
    fun deleteCommentQuitaElComentario() {
        servidorConDatos()
        viewModel.refresh()
        coEvery { ticketsApi.deleteComment(1, 5, 4) } returns fakeTicket(1, comments = emptyList())

        viewModel.deleteComment(1, 5, admin)

        viewModel.tickets.value.first { it.id == 1 }.comments shouldHaveSize 0
    }

    @Test
    fun deleteTicketLlamaAOnDoneSoloSiSeElimino() {
        servidorConDatos()
        viewModel.refresh()
        coEvery { ticketsApi.deleteTicket(1, 4) } returns Response.success(Unit)
        var terminado = false

        viewModel.deleteTicket(1, admin) { terminado = true }

        terminado shouldBe true
        viewModel.tickets.value shouldHaveSize 1
    }

    @Test
    fun deleteTicketConErrorMuestraMensajeYNoLlamaAOnDone() {
        servidorConDatos()
        viewModel.refresh()
        coEvery { ticketsApi.deleteTicket(1, 1) } returns
            failedResponse(403, """{"message":"Solo el administrador puede eliminar tickets"}""")
        var terminado = false

        viewModel.deleteTicket(1, requester) { terminado = true }

        terminado shouldBe false
        viewModel.message.value shouldBe "Solo el administrador puede eliminar tickets"
        viewModel.tickets.value shouldHaveSize 2
    }
}
