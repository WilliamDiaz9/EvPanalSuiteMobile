package com.duoc.evpanalsuitemobile.model

import com.duoc.evpanalsuitemobile.fakeTicket
import com.duoc.evpanalsuitemobile.fakeUser
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.junit.Test

// Esta clase prueba los permisos de cada rol (que puede hacer cada usuario).
// Cada funcion con @Test es una prueba. "shouldBe" significa "debe ser igual a":
// si el resultado real no es el esperado, la prueba falla.
class PermissionsTest {

    // Creamos un usuario falso de cada rol para usarlo en las pruebas

    private val requester = fakeUser(1, Role.REQUESTER)
    private val resolver = fakeUser(2, Role.RESOLVER)
    private val supervisor = fakeUser(3, Role.SUPERVISOR)
    private val admin = fakeUser(4, Role.ADMIN)

    // Solo el Solicitante y el Supervisor pueden crear tickets
    @Test
    fun soloSolicitanteYSupervisorCreanTickets() {
        Role.REQUESTER.canCreateTicket() shouldBe true
        Role.SUPERVISOR.canCreateTicket() shouldBe true
        Role.RESOLVER.canCreateTicket() shouldBe false
        Role.ADMIN.canCreateTicket() shouldBe false
    }

    // Solo el Supervisor y el Admin pueden ver el panel (dashboard)
    @Test
    fun soloSupervisorYAdminVenElPanel() {
        Role.SUPERVISOR.canViewDashboard() shouldBe true
        Role.ADMIN.canViewDashboard() shouldBe true
        Role.REQUESTER.canViewDashboard() shouldBe false
        Role.RESOLVER.canViewDashboard() shouldBe false
    }

    // Solo el Supervisor y el Admin pueden asignar un ticket a alguien
    @Test
    fun soloSupervisorYAdminAsignan() {
        Role.SUPERVISOR.canAssign() shouldBe true
        Role.ADMIN.canAssign() shouldBe true
        Role.REQUESTER.canAssign() shouldBe false
        Role.RESOLVER.canAssign() shouldBe false
    }

    // Solo el Admin puede eliminar tickets
    @Test
    fun soloElAdminEliminaTickets() {
        Role.ADMIN.canDeleteTicket() shouldBe true
        Role.SUPERVISOR.canDeleteTicket() shouldBe false
        Role.RESOLVER.canDeleteTicket() shouldBe false
        Role.REQUESTER.canDeleteTicket() shouldBe false
    }

    // Un comentario lo puede borrar el Admin, el Supervisor o quien lo escribio
    @Test
    fun comentariosLosEliminanAdminSupervisorOElAutor() {
        // este comentario lo escribio el usuario con id 1 (el solicitante)
        val comment = TicketComment(authorId = 1, text = "Hola", createdAt = "2026-11-01 10:00", id = 7)

        admin.canDeleteComment(comment) shouldBe true
        supervisor.canDeleteComment(comment) shouldBe true
        requester.canDeleteComment(comment) shouldBe true // es el autor
        resolver.canDeleteComment(comment) shouldBe false
    }

    // El Solicitante solo ve los tickets que creo el
    @Test
    fun solicitanteSoloVeSusTickets() {
        requester.canView(fakeTicket(1, requesterId = 1)) shouldBe true
        requester.canView(fakeTicket(2, requesterId = 9)) shouldBe false
    }

    // El Resolutor ve los tickets asignados a el y los que no tienen responsable
    @Test
    fun resolutorVeLosSuyosYLosSinAsignar() {
        resolver.canView(fakeTicket(1, assigneeId = 2)) shouldBe true
        resolver.canView(fakeTicket(2, assigneeId = null)) shouldBe true
        resolver.canView(fakeTicket(3, assigneeId = 5)) shouldBe false
    }

    // El Supervisor y el Admin ven todos los tickets
    @Test
    fun supervisorYAdminVenTodo() {
        val ticket = fakeTicket(1, requesterId = 9, assigneeId = 5)

        supervisor.canView(ticket) shouldBe true
        admin.canView(ticket) shouldBe true
    }

    // Cambiar el estado: el Resolutor solo en sus tickets, Supervisor y Admin en todos
    @Test
    fun cambiarEstadoDependeDelRol() {
        // "ajeno" es un ticket asignado a otra persona
        val ticket = fakeTicket(1, assigneeId = 2)
        val ajeno = fakeTicket(2, assigneeId = 5)

        requester.canChangeStatus(ticket) shouldBe false
        resolver.canChangeStatus(ticket) shouldBe true
        resolver.canChangeStatus(ajeno) shouldBe false
        supervisor.canChangeStatus(ajeno) shouldBe true
        admin.canChangeStatus(ajeno) shouldBe true
    }

    // visibleTickets devuelve solo los tickets que ese usuario puede ver
    @Test
    fun visibleTicketsFiltraSegunElUsuario() {
        val tickets = listOf(
            fakeTicket(1, requesterId = 1),
            fakeTicket(2, requesterId = 9),
            fakeTicket(3, requesterId = 1)
        )

        requester.visibleTickets(tickets).map { it.id } shouldContainExactly listOf(1, 3)
        admin.visibleTickets(tickets).map { it.id } shouldContainExactly listOf(1, 2, 3)
    }

    // Cada rol tiene un nombre en español para mostrar en pantalla
    @Test
    fun cadaRolTieneSuEtiqueta() {
        Role.REQUESTER.label() shouldBe "Solicitante"
        Role.RESOLVER.label() shouldBe "Resolutor"
        Role.SUPERVISOR.label() shouldBe "Supervisor"
        Role.ADMIN.label() shouldBe "Admin"
    }
}
