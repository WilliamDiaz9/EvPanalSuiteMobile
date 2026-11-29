package com.duoc.evpanalsuitemobile.repository

import com.duoc.evpanalsuitemobile.data.remote.UsersApiService
import com.duoc.evpanalsuitemobile.fakeUser
import com.duoc.evpanalsuitemobile.model.LoginResult
import com.duoc.evpanalsuitemobile.model.Role
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.mockk.coEvery
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Test

// El servicio de usuarios se reemplaza por uno falso (mockk)
class AuthRepositoryTest {

    private val api = mockk<UsersApiService>()
    private val repository = AuthRepository(api)

    @Test
    fun alInicioNoHayUsuarios() {
        repository.users.value.shouldBeEmpty()
    }

    @Test
    fun loadUsersGuardaLaListaDelServidor() = runTest {
        coEvery { api.getUsers() } returns listOf(
            fakeUser(1, Role.REQUESTER),
            fakeUser(2, Role.RESOLVER)
        )

        repository.loadUsers()

        repository.users.value shouldHaveSize 2
    }

    @Test
    fun loginCorrectoDevuelveSuccess() = runTest {
        val user = fakeUser(4, Role.ADMIN)
        coEvery { api.login(any()) } returns user

        val result = repository.authenticate("axel", "1234")

        result shouldBe LoginResult.Success(user)
    }

    @Test
    fun loginSinConexionDevuelveError() = runTest {
        coEvery { api.login(any()) } throws IOException("sin red")

        val result = repository.authenticate("axel", "1234")

        (result is LoginResult.Error) shouldBe true
        (result as LoginResult.Error).message shouldContain "No se pudo conectar"
    }

    @Test
    fun loginNoTragaLaCancelacion() = runTest {
        coEvery { api.login(any()) } throws CancellationException("cancelado")

        shouldThrow<CancellationException> {
            repository.authenticate("axel", "1234")
        }
    }
}
