package com.duoc.evpanalsuitemobile.viewmodel

import com.duoc.evpanalsuitemobile.MainDispatcherRule
import com.duoc.evpanalsuitemobile.data.local.SessionStorage
import com.duoc.evpanalsuitemobile.data.remote.UsersApiService
import com.duoc.evpanalsuitemobile.fakeUser
import com.duoc.evpanalsuitemobile.model.Role
import com.duoc.evpanalsuitemobile.repository.AuthRepository
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

// Almacenamiento falso: guarda el id en memoria en vez de usar el telefono
class FakeSessionStorage(initialId: Int?) : SessionStorage {
    private val saved = MutableStateFlow(initialId)
    override val userId: Flow<Int?> = saved

    val idsGuardados = mutableListOf<Int>()

    override suspend fun saveUserId(id: Int) {
        idsGuardados.add(id)
    }
}

class AuthViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val api = mockk<UsersApiService>()
    private val repository = AuthRepository(api)

    private val requester = fakeUser(1, Role.REQUESTER)
    private val resolver = fakeUser(2, Role.RESOLVER)

    @Test
    fun alInicioElUsuarioEsElAdmin() {
        val viewModel = AuthViewModel(repository, FakeSessionStorage(null))

        viewModel.currentUser.value.role shouldBe Role.ADMIN
    }

    @Test
    fun restauraElUsuarioGuardadoCuandoLlegaLaLista() = runTest {
        coEvery { api.getUsers() } returns listOf(requester, resolver)
        val viewModel = AuthViewModel(repository, FakeSessionStorage(2))

        repository.loadUsers()

        viewModel.currentUser.value shouldBe resolver
    }

    @Test
    fun siNoHayNadaGuardadoSeQuedaConElAdmin() = runTest {
        coEvery { api.getUsers() } returns listOf(requester, resolver)
        val viewModel = AuthViewModel(repository, FakeSessionStorage(null))

        repository.loadUsers()

        viewModel.currentUser.value.role shouldBe Role.ADMIN
    }

    @Test
    fun selectUserCambiaElUsuarioYLoGuarda() {
        val storage = FakeSessionStorage(null)
        val viewModel = AuthViewModel(repository, storage)

        viewModel.selectUser(requester)

        viewModel.currentUser.value shouldBe requester
        storage.idsGuardados shouldBe listOf(1)
    }

    @Test
    fun laEleccionManualNoSePisaConElUsuarioGuardado() = runTest {
        coEvery { api.getUsers() } returns listOf(requester, resolver)
        val viewModel = AuthViewModel(repository, FakeSessionStorage(2))

        // El usuario elige uno antes de que lleguen los datos del servidor
        viewModel.selectUser(requester)
        repository.loadUsers()

        viewModel.currentUser.value shouldBe requester
    }

    @Test
    fun usersMuestraLaListaDelRepositorio() = runTest {
        coEvery { api.getUsers() } returns listOf(requester, resolver)
        val viewModel = AuthViewModel(repository, FakeSessionStorage(null))

        repository.loadUsers()

        viewModel.users.value shouldBe listOf(requester, resolver)
    }
}
