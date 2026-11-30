package com.duoc.evpanalsuitemobile.data.remote

import com.duoc.evpanalsuitemobile.httpError
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import java.io.IOException
import org.junit.Test

// Esta clase prueba que los errores tecnicos (de internet o del servidor)
// se conviertan en un mensaje simple que el usuario pueda entender.
// toUserMessage() es la funcion que hace esa conversion.
class ApiErrorsTest {

    // Si no hay conexion (IOException), se avisa que no se pudo conectar

    @Test
    fun sinConexionAvisaQueLosServiciosEstanApagados() {
        val message = IOException("timeout").toUserMessage()

        message shouldContain "No se pudo conectar con el servidor"
    }

    // Si el servidor responde con un error y un mensaje, mostramos ese mensaje
    @Test
    fun errorHttpMuestraElMensajeDelServidor() {
        // httpError crea un error HTTP falso (codigo 403 = sin permiso)
        val error = httpError(403, """{"message":"Solo el administrador puede eliminar tickets"}""")

        error.toUserMessage() shouldBe "Solo el administrador puede eliminar tickets"
    }

    // Si fallan varios campos del formulario, se juntan los mensajes en uno solo
    @Test
    fun errorDeValidacionUneLosMensajesDeCadaCampo() {
        val error = httpError(400, """{"title":"Muy corto","description":"Falta texto"}""")

        error.toUserMessage() shouldBe "Muy corto. Falta texto"
    }

    // Si el servidor responde algo que no se entiende, mostramos solo el codigo del error
    @Test
    fun errorHttpSinJsonMuestraElCodigo() {
        val error = httpError(500, "no es json")

        error.toUserMessage() shouldBe "Error del servidor (código 500)"
    }

    // Cualquier otro error usa su propio mensaje
    @Test
    fun otroErrorUsaSuPropioMensaje() {
        Exception("algo salio mal").toUserMessage() shouldBe "algo salio mal"
    }

    // Si el error no trae mensaje, se muestra un texto general
    @Test
    fun errorSinMensajeUsaUnTextoGeneral() {
        RuntimeException().toUserMessage() shouldBe "Ocurrió un error inesperado"
    }
}
