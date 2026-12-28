package com.example.gsm.repository

import com.example.gsm.data.repository.NotificacionRepository
import com.example.gsm.fakes.FakeNotificacionDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * Pruebas unitarias de NotificacionRepository: lectura individual, por ticket y masiva.
 */
class NotificacionRepositoryTest {

    private lateinit var dao: FakeNotificacionDao
    private lateinit var repo: NotificacionRepository

    @Before
    fun setUp() {
        dao = FakeNotificacionDao()
        repo = NotificacionRepository(dao)
    }

    @Test
    fun marcarLeidasPorSolicitudYMasiva_actualizaContadores() = runBlocking {
        repo.crearNotificacion(usuarioDestinoId = 1, solicitudId = 10, titulo = "T1", mensaje = "M1", tipoEvento = "CHAT")
        repo.crearNotificacion(usuarioDestinoId = 1, solicitudId = 10, titulo = "T2", mensaje = "M2", tipoEvento = "CHAT")
        repo.crearNotificacion(usuarioDestinoId = 1, solicitudId = 20, titulo = "T3", mensaje = "M3", tipoEvento = "ASIGNACION")
        repo.crearNotificacion(usuarioDestinoId = 2, solicitudId = 10, titulo = "Otro", mensaje = "M4", tipoEvento = "CHAT")

        assertEquals(3, repo.contarNoLeidas(1).first())
        assertEquals(1, repo.contarNoLeidas(2).first())

        repo.marcarLeidasPorSolicitud(usuarioId = 1, solicitudId = 10)
        assertEquals(1, repo.contarNoLeidas(1).first())
        assertEquals(1, repo.contarNoLeidas(2).first())

        repo.marcarTodasComoLeidas(usuarioId = 1)
        assertEquals(0, repo.contarNoLeidas(1).first())
        assertEquals(1, repo.contarNoLeidas(2).first())
    }
}
