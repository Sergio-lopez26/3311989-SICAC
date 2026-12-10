package com.example.sicac

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.GeneralClickAction
import androidx.test.espresso.action.GeneralLocation
import androidx.test.espresso.action.Press
import androidx.test.espresso.action.Tap
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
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

class GestionRolesTest {

    @get:Rule
    val activityRule = ActivityScenarioRule(ActivityLogin::class.java)

    private val rolPrueba = "Rol Android Test"
    private val rolActualizado = "Rol Android Editado"

    @Test
    fun cp01_validarCampoVacioAlCrearRol() {

        loginYPaRol()

        //Abre el formulario de Nuevo Rol y presiona Registrar sin escribir nada
        onView(withId(R.id.btnNuevo)).perform(click())
        Thread.sleep(500)
        onView(withId(R.id.btnRegistrar)).perform(scrollTo(), click())

        //Verifica que el formulario sigue visible sin registrar algo nuevo
        onView(withId(R.id.etRolNuevo)).check(matches(isDisplayed()))
    }

    @Test
    fun cp02_crearNuevoRol() {

        loginYPaRol()

        //Abre el formulario Nuevo, escribe el nombre y registra
        onView(withId(R.id.btnNuevo)).perform(click())
        Thread.sleep(500)
        onView(withId(R.id.etRolNuevo))
            .perform(scrollTo(), typeText(rolPrueba), closeSoftKeyboard()) //rolPrueba es la variable a la que se le asignó un valor al inicio
        onView(withId(R.id.btnRegistrar)).perform(scrollTo(), click())

        esperarTexto("¡Rol Registrado!", segundosMax = 15)
        Thread.sleep(500)
        clicFisicoEnTexto("Continuar")
        Thread.sleep(1000)

        //Filtra en el buscador y comprueba el rol creado
        onView(withId(R.id.etBusquedaRol))
            .perform(scrollTo(), typeText(rolPrueba), closeSoftKeyboard())
        Thread.sleep(500)
        onView(allOf(withId(R.id.tvRol), withText(rolPrueba))).check(matches(isDisplayed()))
    }

    @Test
    fun cp03_actualizarRol() {

        loginYPaRol()

        //Busca el rol creado
        onView(withId(R.id.etBusquedaRol))
            .perform(scrollTo(), typeText(rolPrueba), closeSoftKeyboard())
        Thread.sleep(800)
        onView(allOf(withId(R.id.tvRol), withText(rolPrueba))).perform(click())
        Thread.sleep(800)

        //Reemplaza el texto por el de la otra variable
        onView(withId(R.id.etRol))
            .perform(scrollTo(), replaceText(rolActualizado), closeSoftKeyboard())
        onView(withId(R.id.btnActualizar)).perform(scrollTo(), click())

        //Espera el modal y continua
        esperarTexto("¡Rol Actualizado!", segundosMax = 15)
        Thread.sleep(500)
        clicFisicoEnTexto("Continuar")
        Thread.sleep(1000)

        //Verifica el cambio en el buscador
        onView(withId(R.id.etBusquedaRol))
            .perform(scrollTo(), replaceText(rolActualizado), closeSoftKeyboard())
        Thread.sleep(500)
        onView(allOf(withId(R.id.tvRol), withText(rolActualizado))).check(matches(isDisplayed()))
    }

    @Test
    fun cp04_eliminarRol() {

        loginYPaRol()

        //Busca el rol creado
        onView(withId(R.id.etBusquedaRol))
            .perform(scrollTo(), typeText(rolActualizado), closeSoftKeyboard())
        Thread.sleep(800)
        onView(allOf(withId(R.id.tvRol), withText(rolActualizado))).perform(click())
        Thread.sleep(800)

        //Presiona Eliminar en el form de edición
        onView(withId(R.id.btnEliminar)).perform(scrollTo(), click())

        //Confirma el modal de elección
        esperarTexto("Eliminar Rol", segundosMax = 10)
        Thread.sleep(500)
        clicFisicoEnTexto("Sí, eliminar")

        //Confirma el modal de confirmación (valga la redundancia XD)
        esperarTexto("¡Rol Eliminado!", segundosMax = 15)
        Thread.sleep(500)
        clicFisicoEnTexto("Continuar")
        Thread.sleep(1000)
    }

    private fun loginYPaRol() {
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
        onView(withId(R.id.btnGestionarRoles)).perform(click())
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