package com.duoc.evpanalsuitemobile.repository

import com.duoc.evpanalsuitemobile.data.remote.ProviderStatusApiService
import com.duoc.evpanalsuitemobile.data.remote.StatusInfo
import com.duoc.evpanalsuitemobile.data.remote.StatusResponse
import com.duoc.evpanalsuitemobile.model.Indicator
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Test

// Esta clase prueba el repositorio que consulta el estado de los proveedores
// (GitHub, Twilio y New Relic) usando una API externa.
// Para no usar internet de verdad, la API se reemplaza por una FALSA con MockK (mockk).
// "coEvery { ... } returns ..." significa: cuando llamen a la API, devuelve esta respuesta.
class ProviderStatusRepositoryTest {

    // API falsa (no hace llamadas reales a internet)
    private val api = mockk<ProviderStatusApiService>()
    // Repositorio real, pero conectado a la API falsa
    private val repository = ProviderStatusRepository(api)

    // Funcion de ayuda para crear respuestas falsas de la API
    private fun respuesta(indicator: String, description: String) =
        StatusResponse(StatusInfo(indicator, description))

    // Cada estado que manda la API se convierte en un color: verde, amarillo, rojo o gris
    @Test
    fun indicadorSegunElEstadoDeLaApi() {
        indicatorFromStatus("none") shouldBe Indicator.GREEN
        indicatorFromStatus("minor") shouldBe Indicator.YELLOW
        indicatorFromStatus("major") shouldBe Indicator.RED
        indicatorFromStatus("critical") shouldBe Indicator.RED
        indicatorFromStatus("otra cosa") shouldBe Indicator.GRAY
    }

    // La app consulta 3 proveedores
    @Test
    fun hayTresProveedores() {
        repository.providers shouldHaveSize 3
    }

    // loadAll consulta los 3 proveedores y devuelve cada uno con su color
    // (runTest se usa porque la funcion es una corrutina)
    @Test
    fun loadAllConvierteCadaEstadoEnUnColor() = runTest {
        // le decimos a la API falsa que responder para cada proveedor
        coEvery { api.getStatus("https://www.githubstatus.com/api/v2/status.json") } returns
            respuesta("none", "All Systems Operational")
        coEvery { api.getStatus("https://status.twilio.com/api/v2/status.json") } returns
            respuesta("minor", "Partial outage")
        coEvery { api.getStatus("https://status.newrelic.com/api/v2/status.json") } returns
            respuesta("major", "Major outage")

        // llamamos a la funcion que queremos probar
        val result = repository.loadAll()

        // revisamos que los nombres, colores y descripcion sean los esperados
        result.map { it.name } shouldBe listOf("GitHub", "Twilio", "New Relic")
        result.map { it.indicator } shouldBe listOf(Indicator.GREEN, Indicator.YELLOW, Indicator.RED)
        result[0].description shouldBe "All Systems Operational"
    }

    // Si un proveedor falla (por ejemplo sin internet), los otros igual se muestran
    @Test
    fun siUnProveedorFallaLosDemasSeMuestran() = runTest {
        coEvery { api.getStatus("https://www.githubstatus.com/api/v2/status.json") } returns
            respuesta("none", "All Systems Operational")
        // Twilio falla: la API falsa lanza un error de internet
        coEvery { api.getStatus("https://status.twilio.com/api/v2/status.json") } throws IOException("sin internet")
        coEvery { api.getStatus("https://status.newrelic.com/api/v2/status.json") } returns
            respuesta("none", "All Systems Operational")

        val result = repository.loadAll()

        // el que fallo queda en gris; los otros dos siguen en verde
        result[0].indicator shouldBe Indicator.GREEN
        result[1].indicator shouldBe Indicator.GRAY
        result[1].description shouldBe "No se pudo consultar"
        result[2].indicator shouldBe Indicator.GREEN
    }

    // Si se cancela la corrutina (por ejemplo al salir de la pantalla), el error no se esconde
    @Test
    fun loadAllNoTragaLaCancelacion() = runTest {
        coEvery { api.getStatus(any()) } throws CancellationException("cancelado")

        shouldThrow<CancellationException> {
            repository.loadAll()
        }
    }
}
