package com.duoc.evpanalsuitemobile

import com.duoc.evpanalsuitemobile.model.Priority
import com.duoc.evpanalsuitemobile.model.Role
import com.duoc.evpanalsuitemobile.model.Ticket
import com.duoc.evpanalsuitemobile.model.TicketComment
import com.duoc.evpanalsuitemobile.model.TicketStatus
import com.duoc.evpanalsuitemobile.model.User
import io.mockk.every
import io.mockk.mockk
import okhttp3.ResponseBody
import retrofit2.HttpException
import retrofit2.Response

// Datos de ejemplo que usan varios tests

fun fakeUser(id: Int, role: Role, name: String = "Usuario $id") =
    User(id, "user$id", "1234", name, role)

fun fakeTicket(
    id: Int,
    requesterId: Int = 1,
    assigneeId: Int? = null,
    status: TicketStatus = TicketStatus.OPEN,
    comments: List<TicketComment> = emptyList()
) = Ticket(
    id = id,
    title = "Ticket $id",
    description = "Descripcion del ticket $id",
    flowType = "Soporte interno",
    category = "Infraestructura",
    priority = Priority.MEDIUM,
    status = status,
    createdAt = "2026-11-01 10:00",
    updatedAt = "2026-11-01 10:00",
    branch = "Tienda Centro",
    requesterId = requesterId,
    team = "Soporte",
    assigneeId = assigneeId,
    comments = comments
)

// Simula una respuesta de error del servidor (por ejemplo 403 o 400)
fun failedResponse(code: Int, body: String): Response<Unit> {
    val errorBody = mockk<ResponseBody>()
    every { errorBody.string() } returns body

    val response = mockk<Response<Unit>>()
    every { response.isSuccessful } returns false
    every { response.code() } returns code
    every { response.message() } returns "Error"
    every { response.errorBody() } returns errorBody
    return response
}

fun httpError(code: Int, body: String) = HttpException(failedResponse(code, body))
