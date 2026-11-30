package com.duoc.evpanalsuitemobile.repository

import com.duoc.evpanalsuitemobile.data.remote.TicketsApiService
import com.duoc.evpanalsuitemobile.failedResponse
import com.duoc.evpanalsuitemobile.fakeTicket
import com.duoc.evpanalsuitemobile.fakeUser
import com.duoc.evpanalsuitemobile.model.Priority
import com.duoc.evpanalsuitemobile.model.Role
import com.duoc.evpanalsuitemobile.model.TicketComment
import com.duoc.evpanalsuitemobile.model.TicketStatus
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

// El servicio de tickets se reemplaza por uno falso (mockk)
class TicketRepositoryTest {

    private val api = mockk<TicketsApiService>()
    private val repository = TicketRepository(api)
    private val admin = fakeUser(4, Role.ADMIN)
    private val requester = fakeUser(1, Role.REQUESTER)

    // Carga dos tickets para empezar cada prueba
    private suspend fun cargarTickets() {
        coEvery { api.getTickets() } returns listOf(fakeTicket(1), fakeTicket(2))
        repository.refresh()
    }

    @Test
    fun refreshGuardaLosTicketsDelServidor() = runTest {
        cargarTickets()

        repository.tickets.value shouldHaveSize 2
    }

    @Test
    fun createAgregaElTicketConElIdDelServidor() = runTest {
        cargarTickets()
        coEvery { api.createTicket(any()) } returns fakeTicket(300)

        val created = repository.create(
            title = "Caja sin conexion",
            description = "No abre el sistema de ventas",
            category = "Infraestructura",
            priority = Priority.HIGH,
            branch = "Tienda Centro",
            requester = requester
        )

        created.id shouldBe 300
        repository.tickets.value shouldHaveSize 3
    }

    @Test
    fun updateStatusReemplazaElTicket() = runTest {
        cargarTickets()
        coEvery { api.changeStatus(1, any()) } returns fakeTicket(1, status = TicketStatus.RESOLVED)

        repository.updateStatus(1, TicketStatus.RESOLVED, admin)

        repository.tickets.value.first { it.id == 1 }.status shouldBe TicketStatus.RESOLVED
        repository.tickets.value.first { it.id == 2 }.status shouldBe TicketStatus.OPEN
    }

    @Test
    fun assignGuardaElResponsable() = runTest {
        cargarTickets()
        coEvery { api.assign(2, any()) } returns fakeTicket(2, assigneeId = 7)

        repository.assign(2, fakeUser(7, Role.RESOLVER), admin)

        repository.tickets.value.first { it.id == 2 }.assigneeId shouldBe 7
    }

    @Test
    fun addCommentGuardaElComentario() = runTest {
        cargarTickets()
        val comment = TicketComment(authorId = 4, text = "Revisando", createdAt = "2026-11-01 11:00", id = 5)
        coEvery { api.addComment(1, any()) } returns fakeTicket(1, comments = listOf(comment))

        repository.addComment(1, "Revisando", admin)

        repository.tickets.value.first { it.id == 1 }.comments shouldHaveSize 1
    }

    @Test
    fun deleteCommentActualizaElTicket() = runTest {
        cargarTickets()
        coEvery { api.deleteComment(1, 5, 4) } returns fakeTicket(1, comments = emptyList())

        repository.deleteComment(1, 5, admin)

        repository.tickets.value.first { it.id == 1 }.comments shouldHaveSize 0
    }

    @Test
    fun deleteTicketLoQuitaDeLaLista() = runTest {
        cargarTickets()
        coEvery { api.deleteTicket(1, 4) } returns Response.success(Unit)

        repository.deleteTicket(1, admin)

        repository.tickets.value.map { it.id } shouldBe listOf(2)
    }

    @Test
    fun deleteTicketConErrorLanzaExcepcionYNoBorra() = runTest {
        cargarTickets()
        coEvery { api.deleteTicket(1, 1) } returns
            failedResponse(403, """{"message":"Solo el administrador puede eliminar tickets"}""")

        shouldThrow<HttpException> {
            repository.deleteTicket(1, requester)
        }

        repository.tickets.value shouldHaveSize 2
    }
}
