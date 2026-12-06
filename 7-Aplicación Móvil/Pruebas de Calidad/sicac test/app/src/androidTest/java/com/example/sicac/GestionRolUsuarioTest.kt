package com.example.sicac

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.GeneralClickAction
import androidx.test.espresso.action.GeneralLocation
import androidx.test.espresso.action.Press
import androidx.test.espresso.action.Tap
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isPlatformPopup
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.sicac.login.ActivityLogin
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import org.hamcrest.Matchers.allOf
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
@RunWith(AndroidJUnit4::class)

class GestionRolUsuarioTest {

    @get:Rule
    val activityRule = ActivityScenarioRule(ActivityLogin::class.java)

    private val emailElegido = "maria.lopez@gmail.com"

    @Test
    fun cp01_asignarRolAdmin() {

        loginYPaRolUsuario()

        //Filtra en el buscador
        onView(withId(R.id.etBusquedaRolU))
            .perform(scrollTo(), typeText(emailElegido), closeSoftKeyboard())
        Thread.sleep(800)

        //Abre el Spinner del usuario y selecciona "Administrador"
        onView(allOf(withId(R.id.tvRolAsignado), isDisplayed())).perform(click())
        Thread.sleep(500)
        onView(withText("Administrador"))
            .inRoot(isPlatformPopup())
            .perform(click())

        //Confirma el modal de elección
        esperarTexto("Asignar Nuevo Rol", segundosMax = 10)
        Thread.sleep(500)
        clicFisicoEnTexto("Sí")

        //Confirma el modal de éxito
        esperarTexto("¡Registro Exitoso!", segundosMax = 15)
        Thread.sleep(500)
        clicFisicoEnTexto("Continuar")
        Thread.sleep(1000)
    }

    @Test
    fun cp02_eliminarAsignacionAdmin() {

        loginYPaRolUsuario()

        onView(withId(R.id.etBusquedaRolU))
            .perform(scrollTo(), typeText(emailElegido), closeSoftKeyboard())
        Thread.sleep(800)

        //Presiona el icono de Eliminar
        onView(allOf(withId(R.id.btnEliminarRU), isDisplayed())).perform(click())

        //Confirma el modal de elección
        esperarTexto("Eliminar Rol de Administrador", segundosMax = 10)
        Thread.sleep(500)
        clicFisicoEnTexto("Sí, eliminar")

        //Confirma el modal de confirmación (valga la redundancia XD)
        esperarTexto("¡Rol Eliminado!", segundosMax = 15)
        Thread.sleep(500)
        clicFisicoEnTexto("Continuar")
        Thread.sleep(1000)
    }

    private fun loginYPaRolUsuario() {
        onView(withId(R.id.etEmail))
            .perform(typeText("andrejur055@gmail.com"), closeSoftKeyboard())
        onView(withId(R.id.etPassword))
            .perform(typeText("encriptaraqui01"), closeSoftKeyboard())
        onView(withId(R.id.btnIngresar)).perform(click())

        for (i in 1..30) {
            try {
                onView(withText("¡Ingreso Exitoso!")).check(matches(isDisplayed()))
                break
            } catch (e: Exception) {
                Thread.sleep(500)
            }
        }
        Thread.sleep(800)

        val toqueFisico = GeneralClickAction(Tap.SINGLE, GeneralLocation.CENTER, Press.FINGER, 0, 0)
        onView(withText("Continuar")).perform(toqueFisico)
        Thread.sleep(1000)

        onView(withContentDescription(R.string.navigation_drawer_open)).perform(click())
        Thread.sleep(500)
        onView(withId(R.id.btnToggleUsuarios)).perform(click())
        onView(withId(R.id.btnGestionarRolUsuario)).perform(click())
        Thread.sleep(2500)
    }

    private fun esperarTexto(texto: String, segundosMax: Int = 10) {
        val intentos = segundosMax * 2
        for (i in 1..intentos) {
            try {
                onView(withText(texto)).check(matches(isDisplayed()))
                return
            } catch (e: Exception) {
                Thread.sleep(500)
            }
        }
        onView(withText(texto)).check(matches(isDisplayed()))
    }

    private fun clicFisicoEnTexto(texto: String) {
        val toqueFisico = GeneralClickAction(Tap.SINGLE, GeneralLocation.CENTER, Press.FINGER, 0, 0)
        onView(withText(texto)).perform(toqueFisico)
    }
}